@file:OptIn(ExperimentalMaterial3Api::class)

package com.bisheed.nexuana.features.library.presentation

import android.graphics.Bitmap
import android.net.Uri
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bisheed.nexuana.core.database.entity.TrackEntity
import com.bisheed.nexuana.core.media.albumArtUri
import com.bisheed.nexuana.core.navigation.Routes
import com.bisheed.nexuana.features.player.presentation.PlaybackViewModel
import com.bisheed.nexuana.features.search.presentation.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun Artwork(uri: Uri?, size: Dp, modifier: Modifier = Modifier) {
    val resolver = LocalContext.current.contentResolver
    val bitmap by produceState<Bitmap?>(null, uri) {
        value = null
        if (uri != null) {
            value = withContext(Dispatchers.IO) {
                runCatching { resolver.loadThumbnail(uri, Size(512, 512), null) }.getOrNull()
            }
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(image.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(Icons.Default.MusicNote, null, Modifier.size(size / 2))
        }
    }
}

@Composable
fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(name)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun TrackRow(
    track: TrackEntity,
    library: LibraryViewModel,
    playback: PlaybackViewModel,
    onClick: () -> Unit,
    extraActions: List<Pair<String, () -> Unit>> = emptyList(),
) {
    var menu by remember { mutableStateOf(false) }
    var choosePlaylist by remember { mutableStateOf(false) }

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Artwork(albumArtUri(track.albumId), 48.dp) },
        headlineContent = { Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingContent = {
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Song options") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    val actions = listOf<Pair<String, () -> Unit>>(
                        "Play next" to { playback.controller.playNext(track) },
                        "Add to queue" to { playback.controller.addToQueue(track) },
                        (if (track.isFavorite) "Remove from favorites" else "Add to favorites") to
                            { library.toggleFavorite(track) },
                        "Add to playlist" to { choosePlaylist = true },
                    ) + extraActions
                    actions.forEach { (label, action) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                menu = false
                                action()
                            },
                        )
                    }
                }
            }
        },
    )
    if (choosePlaylist) {
        PlaylistPicker(track, library, onDismiss = { choosePlaylist = false })
    }
}

@Composable
private fun PlaylistPicker(track: TrackEntity, library: LibraryViewModel, onDismiss: () -> Unit) {
    val playlists by library.playlists.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }

    if (creating) {
        NameDialog("New playlist", "", onDismiss) { library.createPlaylist(it, track.id) }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            LazyColumn {
                items(playlists, key = { it.id }) { playlist ->
                    ListItem(
                        headlineContent = { Text(playlist.name) },
                        modifier = Modifier.clickable {
                            library.addToPlaylist(playlist.id, track.id)
                            onDismiss()
                        },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { creating = true }) { Text("New playlist") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun TrackList(
    tracks: List<TrackEntity>,
    library: LibraryViewModel,
    playback: PlaybackViewModel,
    emptyText: String,
    showPlayButtons: Boolean = true,
    actions: (Int, TrackEntity) -> List<Pair<String, () -> Unit>> = { _, _ -> emptyList() },
) {
    if (tracks.isEmpty()) {
        EmptyMessage(emptyText)
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        if (showPlayButtons) {
            item {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { playback.controller.play(tracks, shuffle = false) }) {
                        Icon(Icons.Default.PlayArrow, null)
                        Text("Play")
                    }
                    OutlinedButton(
                        onClick = { playback.controller.play(tracks, tracks.indices.random(), shuffle = true) },
                    ) {
                        Icon(Icons.Default.Shuffle, null)
                        Text("Shuffle")
                    }
                }
            }
        }
        itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
            TrackRow(
                track = track,
                library = library,
                playback = playback,
                onClick = { playback.controller.play(tracks, index) },
                extraActions = actions(index, track),
            )
        }
    }
}

@Composable
private fun EmptyMessage(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) { Text(text) }
}

@Composable
private fun DetailScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                actions = { actions() },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding)) { content() }
    }
}

