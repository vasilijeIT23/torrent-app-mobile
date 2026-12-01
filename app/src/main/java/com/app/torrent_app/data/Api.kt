package com.app.torrent_app.data

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// ---- DTOs (property names match the backend's JSON keys) ----
data class BrowseSections(
    val popular_movies: List<SearchItem>?,
    val upcoming_movies: List<SearchItem>?,
    val popular_tv: List<SearchItem>?,
    val returning_tv: List<SearchItem>?,
    val airing_tv: List<SearchItem>?,
)

data class SearchItem(
    val id: Int,
    val media_type: String?,
    val title: String?,
    val year: String?,
    val overview: String?,
    val poster: String?,
    val rating: Double?,
)

data class CastMember(val name: String?, val character: String?, val photo: String?)

data class MovieDetail(
    val id: Int,
    val title: String?,
    val year: String?,
    val overview: String?,
    val poster: String?,
    val backdrop: String?,
    val runtime: Int?,
    val genres: List<String>?,
    val tagline: String?,
    val imdb_id: String?,
    val director: String?,
    val cast: List<CastMember>?,
    val rating: Double?,
)

data class SeasonSummary(
    val season_number: Int?,
    val name: String?,
    val episode_count: Int?,
    val air_date: String?,
    val overview: String?,
    val poster: String?,
)

data class TvDetail(
    val id: Int,
    val title: String?,
    val year: String?,
    val overview: String?,
    val poster: String?,
    val backdrop: String?,
    val genres: List<String>?,
    val imdb_id: String?,
    val creators: List<String>?,
    val cast: List<CastMember>?,
    val number_of_seasons: Int?,
    val number_of_episodes: Int?,
    val seasons: List<SeasonSummary>?,
    val rating: Double?,
)

data class Episode(
    val episode_number: Int?,
    val name: String?,
    val overview: String?,
    val air_date: String?,
    val runtime: Int?,
    val still: String?,
)

data class SeasonDetail(
    val season_number: Int?,
    val name: String?,
    val episodes: List<Episode>?,
)

data class EpisodeDetail(
    val id: Int?,
    val show_id: Int?,
    val season_number: Int?,
    val episode_number: Int?,
    val title: String?,
    val overview: String?,
    val air_date: String?,
    val runtime: Int?,
    val rating: Double?,
    val still: String?,
    val director: String?,
    val cast: List<CastMember>?,
    val guest_stars: List<CastMember>?,
)


data class TorrentResult(
    val title: String?,
    val size: Long?,
    val seeders: Int?,
    val leechers: Int?,
    val indexer: String?,
    val magnetUrl: String?,
    val downloadUrl: String?,
    val infoUrl: String?,
    val hasSubs: Boolean?,
)

data class TorrentSearchResponse(val query: String?, val results: List<TorrentResult>?)

data class InspectRequest(
    val magnetUrl: String?,
    val downloadUrl: String?,
    val type: String?,
    val title: String?,
    val year: String?,
    val season: Int?,
    val episode: Int?,
)

data class TorrentFile(val id: Int, val name: String?, val size: Long?)

data class InspectResponse(val hash: String?, val ready: Boolean, val files: List<TorrentFile>?)

data class CommitRequest(val hash: String, val selected: List<Int>)

data class CommitResponse(val status: String?, val hash: String?, val downloading: Int?, val skipped: Int?)

data class StartResponse(val status: String?, val hash: String?, val dest: String?)

data class StatusItem(
    val name: String?,
    val hash: String?,
    val state: String?,
    val progress: Double?,
    val dlspeed: Long?,
    val eta: Long?,
    val size: Long?,
    val tags: String?,
    val transfer: String?,
    val subtitle: String?,
)


data class LibraryItem(
    val folder: String?,
    val path: String?,
    val title: String?,
    val year: String?,
    val poster: String?,
    val tmdb_id: Int?,
)

data class PresentEpisode(val season: Int?, val episode: Int?)

data class DeleteRequest(val path: String)

data class DeleteResponse(val status: String?, val path: String?)

data class HashRequest(val hash: String)

data class WatchlistItem(val tmdb_id: Int?, val media_type: String?, val title: String?, val year: String?, val poster: String?, val on_disc: Boolean?)

data class WatchlistIdRequest(val tmdb_id: Int)

data class WatchlistAddRequest(val tmdb_id: Int, val media_type: String)

data class ImportRequest(val username: String)

data class ImportStatus(val active: Boolean?, val added: Int?, val total: Int?, val error: String?)

data class OverrideRequest(val folder: String, val tmdb_id: Int)

data class LibraryStatus(val scanning: Boolean?, val updated: Double?)

data class RefreshResponse(val started: Boolean?, val scanning: Boolean?, val updated: Double?)


data class SubtitleResult(
    val file_id: Long?,
    val language: String?,
    val release: String?,
    val title: String?,
    val year: Int?,
    val downloads: Int?,
    val from_hash: Boolean?,
)

