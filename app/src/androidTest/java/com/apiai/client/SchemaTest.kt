package com.apiai.client

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.apiai.client.data.database.ApiDatabase
import com.apiai.client.data.database.Migration1To2
import org.junit.Rule
import org.junit.Test

class SchemaTest {
    @get:Rule val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), ApiDatabase::class.java,
    )

    @Test fun schemaOneToTwoPreservesExistingRows() {
        helper.createDatabase("baseline", 1).apply {
            execSQL("INSERT INTO conversation VALUES ('id','fixture','mock',NULL,'demo',1,1,'')")
            execSQL("INSERT INTO message VALUES ('message','id',1,'ASSISTANT','原有回复','COMPLETED',1,1)")
            close()
        }
        helper.runMigrationsAndValidate("baseline", 2, true, Migration1To2).apply {
            query("SELECT title FROM conversation WHERE id='id'").use {
                check(it.moveToFirst() && it.getString(0) == "fixture")
            }
            query("SELECT approvedText, approvedSummary, summaryUnavailableInChinese FROM message").use {
                check(it.moveToFirst() && it.getString(0) == "原有回复" && it.isNull(1) && it.getInt(2) == 0)
            }
            close()
        }
    }
}
