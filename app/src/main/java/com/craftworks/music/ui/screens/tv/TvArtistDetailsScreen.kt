package com.craftworks.music.ui.screens.tv

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedIconButtonDefaults
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.craftworks.music.R
import com.craftworks.music.data.model.LibraryType
import com.craftworks.music.data.model.Screen
import com.craftworks.music.data.model.id
import com.craftworks.music.managers.MediaProviderManager
import com.craftworks.music.player.SongHelper
import com.craftworks.music.ui.elements.tv.TvAlbumCard
import com.craftworks.music.ui.elements.tv.TvArtistCard
import com.craftworks.music.ui.viewmodels.ArtistsScreenViewModel
import kotlinx.coroutines.launch

@Composable
@Preview
fun TvArtistDetailsScreen(
    selectedArtistId: String? = null,
    selectedArtistImage: String? = null,
    navHostController: NavHostController = rememberNavController(),
    mediaController: MediaController? = null,
    viewModel: ArtistsScreenViewModel = hiltViewModel()
) {
    LaunchedEffect(selectedArtistId) {
        if (selectedArtistId != null) viewModel.loadArtistDetails(selectedArtistId)
    }

    val currentProvider by MediaProviderManager.currentProvider.collectAsStateWithLifecycle()

    val showLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val artist = viewModel.selectedArtist.collectAsStateWithLifecycle().value
    val artistAlbums = viewModel.artistAlbums.collectAsStateWithLifecycle().value
    val albumSections = viewModel.albumSections.collectAsStateWithLifecycle().value
    val similarArtists = viewModel.similarArtists.collectAsStateWithLifecycle().value
    val isSimilarArtistsLoading by viewModel.isSimilarArtistsLoading.collectAsStateWithLifecycle()

    AnimatedVisibility(
        visible = showLoading || artist == null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                modifier = Modifier.size(64.dp),
                strokeWidth = 6.dp
            )
        }
    }

    AnimatedVisibility(
        visible = !showLoading,
        enter = fadeIn()
    ) {
        val coroutineScope = rememberCoroutineScope()
        val playRequester = remember { FocusRequester() }

        LaunchedEffect(Unit) {
            playRequester.requestFocus()
        }
        val sections = albumSections

        LazyVerticalGrid(
            modifier = Modifier
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 48.dp, vertical = 24.dp),
            columns = GridCells.Fixed(5),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(5) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(
                                currentProvider?.getImageUrl(
                                    id = selectedArtistId ?: "",
                                    itemType = LibraryType.ALBUM_ARTIST
                                ) ?: "android.resource://com.craftworks.music/${R.drawable.placeholder}"
                            )
                            .diskCacheKey(selectedArtistId)
                            .placeholderMemoryCacheKey(selectedArtistId)
                            .memoryCacheKey(selectedArtistId)
                            .diskCachePolicy(CachePolicy.DISABLED)
                            .memoryCachePolicy(CachePolicy.DISABLED)
                            .crossfade(true)
                            .build(),
                        fallback = painterResource(R.drawable.rounded_artist_24),
                        contentScale = ContentScale.Crop,
                        contentDescription = null,
                        modifier = Modifier
                            .size(240.dp)
                            .clip(CircleShape)
                    )

                    // Artist Name
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = artist?.name ?: "",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        // Biography
                        Text(
                            text = artist?.biography?.split("<a target")?.first() ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        val allArtistSongsList = artistAlbums.map {
                                            it.mediaMetadata.id.let { id ->
                                                val album = viewModel.getAlbum(id ?: "")
                                                if (album.isNotEmpty())
                                                    album.subList(1, album.size)
                                                else
                                                    emptyList()
                                            }
                                        }

                                        SongHelper.play(
                                            allArtistSongsList.flatten(),
                                            0,
                                            mediaController
                                        )
                                        navHostController.navigate(Screen.NowPlayingLandscape) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(playRequester),
                                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(ButtonDefaults.IconSize),
                                )
                                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                Text(stringResource(R.string.action_play))
                            }

                            OutlinedButton(
                                onClick = {
                                    mediaController?.shuffleModeEnabled = true
                                    coroutineScope.launch {
                                        val allArtistSongsList = artistAlbums.map {
                                            it.mediaMetadata.id.let { id ->
                                                val album = viewModel.getAlbum(id ?: "")
                                                if (album.isNotEmpty())
                                                    album.subList(1, album.size)
                                                else
                                                    emptyList()
                                            }
                                        }

                                        mediaController?.shuffleModeEnabled = true
                                        val random = allArtistSongsList.indices.random()
                                        SongHelper.play(
                                            allArtistSongsList.flatten(),
                                            random,
                                            mediaController
                                        )
                                        navHostController.navigate(Screen.NowPlayingLandscape) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f),
                                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                            ) {
                                Icon(
                                    ImageVector.vectorResource(R.drawable.round_shuffle_28),
                                    contentDescription = null,
                                    modifier = Modifier.size(ButtonDefaults.IconSize),
                                )
                                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                Text(stringResource(R.string.action_shuffle))
                            }

                            var isStarred by remember(artist?.id, artist?.userFavorite) {
                                mutableStateOf(artist?.userFavorite ?: false)
                            }

                            IconButton(
                                onClick = {
                                    val artistId = artist?.id ?: return@IconButton
                                    coroutineScope.launch {
                                        if (isStarred) viewModel.unstarArtist(artistId)
                                        else viewModel.starArtist(artistId)
                                    }
                                    isStarred = !isStarred
                                },
                                modifier = Modifier.size(IconButtonDefaults.SmallButtonSize),
                                border = if (isStarred) IconButtonDefaults.border()
                                else OutlinedIconButtonDefaults.border(),
                                colors = if (isStarred) IconButtonDefaults.colors()
                                else OutlinedIconButtonDefaults.colors(),
                                scale = if (isStarred) IconButtonDefaults.scale()
                                else OutlinedIconButtonDefaults.scale()
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(
                                        if (isStarred) R.drawable.round_favorite_24
                                        else R.drawable.round_favorite_border_24
                                    ),
                                    contentDescription = stringResource(
                                        if (isStarred) R.string.action_remove_from_favorites
                                        else R.string.action_add_to_favorites
                                    ),
                                    modifier = Modifier.size(IconButtonDefaults.SmallIconSize)
                                )
                            }
                        }
                    }
                }
            }

            sections.forEach { section ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(section.titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                val albumsByYear = section.albums.groupBy { album ->
                    album.mediaMetadata.recordingYear?.takeIf { it > 0 }
                }
                val showYearHeaders = albumsByYear.size > 1

                albumsByYear.forEach { (year, albumsInGroup) ->
                    if (showYearHeaders && year != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = year.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }

                    items(albumsInGroup, key = { it.mediaId }) { album ->
                        TvAlbumCard(
                            album = album,
                            onClick = {
                                navHostController.navigate(Screen.AlbumDetails(album.mediaMetadata.id?:"", album.mediaMetadata.artworkUri.toString())) {
                                    launchSingleTop = true
                                }
                            },
                        )
                    }
                }
            }

            if (similarArtists.isNotEmpty() || isSimilarArtistsLoading) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(R.string.artist_details_similar),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    if (isSimilarArtistsLoading && similarArtists.isEmpty()) {
                        Text(
                            text = stringResource(R.string.artist_details_similar_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        LazyRow(
                            modifier = Modifier.focusGroup(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            items(similarArtists, key = { it.id }) { similarArtist ->
                                TvArtistCard(
                                    artist = similarArtist,
                                    onClick = {
                                        navHostController.navigate(
                                            Screen.ArtistDetails(
                                                similarArtist.id,
                                                similarArtist.imageUrl ?: similarArtist.imageId?.let {
                                                    currentProvider?.getImageUrl(
                                                        it,
                                                        LibraryType.ALBUM_ARTIST
                                                    )
                                                }
                                            )
                                        ) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}