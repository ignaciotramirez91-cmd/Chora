package com.craftworks.music.ui.screens.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.craftworks.music.R
import com.craftworks.music.player.SongHelper
import com.craftworks.music.player.rememberManagedMediaController
import com.craftworks.music.ui.elements.tv.TvHorizontalSongCard
import com.craftworks.music.ui.viewmodels.SmartPlaylistsViewModel
import com.craftworks.music.utils.StringUtils
import kotlinx.coroutines.launch

@Composable
fun TvSmartPlaylistDetailsScreen(
    smartPlaylistKey: String,
    navHostController: NavHostController = rememberNavController(),
    mediaController: MediaController? = rememberManagedMediaController().value,
    viewModel: SmartPlaylistsViewModel = hiltViewModel()
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val genrePlaylists by viewModel.genrePlaylists.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isPending by viewModel.genreSongsPending.collectAsStateWithLifecycle()

    val playlist = playlists.firstOrNull { it.key == smartPlaylistKey }
        ?: genrePlaylists.firstOrNull { it.key == smartPlaylistKey }
    val songs = playlist?.songs ?: emptyList()

    val context = LocalContext.current
    val playlistTitle = playlist?.resolvedTitle(context) ?: ""
    val showLoading = isLoading || (smartPlaylistKey in isPending)

    LaunchedEffect(smartPlaylistKey) {
        viewModel.ensureSongsLoaded(smartPlaylistKey)
    }

    val coroutineScope = rememberCoroutineScope()
    val playRequester = remember { FocusRequester() }

    LaunchedEffect(songs.isNotEmpty()) {
        if (songs.isNotEmpty()) runCatching { playRequester.requestFocus() }
    }

    val totalDuration = remember(songs) { songs.sumOf { it.mediaMetadata.durationMs ?: 0 } }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp)
            .focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(48.dp)
    ) {
        Column(
            modifier = Modifier
                .width(260.dp)
                .fillMaxHeight()
                .padding(vertical = 24.dp)
                .focusRestorer(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(playlist?.coverUrl)
                    .crossfade(true)
                    .build(),
                fallback = painterResource(R.drawable.placeholder),
                contentScale = ContentScale.Crop,
                contentDescription = playlistTitle,
                modifier = Modifier
                    .size(240.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )

            Column(verticalArrangement = Arrangement.SpaceEvenly) {
                Text(
                    text = playlistTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = buildString {
                        append(songs.size)
                        append(" • ")
                        append(StringUtils.formatSeconds((totalDuration / 1000).toInt()))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            SongHelper.play(songs, 0, mediaController)
                            navHostController.navigate(
                                com.craftworks.music.data.model.Screen.NowPlayingLandscape
                            ) { launchSingleTop = true }
                        }
                    },
                    enabled = songs.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(playRequester),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.action_play))
                }
            }

            if (showLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (songs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(
                        if (showLoading) R.string.smart_playlist_loading
                        else R.string.smart_playlist_empty
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .focusGroup()
                    .focusRestorer(),
                contentPadding = PaddingValues(vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(songs, key = { index, song -> "${song.mediaId}_$index" }) { index, song ->
                    TvHorizontalSongCard(
                        song = song,
                        showTrackNumber = false,
                        onClick = {
                            coroutineScope.launch {
                                SongHelper.play(songs, index, mediaController)
                                navHostController.navigate(
                                    com.craftworks.music.data.model.Screen.NowPlayingLandscape
                                ) { launchSingleTop = true }
                            }
                        }
                    )
                }
            }
        }
    }
}
