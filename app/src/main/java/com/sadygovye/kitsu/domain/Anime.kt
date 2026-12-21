package com.sadygovye.kitsu.domain

data class Anime(
    val id: Int,
    val canonicalTitle: String,
    val year: String,
    val episodeCount: String,
    val averageRating: String,
    val synopsis: String,
    val format: String
)
