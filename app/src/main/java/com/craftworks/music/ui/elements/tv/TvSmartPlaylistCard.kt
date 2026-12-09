package com.craftworks.music.ui.elements.tv

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Card
import androidx.tv.material3.StandardCardContainer
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.craftworks.music.R
import com.craftworks.music.ui.viewmodels.SmartPlaylist

@Composable
fun TvSmartPlaylistCard(
    playlist: SmartPlaylist,
    modifier: Modifier = Modifier,
    subtitleOverride: String? = null,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val subtitleText = subtitleOverride ?: playlist.resolvedSubtitle(context)
    val titleText = playlist.resolvedTitle(context)

    StandardCardContainer(
        modifier = modifier.width(128.dp),
        imageCard = {
            Card(
                onClick = onClick,
                interactionSource = it,
                content = {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(playlist.coverUrl)
                            .diskCacheKey(playlist.coverUrl)
                            .memoryCacheKey(playlist.coverUrl)
                            .crossfade(true)
                            .build(),
                        fallback = painterResource(R.drawable.placeholder),
                        contentDescription = titleText,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                    )
                }
            )
        },
        title = {
            Text(
                text = titleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp)
            )
        },
        subtitle = {
            Text(
                text = subtitleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}
