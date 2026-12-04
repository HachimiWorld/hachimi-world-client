package world.hachimi.app.ui.search.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_badge_artist
import hachimiworld.composeapp.generated.resources.origin_badge_work
import hachimiworld.composeapp.generated.resources.origin_song_count
import hachimiworld.composeapp.generated.resources.origin_work_release_year
import hachimiworld.composeapp.generated.resources.search_origin_library
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.model.OriginHit
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.origin.components.OriginArtistAvatar
import world.hachimi.app.ui.origin.components.OriginPlayAllPill
import world.hachimi.app.ui.origin.components.OriginWorkDisc
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveListSpacing

/**
 * Quiet label over a search result group (for example, matched origin entries above songs).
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
 * The origin entries a search matched. The entry the query names exactly, if any, gets a large
 * card with Play All; the others share one row of compact cards, works first. On a wide page the
 * compact cards stack beside the large one instead of leaving its right side empty.
 *
 * @since 261204
 */
@Composable
fun OriginSearchBlock(
    top: OriginHit?,
    others: List<OriginHit>,
    onOpen: (OriginHit) -> Unit,
    onPlay: (OriginHit) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (top == null && others.isEmpty()) return
    val spacing = AdaptiveListSpacing

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OriginSearchSectionLabel(stringResource(Res.string.search_origin_library))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = maxWidth
            val besideTop = top != null && others.isNotEmpty() && width >= SideBySideMinWidth
            if (besideTop) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    OriginTopHitCard(
                        hit = top,
                        onOpen = { onOpen(top) },
                        onPlay = { onPlay(top) },
                        modifier = Modifier.weight(1.2f).fillMaxHeight(),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        others.take(3).forEach { hit ->
                            OriginHitCard(hit = hit, onClick = { onOpen(hit) })
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (top != null) {
                        OriginTopHitCard(
                            hit = top,
                            onOpen = { onOpen(top) },
                            onPlay = { onPlay(top) },
                            modifier = Modifier.widthIn(max = TopCardMaxWidth),
                        )
                    }
                    OriginHitGrid(
                        hits = others.take(if (top != null) 3 else 6),
                        maxWidth = width,
                        spacing = spacing,
                        onOpen = onOpen,
                    )
                }
            }
        }
    }
}

@Composable
private fun OriginHitGrid(
    hits: List<OriginHit>,
    maxWidth: Dp,
    spacing: Dp,
    onOpen: (OriginHit) -> Unit,
) {
    if (hits.isEmpty()) return
    val columns = ((maxWidth + spacing) / (CompactCardMinWidth + spacing)).toInt().coerceIn(1, 3)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        hits.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
            ) {
                rowItems.forEach { hit ->
                    OriginHitCard(hit = hit, onClick = { onOpen(hit) }, modifier = Modifier.weight(1f))
                }
                repeat(columns - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * The entry the query names, set like a small version of its page header: the record or medallion
 * large, a quiet eyebrow, the title, and Play All when anything derives from it.
 */
@Composable
private fun OriginTopHitCard(
    hit: OriginHit,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = HachimiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val songCount = hit.songCount
    val eyebrow = when (hit) {
        is OriginHit.Work -> buildList {
            add(stringResource(Res.string.origin_badge_work))
            hit.work.releaseYear?.let { add(stringResource(Res.string.origin_work_release_year, it)) }
        }.joinToString(" · ")
        is OriginHit.Artist -> stringResource(Res.string.origin_badge_artist)
    }
    val meta = buildList {
        when (hit) {
            is OriginHit.Work -> if (hit.work.artists.isNotEmpty()) add(hit.work.artists.joinToString("、") { it.displayName })
            is OriginHit.Artist -> hit.artist.canonicalName.trim()
                .takeIf { it.isNotEmpty() && !it.equals(hit.artist.displayName.trim(), ignoreCase = true) }
                ?.let(::add)
        }
        if (songCount > 0) add(pluralStringResource(Res.plurals.origin_song_count, songCount.toInt(), songCount))
    }.joinToString(" · ")
    val glow = scheme.onSurface.copy(alpha = 0.07f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .drawBehind {
                    // A soft pool of light behind the record, as if it sat under a lamp.
                    val center = Offset(20.dp.toPx() + TopArtSize.toPx() / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glow, glow.copy(alpha = 0f)),
                            center = center,
                            radius = TopArtSize.toPx() * 1.3f,
                        ),
                        radius = TopArtSize.toPx() * 1.3f,
                        center = center,
                    )
                }
                .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onOpen)
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            when (hit) {
                is OriginHit.Work -> OriginWorkDisc(size = TopArtSize, elevated = true, spinning = hovered)
                is OriginHit.Artist -> OriginArtistAvatar(artist = hit.artist, size = TopArtSize, elevated = true)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = eyebrow,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface.copy(alpha = 0.52f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = hit.title,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = scheme.onSurface.copy(alpha = 0.58f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (songCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    OriginPlayAllPill(onClick = onPlay)
                }
            }
        }
    }
}

