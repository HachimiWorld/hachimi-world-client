package world.hachimi.app.ui.search.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_song_count
import hachimiworld.composeapp.generated.resources.search_origin_artists
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.origin.components.OriginArtistAvatar
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveListSpacing

/**
 * Quiet label over a search result group (for example, matched origin artists above songs).
 *
 * @since 261201
 */
@Composable
fun OriginSearchSectionLabel(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        modifier = modifier,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        color = HachimiTheme.colorScheme.onSurface.copy(alpha = 0.56f),
    )
}

/**
 * The origin artists a search matched, laid out to match the adaptive card rhythm of the search
 * grid so a single match sits poised rather than stretching across an empty wide row.
 *
 * @since 261201
 */
@Composable
fun OriginArtistSection(
    artists: List<OriginModule.ArtistBrief>,
    onClick: (OriginModule.ArtistBrief) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown = artists.take(3)
    if (shown.isEmpty()) return

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OriginSearchSectionLabel(stringResource(Res.string.search_origin_artists))
        val spacing = AdaptiveListSpacing
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = ((maxWidth + spacing) / (320.dp + spacing)).toInt().coerceAtLeast(1)
            val rows = shown.chunked(columns)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                    ) {
                        rowItems.forEach { artist ->
                            OriginArtistCard(
                                artist = artist,
                                onClick = { onClick(artist) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Borderless frosted artist card matching [SearchSongItem]'s material and rhythm, without
 * wireframe borders or translucent orange badges.
 *
 * @since 261201
 */
@Composable
fun OriginArtistCard(
    artist: OriginModule.ArtistBrief,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = HachimiTheme.colorScheme
    val subtitle = buildList {
        val canonical = artist.canonicalName.trim()
        if (canonical.isNotEmpty() && !canonical.equals(artist.displayName.trim(), ignoreCase = true)) {
            add(canonical)
        }
        add(pluralStringResource(Res.plurals.origin_song_count, artist.songCount.toInt(), artist.songCount))
    }.joinToString(" · ")

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OriginArtistAvatar(
                artist = artist,
                size = 52.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = artist.displayName,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = scheme.onSurface.copy(alpha = 0.58f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = scheme.onSurface.copy(alpha = 0.42f),
            )
        }
    }
}

@Preview(widthDp = 840, name = "Search Origin Artist · Dark")
@Composable
private fun PreviewOriginArtistSectionDark() {
    PreviewTheme(darkTheme = true, background = true) {
        Box(Modifier.padding(24.dp)) {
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

@Preview(widthDp = 360, name = "Search Origin Artist · Light")
@Composable
private fun PreviewOriginArtistSectionLight() {
    PreviewTheme(darkTheme = false, background = true) {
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
