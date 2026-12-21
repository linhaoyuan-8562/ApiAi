package com.apiai.client.data.repository

import androidx.room.withTransaction
import com.apiai.client.data.database.Generation
import com.apiai.client.data.database.Message
import com.apiai.client.domain.engine.*
import com.apiai.client.domain.model.*
import java.util.UUID

internal class RoomChatStore(private val repo: ClientRepository) : ChatStore {
    private val dao = repo.dao

    override suspend fun recover() = repo.db.withTransaction {
        dao.unfinished().forEach { finish(it.requestId, Stage.INTERRUPTED) }
    }

    override suspend fun advance(id: String, stage: Stage) {
        repo.db.withTransaction {
            val row = checkNotNull(dao.pending(id))
            dao.update(row.copy(state = stage.name))
            dao.updateAnswer(row.assistantMessageId, stage.name, "", System.currentTimeMillis())
        }
    }

    override suspend fun prepare(
        id: String, input: String, mode: Mode, expected: String?, requestId: String,
    ): PreparedChat {
        val conversation = checkNotNull(dao.conversation(id))
        val connection = checkNotNull(conversation.credentialId)
        check(repo.verified(connection))
        val provider = checkNotNull(repo.provider)
        check(conversation.providerId == provider.spec.providerId)
        val model = provider.catalog().single { it.canChat && it.modelId == conversation.modelId }
        val budget = (model.contextWindow ?: 8192) - (model.maxOutput ?: 1024) - 256
        return repo.db.withTransaction {
            check(dao.hasModel(connection, model.modelId))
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
            PreparedChat(
                ChatRequest(conversation.providerId, connection, model, id, requestId, context.turns, question),
                provider, context.trimmed || recent.size == 202,
            )
        }
    }

    override suspend fun finish(
        id: String, stage: Stage, text: String, error: ProviderError?, summary: PublicSummary?,
    ) {
        repo.db.withTransaction {
            val row = dao.pending(id) ?: return@withTransaction
            val now = System.currentTimeMillis()
            dao.update(row.copy(state = stage.name, finishedAt = now, finishReason = stage.name,
                errorCategory = error?.name))
            val visible = summary.takeIf { stage == Stage.COMPLETED }
            dao.updateAnswer(row.assistantMessageId, stage.name, text, now,
                summary = (visible as? PublicSummary.Chinese)?.text,
                unavailable = visible == PublicSummary.UnavailableInChinese)
            dao.touch(row.conversationId, now)
            if (stage == Stage.COMPLETED) {
                val question = dao.recent(row.conversationId, 2).getOrNull(1)
                if (dao.conversation(row.conversationId)?.draft?.trim() == question?.approvedText) {
                    dao.draft(row.conversationId, "")
                }
            }
        }
    }
}
