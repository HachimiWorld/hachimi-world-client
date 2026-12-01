package world.hachimi.app.ui.search.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.search_origin_artist_song_count
import hachimiworld.composeapp.generated.resources.search_origin_artists
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LocalContentColor
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.theme.PreviewTheme

/**
 * The origin artists a search matched, above the song results. Typing an artist's name
 * finds the person as well as the songs that mention them.
 *
 * @since 261201
 */
@Composable
fun OriginArtistSection(
    artists: List<OriginModule.ArtistBrief>,
    onClick: (OriginModule.ArtistBrief) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.search_origin_artists),
            style = MaterialTheme.typography.titleSmall,
            color = HachimiTheme.colorScheme.onSurfaceVariant,
        )
        artists.take(3).forEach { artist ->
            OriginArtistCard(
                artist = artist,
                onClick = { onClick(artist) },
            )
        }
    }
}

/** @since 261201 */
@Composable
fun OriginArtistCard(
    artist: OriginModule.ArtistBrief,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().height(72.dp),
        shape = RoundedCornerShape(16.dp),
        color = LocalContentColor.current.copy(alpha = 0.05f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OriginArtistAvatar(
                artist = artist,
                size = 48.dp,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = artist.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.search_origin_artist_song_count, artist.songCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalContentColor.current.copy(alpha = 0.6f),
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = LocalContentColor.current.copy(alpha = 0.5f),
            )
        }
    }
}

/** The artist's avatar, or the first character when none is available. @since 261201 */
@Composable
fun OriginArtistAvatar(
    artist: OriginModule.ArtistBrief,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = HachimiTheme.colorScheme.primary.copy(alpha = 0.16f),
    ) {
        if (artist.avatarUrl.isNullOrBlank()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = artist.displayName.take(1),
                    style = MaterialTheme.typography.titleMedium,
                    color = HachimiTheme.colorScheme.primary,
                )
            }
        } else {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .httpHeaders(CoilHeaders)
                    .data(artist.avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = artist.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        }
    }
}

@Preview
@Composable
private fun PreviewOriginArtistSection() {
    PreviewTheme(background = true) {
        Box(Modifier.padding(16.dp)) {
            OriginArtistSection(
                artists = listOf(
                    OriginModule.ArtistBrief(
                        id = 1,
                        displayName = "周杰伦",
                        canonicalName = "Jay Chou",
                        avatarUrl = null,
                        status = 1,
                        songCount = 12,
                    ),
                ),
                onClick = {},
            )
        }
    }
}
