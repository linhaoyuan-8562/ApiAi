package com.apiai.client.domain.engine

import androidx.room.withTransaction
import com.apiai.client.data.database.Generation
import com.apiai.client.data.database.Message
import com.apiai.client.data.repository.ClientRepository
import com.apiai.client.domain.model.*
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal enum class Stage {
    IDLE, CONNECTING, GENERATING, REVIEWING, COMPLETED, FAILED, CANCELLED, FILTERED, INTERRUPTED
}

internal enum class Mode { SEND, EDIT, REGENERATE }
internal data class Context(val turns: List<Turn>, val trimmed: Boolean)

internal fun contextFor(history: List<Turn>, question: String, budget: Int): Context {
    // Mock units are UTF-16 characters. Keep complete pairs, newest first while budgeting.
    var remaining = budget - question.length
    require(remaining >= 0)
    val kept = history.asReversed().takeWhile {
        remaining -= it.question.length + it.approvedAnswer.length
        remaining >= 0
    }
    return Context(kept.reversed(), history.size > kept.size)
}

internal class ChatEngine(private val repo: ClientRepository, private val scope: CoroutineScope) {
    private val dao = repo.dao
    private var job: Job? = null
    private val mutableActive = MutableStateFlow<String?>(null)
    val active = mutableActive.asStateFlow()
    val trimmed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val errors = MutableSharedFlow<ProviderError>(extraBufferCapacity = 1)

    suspend fun recover() = repo.db.withTransaction {
        dao.unfinished().forEach { finish(it.requestId, Stage.INTERRUPTED) }
    }

    fun send(id: String, input: String, mode: Mode = Mode.SEND, expectedAnswer: String? = null): Boolean {
        if (!mutableActive.compareAndSet(null, id)) return false
        val requestId = UUID.randomUUID().toString()
        val work = scope.launch(start = CoroutineStart.LAZY) {
            try {
                val request = prepare(id, input, mode, expectedAnswer, requestId)
                collect(request)
            } catch (cancelled: CancellationException) {
                withContext(NonCancellable) { finish(requestId, Stage.CANCELLED) }
                throw cancelled
            } catch (_: Exception) {
                finish(requestId, Stage.FAILED, error = ProviderError.INVALID_REQUEST)
            }
        }
        job = work
        work.invokeOnCompletion { mutableActive.compareAndSet(id, null) }
        work.start()
        return true
    }

    fun stop() { job?.cancel() }
    suspend fun stopAndWait() { job?.cancelAndJoin() }

    private suspend fun prepare(
        id: String, input: String, mode: Mode, expected: String?, requestId: String,
    ): ChatRequest {
        val conversation = checkNotNull(dao.conversation(id))
        val connection = checkNotNull(conversation.credentialId)
        check(repo.verified(connection))
        val model = repo.provider.catalog().single { it.canChat && it.modelId == conversation.modelId }
        val budget = (model.contextWindow ?: 8192) - (model.maxOutput ?: 1024) - 256
        return repo.db.withTransaction {
            check(dao.connection(connection) != null)
            val recent = dao.recent(id, 202)
            val replacing = mode != Mode.SEND
            if (replacing) {
                require(recent.size >= 2 && recent.first().id == expected)
                dao.removeMessage(recent[0].id)
                dao.removeMessage(recent[1].id)
            }
            val question = if (mode == Mode.REGENERATE) recent[1].approvedText else input.trim()
            require(question.isNotBlank())
            val previous = if (replacing) recent.drop(2) else recent
            val pairs = previous.asReversed().chunked(2).mapNotNull { pair ->
                if (pair.size == 2 && pair[1].state == Stage.COMPLETED.name) {
                    Turn(pair[0].approvedText, pair[1].approvedText)
                } else null
            }
            val context = contextFor(pairs, question, budget)
            if (context.trimmed || recent.size == 202) trimmed.tryEmit(Unit)
            val now = System.currentTimeMillis()
            val seq = (previous.firstOrNull()?.sequence ?: 0) + 1
            val answer = UUID.randomUUID().toString()
            if (seq == 1L && conversation.title == "新会话") {
                dao.rename(id, question.substring(0, question.offsetByCodePoints(0,
                    minOf(24, question.codePointCount(0, question.length)))), now)
            }
            dao.insert(Message(UUID.randomUUID().toString(), id, seq, "USER", question,
                Stage.COMPLETED.name, now, now))
            dao.insert(Message(answer, id, seq + 1, "ASSISTANT", "", Stage.CONNECTING.name, now, now))
            dao.insert(Generation(requestId, id, answer, model.modelId, Stage.CONNECTING.name, now))
            dao.touch(id, now)
            ChatRequest(conversation.providerId, connection, model, id, requestId, context.turns, question)
        }
    }

    private suspend fun collect(request: ChatRequest) {
        val id = request.requestId
        var stage = Stage.CONNECTING
        val approved = StringBuilder()
        suspend fun advance(next: Stage) {
            repo.db.withTransaction {
                val row = checkNotNull(dao.pending(id))
                dao.update(row.copy(state = next.name))
                dao.updateAnswer(row.assistantMessageId, next.name, "", System.currentTimeMillis())
            }
            stage = next
        }
        val terminal = repo.provider.chat(request).firstOrNull { event ->
            when (event) {
                ProviderEvent.Accepted -> {
                    check(stage == Stage.CONNECTING)
                    advance(Stage.GENERATING)
                }
                ProviderEvent.Progress -> check(stage == Stage.GENERATING)
                ProviderEvent.Reviewing -> {
                    check(stage == Stage.GENERATING)
                    advance(Stage.REVIEWING)
                }
                is ProviderEvent.ApprovedText -> {
                    check(stage == Stage.REVIEWING)
                    approved.append(event.text)
                }
                else -> return@firstOrNull true
            }
            false
        }
        currentCoroutineContext().ensureActive()
        withContext(NonCancellable) {
            when (terminal) {
                ProviderEvent.Completed -> {
                    check(stage == Stage.REVIEWING && approved.isNotBlank())
                    finish(id, Stage.COMPLETED, approved.toString())
                }
                ProviderEvent.Filtered -> finish(id, Stage.FILTERED)
                ProviderEvent.Cancelled -> finish(id, Stage.CANCELLED)
                is ProviderEvent.Failure -> finish(id, Stage.FAILED, error = terminal.error)
                else -> finish(id, Stage.INTERRUPTED)
            }
        }
    }

    private suspend fun finish(id: String, stage: Stage, text: String = "", error: ProviderError? = null) {
        repo.db.withTransaction {
            val row = dao.pending(id) ?: return@withTransaction
            val now = System.currentTimeMillis()
            dao.update(row.copy(state = stage.name, finishedAt = now, finishReason = stage.name,
                errorCategory = error?.name))
            dao.updateAnswer(row.assistantMessageId, stage.name, text, now)
            dao.touch(row.conversationId, now)
            if (stage == Stage.COMPLETED) {
                val question = dao.recent(row.conversationId, 2).getOrNull(1)
                if (dao.conversation(row.conversationId)?.draft?.trim() == question?.approvedText) {
                    dao.draft(row.conversationId, "")
                }
            }
        }
        if (error != null) errors.tryEmit(error)
    }
}
