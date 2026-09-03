package com.app.torrent_app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

private const val DEFAULT_URL = "http://100.67.223.3:5001"

class SettingsStore(private val context: Context) {
    private val urlKey = stringPreferencesKey("backend_url")
    private val tokenKey = stringPreferencesKey("auth_token")

    val backendUrl: Flow<String> = context.dataStore.data.map { it[urlKey] ?: DEFAULT_URL }
    val authToken: Flow<String> = context.dataStore.data.map { it[tokenKey] ?: "" }

    suspend fun setBackendUrl(value: String) {
        context.dataStore.edit { it[urlKey] = value.trim() }
    }

    suspend fun setAuthToken(value: String) {
        context.dataStore.edit { it[tokenKey] = value.trim() }
    }
}
