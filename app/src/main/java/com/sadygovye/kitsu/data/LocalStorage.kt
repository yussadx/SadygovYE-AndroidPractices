package com.sadygovye.kitsu.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import com.sadygovye.kitsu.domain.Anime
import com.sadygovye.kitsu.domain.Filters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

private val Context.settings by preferencesDataStore("catalog")

class FilterStore(private val context: Context) {
    private val title = stringPreferencesKey("title")
    private val format = stringPreferencesKey("format")
    private val year = stringPreferencesKey("year")

    suspend fun read(): Filters {
        val prefs = context.settings.data.first()
        return Filters(prefs[title].orEmpty(), prefs[format].orEmpty(), prefs[year].orEmpty())
    }

    suspend fun save(filters: Filters) {
        context.settings.edit {
            it[title] = filters.title
            it[format] = filters.format
            it[year] = filters.year
        }
    }
}

@Entity(tableName = "favorites", primaryKeys = ["id"])
data class Favorite(@Embedded val anime: Anime)

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY canonicalTitle")
    fun observe(): Flow<List<Favorite>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(item: Favorite)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun remove(id: Int)
}

@Database(entities = [Favorite::class], version = 1, exportSchema = false)
abstract class CatalogDatabase : RoomDatabase() {
    abstract fun favorites(): FavoriteDao
}
