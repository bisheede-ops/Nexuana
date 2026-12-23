package com.bisheed.nexuana.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bisheed.nexuana.core.permissions.AudioPermissionManager
import com.bisheed.nexuana.features.home.presentation.FolderScreen
import com.bisheed.nexuana.features.home.presentation.PermissionScreen
import com.bisheed.nexuana.features.library.presentation.AlbumScreen
import com.bisheed.nexuana.features.library.presentation.ArtistScreen
import com.bisheed.nexuana.features.library.presentation.FavoritesScreen
import com.bisheed.nexuana.features.library.presentation.LibraryScreen
import com.bisheed.nexuana.features.library.presentation.PlaylistScreen
import com.bisheed.nexuana.features.library.presentation.SearchScreen
import com.bisheed.nexuana.features.library.presentation.LibraryViewModel
import com.bisheed.nexuana.features.player.presentation.MiniPlayer
import com.bisheed.nexuana.features.player.presentation.NowPlayingScreen
import com.bisheed.nexuana.features.player.presentation.QueueScreen
import com.bisheed.nexuana.features.player.presentation.PlaybackViewModel
import com.bisheed.nexuana.features.home.presentation.SetupViewModel
import com.bisheed.nexuana.features.settings.presentation.SettingsScreen

object Routes {
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val ALBUM = "album/{id}"
    const val ARTIST = "artist/{id}"
    const val PLAYLIST = "playlist/{id}"
    const val NOW_PLAYING = "now_playing"
    const val QUEUE = "queue"
    const val SETTINGS = "settings"
}

@Composable
fun NexuanaNavGraph() {
    val context = LocalContext.current
    val setup: SetupViewModel = viewModel()
    val setupDone by setup.setupDone.collectAsStateWithLifecycle()

    var granted by remember { mutableStateOf(AudioPermissionManager.isGranted(context)) }
    LifecycleResumeEffect(Unit) {
        granted = AudioPermissionManager.isGranted(context)
        onPauseOrDispose { }
    }

    Surface(Modifier.fillMaxSize()) {
        when {
            !granted -> PermissionScreen(onGranted = {
                granted = true
            })
            setupDone == false -> FolderScreen(setup)
            setupDone == true -> MainGraph()
        }
    }
}

@Composable
private fun MainGraph() {
    val nav = rememberNavController()
    val library: LibraryViewModel = viewModel()
    val playback: PlaybackViewModel = viewModel()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route

    LaunchedEffect(Unit) {
        playback.connect()
        library.rescan()
    }

    Scaffold(
        bottomBar = {
            if (route != Routes.NOW_PLAYING && route != Routes.QUEUE) {
                Box(Modifier.navigationBarsPadding()) {
                    MiniPlayer(
                        playback,
                        onOpen = { nav.navigate(Routes.NOW_PLAYING) })
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.LIBRARY,
            modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
        ) {
            val back: () -> Unit = { nav.popBackStack() }

            composable(Routes.LIBRARY) {
                LibraryScreen(
                    library,
                    playback,
                    onNavigate = { nav.navigate(it) })
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    library,
                    playback,
                    back
                )
            }
            composable(Routes.FAVORITES) {
                FavoritesScreen(
                    library,
                    playback,
                    back
                )
            }
            composable(Routes.ALBUM) {
                val id = it.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                AlbumScreen(id, library, playback, back)
            }
            composable(Routes.ARTIST) {
                val id = it.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                ArtistScreen(id, library, playback, back)
            }
            composable(Routes.PLAYLIST) {
                val id = it.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                PlaylistScreen(
                    id,
                    library,
                    playback,
                    back
                )
            }
            composable(Routes.NOW_PLAYING) {
                NowPlayingScreen(
                    library,
                    playback,
                    back,
                    onQueue = { nav.navigate(Routes.QUEUE) })
            }
            composable(Routes.QUEUE) {
                QueueScreen(
                    playback,
                    back
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    back
                )
            }
        }
    }
}
