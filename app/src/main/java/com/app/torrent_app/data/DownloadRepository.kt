package com.app.torrent_app.data

import kotlinx.coroutines.flow.first

class DownloadRepository(private val settings: SettingsStore) {

    private suspend fun api(): BackendApi {
        val url = settings.backendUrl.first()
        val token = settings.authToken.first()
        require(url.isNotBlank()) { "Backend URL not set — configure it in Settings." }
        return ApiProvider.create(url, token)
    }

    suspend fun search(type: String, title: String, year: String?, season: Int?, episode: Int?): List<TorrentResult> =
        api().torrentsSearch(title, year, type, season, episode).results ?: emptyList()

    suspend fun inspect(req: InspectRequest): InspectResponse = api().inspect(req)

    suspend fun commit(hash: String, selected: List<Int>): CommitResponse =
        api().commit(CommitRequest(hash, selected))
}
