package com.apiai.client

import androidx.room.Room
import com.apiai.client.data.database.*
import com.apiai.client.data.provider.*
import com.apiai.client.data.repository.ClientRepository
import com.apiai.client.data.repository.Preferences
import com.apiai.client.data.repository.RoomChatStore
import com.apiai.client.data.secrets.PrivateStore
import com.apiai.client.domain.engine.*
import com.apiai.client.domain.model.*
import java.io.ByteArrayInputStream
import java.io.File
import javax.crypto.KeyGenerator
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EngineTest {
    @Test fun summaryIsCommittedOnlyWithApprovedAnswerAndNeverBecomesContext() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val db = Room.inMemoryDatabaseBuilder(app, ApiDatabase::class.java).build()
        val key = KeyGenerator.getInstance("AES").generateKey()
        val secrets = PrivateStore(File(app.noBackupFilesDir, "summary-fixture")) { key }
        val prefs = Preferences(app)
        val mock = MockProvider(interval = 0)
        val initial = ClientRepository(db, prefs, secrets, mock, "synthetic-demo")
        initial.connect()
        val id = initial.create("demo-format")
        val events = CompletableDeferred<Unit>()
        var previous: List<Turn> = emptyList()
        var phase: List<ProviderEvent> = emptyList()
        var wait = false
        var allowsSummary = true
        val adapter = object : ProviderAdapter by mock {
            override suspend fun catalog() = mock.catalog().map {
                it.copy(approvedSummary = if (allowsSummary) Capability.YES else Capability.UNKNOWN)
            }
            override fun chat(request: ChatRequest) = flow {
                previous = request.history
                emit(ProviderEvent.Accepted)
                emit(ProviderEvent.Reasoning)
                emit(ProviderEvent.Reviewing)
                phase.forEach { emit(it) }
                if (wait) {
                    events.complete(Unit)
                    awaitCancellation()
                }
                emit(ProviderEvent.Completed)
                emit(ProviderEvent.ApprovedSummary("迟到摘要", "zh-CN"))
            }
        }
        val repo = ClientRepository(db, prefs, secrets, adapter, "synthetic-demo")
        val engine = ChatEngine(RoomChatStore(repo), this)
        val text = ProviderEvent.ApprovedText("获准回复")
        val chinese = ProviderEvent.ApprovedSummary("公开摘要", "zh-CN")
        suspend fun send(vararg newEvents: ProviderEvent): Message {
            phase = newEvents.toList()
            assertTrue(engine.send(id, "合成问题"))
            withTimeout(10000) { engine.active.first { it == null } }
            return repo.dao.recent(id, 1).single()
        }
        val completed = send(chinese, text)
        assertEquals("公开摘要", completed.approvedSummary)
        val english = send(ProviderEvent.ApprovedSummary("Public summary", "en"), text)
        assertNull(english.approvedSummary)
        assertTrue(english.summaryUnavailableInChinese)
        assertEquals(listOf(Turn("合成问题", "获准回复")), previous)
        val absent = send(text)
        assertNull(absent.approvedSummary)
        assertFalse(absent.summaryUnavailableInChinese)
        val refused = send(chinese, text, ProviderEvent.Filtered)
        assertEquals("FILTERED", refused.state)
        assertNull(refused.approvedSummary)
        assertEquals("", refused.approvedText)
        allowsSummary = false
        assertNull(send(chinese, text).approvedSummary)
        allowsSummary = true
        wait = true
        phase = listOf(chinese, text)
        engine.send(id, "取消")
        withTimeout(10000) { events.await() }
        val pending = repo.dao.recent(id, 1).single()
        assertEquals("REVIEWING", pending.state)
        assertNull(pending.approvedSummary)
        assertEquals("", pending.approvedText)
        engine.stopAndWait()
        assertEquals("CANCELLED", repo.dao.recent(id, 1).single().state)
        assertNull(repo.dao.recent(id, 1).single().approvedSummary)
        assertTrue(repo.dao.recent(id, 20).none { it.approvedSummary == "迟到摘要" })
        db.close()
    }

    @Test fun tenTurnsAndTerminalStates() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val db = Room.inMemoryDatabaseBuilder(app, ApiDatabase::class.java).build()
        val key = KeyGenerator.getInstance("AES").generateKey()
        val store = PrivateStore(File(app.noBackupFilesDir, "demo")) { key }
        val prefs = Preferences(app)
        fun client(outcome: Outcome, interval: Long = 0) =
            ClientRepository(db, prefs, store, MockProvider(outcome, interval = interval), "synthetic-demo")
        val repo = client(Outcome.APPROVE)
        repo.connect()
        val id = repo.create()
        val dao = repo.dao
        val engine = ChatEngine(RoomChatStore(repo), this)
        suspend fun waitForIdle(target: ChatEngine) {
            withTimeout(10000) { target.active.first { it == null } }
            assertTrue(dao.unfinished().isEmpty())
        }
        repeat(10) {
            assertTrue(engine.send(id, "输入 $it"))
            assertFalse(engine.send(id, "重复"))
            waitForIdle(engine)
        }
        val rows = dao.recent(id, 50)
        assertEquals(20, rows.size)
        assertTrue(rows.first().approvedText.contains("9 轮"))
        assertEquals("输入 0", dao.conversation(id)?.title)
        engine.send(id, "修改", Mode.EDIT, rows.first().id)
        waitForIdle(engine)
        val edited = dao.recent(id, 50)
        assertEquals("修改", edited[1].approvedText)
        engine.send(id, "", Mode.REGENERATE, edited.first().id)
        waitForIdle(engine)
        assertEquals(20, dao.recent(id, 50).size)
        val other = repo.create()
        engine.send(other, "另一个会话")
        waitForIdle(engine)
        assertEquals("这是本地模拟回复。", dao.recent(other, 1).single().approvedText)
        dao.draft(id, "保留")
        for ((outcome, expected) in listOf(Outcome.REFUSE to "FILTERED",
            Outcome.DISCONNECT to "INTERRUPTED", Outcome.FAIL to "FAILED")) {
            val test = ChatEngine(RoomChatStore(client(outcome)), this)
            test.send(id, "合成")
            waitForIdle(test)
            val answer = dao.recent(id, 1).single()
            assertEquals(expected, answer.state)
            assertEquals("", answer.approvedText)
            assertEquals("保留", dao.conversation(id)?.draft)
        }
        val slow = ChatEngine(RoomChatStore(client(Outcome.APPROVE, 5000)), this)
        slow.send(id, "取消")
        withTimeout(4000) { while (dao.unfinished().isEmpty()) delay(10) }
        slow.stopAndWait()
        assertEquals("CANCELLED", dao.recent(id, 1).single().state)
        val last = dao.recent(id, 1).single()
        dao.insert(Generation("abandoned", id, last.id, "demo", "REVIEWING", 1))
        engine.recover()
        engine.recover()
        assertEquals("INTERRUPTED", dao.recent(id, 1).single().state)
        repo.delete(id)
        assertTrue(dao.recent(id, 10).isEmpty())
        assertEquals(2, dao.recent(other, 10).size)
        db.close()
    }
}

