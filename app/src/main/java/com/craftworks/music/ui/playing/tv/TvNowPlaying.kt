@file:OptIn(UnstableApi::class)

package com.craftworks.music.ui.playing.tv

import android.os.Bundle
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedIconButtonDefaults
import androidx.tv.material3.StandardCardContainer
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.craftworks.music.R
import com.craftworks.music.data.model.favorite
import com.craftworks.music.data.model.id
import com.craftworks.music.data.repository.LyricsState
import com.craftworks.music.managers.settings.AppearanceSettingsManager
import com.craftworks.music.managers.settings.OLEDProtectionMode
import com.craftworks.music.player.ChoraMediaLibraryService
import com.craftworks.music.player.FavoriteCommands
import com.craftworks.music.ui.elements.tv.TvHorizontalSongCard
import com.craftworks.music.ui.playing.LyricsView
import com.craftworks.music.ui.playing.dpToPx
import com.craftworks.music.ui.screens.tv.requestFocusOnFirstGainingVisibility
import com.gigamole.composefadingedges.marqueeHorizontalFadingEdges
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlin.time.Duration.Companion.milliseconds

@kotlin.OptIn(FlowPreview::class)
@Preview(device = "id:tv_1080p", showBackground = true, showSystemUi = true)
@Composable
fun TvNowPlaying(
    mediaController: MediaController? = null,
    iconColor: Color = Color.Black,
    metadata: MediaMetadata? = null,
    onRefreshLyrics: () -> Unit = {},
    onOpenArtist: () -> Unit = {},
    onOpenAlbum: () -> Unit = {}
){
    var controlsVisible by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var restoreFocusToMenuButton by remember { mutableStateOf(false) }
    val menuButtonFocusRequester = remember { FocusRequester() }
    val lyrics by LyricsState.lyrics.collectAsStateWithLifecycle()

    // Auto-hide after 5 seconds of visibility
    val interactionFlow = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }

    LaunchedEffect(showMenu) {
        if (!showMenu && restoreFocusToMenuButton) {
            delay(100)
            runCatching { menuButtonFocusRequester.requestFocus() }
            restoreFocusToMenuButton = false
        }
    }

    val oledProtectionMode by AppearanceSettingsManager(LocalContext.current).oledProtectionMode.collectAsStateWithLifecycle(
        OLEDProtectionMode.OFF
    )

    LaunchedEffect(Unit) {
        interactionFlow
            .debounce(5000.milliseconds)
            .collect { if (!showMenu) controlsVisible = false }
    }

    val iconTextColor by animateColorAsState(
        targetValue = iconColor,
        animationSpec = tween(1000, 0, FastOutSlowInEasing),
        label = "Animated text color"
    )

    val bottomPadding by animateIntAsState(
        targetValue = if (controlsVisible && oledProtectionMode != OLEDProtectionMode.LYRICS_ONLY) dpToPx(64) else 0,
        animationSpec = tween(600, 0, FastOutSlowInEasing),
        label = "Move content up with controls visible"
    )

    Box(
        modifier = Modifier
            .padding(horizontal = 48.dp, vertical = 24.dp)
            .focusable(true)
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    if (!controlsVisible) {
                        when (keyEvent.nativeKeyEvent.keyCode) {
                            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_UP -> {
                                controlsVisible = true
                                interactionFlow.tryEmit(Unit)
                            }

                            KeyEvent.KEYCODE_DPAD_LEFT -> {
                                mediaController?.seekBack()
                            }

                            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                mediaController?.seekForward()
                            }

                            else -> return@onKeyEvent false
                        }
                        return@onKeyEvent true
                    }
                }
                false
            },
        contentAlignment = Alignment.Center
    ) {
        if (oledProtectionMode == OLEDProtectionMode.LYRICS_ONLY) {
            Text(
                text = StringBuilder()
                    .append(metadata?.title)
                    .append(" • ")
                    .append(metadata?.albumTitle)
                    .append(" • ")
                    .append(metadata?.artist)
                    .toString(),
                color = iconTextColor,
                maxLines = 1,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .align(Alignment.TopCenter)
                    .marqueeHorizontalFadingEdges(marqueeProvider = { Modifier.basicMarquee() })
            )
        }

        Row (
            Modifier
                .offset { IntOffset(0, -bottomPadding) }
                .fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (oledProtectionMode == OLEDProtectionMode.OFF) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StandardCardContainer(
                        imageCard = {
                            Box(
                                Modifier
                                    .height(320.dp)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(metadata?.artworkUri)
                                        .placeholderMemoryCacheKey(metadata?.id)
                                        .diskCachePolicy(CachePolicy.DISABLED)
                                        .memoryCachePolicy(CachePolicy.DISABLED)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Album Cover Art",
                                    fallback = painterResource(R.drawable.placeholder),
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .shadow(4.dp, RoundedCornerShape(12.dp), clip = true)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                            }
                        },
                        title = {
                            Text(
                                text = metadata?.title.toString(),
                                color = iconTextColor,
                                maxLines = 1,
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .marqueeHorizontalFadingEdges(marqueeProvider = { Modifier.basicMarquee() })
                            )
                        },
                        subtitle = {
                            if (metadata?.albumTitle != null && metadata.recordingYear != null) {
                                Text(
                                    text = metadata.albumTitle.toString() + if (metadata.recordingYear != 0) " • " + metadata.recordingYear else "",
                                    color = iconTextColor,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .marqueeHorizontalFadingEdges(marqueeProvider = { Modifier.basicMarquee() })
                                )
                            }
                        },
                        description = {
                            Text(
                                text = metadata?.artist.toString(),
                                color = iconTextColor,
                                maxLines = 1,
                                modifier = Modifier
                                    .marqueeHorizontalFadingEdges(marqueeProvider = { Modifier.basicMarquee() })
                            )
                        }
                    )
                }
            }

            if (oledProtectionMode == OLEDProtectionMode.MINIMAL) {
                TvHorizontalSongCard(
                    song = mediaController?.currentMediaItem ?: MediaItem.EMPTY,
                    modifier = Modifier
                        .focusable(false)
                        .graphicsLayer {
                            alpha = 0.75f
                        },
                    showTrackNumber = false,
                    onClick = { },
                    onLongClick = { }
                )
            }

            AnimatedVisibility(
                visible = metadata?.mediaType != MediaMetadata.MEDIA_TYPE_RADIO_STATION && lyrics != null && oledProtectionMode != OLEDProtectionMode.MINIMAL,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(
                        if (oledProtectionMode == OLEDProtectionMode.LYRICS_ONLY) 0.5f
                        else 1f
                    )
            ) {
                Box(
                    modifier = Modifier
                        .focusable(false)
                        .focusProperties {
                            canFocus = false
                        }
                ) {
                    LyricsView(
                        iconTextColor,
                        true,
                        mediaController,
                        PaddingValues(24.dp),
                        onRefreshLyrics
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(
                animationSpec = tween(durationMillis = 300)
            ) + slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            ) + scaleIn(
                initialScale = 0.8f,
                transformOrigin = TransformOrigin(0.5f, 1f),
            ),
            exit = fadeOut(
                animationSpec = tween(durationMillis = 300)
            ) + slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            ) + scaleOut(
                targetScale = 0.8f,
                transformOrigin = TransformOrigin(0.5f, 1f)
            ),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .align(Alignment.BottomCenter)
                .focusGroup()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .focusGroup(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusGroup()
                        .onKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyDown) {
                                if (controlsVisible) {
                                    if (keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP || keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BACK) {
                                        controlsVisible = false
                                        return@onKeyEvent true
                                    }
                                    interactionFlow.tryEmit(Unit)
                                }
                            }
                            false
                        },
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isFavorite = metadata?.favorite == true

                    IconButton(
                        onClick = {
                            mediaController?.sendCustomCommand(
                                if (isFavorite) FavoriteCommands.unfavorite
                                else FavoriteCommands.favorite,
                                Bundle.EMPTY
                            )
                        },
                        modifier = Modifier
                            .size(IconButtonDefaults.SmallButtonSize)
                            .focusProperties {
                                up = FocusRequester.Cancel
                            },
                        border = if (isFavorite) IconButtonDefaults.border()
                        else OutlinedIconButtonDefaults.border(),
                        colors = if (isFavorite) IconButtonDefaults.colors()
                        else OutlinedIconButtonDefaults.colors(),
                        scale = if (isFavorite) IconButtonDefaults.scale()
                        else OutlinedIconButtonDefaults.scale()
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(
                                if (isFavorite) R.drawable.round_favorite_24
                                else R.drawable.round_favorite_border_24
                            ),
                            contentDescription = stringResource(
                                if (isFavorite) R.string.action_remove_from_favorites
                                else R.string.action_add_to_favorites
                            ),
                            modifier = Modifier.size(IconButtonDefaults.SmallIconSize)
                        )
                    }

                    ChoraMediaLibraryService.getInstance()?.player?.let {
                        ShuffleButton(
                            it,
                            Modifier
                                .size(IconButtonDefaults.SmallButtonSize)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                }
                        )

                        PreviousSongButton(
                            it,
                            Modifier
                                .size(IconButtonDefaults.MediumButtonSize)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                }
                        )

                        PlayPauseButton(
                            it,
                            Modifier
                                .size(IconButtonDefaults.LargeButtonSize)
                                .requestFocusOnFirstGainingVisibility()
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                }
                        )

                        NextSongButton(
                            it,
                            Modifier
                                .size(IconButtonDefaults.MediumButtonSize)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                }
                        )

                        RepeatButton(
                            it,
                            Modifier
                                .size(IconButtonDefaults.SmallButtonSize)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                }
                        )
                    }

                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier
                            .size(IconButtonDefaults.SmallButtonSize)
                            .focusRequester(menuButtonFocusRequester)
                            .focusProperties {
                                up = FocusRequester.Cancel
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.tv_menu_more_options),
                            modifier = Modifier.size(IconButtonDefaults.SmallIconSize)
                        )
                    }
                }

                if (metadata?.mediaType != MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                    PlaybackProgressSlider(iconTextColor, mediaController)
            }
        }

        if (showMenu) {
            TvNowPlayingMenu(
                onDismiss = {
                    showMenu = false
                    restoreFocusToMenuButton = true
                },
                onGoToArtist = {
                    showMenu = false
                    onOpenArtist()
                },
                onGoToAlbum = {
                    showMenu = false
                    onOpenAlbum()
                },
                onShowQueue = {
                    showMenu = false
                    showQueueDialog = true
                }
            )
        }

        if (showQueueDialog) {
            val queuePlayer = ChoraMediaLibraryService.getInstance()?.player
            val queue = remember(showQueueDialog) {
                queuePlayer?.let { p -> List(p.mediaItemCount) { p.getMediaItemAt(it) } } ?: emptyList()
            }

            TvQueueDialog(
                player = queuePlayer,
                queue = queue,
                onDismiss = {
                    showQueueDialog = false
                    restoreFocusToMenuButton = true
                }
            )
        }
    }
}

