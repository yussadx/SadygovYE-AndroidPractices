package com.sadygovye.kitsu.data

import com.sadygovye.kitsu.domain.Anime
import com.sadygovye.kitsu.domain.Filters
import com.sadygovye.kitsu.domain.AnimeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.IOException

interface KitsuApi {
    @GET("anime")
    suspend fun anime(
        @Query("filter[text]") title: String?,
        @Query("filter[subtype]") format: String?,
        @Query("filter[seasonYear]") year: String?
    ): AnimeResponse
}

data class AnimeResponse(val data: List<Resource>?)
data class Resource(val id: String?, val attributes: Attributes?)
data class Attributes(
    val canonicalTitle: String?,
    val startDate: String?,
    val episodeCount: Int?,
    val averageRating: String?,
    val synopsis: String?,
    val subtype: String?
)

private fun Resource.toAnime(): Anime {
    val fields = attributes ?: throw IOException("Missing attributes")
    return Anime(
        id = id?.toIntOrNull() ?: throw IOException("Invalid ID"),
        canonicalTitle = fields.canonicalTitle?.takeIf { it.isNotBlank() } ?: "Без названия",
        year = fields.startDate?.take(4) ?: "—",
        episodeCount = fields.episodeCount?.toString() ?: "—",
        averageRating = fields.averageRating?.let { "$it%" } ?: "—",
        synopsis = fields.synopsis?.takeIf { it.isNotBlank() } ?: "Описание отсутствует",
        format = fields.subtype?.uppercase() ?: "Аниме"
    )
}

class KitsuRepository : AnimeRepository {
    private val api by lazy {
        Retrofit.Builder()
            .baseUrl("https://kitsu.app/api/edge/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(KitsuApi::class.java)
    }

    override suspend fun search(filters: Filters): List<Anime> = withContext(Dispatchers.IO) {
        val items = api.anime(
            filters.title.ifBlank { null },
            filters.format.ifBlank { null },
            filters.year.ifBlank { null }
        ).data ?: throw IOException("Missing data")
        items.map { it.toAnime() }
    }
}
