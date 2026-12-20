package com.apiai.client.data.repository

import androidx.room.withTransaction
import com.apiai.client.data.database.ApiDatabase
import com.apiai.client.data.database.Connection
import com.apiai.client.data.database.Conversation
import com.apiai.client.data.provider.MockProvider
import com.apiai.client.data.secrets.SecretStore
import com.apiai.client.data.database.CachedModel
import com.apiai.client.domain.model.ModelDescriptor
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class ClientRepository(
    val db: ApiDatabase,
    val prefs: Preferences,
    private val secrets: SecretStore,
    val provider: MockProvider,
) {
    val dao = db.client()
    private val changes = Mutex()

    suspend fun connect() = changes.withLock {
        check(provider.validate())
        val catalog = provider.catalog().filter { it.canChat }
        val id = UUID.randomUUID().toString()
        val spec = provider.spec
        secrets.put(id, DEMO.encodeToByteArray())
        try {
            db.withTransaction {
                dao.save(Connection(id, spec.providerId, spec.label + " · " + id.take(4), id,
                    "READY", System.currentTimeMillis(), spec.policyVersion))
                dao.cache(catalog.map { it.cached(id) })
            }
        } catch (failure: Exception) {
            secrets.delete(id)
            throw failure
        }
        prefs.choose(id, catalog.firstOrNull()?.modelId)
        prefs.select(id)
    }

    private fun ModelDescriptor.cached(id: String) = CachedModel(
        id, modelId, label, """{"textChat":"$textChat","stream":"$stream"}""",
        """{"contextWindow":$contextWindow,"maxOutput":$maxOutput}""", lifecycle.name, fetchedAt,
    )

    suspend fun refresh(id: String) = changes.withLock {
        check(verified(id))
        val catalog = provider.catalog().filter { it.canChat }
        db.withTransaction {
            dao.clearModels(id)
            dao.cache(catalog.map { it.cached(id) })
        }
    }

    suspend fun revalidate(id: String) = changes.withLock {
        check(verified(id))
        val connection = checkNotNull(dao.connection(id))
        dao.save(connection.copy(verifiedAt = System.currentTimeMillis()))
    }

    suspend fun verified(id: String): Boolean {
        val connection = dao.connection(id) ?: return false
        return connection.providerId == provider.spec.providerId &&
            connection.policyVersion == provider.spec.policyVersion &&
            secrets.read(connection.secretRef).contentEquals(DEMO.encodeToByteArray()) && provider.validate()
    }

    suspend fun remove(id: String) = changes.withLock {
        secrets.delete(id)
        dao.disconnect(id)
        prefs.choose(id, null)
        if (prefs.activeConnection.first() == id) prefs.select(null)
    }

    suspend fun create(selected: String? = null): String = changes.withLock {
        val connection = checkNotNull(prefs.activeConnection.first())
        check(verified(connection))
        val target = selected ?: prefs.model(connection).first()
        val model = provider.catalog().single { it.canChat && it.modelId == target }
        check(dao.models(connection).first().any { it.modelId == target })
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.insert(Conversation(id, "新会话", provider.spec.providerId, connection, model.modelId, now, now))
        if (selected != null) prefs.choose(connection, selected)
        prefs.open(id)
        id
    }

    suspend fun delete(id: String) = changes.withLock {
        dao.delete(id)
        if (prefs.lastConversation.first() == id) prefs.open(null)
    }

    suspend fun clear(all: Boolean) = changes.withLock {
        if (all) secrets.clear()
        db.withTransaction {
            dao.clearHistory()
            if (all) dao.clearConnections()
        }
        if (all) prefs.reset() else prefs.open(null)
    }

    private companion object { const val DEMO = "synthetic-demo" }
}