/**
 * Compact origin card matching [SearchSongItem]'s material and rhythm. The record turns while the
 * pointer rests on a work's card.
 *
 * @since 261204
 */
@Composable
fun OriginHitCard(
    hit: OriginHit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = HachimiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val songCount = hit.songCount
    val subtitle = buildList {
        when (hit) {
            is OriginHit.Work -> {
                if (hit.work.artists.isNotEmpty()) add(hit.work.artists.joinToString("、") { it.displayName })
                hit.work.releaseYear?.let { add(it.toString()) }
            }
            is OriginHit.Artist -> hit.artist.canonicalName.trim()
                .takeIf { it.isNotEmpty() && !it.equals(hit.artist.displayName.trim(), ignoreCase = true) }
                ?.let(::add)
        }
        if (songCount > 0) add(pluralStringResource(Res.plurals.origin_song_count, songCount.toInt(), songCount))
    }.joinToString(" · ").ifEmpty {
        // A bare name alone reads like a broken card; say what the entry is instead.
        when (hit) {
            is OriginHit.Work -> stringResource(Res.string.origin_badge_work)
            is OriginHit.Artist -> stringResource(Res.string.origin_badge_artist)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (hit) {
                is OriginHit.Work -> OriginWorkDisc(size = CompactArtSize, spinning = hovered)
                is OriginHit.Artist -> OriginArtistAvatar(artist = hit.artist, size = CompactArtSize)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = hit.title,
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
                tint = scheme.onSurface.copy(alpha = if (hovered) 0.72f else 0.42f),
            )
        }
    }
}

private val OriginHit.title: String
    get() = when (this) {
        is OriginHit.Work -> work.displayTitle
        is OriginHit.Artist -> artist.displayName
    }

private val OriginHit.songCount: Long
    get() = when (this) {
        is OriginHit.Work -> work.songCount
        is OriginHit.Artist -> artist.songCount
    }

private val TopArtSize = 112.dp
private val CompactArtSize = 52.dp
private val CompactCardMinWidth = 320.dp
private val TopCardMaxWidth = 720.dp
private val SideBySideMinWidth = 760.dp

private val PreviewArtists = listOf(
    OriginModule.ArtistBrief(id = 2, displayName = "黒うさP", canonicalName = "黒うさP", avatarUrl = null, status = 1, songCount = 4),
    OriginModule.ArtistBrief(id = 3, displayName = "初音ミク", canonicalName = "初音ミク", avatarUrl = null, status = 1, songCount = 4),
)

private val PreviewWork = OriginModule.WorkBrief(
    id = 1,
    displayTitle = "千本樱",
    canonicalTitle = "千本桜",
    releaseYear = 2011,
    referenceUrl = null,
    artists = PreviewArtists,
    status = 1,
    songCount = 4,
)

@Preview(widthDp = 1000, name = "Search Origin Block · Top + others · Dark")
@Composable
private fun PreviewOriginSearchBlockWide() {
    PreviewTheme(darkTheme = true, background = true) {
        Box(Modifier.padding(24.dp)) {
            OriginSearchBlock(
                top = OriginHit.Work(PreviewWork),
                others = PreviewArtists.map { OriginHit.Artist(it) },
                onOpen = {},
                onPlay = {},
            )
        }
    }
}

@Preview(widthDp = 360, name = "Search Origin Block · Compact · Light")
@Composable
private fun PreviewOriginSearchBlockCompact() {
    PreviewTheme(darkTheme = false, background = true) {
        Box(Modifier.padding(16.dp)) {
            OriginSearchBlock(
                top = null,
                others = listOf(OriginHit.Work(PreviewWork.copy(songCount = 0))) + PreviewArtists.map { OriginHit.Artist(it) },
                onOpen = {},
                onPlay = {},
            )
        }
    }
}
