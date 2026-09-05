package com.app.torrent_app.data

import kotlinx.coroutines.flow.first

class WatchlistRepository(private val settings: SettingsStore) {
    private suspend fun api(): BackendApi {
        val url = settings.backendUrl.first()
        val token = settings.authToken.first()
        require(url.isNotBlank()) { "Backend URL not set — configure it in Settings." }
        return ApiProvider.create(url, token)
    }
    suspend fun list(): List<WatchlistItem> = api().watchlist()
    suspend fun add(tmdbId: Int, mediaType: String = "movie") = api().watchlistAdd(WatchlistAddRequest(tmdbId, mediaType))
    suspend fun remove(tmdbId: Int) = api().watchlistRemove(WatchlistIdRequest(tmdbId))
    suspend fun import(username: String) = api().watchlistImport(ImportRequest(username))
    suspend fun importStatus() = api().watchlistImportStatus()
}