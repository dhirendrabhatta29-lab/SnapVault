package com.snapvault.app.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface TmdbApiService {
    @GET("3/authentication")
    suspend fun validateKey(
        @Query("api_key") apiKey: String? = null,
        @Header("Authorization") bearer: String? = null
    ): TmdbAuthResponse

    @GET("3/search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("api_key") apiKey: String? = null,
        @Header("Authorization") bearer: String? = null,
        @Query("year") year: String? = null,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("language") language: String = "en-US"
    ): TmdbSearchResponse

    @GET("3/search/tv")
    suspend fun searchTv(
        @Query("query") query: String,
        @Query("api_key") apiKey: String? = null,
        @Header("Authorization") bearer: String? = null,
        @Query("first_air_date_year") year: String? = null,
        @Query("language") language: String = "en-US"
    ): TmdbTvSearchResponse

    @GET("3/movie/{movie_id}")
    suspend fun getMovieDetails(
        @retrofit2.http.Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String? = null,
        @Header("Authorization") bearer: String? = null,
        @Query("language") language: String = "en-US"
    ): TmdbMovieDetailDto

    @GET("3/tv/{series_id}")
    suspend fun getTvDetails(
        @retrofit2.http.Path("series_id") seriesId: Int,
        @Query("api_key") apiKey: String? = null,
        @Header("Authorization") bearer: String? = null,
        @Query("language") language: String = "en-US"
    ): TmdbTvDetailDto

    companion object {
        const val BASE_URL = "https://api.themoviedb.org/"
        const val IMAGE_BASE_POSTER = "https://image.tmdb.org/t/p/w500"
        const val IMAGE_BASE_BACKDROP = "https://image.tmdb.org/t/p/w780"

        /**
         * Auto-detects whether the user pasted a v3 API key (32-char hex)
         * or a v4 Read Access Token (JWT containing dots) so both work seamlessly.
         */
        fun splitAuth(rawCredential: String): Pair<String?, String?> {
            val trimmed = rawCredential.trim().removePrefix("Bearer ").trim()
            return if (trimmed.length > 64 || trimmed.contains('.')) {
                null to "Bearer $trimmed"
            } else {
                trimmed to null
            }
        }

        fun create(): TmdbApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(TmdbApiService::class.java)
        }
    }
}

data class TmdbAuthResponse(
    val success: Boolean = false,
    @SerializedName("status_message") val statusMessage: String? = null
)

data class TmdbSearchResponse(
    val results: List<TmdbMovieDto> = emptyList()
)

data class TmdbMovieDto(
    val id: Int,
    val title: String,
    val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Double = 0.0
) {
    fun fullPosterUrl(): String? = posterPath?.let { "${TmdbApiService.IMAGE_BASE_POSTER}$it" }
    fun fullBackdropUrl(): String? = backdropPath?.let { "${TmdbApiService.IMAGE_BASE_BACKDROP}$it" }
    fun releaseYear(): String = releaseDate?.take(4).orEmpty()
}

data class TmdbTvSearchResponse(val results: List<TmdbTvDto> = emptyList())

data class TmdbTvDto(
    val id: Int,
    val name: String,
    val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("first_air_date") val firstAirDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Double = 0.0
) {
    fun fullPosterUrl(): String? = posterPath?.let { "${TmdbApiService.IMAGE_BASE_POSTER}$it" }
    fun fullBackdropUrl(): String? = backdropPath?.let { "${TmdbApiService.IMAGE_BASE_BACKDROP}$it" }
    fun releaseYear(): String = firstAirDate?.take(4).orEmpty()
}

data class TmdbGenreDto(val id: Int, val name: String)

data class TmdbMovieDetailDto(
    val id: Int,
    val runtime: Int? = null,
    val status: String? = null,
    val tagline: String? = null,
    val genres: List<TmdbGenreDto> = emptyList()
)

data class TmdbTvDetailDto(
    val id: Int,
    @SerializedName("number_of_seasons") val numberOfSeasons: Int? = null,
    @SerializedName("number_of_episodes") val numberOfEpisodes: Int? = null,
    val status: String? = null,
    val tagline: String? = null,
    val genres: List<TmdbGenreDto> = emptyList()
)