@Composable
private fun TvNowPlayingMenu(
    onDismiss: () -> Unit,
    onGoToArtist: () -> Unit,
    onGoToAlbum: () -> Unit,
    onShowQueue: () -> Unit
) {
    val firstItemFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        firstItemFocusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(48.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 280.dp, max = 360.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .padding(vertical = 8.dp)
                    .focusGroup()
                    .focusRestorer()
            ) {
                ListItem(
                    selected = false,
                    onClick = { onGoToArtist() },
                    modifier = Modifier.focusRequester(firstItemFocusRequester),
                    headlineContent = { Text(stringResource(R.string.tv_menu_go_to_artist)) }
                )

                ListItem(
                    selected = false,
                    onClick = { onGoToAlbum() },
                    headlineContent = { Text(stringResource(R.string.tv_menu_go_to_album)) }
                )

                ListItem(
                    selected = false,
                    onClick = { onShowQueue() },
                    headlineContent = { Text(stringResource(R.string.tv_menu_show_queue)) }
                )
            }
        }
    }
}

private enum class QueueEditAction { MOVE_UP, MOVE_DOWN, REMOVE }

/**
 * Where the D-Pad focus has to land after the queue changes: a whole row ([action] == null) or
 * one of the inline edit buttons of that row.
 */
private data class QueueFocusTarget(
    val itemKey: String,
    val action: QueueEditAction? = null,
    val delayMs: Long = 150L
)

