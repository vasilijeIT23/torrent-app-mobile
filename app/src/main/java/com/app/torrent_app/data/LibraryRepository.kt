package com.app.torrent_app.data

import kotlinx.coroutines.flow.first

class LibraryRepository(private val settings: SettingsStore) {

    private suspend fun api(): BackendApi {
        val url = settings.backendUrl.first()
        val token = settings.authToken.first()
        require(url.isNotBlank()) { "Backend URL not set — configure it in Settings." }
        return ApiProvider.create(url, token)
    }

    suspend fun movies(): List<LibraryItem> = api().libraryMovies()
    suspend fun shows(): List<LibraryItem> = api().libraryShows()
    suspend fun presentEpisodes(folder: String): List<PresentEpisode> = api().libraryShowEpisodes(folder)
    suspend fun delete(path: String): DeleteResponse = api().libraryDelete(DeleteRequest(path))
    suspend fun refresh(force: Boolean = false): RefreshResponse = api().libraryRefresh(if (force) true else null)
    suspend fun setOverride(folder: String, tmdbId: Int) = api().librarySetOverride(OverrideRequest(folder, tmdbId))
    suspend fun status(): LibraryStatus = api().libraryStatus()
}