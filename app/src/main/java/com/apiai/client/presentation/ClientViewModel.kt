package com.apiai.client.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.apiai.client.R
import com.apiai.client.data.database.ApiDatabase
import com.apiai.client.data.provider.MockProvider
import com.apiai.client.data.repository.*
import com.apiai.client.data.secrets.PrivateStore
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal class AppContainer(app: Application) {
    val database = Room.databaseBuilder(app, ApiDatabase::class.java, "client.db").build()
    val client = ClientRepository(database, Preferences(app),
        PrivateStore(File(app.noBackupFilesDir, "credentials")), MockProvider())
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class ClientViewModel(app: Application) : AndroidViewModel(app) {
    private val container = AppContainer(app)
    private val repo = container.client
    private val dao = repo.dao
    private val prefs = repo.prefs
    private fun <T> Flow<T>.state(initial: T) = stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    val theme = prefs.appearance.state(Appearance.SYSTEM)
    val connections = dao.connections().state(emptyList())
    val active = prefs.activeConnection.state(null)
    val current = prefs.lastConversation.flatMapLatest { dao.observe(it) }.state(null)
    private val query = MutableStateFlow("" to 50)
    val history = query.flatMapLatest { (text, count) -> dao.history(text, count) }.state(emptyList())
    val search = query.asStateFlow()
    val notice = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    private val mutableBusy = MutableStateFlow(false)
    val busy = mutableBusy.asStateFlow()
    val start = MutableStateFlow<String?>(null)

    init {
        action {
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
    fun remove(id: String) = action { repo.remove(id) }
    fun select(id: String) = action { check(repo.verified(id)); prefs.select(id) }
    fun verify(id: String) = action { check(repo.verified(id)); notice.emit(R.string.verified) }
    fun newChat(done: () -> Unit) = action { repo.create(); done() }
    fun open(id: String, done: () -> Unit) = action { prefs.open(id); done() }
    fun rename(id: String, title: String) = action {
        require(title.isNotBlank())
        dao.rename(id, title.trim(), System.currentTimeMillis())
    }
    fun delete(id: String) = action { repo.delete(id) }
    fun clear(all: Boolean, done: () -> Unit) = action { repo.clear(all); done() }
    fun theme(value: Appearance) = action { prefs.setTheme(value) }
    fun filter(text: String) { query.value = text to 50 }
    fun more() { query.update { it.first to it.second + 50 } }
}
