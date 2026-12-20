package com.apiai.client.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("preferences")

internal enum class Appearance { SYSTEM, LIGHT, DARK }

internal class Preferences(context: Context) {
    private val store = context.store
    private val theme = stringPreferencesKey("theme")
    private val last = stringPreferencesKey("lastConversationId")
    private val active = stringPreferencesKey("connectionId")

    val appearance = store.data.map { data ->
        Appearance.entries.find { it.name == data[theme] } ?: Appearance.SYSTEM
    }
    val lastConversation = store.data.map { it[last] }
    val activeConnection = store.data.map { it[active] }

    suspend fun setTheme(value: Appearance) { store.edit { it[theme] = value.name } }
    suspend fun open(id: String?) {
        store.edit { if (id == null) it.remove(last) else it[last] = id }
    }

    suspend fun select(id: String?) {
        store.edit {
            if (id == null) it.remove(active) else it[active] = id
            it.remove(last)
        }
    }

    suspend fun reset() { store.edit { it.clear() } }
}
