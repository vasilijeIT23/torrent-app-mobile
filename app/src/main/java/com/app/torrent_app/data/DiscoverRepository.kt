package com.app.torrent_app.data

import kotlinx.coroutines.flow.first

class DiscoverRepository(private val settings: SettingsStore) {

    private suspend fun api(): BackendApi {
        val url = settings.backendUrl.first()
        val token = settings.authToken.first()
        require(url.isNotBlank()) { "Backend URL not set — configure it in Settings." }
        return ApiProvider.create(url, token)
    }

    suspend fun search(q: String) = api().search(q)
    suspend fun browse() = api().browse()
    suspend fun movie(id: Int) = api().movie(id)
    suspend fun tv(id: Int) = api().tv(id)
    suspend fun season(id: Int, n: Int) = api().season(id, n)
    suspend fun episode(id: Int, n: Int, e: Int) = api().episode(id, n, e)
}