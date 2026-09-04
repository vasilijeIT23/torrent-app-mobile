package com.app.torrent_app.data

import kotlinx.coroutines.flow.first

class SubtitleRepository(private val settings: SettingsStore) {

    private suspend fun api(): BackendApi {
        val url = settings.backendUrl.first()
        val token = settings.authToken.first()
        require(url.isNotBlank()) { "Backend URL not set — configure it in Settings." }
        return ApiProvider.create(url, token)
    }

    suspend fun movieVideo(folder: String): String? = api().libraryMovieVideo(folder).path
    suspend fun existing(videoPath: String): ExistingSubs = api().subtitlesExisting(videoPath)
    suspend fun search(videoPath: String?, lang: String?): List<SubtitleResult> =
        api().subtitlesSearch(null, lang, videoPath, null, null)
    suspend fun download(fileId: Long, lang: String, videoPath: String): SubtitleDownloadResponse =
        api().subtitlesDownload(SubtitleDownloadRequest(fileId, lang, videoPath, null))
}