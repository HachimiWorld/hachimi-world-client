package world.hachimi.app.ui.search.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_badge_artist
import hachimiworld.composeapp.generated.resources.origin_song_count
import hachimiworld.composeapp.generated.resources.search_origin_artist_open
import hachimiworld.composeapp.generated.resources.search_origin_artists
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.origin.components.OriginArtistAvatar
import world.hachimi.app.ui.origin.components.OriginPill
import world.hachimi.app.ui.origin.components.OriginSectionHeading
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OriginSectionHeading(stringResource(Res.string.search_origin_artists))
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
    val shape = RoundedCornerShape(20.dp)
    val scheme = HachimiTheme.colorScheme
    val subtitle = buildList {
        if (artist.canonicalName.isNotBlank() && artist.canonicalName != artist.displayName) {
            add(artist.canonicalName)
        }
        add(stringResource(Res.string.origin_song_count, artist.songCount))
    }.joinToString(" · ")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surface)
            .border(1.dp, scheme.outline, shape)
            .drawBehind {
                drawRect(
                    Brush.horizontalGradient(
                        listOf(
                            scheme.primary.copy(alpha = 0.16f),
                            Color.Transparent,
                            scheme.secondary.copy(alpha = 0.08f),
                        )
                    )
                )
            }
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OriginArtistAvatar(
                artist = artist,
                size = 58.dp,
                glyphStyle = MaterialTheme.typography.titleLarge,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = artist.displayName,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    OriginPill(
                        text = stringResource(Res.string.origin_badge_artist),
                        background = scheme.primaryContainer,
                        contentColor = scheme.primary,
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.search_origin_artist_open),
                    fontSize = 11.sp,
                    color = scheme.primary,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = scheme.primary,
                )
            }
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
