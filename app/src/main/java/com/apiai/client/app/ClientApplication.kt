package com.apiai.client.app

import android.app.Application
import androidx.room.Room
import com.apiai.client.data.database.ApiDatabase
import com.apiai.client.data.database.Migration1To2
import com.apiai.client.data.repository.ClientRepository
import com.apiai.client.data.repository.Preferences
import com.apiai.client.data.secrets.PrivateStore
import com.apiai.client.data.secrets.SecretStore
import java.io.File

internal open class ClientApplication : Application() {
    open val container by lazy {
        AppContainer(this, Room.databaseBuilder(this, ApiDatabase::class.java, "client.db")
            .addMigrations(Migration1To2).build(),
            PrivateStore(File(noBackupFilesDir, "credentials")))
    }
}

internal class AppContainer(app: Application, database: ApiDatabase, secrets: SecretStore) {
    val client = ClientRepository(database, Preferences(app), secrets, bundledProvider(), demoCredential())
}
