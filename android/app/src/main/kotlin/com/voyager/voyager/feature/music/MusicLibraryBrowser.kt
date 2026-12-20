package com.voyager.voyager.feature.music

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyager.voyager.R
import com.voyager.voyager.core.ui.*
import kotlinx.coroutines.CancellationException

private sealed interface LibraryPage {
    data class Artist(val artist: MusicArtist) : LibraryPage
    data class Album(val album: MusicAlbum) : LibraryPage
}

@Composable
fun MusicLibraryBrowser(plugin: MusicPlugin, onClose: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var pages by remember { mutableStateOf<List<LibraryPage>>(emptyList()) }
    val back = { if (pages.isEmpty()) onClose() else pages = pages.dropLast(1) }
    BackHandler(onBack = back)
    val page = pages.lastOrNull()
    val title = when (page) {
        is LibraryPage.Artist -> page.artist.name
        is LibraryPage.Album -> page.album.name
        null -> VoyagerStrings.browseLibrary
    }
    VoyagerPage(title, back) {
        if (page == null) {
            val labels = listOf(VoyagerStrings.artists, VoyagerStrings.albums, VoyagerStrings.songs)
            val measurer = androidx.compose.ui.text.rememberTextMeasurer()
            val density = androidx.compose.ui.platform.LocalDensity.current
            val widths = labels.map { with(density) { measurer.measure(it, androidx.compose.ui.text.TextStyle(fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, letterSpacing = 0.1.sp)).size.width.toDp() } }
            TabRow(tab, containerColor = VoyagerColors.Ground, contentColor = VoyagerColors.AccentLight,
                indicator = { positions ->
                    // Flutter's M3 indicator follows the label, rather than the whole tab.
                    androidx.compose.material3.TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(positions[tab]).padding(horizontal = ((positions[tab].width - widths[tab]) / 2).coerceAtLeast(0.dp)),
                        color = VoyagerColors.Accent)
                }, divider = {
                    HorizontalDivider(
                        thickness = with(density) { 1.dp.roundToPx().toDp() },
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }) {
                labels.forEachIndexed { index, label ->
                    Tab(tab == index, onClick = { tab = index }, text = { Text(label, fontSize = 14.sp) },
                        selectedContentColor = VoyagerColors.AccentLight,
                        unselectedContentColor = VoyagerColors.TextSecondary)
                }
            }
        }
        val key = page ?: tab
        var loading by remember(key) { mutableStateOf(true) }
        var failed by remember(key) { mutableStateOf(false) }
        var artists by remember(key) { mutableStateOf<List<MusicArtist>>(emptyList()) }
        var albums by remember(key) { mutableStateOf<List<MusicAlbum>>(emptyList()) }
        var tracks by remember(key) { mutableStateOf<List<MusicTrack>>(emptyList()) }
        LaunchedEffect(key) {
            try {
                when (page) {
                    is LibraryPage.Artist -> albums = plugin.albumsOfArtist(page.artist.id)
                    is LibraryPage.Album -> tracks = plugin.albumTracks(page.album.id)
                    null -> when (tab) {
                        0 -> artists = plugin.artists()
                        1 -> albums = plugin.state.value.albums
                        else -> tracks = plugin.allTracks()
                    }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                failed = true
            } finally { loading = false }
        }
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = VoyagerColors.Accent)
                failed || (artists.isEmpty() && albums.isEmpty() && tracks.isEmpty()) -> Text(
                    if (failed) voyagerText("Music library unavailable", "Libreria musicale non disponibile") else VoyagerStrings.libraryEmpty,
                    Modifier.align(Alignment.Center).padding(24.dp), color = VoyagerColors.TextSecondary,
                    fontSize = 18.sp, textAlign = TextAlign.Center)
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(artists, key = { "artist:${it.id}" }) { artist ->
                        LibraryRow(Icons.Rounded.Person, artist.name, onClick = { pages = pages + LibraryPage.Artist(artist) }) {
                            Icon(Icons.Rounded.ChevronRight, null, tint = VoyagerColors.TextSecondary)
                        }
                    }
                    items(albums, key = { "album:${it.source}:${it.id}" }) { album ->
                        LibraryRow(Icons.Rounded.Album, album.name, album.artist,
                            onClick = { pages = pages + LibraryPage.Album(album) }) {
                            IconButton(onClick = { plugin.playAlbum(album.id); onClose() }) {
                                Icon(Icons.Rounded.PlayArrow, stringResource(R.string.voyager_play),
                                    Modifier.size(30.dp), tint = VoyagerColors.AccentLight)
                            }
                        }
                    }
                    items(tracks, key = { "track:${it.source}:${it.id}" }) { track ->
                        LibraryRow(Icons.Rounded.MusicNote, track.title, track.artist, onClick = {
                            if (page is LibraryPage.Album) plugin.playAlbumFrom(page.album, track) else plugin.playTrack(track)
                            onClose()
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryRow(icon: ImageVector, title: String, subtitle: String = "", onClick: () -> Unit,
                       trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(24.dp), tint = VoyagerColors.AccentLight)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = VoyagerColors.TextPrimary, fontSize = 17.sp, lineHeight = 24.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, color = VoyagerColors.TextSecondary, fontSize = 14.sp,
                lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}
