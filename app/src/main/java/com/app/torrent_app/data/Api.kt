package com.app.torrent_app.data

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

// ---- DTOs (property names match the backend's JSON keys) ----
data class SearchItem(
    val id: Int,
    val media_type: String?,
    val title: String?,
    val year: String?,
    val overview: String?,
    val poster: String?,
    val rating: Double?,
)

data class CastMember(val name: String?, val character: String?)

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

// ---- Retrofit interface (discover endpoints for now) ----
interface BackendApi {
    @GET("discover/search")
    suspend fun search(@Query("q") q: String): List<SearchItem>

    @GET("discover/movie/{id}")
    suspend fun movie(@Path("id") id: Int): MovieDetail

    @GET("discover/tv/{id}")
    suspend fun tv(@Path("id") id: Int): TvDetail

    @GET("discover/tv/{id}/season/{n}")
    suspend fun season(@Path("id") id: Int, @Path("n") n: Int): SeasonDetail
}

// ---- Builds a client for a given base URL + optional auth token ----
object ApiProvider {
    fun create(baseUrl: String, token: String): BackendApi {
        val client = OkHttpClient.Builder()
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
