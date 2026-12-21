package com.apiai.client

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import com.apiai.client.data.database.Message
import com.apiai.client.data.database.ApiDatabase
import com.apiai.client.data.provider.MockProvider
import com.apiai.client.data.repository.*
import com.apiai.client.data.secrets.PrivateStore
import com.apiai.client.data.secrets.SecretBox
import java.io.File
import javax.crypto.KeyGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StorageTest {
    @Test fun offlineReopenAndRemoveConnection() = runBlocking {
        val context: Context = RuntimeEnvironment.getApplication()
        fun open() = Room.databaseBuilder(context, ApiDatabase::class.java, "offline").build()
        val prefs = Preferences(context)
        val key = KeyGenerator.getInstance("AES").generateKey()
        val folder = File(context.noBackupFilesDir, "demo")
        val store = PrivateStore(folder) { key }
        val first = open()
        val repo = ClientRepository(first, prefs, store, MockProvider(), "synthetic-demo")
        repo.connect()
        val connection = checkNotNull(prefs.activeConnection.first())
        val id = repo.create()
        first.withTransaction {
            repeat(1000) { index ->
                repo.dao.insert(Message("fixture-$index", id, index.toLong(), "USER",
                    "合成", "COMPLETED", 1, 1))
            }
        }
        val newest = repo.dao.messages(id, 50).first()
        assertEquals(50, newest.size)
        assertEquals(999L, newest.first().sequence)
        assertEquals(newest, repo.dao.messages(id, 100).first().take(50))
        assertEquals(0L, repo.dao.messages(id, 1000).first().last().sequence)
        repo.dao.draft(id, "草稿")
        repo.dao.rename(id, "合成标题", 123)
        prefs.setTheme(Appearance.DARK)
        assertFalse(prefs.hasAcknowledgedAnnouncement("1.0.0").first())
        prefs.acknowledgeAnnouncement("1.0.0")
        first.close()

        val reopened = open()
        val client = ClientRepository(reopened, Preferences(context), store, MockProvider(), "synthetic-demo")
        assertEquals(Appearance.DARK, client.prefs.appearance.first())
        assertTrue(client.prefs.hasAcknowledgedAnnouncement("1.0.0").first())
        assertFalse(client.prefs.hasAcknowledgedAnnouncement("1.0.1").first())
        assertEquals(id, client.prefs.lastConversation.first())
        assertEquals("草稿", client.dao.history("标题", 10).first().single().draft)
        assertTrue(client.verified(connection))
        client.remove(connection)
        assertFalse(client.verified(connection))
        assertFalse(File(folder, connection).exists())
        assertNotNull(client.dao.conversation(id))
        client.delete(id)
        assertTrue(client.dao.history("", 10).first().isEmpty())
        client.clear(true)
        assertEquals(Appearance.SYSTEM, prefs.appearance.first())
        assertFalse(prefs.hasAcknowledgedAnnouncement("1.0.0").first())
        reopened.close()
    }
}

class SecretBoxTest {
    @Test fun uniqueIvAndIdentityBinding() {
        val key = KeyGenerator.getInstance("AES").generateKey()
        val bytes = "synthetic".encodeToByteArray()
        val sealed = SecretBox.seal(key, "a", bytes)
        assertFalse(sealed.contentEquals(SecretBox.seal(key, "a", bytes)))
        assertArrayEquals(bytes, SecretBox.open(key, "a", sealed))
        assertThrows(java.security.GeneralSecurityException::class.java) { SecretBox.open(key, "b", sealed) }
    }
}
