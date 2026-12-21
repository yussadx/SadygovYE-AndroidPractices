package com.sadygovye.kitsu

import android.os.Bundle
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
            )) { KitsuApp() }
        }
    }
}

private enum class Tab(val title: String, val symbol: String) {
    Catalog("Каталог", "☷"), Favorites("Избранное", "♥")
}

@Composable
private fun KitsuApp(model: CatalogViewModel = viewModel()) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    Scaffold(bottomBar = {
        if (Tab.values().any { it.name == route }) {
            NavigationBar {
                Tab.values().forEach { tab ->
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
            Tab.values().forEach { tab ->
                composable(tab.name) {
                    val list = if (tab == Tab.Catalog) model.titles
                    else model.titles.filter { it.id in model.favorites }
                    Catalog(tab.title, list) { nav.navigate("anime/$it") }
                }
            }
            composable("anime/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
                val anime = model.find(it.arguments?.getInt("id"))
                if (anime != null) {
                    Details(anime, anime.id in model.favorites,
                        onToggle = { model.toggleFavorite(anime.id) },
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
                    Text("${anime.averageRating}%", color = MaterialTheme.colorScheme.primary)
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
                Text("TV  /  ${anime.year}", color = MaterialTheme.colorScheme.primary)
            }
        }
        Card {
            Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat("Рейтинг", "${anime.averageRating}%")
                Stat("Эпизоды", anime.episodeCount.toString())
            }
        }
        Text("О сериале", style = MaterialTheme.typography.titleLarge)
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
