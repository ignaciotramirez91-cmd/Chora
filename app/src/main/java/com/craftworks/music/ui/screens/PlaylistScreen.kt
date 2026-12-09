package com.craftworks.music.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.craftworks.music.R
import com.craftworks.music.data.model.Screen
import com.craftworks.music.data.model.id
import com.craftworks.music.ui.elements.PlaylistCard
import com.craftworks.music.ui.elements.RippleEffect
import com.craftworks.music.ui.elements.SmartPlaylistCard
import com.craftworks.music.ui.elements.dialogs.DeletePlaylist
import com.craftworks.music.ui.elements.dialogs.NewPlaylist
import com.craftworks.music.ui.elements.dialogs.showDeletePlaylistDialog
import com.craftworks.music.ui.playing.dpToPx
import com.craftworks.music.ui.viewmodels.PlaylistScreenViewModel
import com.craftworks.music.ui.viewmodels.SmartPlaylistsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@ExperimentalFoundationApi
@Preview(showBackground = true, showSystemUi = false)
@Composable
fun PlaylistScreen(
    navHostController: NavHostController = rememberNavController(),
    viewModel: PlaylistScreenViewModel = hiltViewModel(),
    mediaController: MediaController? = null,
    smartPlaylistsViewModel: SmartPlaylistsViewModel = hiltViewModel()
) {
    val playlists by viewModel.allPlaylists.collectAsStateWithLifecycle()
    val smartPlaylists by smartPlaylistsViewModel.playlists.collectAsStateWithLifecycle()
    val genrePlaylists by smartPlaylistsViewModel.genrePlaylists.collectAsStateWithLifecycle()
    val isSmartPlaylistsLoading by smartPlaylistsViewModel.isLoading.collectAsStateWithLifecycle()
    val isGenresLoading by smartPlaylistsViewModel.isGenresLoading.collectAsStateWithLifecycle()

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    val smartPlaylistLoadingText = stringResource(R.string.smart_playlist_loading)
    val smartPlaylistEmptyText = stringResource(R.string.smart_playlist_empty)

    val state = rememberPullToRefreshState()
    val isRefreshing by viewModel.isLoading.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var showRipple by remember { mutableIntStateOf(0) }
    val rippleXOffset = LocalWindowInfo.current.containerSize.width / 2
    val rippleYOffset = dpToPx(12)

    val onRefresh: () -> Unit = {
        coroutineScope.launch {
            viewModel.loadPlaylists()
        }
        smartPlaylistsViewModel.loadSmartPlaylists()
        smartPlaylistsViewModel.loadGenres()
        showRipple++
    }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    PullToRefreshBox(
        state = state,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh
    ) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                TopAppBar(
                    title = { Text(text = stringResource(R.string.nav_playlists),) },
                    scrollBehavior = scrollBehavior
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showCreatePlaylistDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.action_create_playlist)
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .padding(
                        top = innerPadding.calculateTopPadding()
                    )
                    .fillMaxSize()
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(96.dp),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 88.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionHeader(stringResource(R.string.smart_playlists_title))
                            if (isSmartPlaylistsLoading) {
                                Spacer(Modifier.width(8.dp))
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }
                    }

                    items(smartPlaylists, key = { it.key }) { smartPlaylist ->
                        SmartPlaylistCard(
                            playlist = smartPlaylist,
                            subtitleOverride = when {
                                smartPlaylist.songs.isNotEmpty() -> null
                                isSmartPlaylistsLoading -> smartPlaylistLoadingText
                                else -> smartPlaylistEmptyText
                            }
                        ) {
                            navHostController.navigate(Screen.SmartPlaylistDetails(smartPlaylist.key)) {
                                launchSingleTop = true
                            }
                        }
                    }

                    if (genrePlaylists.isNotEmpty() || isGenresLoading) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SectionHeader(stringResource(R.string.smart_genre_section_title))
                                if (isGenresLoading) {
                                    Spacer(Modifier.width(8.dp))
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }

                        items(genrePlaylists, key = { it.key }) { genrePlaylist ->
                            SmartPlaylistCard(playlist = genrePlaylist) {
                                navHostController.navigate(Screen.SmartPlaylistDetails(genrePlaylist.key)) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    }

                    if (playlists.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            SectionHeader(stringResource(R.string.smart_user_playlists_title))
                        }
                        items(playlists, key = { it.mediaId }) { playlist ->
                            PlaylistCard(playlist = playlist, onClick = {
                                navHostController.navigate(
                                    Screen.PlaylistDetails(
                                        playlist.mediaMetadata.id ?: "",
                                        playlist.mediaMetadata.artworkUri.toString()
                                    )
                                ) {
                                    launchSingleTop = true
                                }
                            })
                        }
                    }
                }

                if (showDeletePlaylistDialog.value)
                    DeletePlaylist(
                        setShowDialog = { showDeletePlaylistDialog.value = it },
                        viewModel
                    )

                if (showCreatePlaylistDialog)
                    NewPlaylist(
                        viewModel = viewModel,
                        onDismissRequest = { showCreatePlaylistDialog = false },
                        songsToAddToPlaylist = emptyList()
                    )
            }
        }
    }

    RippleEffect(
        center = Offset(rippleXOffset.toFloat(), rippleYOffset.toFloat()),
        color = MaterialTheme.colorScheme.surfaceVariant,
        key = showRipple
    )
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
    )
}