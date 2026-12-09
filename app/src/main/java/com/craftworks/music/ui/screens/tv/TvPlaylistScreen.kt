package com.craftworks.music.ui.screens.tv

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.craftworks.music.R
import com.craftworks.music.data.model.Screen
import com.craftworks.music.data.model.id
import com.craftworks.music.ui.elements.dialogs.playlistToDelete
import com.craftworks.music.ui.elements.dialogs.showDeletePlaylistDialog
import com.craftworks.music.ui.elements.dialogs.tv.PlaylistDeletionConfirmationDialog
import com.craftworks.music.ui.elements.dialogs.tv.TvCreatePlaylistDialog
import com.craftworks.music.ui.elements.tv.TvPlaylistCard
import com.craftworks.music.ui.elements.tv.TvSmartPlaylistCard
import com.craftworks.music.ui.viewmodels.PlaylistScreenViewModel
import com.craftworks.music.ui.viewmodels.SmartPlaylistsViewModel
import kotlinx.coroutines.launch

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun TvPlaylistScreen(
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

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        modifier = Modifier
            .fillMaxSize()
            .focusGroup()
            .focusRequester(focusRequester)
            .focusRestorer(focusRequester),
        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.smart_playlists_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.SemiBold
                )
                if (isSmartPlaylistsLoading) {
                    Spacer(Modifier.width(12.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        items(smartPlaylists, key = { it.key }) { smartPlaylist ->
            TvSmartPlaylistCard(
                playlist = smartPlaylist,
                subtitleOverride = when {
                    smartPlaylist.songs.isNotEmpty() -> null
                    isSmartPlaylistsLoading -> smartPlaylistLoadingText
                    else -> smartPlaylistEmptyText
                },
                onClick = {
                    navHostController.navigate(Screen.SmartPlaylistDetails(smartPlaylist.key)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        if (genrePlaylists.isNotEmpty() || isGenresLoading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.smart_genre_section_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isGenresLoading) {
                        Spacer(Modifier.width(12.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            items(genrePlaylists, key = { it.key }) { genrePlaylist ->
                TvSmartPlaylistCard(
                    playlist = genrePlaylist,
                    onClick = {
                        navHostController.navigate(Screen.SmartPlaylistDetails(genrePlaylist.key)) {
                            launchSingleTop = true
                        }
                    }
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.smart_user_playlists_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.weight(1f))

                Button(onClick = { showCreatePlaylistDialog = true }) {
                    Text(stringResource(R.string.action_create_playlist))
                }
            }
        }

        if (playlists.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.smart_playlist_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )
            }
        } else {
            items(playlists) { playlist ->
                TvPlaylistCard(
                    playlist = playlist,
                    onClick = {
                        navHostController.navigate(
                            Screen.PlaylistDetails(
                                playlist.mediaMetadata.id ?: "",
                                playlist.mediaMetadata.artworkUri.toString()
                            )
                        ) {
                            launchSingleTop = true
                        }
                    },
                    onLongClick = {
                        playlist.mediaMetadata.id?.let {
                            playlistToDelete.value = it
                            showDeletePlaylistDialog.value = true
                        }
                    }
                )
            }
        }
    }

    if (showDeletePlaylistDialog.value)
        PlaylistDeletionConfirmationDialog(
            setShowDialog = { showDeletePlaylistDialog.value = it },
            viewModel
        )

    if (showCreatePlaylistDialog)
        TvCreatePlaylistDialog(
            setShowDialog = { showCreatePlaylistDialog = it },
            viewModel = viewModel
        )
}
