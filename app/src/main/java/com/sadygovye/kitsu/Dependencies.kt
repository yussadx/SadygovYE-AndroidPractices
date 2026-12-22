package com.sadygovye.kitsu

import android.content.Context
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import com.sadygovye.kitsu.data.CatalogDatabase
import com.sadygovye.kitsu.data.FilterStore
import com.sadygovye.kitsu.data.KitsuRepository
import com.sadygovye.kitsu.domain.Filters
import com.sadygovye.kitsu.domain.SearchAnime

class FilterCache {
    var applied by mutableStateOf(Filters())
        private set
    val hasBadge get() = applied != Filters()

    fun update(filters: Filters) {
        applied = filters
    }
}

object Dependencies {
    private var database: CatalogDatabase? = null

    @Synchronized
    private fun database(context: Context): CatalogDatabase =
        database ?: Room.databaseBuilder(context, CatalogDatabase::class.java, "kitsu.db")
            .build().also { database = it }

    fun factory(context: Context) = viewModelFactory {
        initializer {
            CatalogViewModel(
                SearchAnime(KitsuRepository()),
                FilterStore(context),
                database(context).favorites(),
                FilterCache()
            )
        }
    }
}
