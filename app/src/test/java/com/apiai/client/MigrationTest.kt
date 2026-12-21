package com.apiai.client

import android.content.Context
import androidx.room.Room
import com.apiai.client.data.database.ApiDatabase
import com.apiai.client.data.database.Migration1To2
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MigrationTest {
    @Test fun roomOpensVersionOneAndPreservesTheConversation() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val name = "migration-v1-v2.db"
        val schema = JSONObject(javaClass.getResource("/com.apiai.client.data.database.ApiDatabase/1.json")!!.readText())
            .getJSONObject("database")
        app.deleteDatabase(name)
        app.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            val entities = schema.getJSONArray("entities")
            for (index in 0 until entities.length()) {
                val entity = entities.getJSONObject(index)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace("${'$'}{TABLE_NAME}", table))
                entity.optJSONArray("indices")?.let { indices ->
                    for (i in 0 until indices.length()) {
                        db.execSQL(indices.getJSONObject(i).getString("createSql").replace("${'$'}{TABLE_NAME}", table))
                    }
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (index in 0 until setup.length()) db.execSQL(setup.getString(index))
            db.execSQL("INSERT INTO conversation VALUES ('fixture','历史','mock',NULL,'demo',1,1,'旧草稿')")
            db.execSQL("INSERT INTO message VALUES ('first','fixture',1,'ASSISTANT','旧回复','COMPLETED',1,1)")
            db.version = 1
        }
        val db = Room.databaseBuilder(app, ApiDatabase::class.java, name).addMigrations(Migration1To2).build()
        try {
            val old = db.client().recent("fixture", 1).single()
            assertEquals("旧回复", old.approvedText)
            assertEquals("旧草稿", db.client().conversation("fixture")?.draft)
            assertNull(old.approvedSummary)
            assertFalse(old.summaryUnavailableInChinese)
            db.client().updateAnswer("first", "COMPLETED", "旧回复", 2, summary = "新摘要")
            assertEquals("新摘要", db.client().recent("fixture", 1).single().approvedSummary)
            db.client().delete("fixture")
            assertTrue(db.client().recent("fixture", 1).isEmpty())
        } finally {
            db.close()
            app.deleteDatabase(name)
        }
        Unit
    }
}
