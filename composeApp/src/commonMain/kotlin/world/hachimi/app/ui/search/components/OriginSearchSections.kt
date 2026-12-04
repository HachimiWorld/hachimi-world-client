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
import hachimiworld.composeapp.generated.resources.search_origin_works
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.origin.components.OriginArtistAvatar
import world.hachimi.app.ui.origin.components.OriginWorkDisc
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
    OriginCardSection(
        title = stringResource(Res.string.search_origin_artists),
        items = artists,
        modifier = modifier,
    ) { artist, cardModifier ->
        OriginArtistCard(artist = artist, onClick = { onClick(artist) }, modifier = cardModifier)
    }
}

/**
 * The origin works a search matched, in the same card rhythm as [OriginArtistSection].
 *
 * @since 261204
 */
@Composable
fun OriginWorkSection(
    works: List<OriginModule.WorkBrief>,
    onClick: (OriginModule.WorkBrief) -> Unit,
    modifier: Modifier = Modifier,
) {
    OriginCardSection(
        title = stringResource(Res.string.search_origin_works),
        items = works,
        modifier = modifier,
    ) { work, cardModifier ->
        OriginWorkCard(work = work, onClick = { onClick(work) }, modifier = cardModifier)
    }
}

@Composable
private fun <T> OriginCardSection(
    title: String,
    items: List<T>,
    modifier: Modifier = Modifier,
    card: @Composable (T, Modifier) -> Unit,
) {
    val shown = items.take(3)
    if (shown.isEmpty()) return

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OriginSearchSectionLabel(title)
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
                        rowItems.forEach { item -> card(item, Modifier.weight(1f)) }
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
    val subtitle = buildList {
        val canonical = artist.canonicalName.trim()
        if (canonical.isNotEmpty() && !canonical.equals(artist.displayName.trim(), ignoreCase = true)) {
            add(canonical)
        }
        add(pluralStringResource(Res.plurals.origin_song_count, artist.songCount.toInt(), artist.songCount))
    }.joinToString(" · ")

    OriginResultCard(
        title = artist.displayName,
        subtitle = subtitle,
        onClick = onClick,
        modifier = modifier,
    ) {
        OriginArtistAvatar(artist = artist, size = 52.dp)
    }
}

/**
 * An origin work in search results: the vinyl disc, its title, then artists, year and how many
 * derivatives use it.
 *
 * @since 261204
 */
@Composable
fun OriginWorkCard(
    work: OriginModule.WorkBrief,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subtitle = buildList {
        if (work.artists.isNotEmpty()) add(work.artists.joinToString("、") { it.displayName })
        work.releaseYear?.let { add(it.toString()) }
        add(pluralStringResource(Res.plurals.origin_song_count, work.songCount.toInt(), work.songCount))
    }.joinToString(" · ")

    OriginResultCard(
        title = work.displayTitle,
        subtitle = subtitle,
        onClick = onClick,
        modifier = modifier,
    ) {
        OriginWorkDisc(size = 52.dp)
    }
}

@Composable
private fun OriginResultCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit,
) {
    val scheme = HachimiTheme.colorScheme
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
            leading()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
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

private val PreviewWork = OriginModule.WorkBrief(
    id = 1,
    displayTitle = "千本桜",
    canonicalTitle = "千本桜",
    releaseYear = 2011,
    referenceUrl = null,
    artists = listOf(
        OriginModule.ArtistBrief(id = 2, displayName = "黒うさP", canonicalName = "黒うさP", avatarUrl = null, status = 1, songCount = 3),
    ),
    status = 1,
    songCount = 3,
)

@Preview(widthDp = 840, name = "Search Origin Work · Dark")
@Composable
private fun PreviewOriginWorkSectionDark() {
    PreviewTheme(darkTheme = true, background = true) {
        Box(Modifier.padding(24.dp)) {
            OriginWorkSection(works = listOf(PreviewWork), onClick = {})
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