class ProtocolTest {
    @Test fun retainCompleteTurns() {
        val turns = listOf(Turn("aa", "bb"), Turn("c", "d"))
        assertEquals(listOf(turns.last()), contextFor(turns, "e", 4).turns)
        assertTrue(contextFor(turns, "e", 4).trimmed)
        assertThrows(IllegalArgumentException::class.java) { contextFor(turns, "long", 1) }
    }

    @Test fun utf8SplitHeartbeatAndIncompleteFrame() = runBlocking {
        val bytes = ": ping\r\ndata: 中\r\ndata: 文\r\n\r\ndata:\n\ndata: incomplete".encodeToByteArray()
        val input = object : ByteArrayInputStream(bytes) {
            override fun read(buffer: ByteArray, off: Int, len: Int) = super.read(buffer, off, minOf(len, 1))
        }
        assertEquals(listOf("中\n文", ""), eventFrames(input).toList())
    }

    @Test fun errorsRemainDistinct() = runBlocking {
        for (error in ProviderError.entries) {
            val mock = MockProvider(Outcome.FAIL, error, 0)
            val request = ChatRequest("mock", "c", mock.catalog().first(), "a", "b", emptyList(), "合成")
            assertEquals(ProviderEvent.Failure(error), mock.chat(request).last())
        }
    }
}
