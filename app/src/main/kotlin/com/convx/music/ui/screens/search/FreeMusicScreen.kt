package com.convx.music.ui.screens.search

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.convx.music.LocalPlayerAwareWindowInsets
import com.convx.music.LocalPlayerConnection
import com.convx.music.catalog.CommonsCatalog
import com.convx.music.extensions.toMediaItem
import com.convx.music.models.MediaMetadata
import com.convx.music.playback.queues.ListQueue
import com.convx.music.ui.ios.compat.Text
import com.convx.music.ui.ios.compat.AppTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun FreeMusicScreen(navController: NavController) {
    val player = LocalPlayerConnection.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val uriHandler = LocalUriHandler.current
    var query by remember { mutableStateOf("Beethoven") }
    var tracks by remember { mutableStateOf(emptyList<CommonsCatalog.Track>()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }

    fun search() {
        if (loading || query.isBlank()) return
        keyboard?.hide()
        val requested = query
        loading = true
        failure = null
        searched = true
        tracks = emptyList()
        scope.launch {
            try {
                tracks = CommonsCatalog.search(requested)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failure = "No se pudo conectar con el catálogo. Revisá tu conexión e intentá otra vez."
            } finally {
                loading = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize()
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .padding(horizontal = 16.dp)
    ) {
        TextButton(onClick = { navController.popBackStack() }) { Text("Volver") }
        Text("Música libre", style = AppTheme.typography.headlineMedium)
        Text("Grabaciones de dominio público y CC0 · Wikimedia Commons")
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            singleLine = true, label = { Text("Buscar música o compositor") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { search() }, enabled = !loading && query.isNotBlank()) { Text("Buscar") }
        if (loading) CircularProgressIndicator()
        failure?.let { Text(it) }
        if (searched && !loading && failure == null && tracks.isEmpty()) {
            Text("No hay grabaciones libres para esta búsqueda. Probá Mozart, piano o jazz.")
        }
        LazyColumn(Modifier.weight(1f)) {
            itemsIndexed(tracks, key = { _, track -> track.url }) { index, track ->
                Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                    Text(track.title, style = AppTheme.typography.titleMedium)
                    Text("${track.author} · ${track.license}")
                    Row {
                        TextButton(enabled = player != null, onClick = {
                            val items = tracks.map {
                                MediaMetadata(
                                    id = it.url,
                                    title = it.title,
                                    artists = listOf(MediaMetadata.Artist(null, it.author)),
                                    duration = -1
                                ).toMediaItem()
                            }
                            player?.playQueue(ListQueue(title = "Música libre", items = items, startIndex = index))
                        }) { Text("Reproducir") }
                        TextButton(onClick = { runCatching { uriHandler.openUri(track.source) } }) { Text("Fuente y licencia") }
                    }
                }
                HorizontalDivider()
            }
        }
    }
}
