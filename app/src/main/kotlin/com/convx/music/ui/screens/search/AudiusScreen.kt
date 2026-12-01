package com.convx.music.ui.screens.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.convx.music.LocalPlayerAwareWindowInsets
import com.convx.music.LocalPlayerConnection
import com.convx.music.catalog.AudiusCatalog
import com.convx.music.extensions.toMediaItem
import com.convx.music.models.MediaMetadata
import com.convx.music.playback.queues.ListQueue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable
fun AudiusHome(navController: NavController) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 16.dp)) {
        Text("Inicio", style = MaterialTheme.typography.headlineLarge)
        Text("Música en streaming · Audius")
        TextButton(onClick = { navController.navigate("free_music") }) { Text("Música de dominio público") }
        AudiusResults("", Modifier.weight(1f))
    }
}

@Composable
fun AudiusSearchPage(initialQuery: String, navController: NavController) {
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 16.dp)) {
        TextButton(onClick = { navController.popBackStack() }) { Text("Volver") }
        OutlinedTextField(query, { query = it }, singleLine = true,
            label = { Text("Buscar en Audius") }, modifier = Modifier.fillMaxWidth())
        AudiusResults(query, Modifier.weight(1f))
    }
}

@Composable
fun AudiusResults(query: String, modifier: Modifier = Modifier) {
    val connection = LocalPlayerConnection.current
    val keyboard = LocalSoftwareKeyboardController.current
    val uriHandler = LocalUriHandler.current
    var tracks by remember { mutableStateOf(emptyList<AudiusCatalog.Track>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(query, retry) {
        tracks = emptyList()
        loading = true
        error = false
        try {
            delay(450)
            tracks = AudiusCatalog.search(query)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = true
        } finally {
            loading = false
        }
    }
    Column(modifier.fillMaxSize()) {
        Text(if (query.isBlank()) "Tendencias de Audius" else "Resultados de Audius",
            style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(12.dp))
        if (loading) CircularProgressIndicator(Modifier.padding(16.dp))
        if (error) {
            Text("No se pudo consultar Audius. Revisá tu conexión.")
            TextButton(onClick = { retry++ }) { Text("Reintentar") }
        } else if (!loading && tracks.isEmpty()) {
            Text("No hay canciones públicas disponibles para esta búsqueda.")
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(
            bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 8.dp)) {
            itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                Row(Modifier.fillMaxWidth().clickable(enabled = connection != null) {
                    keyboard?.hide()
                    val items = tracks.map {
                        MediaMetadata(id = it.streamUrl, title = it.title,
                            artists = listOf(MediaMetadata.Artist(null, it.artist)),
                            duration = it.duration, thumbnailUrl = it.artwork, explicit = it.explicit).toMediaItem()
                    }
                    connection?.playQueue(ListQueue(title = "Audius", items = items, startIndex = index))
                }.padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = track.artwork, contentDescription = null,
                        modifier = Modifier.size(58.dp).clip(RoundedCornerShape(8.dp)))
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(track.title, maxLines = 2, style = MaterialTheme.typography.titleMedium)
                        Text(track.artist, maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(onClick = {
                        track.permalink?.let { runCatching { uriHandler.openUri(it) } }
                    }, enabled = track.permalink != null) { Text("Audius") }
                }
                HorizontalDivider()
            }
        }
    }
}
