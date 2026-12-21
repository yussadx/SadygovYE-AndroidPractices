package com.sadygovye.kitsu.domain

interface AnimeRepository {
    suspend fun search(query: String?): List<Anime>
}

class SearchAnime(private val repository: AnimeRepository) {
    suspend operator fun invoke(text: String): List<Anime> =
        repository.search(text.trim().ifEmpty { null })
}
