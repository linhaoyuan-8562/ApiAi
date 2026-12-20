package com.apiai.client

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.apiai.client.data.database.ApiDatabase
import org.junit.Rule
import org.junit.Test

class SchemaTest {
    @get:Rule val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), ApiDatabase::class.java,
    )

    @Test fun schemaOnePreservesExistingRow() {
        helper.createDatabase("baseline", 1).apply {
            execSQL("INSERT INTO conversation VALUES ('id','fixture','mock',NULL,'demo',1,1,'')")
            close()
        }
        helper.runMigrationsAndValidate("baseline", 1, true).apply {
            query("SELECT title FROM conversation WHERE id='id'").use {
                check(it.moveToFirst() && it.getString(0) == "fixture")
            }
            close()
        }
    }
}
