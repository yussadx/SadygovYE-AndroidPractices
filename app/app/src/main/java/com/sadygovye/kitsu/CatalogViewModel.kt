package com.sadygovye.kitsu

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sadygovye.kitsu.data.Favorite
import com.sadygovye.kitsu.data.FavoriteDao
import com.sadygovye.kitsu.data.FilterStore
import com.sadygovye.kitsu.domain.Filters
import kotlinx.coroutines.flow.catch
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

class CatalogViewModel(
    private val searchAnime: SearchAnime,
    private val store: FilterStore,
    private val dao: FavoriteDao,
    val cache: FilterCache
) : ViewModel() {
    private var request: Job? = null
    var state by mutableStateOf<CatalogState>(CatalogState.Loading)
        private set
    var favorites by mutableStateOf(emptyMap<Int, Anime>())
        private set
    var favoritesReady by mutableStateOf(false)
        private set
    var favoritesError by mutableStateOf(false)
        private set
    var filtersReady by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            dao.observe().catch { favoritesError = true }.collect { rows ->
                favorites = rows.associate { it.anime.id to it.anime }
                favoritesReady = true
            }
        }
        viewModelScope.launch {
            try {
                cache.update(store.read())
            } catch (_: IOException) {
                message = "Не удалось прочитать настройки"
            }
            filtersReady = true
            load()
        }
    }

    fun clearMessage(shown: String) {
        if (message == shown) message = null
    }

    fun applyFilters(filters: Filters) {
        if (saving || !filtersReady) return
        saving = true
        viewModelScope.launch {
            try {
                store.save(filters)
                cache.update(filters)
                load()
            } catch (_: IOException) {
                message = "Не удалось сохранить фильтры. Повторите попытку."
            } finally {
                saving = false
            }
        }
    }

    fun load() {
        request?.cancel()
        state = CatalogState.Loading
        request = viewModelScope.launch {
            state = try {
                CatalogState.Ready(searchAnime(cache.applied))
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
        if (!favoritesReady || favoritesError) {
            message = "Избранное пока недоступно"
            return
        }
        val remove = anime.id in favorites
        viewModelScope.launch {
            try {
                if (remove) dao.remove(anime.id) else dao.add(Favorite(anime))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = "Не удалось обновить избранное"
            }
        }
    }

    fun find(id: Int?): Anime? =
        (state as? CatalogState.Ready)?.titles?.find { it.id == id } ?: id?.let { favorites[it] }
}
