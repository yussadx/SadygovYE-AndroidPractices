package com.sadygovye.kitsu.domain

data class Filters(val title: String = "", val format: String = "", val year: String = "")

interface AnimeRepository {
    suspend fun search(filters: Filters): List<Anime>
}

class SearchAnime(private val repository: AnimeRepository) {
    suspend operator fun invoke(filters: Filters) = repository.search(filters)
}
