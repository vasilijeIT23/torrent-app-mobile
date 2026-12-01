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
    suspend fun episodeVideo(folder: String, season: Int, episode: Int): String? =
        api().libraryEpisodeVideo(folder, season, episode).path
    suspend fun existing(videoPath: String): ExistingSubs = api().subtitlesExisting(videoPath)

    /** Movie: tmdbId is the movie. Episode: tmdbId is the show (sent as parent_tmdb_id).
     *  videoPath lets the backend put exact file-hash matches first. */
    suspend fun search(
        tmdbId: Int?,
        lang: String?,
        season: Int? = null,
        episode: Int? = null,
        videoPath: String? = null,
    ): List<SubtitleResult> =
        if (season != null && episode != null)
            api().subtitlesSearch(null, lang, null, tmdbId, season, episode, videoPath)
        else
            api().subtitlesSearch(null, lang, tmdbId, null, null, null, videoPath)
    suspend fun download(fileId: Long, lang: String, videoPath: String): SubtitleDownloadResponse =
        api().subtitlesDownload(SubtitleDownloadRequest(fileId, lang, videoPath, null))
}