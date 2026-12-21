package com.apiai.client

import androidx.room.Room
import com.apiai.client.data.database.ApiDatabase
import com.apiai.client.data.database.expired
import com.apiai.client.data.provider.MockProvider
import com.apiai.client.data.repository.ClientRepository
import com.apiai.client.data.repository.Preferences
import com.apiai.client.data.secrets.PrivateStore
import com.apiai.client.domain.model.Capability
import com.apiai.client.domain.model.Lifecycle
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
class CatalogTest {
    @Test fun validateAndIsolateCatalogs() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val db = Room.inMemoryDatabaseBuilder(app, ApiDatabase::class.java).build()
        val prefs = Preferences(app)
        val key = KeyGenerator.getInstance("AES").generateKey()
        val folder = File(app.noBackupFilesDir, "catalog")
        val secrets = PrivateStore(folder) { key }
        val blocked = ClientRepository(db, prefs, secrets, MockProvider(permitted = false), "synthetic-demo")
        assertTrue(runCatching { blocked.connect() }.isFailure)
        assertFalse(folder.exists())
        assertTrue(db.client().connections().first().isEmpty())

        val absent = ClientRepository(db, prefs, secrets, provider = null)
        assertTrue(runCatching { absent.connect() }.isFailure)
        assertTrue(db.client().connections().first().isEmpty())

        val defaults = MockProvider().catalog()
        var directory = defaults
        var error = false
        val repo = ClientRepository(db, prefs, secrets, MockProvider(directory = {
            check(!error)
            directory
        }), "synthetic-demo")
        repo.connect()
        val id = checkNotNull(prefs.activeConnection.first())
        val first = repo.create()
        val second = repo.create("demo-format")
        assertNotEquals(first, second)
        assertEquals("demo", repo.dao.conversation(first)?.modelId)
        assertEquals("demo-format", repo.dao.conversation(second)?.modelId)
        val cached = repo.dao.models(id).first()
        assertEquals(2, cached.size)
        assertFalse(cached.first().expired(cached.first().fetchedAt + 86_399_999))
        assertTrue(cached.first().expired(cached.first().fetchedAt + 86_400_000))
        error = true
        assertTrue(runCatching { repo.refresh(id) }.isFailure)
        assertEquals(cached, repo.dao.models(id).first())
        error = false
        directory = listOf(defaults[0].copy(textChat = Capability.UNKNOWN),
            defaults[1].copy(lifecycle = Lifecycle.RETIRED))
        repo.refresh(id)
        assertTrue(repo.dao.models(id).first().isEmpty())
        assertTrue(runCatching { repo.create() }.isFailure)
        assertEquals("demo-format", prefs.model(id).first())
        directory = defaults
        repo.connect()
        val other = checkNotNull(prefs.activeConnection.first())
        assertNotEquals(id, other)
        assertTrue(repo.dao.models(id).first().isEmpty())
        assertEquals(2, repo.dao.models(other).first().size)
        repo.remove(other)
        assertTrue(repo.dao.models(other).first().isEmpty())
        assertNotNull(repo.dao.conversation(first))
        assertNotNull(absent.dao.conversation(first))
        assertFalse(absent.verified(id))
        assertTrue(runCatching { absent.create() }.isFailure)
        db.close()
    }
}
