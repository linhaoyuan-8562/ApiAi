package com.apiai.client.presentation

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.apiai.client.R
import com.apiai.client.data.database.ApiDatabase
import com.apiai.client.data.provider.MockProvider
import com.apiai.client.data.repository.*
import com.apiai.client.data.secrets.PrivateStore
import com.apiai.client.data.secrets.SecretStore
import com.apiai.client.domain.engine.ChatEngine
import com.apiai.client.domain.engine.Mode
import com.apiai.client.domain.model.ProviderError
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal open class ClientApplication : Application() {
    open val container by lazy {
        AppContainer(this, Room.databaseBuilder(this, ApiDatabase::class.java, "client.db").build(),
            PrivateStore(File(noBackupFilesDir, "credentials")))
    }
}

internal class AppContainer(app: Application, database: ApiDatabase, secrets: SecretStore) {
    val client = ClientRepository(database, Preferences(app), secrets, MockProvider())
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class ClientViewModel(private val repo: ClientRepository) : ViewModel() {
    private val dao = repo.dao
    private val prefs = repo.prefs
    private val engine = ChatEngine(repo, viewModelScope)
    val generating = engine.active
    private val page = MutableStateFlow(50)
    val pageSize = page.asStateFlow()
    val messages = prefs.lastConversation.distinctUntilChanged().flatMapLatest { id ->
        page.value = 50
        if (id == null) flowOf(emptyList()) else page.flatMapLatest { dao.messages(id, it) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun earlier() { page.update { it + 50 } }

    private var draftWrite: Job? = null
    fun draft(id: String, text: String) {
        val previous = draftWrite
        draftWrite = viewModelScope.launch {
            previous?.join()
            try {
                dao.draft(id, text)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                notice.emit(R.string.failure)
            }
        }
    }

    fun send(id: String, text: String, mode: Mode = Mode.SEND, expected: String? = null) = action {
        draftWrite?.join()
        check(engine.send(id, text, mode, expected))
    }
    fun stop() {
        engine.stop()
        notice.tryEmit(R.string.stopped_notice)
    }
    private fun <T> Flow<T>.state(initial: T) = stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    val theme = prefs.appearance.state(Appearance.SYSTEM)
    val connections = dao.connections().state(emptyList())
    val active = prefs.activeConnection.state(null)
    val models = active.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else dao.models(id)
    }.state(emptyList())
    val selected = active.flatMapLatest { id ->
        if (id == null) flowOf(null) else prefs.model(id)
    }.state(null)
    private var refreshJob: Job? = null
    val refreshing = MutableStateFlow(false)
    val refreshFailed = MutableStateFlow<String?>(null)

    fun refresh() {
        val id = active.value ?: return
        if (refreshJob?.isActive == true) {
            refreshJob?.cancel()
            return
        }
        refreshJob = viewModelScope.launch {
            refreshing.value = true
            try {
                repo.refresh(id)
                refreshFailed.value = null
                notice.emit(R.string.refreshed)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                refreshFailed.value = id
            } finally {
                refreshing.value = false
            }
        }
    }

    fun choose(model: String, done: () -> Unit) = action { repo.create(model); done() }
    val current = prefs.lastConversation.flatMapLatest { dao.observe(it) }.state(null)
    private val query = MutableStateFlow("" to 50)
    val history = query.flatMapLatest { (text, count) -> dao.history(text, count) }.state(emptyList())
    val search = query.asStateFlow()
    val notice = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    private val mutableBusy = MutableStateFlow(false)
    val busy = mutableBusy.asStateFlow()
    val start = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch { engine.trimmed.collect { notice.emit(R.string.trimmed) } }
        viewModelScope.launch {
            engine.errors.collect {
                notice.emit(when (it) {
                    ProviderError.AUTH -> R.string.auth
                    ProviderError.PERMISSION -> R.string.permission
                    ProviderError.BALANCE -> R.string.balance
                    ProviderError.RATE_LIMIT -> R.string.limit
                    ProviderError.INVALID_REQUEST -> R.string.invalid
                    ProviderError.OFFLINE -> R.string.offline
                    ProviderError.TIMEOUT -> R.string.timeout
                    ProviderError.SERVER -> R.string.server
                    ProviderError.INTERRUPTED -> R.string.interrupted
                })
            }
        }
        action {
            engine.recover()
            start.value = if (prefs.lastConversation.first()?.let { dao.conversation(it) } != null) {
                "chat"
            } else if (prefs.activeConnection.first()?.let { dao.connection(it) } != null) {
                "history"
            } else "onboarding"
        }
    }

    private fun action(block: suspend () -> Unit) {
        if (!mutableBusy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (start.value == null) start.value = "onboarding"
                notice.emit(R.string.failure)
            } finally {
                mutableBusy.value = false
            }
        }
    }

    fun connect(done: () -> Unit) = action { repo.connect(); repo.create(); done() }
    fun remove(id: String) = action {
        if (generating.value?.let { dao.conversation(it)?.credentialId } == id) engine.stopAndWait()
        repo.remove(id)
    }
    fun select(id: String, done: () -> Unit) = action {
        check(repo.verified(id))
        prefs.select(id)
        done()
    }
    fun verify(id: String) = action { repo.revalidate(id); notice.emit(R.string.verified) }
    fun newChat(done: () -> Unit) = action { repo.create(); done() }
    fun open(id: String, done: () -> Unit) = action { prefs.open(id); done() }
    fun rename(id: String, title: String) = action {
        require(title.isNotBlank())
        dao.rename(id, title.trim(), System.currentTimeMillis())
    }
    fun delete(id: String) = action {
        if (generating.value == id) engine.stopAndWait()
        repo.delete(id)
    }
    fun clear(all: Boolean, done: () -> Unit) = action {
        engine.stopAndWait()
        repo.clear(all)
        filter("")
        done()
        notice.emit(R.string.clear_done)
    }
    fun theme(value: Appearance) = action { prefs.setTheme(value) }
    fun filter(text: String) { query.value = text to 50 }
    fun more() { query.update { it.first to it.second + 50 } }
}