@Composable
private fun TvQueueDialog(
    player: Player?,
    queue: List<MediaItem>,
    onDismiss: () -> Unit
) {
    var queueItems by remember { mutableStateOf(queue) }
    var currentIndex by remember { mutableIntStateOf(player?.currentMediaItemIndex ?: 0) }
    var editingMediaId by remember { mutableStateOf<String?>(null) }

    var focusTarget by remember { mutableStateOf<QueueFocusTarget?>(null) }
    var focusSequence by remember { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }

    // A song can appear more than once in the queue, so rows are identified by mediaId plus its
    // occurrence: unique as a LazyColumn key and stable while items are reordered, which keeps
    // the focus on the row of the song that was just moved.
    val itemKeys = remember(queueItems) {
        val occurrences = mutableMapOf<String, Int>()
        queueItems.map { item ->
            val occurrence = occurrences.getOrDefault(item.mediaId, 0)
            occurrences[item.mediaId] = occurrence + 1
            "${item.mediaId}#$occurrence"
        }
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentIndex)

    fun focusOn(target: QueueFocusTarget) {
        focusTarget = target
        focusSequence += 1
    }

    LaunchedEffect(focusSequence) {
        val target = focusTarget ?: return@LaunchedEffect
        // The delay keeps the OK key-up of the long press from activating the button we are about
        // to focus, and gives the reorder a frame to be applied before moving the focus.
        delay(target.delayMs)
        runCatching { focusRequester.requestFocus() }
    }

    DisposableEffect(player) {
        fun refreshQueue() {
            currentIndex = player?.currentMediaItemIndex ?: 0
            queueItems = player?.let { p -> List(p.mediaItemCount) { p.getMediaItemAt(it) } } ?: emptyList()
        }

        refreshQueue()

        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                refreshQueue()
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                refreshQueue()
            }
        }

        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }

    LaunchedEffect(Unit) {
        itemKeys.getOrNull(currentIndex)?.let { key ->
            focusOn(QueueFocusTarget(key, delayMs = 150L))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 64.dp, vertical = 40.dp)
                .focusGroup()
                .focusRestorer()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.tv_queue_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(Modifier.weight(1f))

                if (editingMediaId != null) {
                    Button(
                        onClick = {
                            val editedMediaId = editingMediaId
                            editingMediaId = null

                            // Back to the row we were editing instead of leaving the focus on the
                            // header, which would break the D-Pad flow through the queue.
                            val editedRow = editedMediaId?.let { id -> queueItems.indexOfFirst { it.mediaId == id } } ?: -1
                            if (editedRow >= 0)
                                itemKeys.getOrNull(editedRow)?.let { key -> focusOn(QueueFocusTarget(key, delayMs = 150L)) }
                        }
                    ) {
                        Text(stringResource(R.string.action_done))
                    }

                    Spacer(Modifier.size(16.dp))
                }

                Button(onClick = onDismiss) {
                    Text(stringResource(R.string.action_close))
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = queueItems,
                    key = { index, _ -> itemKeys.getOrElse(index) { index.toString() } }
                ) { index, item ->
                    val metadata = item.mediaMetadata
                    val itemKey = itemKeys.getOrElse(index) { index.toString() }
                    val itemCount = queueItems.size
                    val isEditing = editingMediaId != null
                    val isFocusTargetRow = focusTarget?.itemKey == itemKey

                    // A ListItem is a single focusable node, so its trailing content can never be
                    // reached with the D-Pad. In edit mode the row is replaced by a plain Row whose
                    // buttons take the focus; a request to focus "the row" lands on its first usable
                    // button because the Row itself is not focusable.
                    val targetedAction = when {
                        !isFocusTargetRow -> null
                        !isEditing -> null
                        else -> focusTarget?.action ?: when {
                            index > 0 -> QueueEditAction.MOVE_UP
                            index < itemCount - 1 -> QueueEditAction.MOVE_DOWN
                            else -> QueueEditAction.REMOVE
                        }
                    }

                    if (isEditing) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .background(
                                    color = if (index == currentIndex) MaterialTheme.colorScheme.surfaceVariant
                                    else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = metadata.title?.toString().orEmpty(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = metadata.artist?.toString().orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            TvQueueItemEditActions(
                                modifier = Modifier.focusGroup(),
                                canMoveUp = index > 0,
                                canMoveDown = index < itemCount - 1,
                                moveUpModifier = if (targetedAction == QueueEditAction.MOVE_UP)
                                    Modifier.focusRequester(focusRequester)
                                else
                                    Modifier,
                                moveDownModifier = if (targetedAction == QueueEditAction.MOVE_DOWN)
                                    Modifier.focusRequester(focusRequester)
                                else
                                    Modifier,
                                removeModifier = if (targetedAction == QueueEditAction.REMOVE)
                                    Modifier.focusRequester(focusRequester)
                                else
                                    Modifier,
                                onMoveUp = {
                                    if (index > 0) {
                                        val newIndex = index - 1
                                        player?.moveMediaItem(index, newIndex)

                                        val nextAction = when {
                                            newIndex == 0 && itemCount > 1 -> QueueEditAction.MOVE_DOWN
                                            else -> QueueEditAction.MOVE_UP
                                        }
                                        focusOn(QueueFocusTarget(itemKey, nextAction, delayMs = 150L))
                                    }
                                },
                                onMoveDown = {
                                    if (index < itemCount - 1) {
                                        val newIndex = index + 1
                                        player?.moveMediaItem(index, newIndex)

                                        val nextAction = when {
                                            newIndex == itemCount - 1 && itemCount > 1 -> QueueEditAction.MOVE_UP
                                            else -> QueueEditAction.MOVE_DOWN
                                        }
                                        focusOn(QueueFocusTarget(itemKey, nextAction, delayMs = 150L))
                                    }
                                },
                                onRemove = {
                                    player?.removeMediaItem(index)
                                    editingMediaId = null

                                    // The buttons disappear with the edit mode, so hand the focus
                                    // back to the row that now occupies this position.
                                    val nextRow = (index + 1 until itemCount).firstOrNull() ?: (index - 1).coerceAtLeast(0)
                                    itemKeys.getOrNull(nextRow)?.let { key ->
                                        focusOn(QueueFocusTarget(key, delayMs = 150L))
                                    }
                                }
                            )
                        }
                    } else {
                        ListItem(
                            selected = index == currentIndex,
                            onClick = {
                                player?.seekTo(index, 0)
                            },
                            onLongClick = {
                                editingMediaId = item.mediaId

                                val action = when {
                                    index > 0 -> QueueEditAction.MOVE_UP
                                    index < itemCount - 1 -> QueueEditAction.MOVE_DOWN
                                    else -> null
                                }

                                focusOn(QueueFocusTarget(itemKey, action, delayMs = 400L))
                            },
                            modifier = if (isFocusTargetRow)
                                Modifier.focusRequester(focusRequester)
                            else
                                Modifier,
                            headlineContent = {
                                Text(
                                    text = metadata.title?.toString().orEmpty(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = metadata.artist?.toString().orEmpty(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvQueueItemEditActions(
    modifier: Modifier = Modifier,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    moveUpModifier: Modifier,
    moveDownModifier: Modifier,
    removeModifier: Modifier,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onMoveUp,
            modifier = moveUpModifier,
            enabled = canMoveUp
        ) {
            Icon(
                painter = painterResource(R.drawable.arrow_upward_24px),
                contentDescription = stringResource(R.string.tv_queue_move_up),
                modifier = Modifier.size(IconButtonDefaults.SmallIconSize)
            )
        }

        IconButton(
            onClick = onMoveDown,
            modifier = moveDownModifier,
            enabled = canMoveDown
        ) {
            Icon(
                painter = painterResource(R.drawable.arrow_downward_24px),
                contentDescription = stringResource(R.string.tv_queue_move_down),
                modifier = Modifier.size(IconButtonDefaults.SmallIconSize)
            )
        }

        IconButton(
            onClick = onRemove,
            modifier = removeModifier
        ) {
            Icon(
                painter = painterResource(R.drawable.rounded_playlist_remove_24),
                contentDescription = stringResource(R.string.tv_queue_remove),
                modifier = Modifier.size(IconButtonDefaults.SmallIconSize)
            )
        }
    }
}
