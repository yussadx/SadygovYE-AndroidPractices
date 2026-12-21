package com.sadygovye.kitsu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class CatalogViewModel : ViewModel() {
    val titles = MockCatalog.titles
    var favorites by mutableStateOf(emptySet<Int>())
        private set

    fun toggleFavorite(id: Int) {
        favorites = if (id in favorites) favorites - id else favorites + id
    }

    fun find(id: Int?) = titles.firstOrNull { it.id == id }
}
