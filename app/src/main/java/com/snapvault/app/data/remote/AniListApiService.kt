package com.snapvault.app.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

interface AniListApiService {
    @POST("/")
    suspend fun query(@Body body: AniListGraphQlRequest): AniListGraphQlResponse

    companion object {
        const val BASE_URL = "https://graphql.anilist.co/"

        fun buildSearchRequest(title: String): AniListGraphQlRequest {
            val gql = """
                query (${'$'}search: String) {
                  Media(search: ${'$'}search, type: ANIME, sort: SEARCH_MATCH) {
                    id
                    title { english romaji }
                    description(asHtml: false)
                    coverImage { extraLarge large }
                    bannerImage
                    averageScore
                    seasonYear
                    episodes
                    status
                    genres
                    siteUrl
                    studios(isMain: true) { nodes { name } }
                  }
                }
            """.trimIndent()
            return AniListGraphQlRequest(query = gql, variables = mapOf("search" to title))
        }

        fun create(): AniListApiService = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AniListApiService::class.java)
    }
}

data class AniListGraphQlRequest(
    val query: String,
    val variables: Map<String, Any>
)

data class AniListGraphQlResponse(
    val data: AniListData? = null
)

data class AniListData(
    val Media: AniListMedia? = null
)

data class AniListMedia(
    val id: Int,
    val title: AniListTitle? = null,
    val description: String? = null,
    val coverImage: AniListCover? = null,
    val bannerImage: String? = null,
    val averageScore: Int? = null,
    val seasonYear: Int? = null,
    val episodes: Int? = null,
    val status: String? = null,
    val genres: List<String>? = null,
    val siteUrl: String? = null,
    val studios: AniListStudios? = null
) {
    fun displayTitle(): String = title?.english?.takeIf { it.isNotBlank() } ?: title?.romaji.orEmpty()
    fun cleanOverview(): String = description.orEmpty().replace(Regex("<[^>]*>"), "").trim()
    fun ratingOutOfTen(): Double = (averageScore ?: 0) / 10.0
    fun studioName(): String = studios?.nodes?.firstOrNull()?.name.orEmpty()
}

data class AniListTitle(val english: String? = null, val romaji: String? = null)
data class AniListCover(val extraLarge: String? = null, val large: String? = null)
data class AniListStudios(val nodes: List<AniListStudioNode>? = null)
data class AniListStudioNode(val name: String? = null)
