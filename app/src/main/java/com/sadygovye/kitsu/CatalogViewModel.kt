package com.sadygovye.kitsu

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sadygovye.kitsu.data.KitsuRepository
import com.sadygovye.kitsu.domain.Anime
import com.sadygovye.kitsu.domain.SearchAnime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

sealed interface CatalogState {
    data object Loading : CatalogState
    data class Ready(val titles: List<Anime>) : CatalogState
    data class Error(val message: String) : CatalogState
}

class CatalogViewModel : ViewModel() {
    private val searchAnime = SearchAnime(KitsuRepository())
    private var request: Job? = null
    private var lastQuery = ""
    var state by mutableStateOf<CatalogState>(CatalogState.Loading)
        private set
    var favorites by mutableStateOf(emptyMap<Int, Anime>())
        private set

    init { load() }

    fun load(query: String = lastQuery) {
        lastQuery = query
        request?.cancel()
        state = CatalogState.Loading
        request = viewModelScope.launch {
            state = try {
                CatalogState.Ready(searchAnime(query))
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                CatalogState.Error("Kitsu вернул ошибку HTTP ${e.code()}")
            } catch (e: IOException) {
                CatalogState.Error("Не удалось загрузить данные. Проверьте подключение к интернету.")
            } catch (e: Exception) {
                CatalogState.Error("Не удалось обработать ответ Kitsu.")
            }
        }
    }

    fun toggleFavorite(anime: Anime) {
        favorites = if (anime.id in favorites) favorites - anime.id
            else favorites + (anime.id to anime)
    }

    fun find(id: Int?): Anime? =
        (state as? CatalogState.Ready)?.titles?.find { it.id == id } ?: id?.let { favorites[it] }
}
