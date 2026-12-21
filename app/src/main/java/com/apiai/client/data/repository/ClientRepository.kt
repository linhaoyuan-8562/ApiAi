package com.apiai.client.data.repository

import androidx.room.withTransaction
import com.apiai.client.data.database.ApiDatabase
import com.apiai.client.data.database.Connection
import com.apiai.client.data.database.Conversation
import com.apiai.client.domain.model.ProviderAdapter
import com.apiai.client.domain.policy.ProviderAdmission
import java.io.FileNotFoundException
import java.security.GeneralSecurityException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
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
    val provider: ProviderAdapter?,
    private val demoCredential: String? = null,
) {
    val dao = db.client()
    private val changes = Mutex()

    suspend fun connect() = changes.withLock {
        val provider = checkNotNull(provider)
        val secret = checkNotNull(demoCredential)
        check(ProviderAdmission.permitsDemo(provider.spec) && provider.validate())
        val catalog = provider.catalog().filter { it.canChat }
        val id = UUID.randomUUID().toString()
        val spec = provider.spec
        secrets.put(id, secret.encodeToByteArray())
        try {
            db.withTransaction {
                dao.save(Connection(id, spec.providerId, spec.label + " · " + id.take(4), id,
                    "READY", System.currentTimeMillis(), spec.policyVersion))
                dao.cache(catalog.map { it.cached(id) })
            }
        } catch (failure: Exception) {
            withContext(NonCancellable) {
                if (dao.connection(id) == null) secrets.delete(id)
            }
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
        val catalog = checkNotNull(provider).catalog().filter { it.canChat }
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
        val adapter = provider ?: return false
        val secret = demoCredential ?: return false
        val connection = dao.connection(id) ?: return false
        val spec = adapter.spec
        if (!ProviderAdmission.permitsDemo(spec) || connection.providerId != spec.providerId ||
            connection.policyVersion != spec.policyVersion) return false
        val encryptedDemo = try {
            secrets.read(connection.secretRef)
        } catch (_: FileNotFoundException) {
            return false
        } catch (_: GeneralSecurityException) {
            return false
        }
        return encryptedDemo.contentEquals(secret.encodeToByteArray()) && adapter.validate()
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
        val provider = checkNotNull(provider)
        val model = provider.catalog().single { it.canChat && it.modelId == target }
        check(dao.hasModel(connection, model.modelId))
        if (selected != null) {
            val current = prefs.lastConversation.first()?.let { dao.conversation(it) }
            if (current?.credentialId == connection && current.modelId == target) {
                if (prefs.model(connection).first() != target) prefs.choose(connection, target)
                return@withLock current.id
            }
        }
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

}
