package world.hachimi.app.ui.origin.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_badge_artist
import hachimiworld.composeapp.generated.resources.origin_badge_work
import hachimiworld.composeapp.generated.resources.origin_load_more
import hachimiworld.composeapp.generated.resources.origin_song_count
import hachimiworld.composeapp.generated.resources.origin_work_count
import hachimiworld.composeapp.generated.resources.origin_work_open_link
import hachimiworld.composeapp.generated.resources.origin_work_release_year
import hachimiworld.composeapp.generated.resources.player_play_all
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.ui.LocalWindowSize
import world.hachimi.app.ui.component.headingListPadding
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.design.components.placeholder
import world.hachimi.app.ui.home.components.SongCardSkeleton
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveListSpacing
import world.hachimi.app.ui.util.WindowSize
import world.hachimi.app.ui.util.calculateGridColumns
import world.hachimi.app.ui.util.contentPaddingForMaxWidth

/** A quiet hairline divider matching the app's editorial layout rhythm. @since 261201 */
@Composable
fun OriginHairline(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(HachimiTheme.colorScheme.outline)
    )
}

/** A clean editorial section heading with an optional tabular count. @since 261201 */
@Composable
fun OriginSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    count: String? = null,
) {
    val scheme = HachimiTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
        )
        if (!count.isNullOrBlank()) {
            Text(
                text = count,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = scheme.onSurface.copy(alpha = 0.50f),
            )
        }
    }
}

/**
 * High-contrast monochrome primary pill matching the player's [world.hachimi.app.ui.component.Chip]
 * aesthetic: solid `onSurface` fill with `onSurfaceReverse` label and a gentle floating shadow.
 *
 * @since 261201
 */
@Composable
fun OriginPlayAllPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = HachimiTheme.colorScheme
    Row(
        modifier = modifier
            .height(34.dp)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.16f),
                spotColor = Color.Black.copy(alpha = 0.20f),
            )
            .clip(CircleShape)
            .background(scheme.onSurface)
            .clickable(onClick = onClick)
            .padding(start = 11.dp, end = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
            tint = scheme.onSurfaceReverse,
        )
        Text(
            text = stringResource(Res.string.player_play_all),
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurfaceReverse,
            maxLines = 1,
        )
    }
}

/**
 * Borderless frosted secondary pill matching the player's metadata chips, without wireframe
 * borders or translucent orange tinting.
 *
 * @since 261201
 */
@Composable
private fun OriginFrostPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = HachimiTheme.colorScheme
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(scheme.onSurface.copy(alpha = 0.085f))
            .clickable(onClick = onClick)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/**
 * Open editorial header for an origin artist: sculpted portrait, quiet eyebrow, crisp display
 * name, optional canonical name when it differs from the localised display name, counts, and a
 * monochrome player-style Play All action.
 *
 * @since 261201
 */