@Composable
fun LibraryScreen(library: LibraryViewModel, playback: PlaybackViewModel, onNavigate: (String) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    val scanning by library.scanning.collectAsStateWithLifecycle()
    val tracks by library.tracks.collectAsStateWithLifecycle()
    val albums by library.albums.collectAsStateWithLifecycle()
    val artists by library.artists.collectAsStateWithLifecycle()
    val playlists by library.playlists.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.testTag("library_screen"),
        topBar = {
            TopAppBar(
                title = { Text("Nexuana") },
                actions = {
                    IconButton(onClick = { onNavigate(Routes.SEARCH) }) {
                        Icon(Icons.Default.Search, "Search")
                    }
                    IconButton(onClick = { onNavigate(Routes.FAVORITES) }) {
                        Icon(Icons.Default.Favorite, "Favorites")
                    }
                    IconButton(onClick = { onNavigate(Routes.SETTINGS) }) {
                        Icon(Icons.Default.Settings, "Settings")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                listOf("Songs", "Albums", "Artists", "Playlists").forEachIndexed { index, label ->
                    Tab(selected = tab == index, onClick = { tab = index }, text = { Text(label, maxLines = 1) })
                }
            }
            if (scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (tab) {
                0 -> TrackList(tracks, library, playback, "No songs found in your folders.")
                1 -> LazyColumn(Modifier.fillMaxSize()) {
                    items(albums, key = { it.id }) { album ->
                        ListItem(
                            modifier = Modifier.clickable { onNavigate("album/${album.id}") },
                            leadingContent = { Artwork(albumArtUri(album.id), 56.dp) },
                            headlineContent = { Text(album.name) },
                            supportingContent = { Text("${album.artist} · ${album.trackCount} songs") },
                        )
                    }
                }
                2 -> LazyColumn(Modifier.fillMaxSize()) {
                    items(artists, key = { it.id }) { artist ->
                        ListItem(
                            modifier = Modifier.clickable { onNavigate("artist/${artist.id}") },
                            headlineContent = { Text(artist.name) },
                            supportingContent = {
                                Text("${artist.albumCount} albums · ${artist.trackCount} songs")
                            },
                        )
                    }
                }
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        ListItem(
                            modifier = Modifier.clickable { creating = true },
                            leadingContent = { Icon(Icons.Default.Add, null) },
                            headlineContent = { Text("New playlist") },
                        )
                    }
                    items(playlists, key = { it.id }) { playlist ->
                        ListItem(
                            modifier = Modifier.clickable { onNavigate("playlist/${playlist.id}") },
                            headlineContent = { Text(playlist.name) },
                            supportingContent = { Text("${playlist.trackCount} songs") },
                        )
                    }
                }
            }
        }
    }
    if (creating) {
        NameDialog("New playlist", "", { creating = false }) { library.createPlaylist(it) }
    }
}

@Composable
fun SearchScreen(library: LibraryViewModel, playback: PlaybackViewModel, onBack: () -> Unit) {
    val search: SearchViewModel = viewModel()
    val query by search.query.collectAsStateWithLifecycle()
    val results by search.results.collectAsStateWithLifecycle()

    DetailScaffold("Search", onBack) {
        Column {
            OutlinedTextField(
                value = query,
                onValueChange = search::setQuery,
                placeholder = { Text("Song, artist or album") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
            TrackList(
                tracks = results,
                library = library,
                playback = playback,
                emptyText = if (query.isBlank()) "Type to search." else "No matches.",
                showPlayButtons = false,
            )
        }
    }
}

@Composable
fun FavoritesScreen(library: LibraryViewModel, playback: PlaybackViewModel, onBack: () -> Unit) {
    val tracks by library.tracks.collectAsStateWithLifecycle()
    DetailScaffold("Favorites", onBack) {
        TrackList(tracks.filter { it.isFavorite }, library, playback, "No favorites yet.")
    }
}

@Composable
fun AlbumScreen(id: Long, library: LibraryViewModel, playback: PlaybackViewModel, onBack: () -> Unit) {
    val all by library.tracks.collectAsStateWithLifecycle()
    val tracks = all.filter { it.albumId == id }.sortedBy { it.trackNumber }
    DetailScaffold(tracks.firstOrNull()?.album ?: "Album", onBack) {
        TrackList(tracks, library, playback, "This album is empty.")
    }
}

@Composable
fun ArtistScreen(id: Long, library: LibraryViewModel, playback: PlaybackViewModel, onBack: () -> Unit) {
    val all by library.tracks.collectAsStateWithLifecycle()
    val tracks = all.filter { it.artistId == id }
        .sortedWith(compareBy<TrackEntity> { it.album.lowercase() }.thenBy { it.trackNumber })
    DetailScaffold(tracks.firstOrNull()?.artist ?: "Artist", onBack) {
        TrackList(tracks, library, playback, "No songs by this artist.")
    }
}

@Composable
fun PlaylistScreen(id: Long, library: LibraryViewModel, playback: PlaybackViewModel, onBack: () -> Unit) {
    val playlists by library.playlists.collectAsStateWithLifecycle()
    val flow = remember(id) { library.playlistTracks(id) }
    val tracks by flow.collectAsStateWithLifecycle(emptyList())
    val name = playlists.firstOrNull { it.id == id }?.name ?: "Playlist"
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    DetailScaffold(
        title = name,
        onBack = onBack,
        actions = {
            IconButton(onClick = { renaming = true }) { Icon(Icons.Default.Edit, "Rename") }
            IconButton(onClick = { deleting = true }) { Icon(Icons.Default.Delete, "Delete") }
        },
    ) {
        TrackList(tracks, library, playback, "Add songs from any song's menu.") { index, track ->
            buildList<Pair<String, () -> Unit>> {
                tracks.getOrNull(index - 1)?.let { above ->
                    add("Move up" to { library.swapInPlaylist(id, track.id, above.id) })
                }
                tracks.getOrNull(index + 1)?.let { below ->
                    add("Move down" to { library.swapInPlaylist(id, track.id, below.id) })
                }
                add("Remove from playlist" to { library.removeFromPlaylist(id, track.id) })
            }
        }
    }
    if (renaming) {
        NameDialog("Rename playlist", name, { renaming = false }) { library.renamePlaylist(id, it) }
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete $name?") },
            text = { Text("The songs stay on your phone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting = false
                        library.deletePlaylist(id)
                        onBack()
                    },
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancel") } },
        )
    }
}