data class ExistingSubs(val languages: List<String>?, val sidecar: List<String>?, val embedded: List<String>?)

data class MovieVideo(val path: String?)

data class SubtitleDownloadRequest(
    val file_id: Long,
    val lang: String?,
    val video_path: String?,
    val target_dir: String?,
)

data class SubtitleDownloadResponse(val status: String?, val path: String?, val remaining: Int?)

// ---- Retrofit interface (discover endpoints for now) ----
interface BackendApi {
    @GET("discover/browse")
    suspend fun browse(): BrowseSections

    @GET("discover/search")
    suspend fun search(@Query("q") q: String): List<SearchItem>

    @GET("discover/movie/{id}")
    suspend fun movie(@Path("id") id: Int): MovieDetail

    @GET("discover/tv/{id}")
    suspend fun tv(@Path("id") id: Int): TvDetail

    @GET("discover/tv/{id}/season/{n}")
    suspend fun season(@Path("id") id: Int, @Path("n") n: Int): SeasonDetail

    @GET("discover/tv/{id}/season/{n}/episode/{e}")
    suspend fun episode(@Path("id") id: Int, @Path("n") n: Int, @Path("e") e: Int): EpisodeDetail

    @GET("torrents/search")
    suspend fun torrentsSearch(
        @Query("title") title: String,
        @Query("year") year: String?,
        @Query("type") type: String,
        @Query("season") season: Int?,
        @Query("episode") episode: Int?,
    ): TorrentSearchResponse

    @POST("torrents/inspect")
    suspend fun inspect(@Body body: InspectRequest): InspectResponse


    @GET("library/movies")
    suspend fun libraryMovies(): List<LibraryItem>

    @GET("library/shows")
    suspend fun libraryShows(): List<LibraryItem>

    @GET("library/show/episodes")
    suspend fun libraryShowEpisodes(@Query("folder") folder: String): List<PresentEpisode>

    @POST("library/delete")
    suspend fun libraryDelete(@Body body: DeleteRequest): DeleteResponse

    @GET("library/movie/video")
    suspend fun libraryMovieVideo(@Query("folder") folder: String): MovieVideo

    @GET("library/show/episode/video")
    suspend fun libraryEpisodeVideo(
        @Query("folder") folder: String,
        @Query("season") season: Int,
        @Query("episode") episode: Int,
    ): MovieVideo

    @GET("subtitles/search")
    suspend fun subtitlesSearch(
        @Query("q") q: String?,
        @Query("lang") lang: String?,
        @Query("tmdb_id") tmdbId: Int?,
        @Query("parent_tmdb_id") parentTmdbId: Int?,
        @Query("season") season: Int?,
        @Query("episode") episode: Int?,
        @Query("video_path") videoPath: String?,
    ): List<SubtitleResult>

    @GET("subtitles/existing")
    suspend fun subtitlesExisting(@Query("video_path") videoPath: String): ExistingSubs

    @POST("subtitles/download")
    suspend fun subtitlesDownload(@Body body: SubtitleDownloadRequest): SubtitleDownloadResponse

    @POST("library/refresh")
    suspend fun libraryRefresh(@Query("force") force: Boolean? = null): RefreshResponse

    @POST("library/override")
    suspend fun librarySetOverride(@Body body: OverrideRequest): RefreshResponse

    @GET("library/status")
    suspend fun libraryStatus(): LibraryStatus

    @POST("torrents/commit")
    suspend fun commit(@Body body: CommitRequest): CommitResponse

    @POST("torrents/start")
    suspend fun start(@Body body: InspectRequest): StartResponse

    @GET("status")
    suspend fun status(): List<StatusItem>

    @POST("torrents/remove")
    suspend fun remove(@Body body: HashRequest): DeleteResponse

    @GET("watchlist")
    suspend fun watchlist(): List<WatchlistItem>

    @POST("watchlist/add")
    suspend fun watchlistAdd(@Body body: WatchlistAddRequest): List<WatchlistItem>

    @POST("watchlist/remove")
    suspend fun watchlistRemove(@Body body: WatchlistIdRequest): List<WatchlistItem>

    @POST("watchlist/import")
    suspend fun watchlistImport(@Body body: ImportRequest): ImportStatus

    @GET("watchlist/import/status")
    suspend fun watchlistImportStatus(): ImportStatus
}



// ---- Builds a client for a given base URL + optional auth token ----
object ApiProvider {
    fun create(baseUrl: String, token: String): BackendApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .callTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .addInterceptor(Interceptor { chain ->
                val b = chain.request().newBuilder()
                if (token.isNotBlank()) b.addHeader("X-Auth-Token", token)
                chain.proceed(b.build())
            })
            .build()
        val base = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(base)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BackendApi::class.java)
    }
}