package com.apiai.client.domain.engine

import com.apiai.client.domain.model.*
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal enum class Stage {
    IDLE, CONNECTING, GENERATING, THINKING, REVIEWING, COMPLETED, FAILED, CANCELLED, FILTERED, INTERRUPTED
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

internal sealed interface PublicSummary {
    data class Chinese(val text: String) : PublicSummary
    data object UnavailableInChinese : PublicSummary
}

internal data class PreparedChat(val request: ChatRequest, val provider: ProviderAdapter, val trimmed: Boolean)

internal interface ChatStore {
    suspend fun recover()
    suspend fun prepare(id: String, input: String, mode: Mode, expected: String?, requestId: String): PreparedChat
    suspend fun advance(id: String, stage: Stage)
    suspend fun finish(
        id: String,
        stage: Stage,
        text: String = "",
        error: ProviderError? = null,
        summary: PublicSummary? = null,
    )
}

internal class ChatEngine(private val store: ChatStore, private val scope: CoroutineScope) {
    private var job: Job? = null
    private val mutableActive = MutableStateFlow<String?>(null)
    val active = mutableActive.asStateFlow()
    val trimmed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val errors = MutableSharedFlow<ProviderError>(extraBufferCapacity = 1)

    suspend fun recover() = store.recover()

    fun send(id: String, input: String, mode: Mode = Mode.SEND, expectedAnswer: String? = null): Boolean {
        if (!mutableActive.compareAndSet(null, id)) return false
        val requestId = UUID.randomUUID().toString()
        val work = scope.launch(start = CoroutineStart.LAZY) {
            try {
                val prepared = store.prepare(id, input, mode, expectedAnswer, requestId)
                if (prepared.trimmed) trimmed.tryEmit(Unit)
                collect(prepared)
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

    private suspend fun collect(prepared: PreparedChat) {
        val request = prepared.request
        val id = request.requestId
        var stage = Stage.CONNECTING
        val approved = StringBuilder()
        var summary: PublicSummary? = null
        suspend fun advance(next: Stage) {
            store.advance(id, next)
            stage = next
        }
        val terminal = prepared.provider.chat(request).firstOrNull { event ->
            when (event) {
                ProviderEvent.Accepted -> {
                    check(stage == Stage.CONNECTING)
                    advance(Stage.GENERATING)
                }
                ProviderEvent.Progress -> check(stage == Stage.GENERATING || stage == Stage.THINKING)
                ProviderEvent.Reasoning -> {
                    check(stage == Stage.GENERATING || stage == Stage.THINKING)
                    if (request.model.reasoningStatus == Capability.YES && stage != Stage.THINKING) {
                        advance(Stage.THINKING)
                    }
                }
                ProviderEvent.Reviewing -> {
                    check(stage == Stage.GENERATING || stage == Stage.THINKING)
                    advance(Stage.REVIEWING)
                }
                is ProviderEvent.ApprovedText -> {
                    check(stage == Stage.REVIEWING)
                    approved.append(event.text)
                }
                is ProviderEvent.ApprovedSummary -> {
                    check(stage == Stage.REVIEWING)
                    if (request.model.approvedSummary == Capability.YES &&
                        event.text.isNotBlank() && event.text.length <= 16_000
                    ) {
                        if (event.languageTag?.substringBefore('-').equals("zh", ignoreCase = true)) {
                            summary = PublicSummary.Chinese(event.text.trim())
                        } else if (summary == null) {
                            summary = PublicSummary.UnavailableInChinese
                        }
                    }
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
                    finish(id, Stage.COMPLETED, approved.toString(), summary = summary)
                }
                ProviderEvent.Filtered -> finish(id, Stage.FILTERED)
                ProviderEvent.Cancelled -> finish(id, Stage.CANCELLED)
                is ProviderEvent.Failure -> finish(id, Stage.FAILED, error = terminal.error)
                else -> finish(id, Stage.INTERRUPTED)
            }
        }
    }

    private suspend fun finish(
        id: String,
        stage: Stage,
        text: String = "",
        error: ProviderError? = null,
        summary: PublicSummary? = null,
    ) {
        store.finish(id, stage, text, error, summary)
        if (error != null) errors.tryEmit(error)
    }
}
