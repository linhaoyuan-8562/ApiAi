package com.apiai.client.data.database

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "conversation", indices = [Index("updatedAt")])
internal data class Conversation(
    @PrimaryKey val id: String,
    val title: String,
    val providerId: String,
    val credentialId: String?,
    val modelId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val draft: String = "",
)

@Entity(
    tableName = "message",
    foreignKeys = [ForeignKey(Conversation::class, ["id"], ["conversationId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("conversationId", "sequence", unique = true)],
)
internal data class Message(
    @PrimaryKey val id: String,
    val conversationId: String,
    val sequence: Long,
    val role: String,
    val approvedText: String,
    val state: String,
    val createdAt: Long,
    val updatedAt: Long,
    val approvedSummary: String? = null,
    @ColumnInfo(defaultValue = "0") val summaryUnavailableInChinese: Boolean = false,
)

@Entity(
    tableName = "generation",
    foreignKeys = [
        ForeignKey(Conversation::class, ["id"], ["conversationId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Message::class, ["id"], ["assistantMessageId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("conversationId"), Index("assistantMessageId")],
)
internal data class Generation(
    @PrimaryKey val requestId: String,
    val conversationId: String,
    val assistantMessageId: String,
    val modelId: String,
    val state: String,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val finishReason: String? = null,
    val usageInput: Int? = null,
    val usageOutput: Int? = null,
    val errorCategory: String? = null,
)

@Entity(tableName = "connection")
internal data class Connection(
    @PrimaryKey val id: String,
    val providerId: String,
    val aliasLabel: String,
    val secretRef: String,
    val status: String,
    val verifiedAt: Long?,
    val policyVersion: String,
)

@Entity(
    tableName = "model_cache",
    primaryKeys = ["connectionId", "modelId"],
    foreignKeys = [ForeignKey(Connection::class, ["id"], ["connectionId"], onDelete = ForeignKey.CASCADE)],
)
internal data class CachedModel(
    val connectionId: String,
    val modelId: String,
    val label: String,
    val capabilityJson: String,
    val limitJson: String,
    val lifecycle: String,
    val fetchedAt: Long,
)

internal fun CachedModel.expired(now: Long) = now - fetchedAt >= 86_400_000L || now < fetchedAt

@Dao
internal interface ClientDao {
    @Insert suspend fun insert(message: Message)
    @Insert suspend fun insert(generation: Generation)

    @Query("SELECT * FROM message WHERE conversationId = :id ORDER BY sequence DESC LIMIT :count")
    fun messages(id: String, count: Int): Flow<List<Message>>

    @Query("SELECT * FROM message WHERE conversationId = :id ORDER BY sequence DESC LIMIT :count")
    suspend fun recent(id: String, count: Int): List<Message>

    @Query("DELETE FROM message WHERE id = :id")
    suspend fun removeMessage(id: String)

    @Query("""
        UPDATE message SET state = :state, approvedText = :text, updatedAt = :now,
            approvedSummary = :summary, summaryUnavailableInChinese = :unavailable
        WHERE id = :id
    """)
    suspend fun updateAnswer(
        id: String,
        state: String,
        text: String,
        now: Long,
        summary: String? = null,
        unavailable: Boolean = false,
    )

    @Query("SELECT * FROM generation WHERE finishedAt IS NULL")
    suspend fun unfinished(): List<Generation>

    @Query("SELECT * FROM generation WHERE requestId = :id AND finishedAt IS NULL")
    suspend fun pending(id: String): Generation?

    @Update suspend fun update(generation: Generation)

    @Query("UPDATE conversation SET updatedAt = :now WHERE id = :id")
    suspend fun touch(id: String, now: Long)


    @Query("SELECT * FROM connection ORDER BY verifiedAt DESC, id")
    fun connections(): Flow<List<Connection>>

    @Query("SELECT * FROM connection WHERE id = :id")
    suspend fun connection(id: String): Connection?

    @Query("SELECT * FROM model_cache WHERE connectionId = :id ORDER BY modelId")
    fun models(id: String): Flow<List<CachedModel>>

    @Query("SELECT EXISTS(SELECT 1 FROM model_cache WHERE connectionId = :connection AND modelId = :model)")
    suspend fun hasModel(connection: String, model: String): Boolean

    @Query("DELETE FROM model_cache WHERE connectionId = :id")
    suspend fun clearModels(id: String)

    @Insert suspend fun cache(rows: List<CachedModel>)

    @Upsert suspend fun save(connection: Connection)

    @Query("DELETE FROM connection WHERE id = :id")
    suspend fun disconnect(id: String)

    @Query("SELECT * FROM conversation WHERE instr(lower(title), lower(:term)) > 0 ORDER BY updatedAt DESC, id LIMIT :limit")
    fun history(term: String, limit: Int): Flow<List<Conversation>>

    @Query("SELECT * FROM conversation WHERE id = :id")
    suspend fun conversation(id: String): Conversation?

    @Query("SELECT * FROM conversation WHERE id = :id")
    fun observe(id: String?): Flow<Conversation?>

    @Insert suspend fun insert(conversation: Conversation)

    @Query("UPDATE conversation SET title = :title, updatedAt = :now WHERE id = :id")
    suspend fun rename(id: String, title: String, now: Long)

    @Query("UPDATE conversation SET draft = :text WHERE id = :id")
    suspend fun draft(id: String, text: String)

    @Query("DELETE FROM conversation WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM conversation")
    suspend fun clearHistory()

    @Query("DELETE FROM connection")
    suspend fun clearConnections()
}

@Database(
    entities = [Conversation::class, Message::class, Generation::class, Connection::class, CachedModel::class],
    version = 2,
    exportSchema = true,
)
internal abstract class ApiDatabase : RoomDatabase() {
    abstract fun client(): ClientDao
}


internal val Migration1To2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE message ADD COLUMN approvedSummary TEXT")
        db.execSQL("ALTER TABLE message ADD COLUMN summaryUnavailableInChinese INTEGER NOT NULL DEFAULT 0")
    }
}