@Composable
fun OriginArtistHeader(
    artist: OriginModule.ArtistBrief,
    canonicalSubtitle: String?,
    workCount: Int?,
    hasSongs: Boolean,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val compact = LocalWindowSize.current.width < WindowSize.COMPACT
    val scheme = HachimiTheme.colorScheme
    val eyebrow = stringResource(Res.string.origin_badge_artist)
    val statsLine = buildList {
        add(pluralStringResource(Res.plurals.origin_song_count, artist.songCount.toInt(), artist.songCount))
        if (workCount != null) add(pluralStringResource(Res.plurals.origin_work_count, workCount, workCount))
    }.joinToString(" · ")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 16.dp),
    ) {
        if (compact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OriginArtistAvatar(artist = artist, size = 80.dp, elevated = true)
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
                        text = artist.displayName,
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!canonicalSubtitle.isNullOrBlank()) {
                        Text(
                            text = canonicalSubtitle,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = scheme.onSurface.copy(alpha = 0.56f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = statsLine,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = scheme.onSurface.copy(alpha = 0.60f),
                )
                if (hasSongs) {
                    OriginPlayAllPill(onClick = onPlayAll)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                OriginArtistAvatar(artist = artist, size = 104.dp, elevated = true)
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
                    )
                    Text(
                        text = artist.displayName,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val metaLine = buildList {
                        if (!canonicalSubtitle.isNullOrBlank()) add(canonicalSubtitle)
                        add(statsLine)
                    }.joinToString("  ·  ")
                    Text(
                        text = metaLine,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = scheme.onSurface.copy(alpha = 0.58f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (hasSongs) {
                        Spacer(Modifier.height(4.dp))
                        OriginPlayAllPill(onClick = onPlayAll)
                    }
                }
            }
        }
        OriginHairline()
    }
}

/**
 * Open editorial header for an original work: obsidian vinyl pressing, quiet release eyebrow,
 * display title, optional canonical title when it differs from the localised display title, and
 * a player-grade monochrome action row with Play All, clickable artist chips, and source link.
 *
 * @since 261201
 */
@Composable
fun OriginWorkHeader(
    work: OriginModule.WorkBrief,
    canonicalSubtitle: String?,
    hasSongs: Boolean,
    onArtistClick: (Long) -> Unit,
    onOpenLink: (String) -> Unit,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val compact = LocalWindowSize.current.width < WindowSize.COMPACT
    val scheme = HachimiTheme.colorScheme
    val eyebrow = buildList {
        add(stringResource(Res.string.origin_badge_work))
        work.releaseYear?.let { add(stringResource(Res.string.origin_work_release_year, it)) }
    }.joinToString(" · ")

    val actionsRow: @Composable () -> Unit = {
        val referenceUrl = work.referenceUrl?.takeIf { it.isNotBlank() }
        if (hasSongs || work.artists.isNotEmpty() || referenceUrl != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hasSongs) {
                    OriginPlayAllPill(onClick = onPlayAll)
                }
                work.artists.forEach { artist ->
                    OriginArtistChip(
                        artist = artist,
                        onClick = { onArtistClick(artist.id) },
                    )
                }
                if (referenceUrl != null) {
                    OriginExternalLinkChip(
                        label = stringResource(Res.string.origin_work_open_link),
                        onClick = { onOpenLink(referenceUrl) },
                    )
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 16.dp),
    ) {
        if (compact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OriginWorkDisc(size = 84.dp, elevated = true)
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
                    )
                    Text(
                        text = work.displayTitle,
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!canonicalSubtitle.isNullOrBlank()) {
                        Text(
                            text = canonicalSubtitle,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = scheme.onSurface.copy(alpha = 0.56f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            actionsRow()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(26.dp),
            ) {
                OriginWorkDisc(size = 116.dp, elevated = true)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = eyebrow,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface.copy(alpha = 0.52f),
                    )
                    Text(
                        text = work.displayTitle,
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!canonicalSubtitle.isNullOrBlank()) {
                        Text(
                            text = canonicalSubtitle,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = scheme.onSurface.copy(alpha = 0.58f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    actionsRow()
                }
            }
        }
        OriginHairline()
    }
}

@Composable
private fun OriginArtistChip(
    artist: OriginModule.ArtistBrief,
    onClick: () -> Unit,
) {
    val scheme = HachimiTheme.colorScheme
    OriginFrostPill(
        onClick = onClick,
        contentPadding = PaddingValues(start = 5.dp, end = 10.dp),
    ) {
        OriginArtistAvatar(artist = artist, size = 24.dp)
        Text(
            text = artist.displayName,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = scheme.onSurface.copy(alpha = 0.50f),
        )
    }
}

@Composable
private fun OriginExternalLinkChip(
    label: String,
    onClick: () -> Unit,
) {
    val scheme = HachimiTheme.colorScheme
    OriginFrostPill(
        onClick = onClick,
        contentPadding = PaddingValues(start = 13.dp, end = 10.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurface.copy(alpha = 0.85f),
            maxLines = 1,
        )
        Icon(
            imageVector = Icons.Filled.ArrowOutward,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = scheme.onSurface.copy(alpha = 0.55f),
        )
    }
}

/**
 * Responsive multi-column discography catalog for an artist's original works. Borderless frosted
 * surface cards match [world.hachimi.app.ui.search.components.SearchSongItem] and
 * [world.hachimi.app.ui.home.components.SongCard].
 *
 * @since 261201
 */
@Composable
fun OriginWorkCatalogGrid(
    works: List<OriginModule.WorkBrief>,
    onWorkClick: (OriginModule.WorkBrief) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 820.dp -> 3
            maxWidth >= 520.dp -> 2
            else -> 1
        }
        val gap = 12.dp
        val rows = works.chunked(columns)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    rowItems.forEach { work ->
                        OriginWorkCatalogCard(
                            work = work,
                            onClick = { onWorkClick(work) },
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

/** A crisp borderless horizontal catalog card for an original work. @since 261201 */
@Composable
fun OriginWorkCatalogCard(
    work: OriginModule.WorkBrief,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = HachimiTheme.colorScheme
    val meta = buildList {
        work.releaseYear?.let { add(stringResource(Res.string.origin_work_release_year, it)) }
        add(pluralStringResource(Res.plurals.origin_song_count, work.songCount.toInt(), work.songCount))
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
            OriginWorkDisc(size = 44.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = work.displayTitle,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = meta,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = scheme.onSurface.copy(alpha = 0.56f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = scheme.onSurface.copy(alpha = 0.40f),
            )
        }
    }
}

/** A quiet borderless empty-state card used when one of a detail page's sections is empty. @since 261201 */
@Composable
fun OriginEmptyHint(
    text: String,
    modifier: Modifier = Modifier,
) {
    val scheme = HachimiTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            OriginWorkDisc(size = 32.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                text = text,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = scheme.onSurface.copy(alpha = 0.58f),
                textAlign = TextAlign.Start,
            )
        }
    }
}

/** The footer of a cursor list: a spinner while the next page loads, then a load-more button. @since 261201 */
@Composable
fun OriginLoadMoreRow(
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
        } else {
            TextButton(onClick = onClick) {
                Text(stringResource(Res.string.origin_load_more))
            }
        }
    }
}

/** Skeleton stand-in for [OriginArtistScreen] and [OriginWorkScreen] while detail loads. @since 261201 */
@Composable
fun OriginDetailSkeleton(
    modifier: Modifier = Modifier,
) {
    val compact = LocalWindowSize.current.width < WindowSize.COMPACT
    BoxWithConstraints(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            modifier = Modifier.fillMaxSize(),
            columns = calculateGridColumns(maxWidth),
            contentPadding = contentPaddingForMaxWidth(headingListPadding(headingInPage = true), maxWidth),
            horizontalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
            verticalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
            userScrollEnabled = false,
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(if (compact) 16.dp else 22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 16.dp else 26.dp),
                    ) {
                        val emblemSize = if (compact) 80.dp else 116.dp
                        Box(Modifier.size(emblemSize).placeholder(true, CircleShape))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(Modifier.size(120.dp, 12.dp).placeholder(true))
                            Box(Modifier.fillMaxWidth(0.38f).height(28.dp).placeholder(true))
                            Box(Modifier.fillMaxWidth(0.28f).height(14.dp).placeholder(true))
                            Box(Modifier.size(96.dp, 34.dp).placeholder(true, CircleShape))
                        }
                    }
                    OriginHairline()
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.size(110.dp, 18.dp).placeholder(true))
            }
            items(6, contentType = { "song_skeleton" }) {
                SongCardSkeleton(Modifier.fillMaxWidth())
            }
        }
    }
}

