package com.sadygovye.kitsu

import android.os.Bundle
import androidx.compose.runtime.saveable.rememberSaveable
import com.sadygovye.kitsu.domain.Filters
import com.sadygovye.kitsu.domain.Anime
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFFFB68D),
                background = Color(0xFF12121B),
                surface = Color(0xFF1E1E2B),
                secondaryContainer = Color(0xFF593929),
                onSecondaryContainer = Color.White
            )) { KitsuApp(viewModel(factory = Dependencies.factory(applicationContext))) }
        }
    }
}

private enum class Tab(val title: String, val symbol: String) {
    Catalog("Каталог", "☷"), Favorites("Избранное", "♥")
}

@Composable
private fun KitsuApp(model: CatalogViewModel) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val messages = remember { SnackbarHostState() }
    LaunchedEffect(model.message) {
        model.message?.let {
            messages.showSnackbar(it)
            model.clearMessage(it)
        }
    }
    Scaffold(snackbarHost = { SnackbarHost(messages) }, bottomBar = {
        if (Tab.entries.any { it.name == route }) {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = route == tab.name,
                        icon = { Text(tab.symbol, fontSize = 22.sp) },
                        label = { Text(tab.title) },
                        onClick = {
                            if (route != tab.name) nav.navigate(tab.name) {
                                popUpTo(Tab.Catalog.name) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    }) { padding ->
        NavHost(nav, startDestination = Tab.Catalog.name, modifier = Modifier.padding(padding)) {
            composable("filters") {
                if (model.filtersReady) {
                    FilterScreen(model.cache, { nav.popBackStack() }) { filters ->
                        model.applyFilters(filters)
                        nav.popBackStack()
                    }
                }
            }
            Tab.entries.forEach { tab ->
                composable(tab.name) {
                    val open: (Int) -> Unit = { nav.navigate("anime/$it") }
                    if (tab == Tab.Catalog) {
                        SearchScreen(model, open) { nav.navigate("filters") }
                    } else {
                        when {
                            model.favoritesError -> Text("Не удалось открыть избранное")
                            !model.favoritesReady -> CircularProgressIndicator()
                            else -> Catalog(tab.title, model.favorites.values.toList(), open)
                        }
                    }
                }
            }
            composable("anime/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
                val anime = model.find(it.arguments?.getInt("id"))
                if (anime == null && ((!model.favoritesReady && !model.favoritesError) ||
                        model.state is CatalogState.Loading)) {
                    CircularProgressIndicator()
                } else if (anime != null) {
                    Details(anime, anime.id in model.favorites,
                        onToggle = { model.toggleFavorite(anime) },
                        onBack = { nav.popBackStack() })
                } else {
                    TextButton(onClick = { nav.popBackStack() }) { Text("Не найдено · Назад") }
                }
            }
        }
    }
}

@Composable
private fun Catalog(title: String, list: List<Anime>, onOpen: (Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("KITSU   /   ANIME", color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge)
            Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        }
        if (list.isEmpty()) item {
            Text("Открой аниме в каталоге и нажми «В избранное».")
        }
        items(list, key = { it.id }) { anime ->
            Card(onClick = { onOpen(anime.id) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(anime, Modifier.size(64.dp, 82.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(anime.canonicalTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("${anime.year}  ·  ${anime.episodeCount} эп.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${anime.averageRating}", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun Cover(anime: Anime, modifier: Modifier) {
    val accent = Color.hsv((anime.id * 47f) % 360f, 0.65f, 0.74f)
    Box(modifier.background(Brush.linearGradient(listOf(accent, Color(0xFF201C35))),
        RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        Text(anime.canonicalTitle.take(1), fontSize = 36.sp, fontWeight = FontWeight.Black,
            color = Color.White)
    }
}

@Composable
private fun Details(anime: Anime, saved: Boolean, onToggle: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        TextButton(onClick = onBack) { Text("←  Назад") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Cover(anime, Modifier.size(104.dp, 150.dp))
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(anime.canonicalTitle, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold)
                Text("${anime.format}  /  ${anime.year}", color = MaterialTheme.colorScheme.primary)
            }
        }
        Card {
            Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat("Рейтинг", "${anime.averageRating}")
                Stat("Эпизоды", anime.episodeCount.toString())
            }
        }
        Text("Описание", style = MaterialTheme.typography.titleLarge)
        Text(anime.synopsis, lineHeight = 25.sp)
        Button(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
            Text(if (saved) "Убрать из избранного" else "В избранное")
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun SearchScreen(model: CatalogViewModel, onOpen: (Int) -> Unit, onFilters: () -> Unit) {
    val filters = model.cache.applied
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            val summary = listOf(filters.title, filters.format, filters.year)
                .filter { it.isNotBlank() }.joinToString(" · ")
            Text(summary.ifBlank { "Все аниме" }, Modifier.weight(1f), maxLines = 2)
            BadgedBox(badge = { if (model.cache.hasBadge) Badge() }) {
                OutlinedButton(onClick = onFilters, enabled = model.filtersReady && !model.saving) {
                    Text("Фильтры")
                }
            }
        }
        if (model.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            when (val state = model.state) {
                CatalogState.Loading -> CircularProgressIndicator()
                is CatalogState.Error -> Column(
                    Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(state.message)
                    Button(onClick = { model.load() }) { Text("Повторить") }
                }
                is CatalogState.Ready -> if (state.titles.isEmpty()) {
                    Text("По вашему запросу ничего не найдено")
                } else {
                    Catalog("Каталог", state.titles, onOpen)
                }
            }
        }
    }
}

@Composable
private fun FilterScreen(cache: FilterCache, onBack: () -> Unit, onApply: (Filters) -> Unit) {
    var title by rememberSaveable { mutableStateOf(cache.applied.title) }
    var format by rememberSaveable { mutableStateOf(cache.applied.format) }
    var year by rememberSaveable { mutableStateOf(cache.applied.year) }
    val valid = year.isEmpty() || (year.length == 4 && (year.toIntOrNull() ?: 0) in 1900..2100)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) { Text("←  Назад") }
        Text("Фильтры", style = MaterialTheme.typography.headlineLarge)
        OutlinedTextField(
            value = title, onValueChange = { title = it },
            label = { Text("Название аниме") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Text("Формат", style = MaterialTheme.typography.titleMedium)
        val options = listOf("" to "Все", "TV" to "Сериал", "movie" to "Фильм", "OVA" to "OVA")
        options.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (value, label) ->
                    FilterChip(
                        selected = format == value,
                        onClick = { format = value },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        OutlinedTextField(
            value = year,
            onValueChange = { year = it.filter(Char::isDigit).take(4) },
            label = { Text("Год выпуска") },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
            ),
            singleLine = true, isError = !valid, modifier = Modifier.fillMaxWidth()
        )
        if (!valid) Text("Введите год от 1900 до 2100", color = MaterialTheme.colorScheme.error)
        Button(
            onClick = { onApply(Filters(title.trim(), format, year)) },
            enabled = valid, modifier = Modifier.fillMaxWidth()
        ) { Text("Применить") }
        TextButton(onClick = { onApply(Filters()) }, modifier = Modifier.fillMaxWidth()) {
            Text("Сбросить")
        }
    }
}
