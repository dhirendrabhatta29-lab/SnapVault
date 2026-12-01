package com.snapvault.app.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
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
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("language") language: String = "en-US"
    ): TmdbTvSearchResponse

    @GET("3/movie/{movie_id}")
    suspend fun getMovieDetails(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String? = null,
        @Header("Authorization") bearer: String? = null,
        @Query("append_to_response") appendToResponse: String = "credits",
        @Query("language") language: String = "en-US"
    ): TmdbMovieDetailsDto

    @GET("3/tv/{series_id}")
    suspend fun getTvDetails(
        @Path("series_id") seriesId: Int,
        @Query("api_key") apiKey: String? = null,
        @Header("Authorization") bearer: String? = null,
        @Query("append_to_response") appendToResponse: String = "credits",
        @Query("language") language: String = "en-US"
    ): TmdbTvDetailsDto

    @GET("3/movie/{movie_id}/recommendations")
    suspend fun getMovieRecommendations(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String? = null,
        @Header("Authorization") bearer: String? = null,
        @Query("language") language: String = "en-US"
    ): TmdbSearchResponse

    @GET("3/tv/{series_id}/recommendations")
    suspend fun getTvRecommendations(
        @Path("series_id") seriesId: Int,
        @Query("api_key") apiKey: String? = null,
        @Header("Authorization") bearer: String? = null,
        @Query("language") language: String = "en-US"
    ): TmdbTvSearchResponse

    companion object {
        const val BASE_URL = "https://api.themoviedb.org/"
        const val IMAGE_BASE_POSTER = "https://image.tmdb.org/t/p/w500"
        const val IMAGE_BASE_BACKDROP = "https://image.tmdb.org/t/p/w780"
        const val IMAGE_BASE_PROFILE = "https://image.tmdb.org/t/p/w185"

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

object TmdbGenreMapper {
    private val genresById = mapOf(
        28 to "Action",
        12 to "Adventure",
        16 to "Animation",
        35 to "Comedy",
        80 to "Crime",
        99 to "Documentary",
        18 to "Drama",
        10751 to "Family",
        14 to "Fantasy",
        36 to "History",
        27 to "Horror",
        10402 to "Music",
        9648 to "Mystery",
        10749 to "Romance",
        878 to "Sci-Fi",
        10770 to "TV Movie",
        53 to "Thriller",
        10752 to "War",
        37 to "Western",
        10759 to "Action & Adventure",
        10762 to "Kids",
        10763 to "News",
        10764 to "Reality",
        10765 to "Sci-Fi & Fantasy",
        10766 to "Soap",
        10767 to "Talk",
        10768 to "War & Politics"
    )

    fun namesFor(ids: List<Int>): List<String> =
        ids.mapNotNull { genresById[it] }.distinct()

    fun csvFor(ids: List<Int>): String =
        namesFor(ids).joinToString(" • ")
}

data class TmdbAuthResponse(
    val success: Boolean = false,
    @SerializedName("status_message") val statusMessage: String? = null
)

data class TmdbSearchResponse(
    val results: List<TmdbMovieDto> = emptyList()
)

data class TmdbTvSearchResponse(
    val results: List<TmdbTvDto> = emptyList()
)

data class TmdbMovieDto(
    val id: Int,
    val title: String,
    val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Double = 0.0,
    @SerializedName("genre_ids") val genreIds: List<Int> = emptyList()
) {
    fun fullPosterUrl(): String? = posterPath?.let { "${TmdbApiService.IMAGE_BASE_POSTER}$it" }
    fun fullBackdropUrl(): String? = backdropPath?.let { "${TmdbApiService.IMAGE_BASE_BACKDROP}$it" }
    fun releaseYear(): String = releaseDate?.take(4).orEmpty()
    fun genres(): List<String> = TmdbGenreMapper.namesFor(genreIds)
}

data class TmdbTvDto(
    val id: Int,
    val name: String,
    val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("first_air_date") val firstAirDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Double = 0.0,
    @SerializedName("genre_ids") val genreIds: List<Int> = emptyList()
) {
    fun fullPosterUrl(): String? = posterPath?.let { "${TmdbApiService.IMAGE_BASE_POSTER}$it" }
    fun fullBackdropUrl(): String? = backdropPath?.let { "${TmdbApiService.IMAGE_BASE_BACKDROP}$it" }
    fun releaseYear(): String = firstAirDate?.take(4).orEmpty()
    fun genres(): List<String> = TmdbGenreMapper.namesFor(genreIds)
}

data class TmdbNamedGenre(
    val id: Int,
    val name: String
)

data class TmdbCreatorDto(
    val id: Int = 0,
    val name: String = ""
)

data class TmdbCastDto(
    val id: Int = 0,
    val name: String = "",
    val character: String? = null,
    @SerializedName("profile_path") val profilePath: String? = null
) {
    fun fullProfileUrl(): String? = profilePath?.let { "${TmdbApiService.IMAGE_BASE_PROFILE}$it" }
}

data class TmdbCrewDto(
    val id: Int = 0,
    val name: String = "",
    val job: String? = null
)

data class TmdbCreditsDto(
    val cast: List<TmdbCastDto> = emptyList(),
    val crew: List<TmdbCrewDto> = emptyList()
)

data class TmdbMovieDetailsDto(
    val id: Int,
    val title: String = "",
    val tagline: String? = null,
    val overview: String? = null,
    val runtime: Int? = null,
    val status: String? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Double = 0.0,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    val genres: List<TmdbNamedGenre> = emptyList(),
    val credits: TmdbCreditsDto? = null
) {
    fun fullPosterUrl(): String? = posterPath?.let { "${TmdbApiService.IMAGE_BASE_POSTER}$it" }
    fun fullBackdropUrl(): String? = backdropPath?.let { "${TmdbApiService.IMAGE_BASE_BACKDROP}$it" }
}

data class TmdbTvDetailsDto(
    val id: Int,
    val name: String = "",
    val tagline: String? = null,
    val overview: String? = null,
    val status: String? = null,
    @SerializedName("first_air_date") val firstAirDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Double = 0.0,
    @SerializedName("number_of_seasons") val numberOfSeasons: Int? = null,
    @SerializedName("number_of_episodes") val numberOfEpisodes: Int? = null,
    @SerializedName("episode_run_time") val episodeRunTime: List<Int> = emptyList(),
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    val genres: List<TmdbNamedGenre> = emptyList(),
    @SerializedName("created_by") val createdBy: List<TmdbCreatorDto> = emptyList(),
    val credits: TmdbCreditsDto? = null
) {
    fun fullPosterUrl(): String? = posterPath?.let { "${TmdbApiService.IMAGE_BASE_POSTER}$it" }
    fun fullBackdropUrl(): String? = backdropPath?.let { "${TmdbApiService.IMAGE_BASE_BACKDROP}$it" }
}