private fun sampleWork() = OriginModule.WorkBrief(
    id = 1,
    displayTitle = "青花瓷",
    canonicalTitle = "青花瓷",
    releaseYear = 2007,
    referenceUrl = "https://musicbrainz.org/work/example",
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
    status = 1,
    songCount = 3,
)

@Preview(widthDp = 840, name = "Artist Header · Dark")
@Composable
private fun PreviewOriginArtistHeaderDark() {
    PreviewTheme(darkTheme = true, background = true) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            OriginArtistHeader(
                artist = sampleWork().artists.first(),
                canonicalSubtitle = null,
                workCount = 8,
                hasSongs = true,
                onPlayAll = {},
            )
            OriginSectionHeading("收录原曲", count = "3 首")
            OriginWorkCatalogGrid(
                works = listOf(
                    sampleWork(),
                    sampleWork().copy(id = 2, displayTitle = "晴天", releaseYear = 2003, songCount = 7),
                    sampleWork().copy(id = 3, displayTitle = "夜曲", releaseYear = 2005, songCount = 5),
                ),
                onWorkClick = {},
            )
        }
    }
}

@Preview(widthDp = 840, name = "Work Header · Light")
@Composable
private fun PreviewOriginWorkHeaderLight() {
    PreviewTheme(darkTheme = false, background = true) {
        Box(Modifier.padding(24.dp)) {
            OriginWorkHeader(
                work = sampleWork().copy(displayTitle = "千本樱", canonicalTitle = "千本桜"),
                canonicalSubtitle = "千本桜",
                hasSongs = true,
                onArtistClick = {},
                onOpenLink = {},
                onPlayAll = {},
            )
        }
    }
}
