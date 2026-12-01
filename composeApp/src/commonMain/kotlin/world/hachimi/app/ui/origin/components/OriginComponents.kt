package world.hachimi.app.ui.origin.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_artist_aliases
import hachimiworld.composeapp.generated.resources.origin_badge_artist
import hachimiworld.composeapp.generated.resources.origin_badge_work
import hachimiworld.composeapp.generated.resources.origin_count_items
import hachimiworld.composeapp.generated.resources.origin_load_more
import hachimiworld.composeapp.generated.resources.origin_song_count
import hachimiworld.composeapp.generated.resources.origin_stat_songs
import hachimiworld.composeapp.generated.resources.origin_stat_works
import hachimiworld.composeapp.generated.resources.origin_work_artists
import hachimiworld.composeapp.generated.resources.origin_work_open_link
import hachimiworld.composeapp.generated.resources.origin_work_release_year
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.ui.LocalWindowSize
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Card
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.LocalContentColor
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.WindowSize
import world.hachimi.app.util.formatCompactCount

/** A section heading with a short accent bar and an optional count. @since 261201 */
@Composable
fun OriginSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    count: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(18.dp)
                .background(HachimiTheme.colorScheme.primary, RoundedCornerShape(2.dp))
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = HachimiTheme.colorScheme.onSurface,
        )
        count?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A compact card for an original work in an artist's grid. @since 261201 */
@Composable
fun OriginWorkCard(
    work: OriginModule.WorkBrief,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.width(180.dp)) {
        Column(
            Modifier
                .clickable(onClick = onClick)
                .padding(8.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                OriginArtwork(
                    seed = work.canonicalTitle.ifBlank { work.displayTitle },
                    glyph = work.displayTitle.take(1),
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(12.dp),
                    glyphStyle = MaterialTheme.typography.headlineMedium,
                )
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.32f),
                    contentColor = Color.White,
                ) {
                    Text(
                        text = stringResource(Res.string.origin_badge_work),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = work.displayTitle,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (work.artists.isNotEmpty()) {
                Text(
                    text = work.artists.joinToString(" / ") { it.displayName },
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalContentColor.current.copy(alpha = 0.58f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = buildString {
                    work.releaseYear?.let {
                        append(it)
                        append(" · ")
                    }
                    append(stringResource(Res.string.origin_song_count, work.songCount))
                },
                style = MaterialTheme.typography.labelSmall,
                color = LocalContentColor.current.copy(alpha = 0.48f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The artist's portrait, aliases and how much of their music is on the site. @since 261201 */
@Composable
fun OriginArtistHeader(
    artist: OriginModule.ArtistBrief,
    aliases: List<String>,
    workCount: Int?,
    modifier: Modifier = Modifier,
) {
    val compact = LocalWindowSize.current.width < WindowSize.COMPACT
    val shape = RoundedCornerShape(24.dp)
    val scheme = HachimiTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surface)
            .border(1.dp, scheme.outline, shape)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(scheme.primary.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.88f, 0f),
                        radius = size.maxDimension * 0.95f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(scheme.secondary.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(0f, size.height),
                        radius = size.maxDimension * 0.75f,
                    )
                )
            }
            .padding(if (compact) 20.dp else 24.dp),
    ) {
        if (!compact) {
            Box(Modifier.matchParentSize()) {
                Text(
                    text = artist.displayName.take(1),
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp),
                    fontSize = 160.sp,
                    lineHeight = 160.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.06f),
                    maxLines = 1,
                )
            }
        }
        val info: @Composable () -> Unit = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = artist.displayName,
                        fontSize = if (compact) 26.sp else 30.sp,
                        lineHeight = if (compact) 32.sp else 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    OriginPill(
                        text = stringResource(Res.string.origin_badge_artist),
                        background = scheme.primaryContainer,
                        contentColor = scheme.primary,
                    )
                }
                if (aliases.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        aliases.take(4).forEach { alias ->
                            OriginPill(
                                text = alias,
                                background = scheme.onSurface.copy(alpha = 0.05f),
                                contentColor = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    OriginStat(
                        value = formatCompactCount(artist.songCount),
                        label = stringResource(Res.string.origin_stat_songs),
                    )
                    if (workCount != null) {
                        Box(
                            Modifier
                                .width(1.dp)
                                .height(28.dp)
                                .background(scheme.outline)
                        )
                        OriginStat(
                            value = formatCompactCount(workCount.toLong()),
                            label = stringResource(Res.string.origin_stat_works),
                        )
                    }
                }
            }
        }

        if (compact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RingedArtistAvatar(artist, 112.dp)
                info()
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                RingedArtistAvatar(artist, 128.dp)
                Box(Modifier.weight(1f)) { info() }
            }
        }
    }
}

/** The title, artists, aliases and reference link of an original work. @since 261201 */
@Composable
fun OriginWorkHeader(
    work: OriginModule.WorkBrief,
    aliases: List<String>,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val compact = LocalWindowSize.current.width < WindowSize.COMPACT
    val shape = RoundedCornerShape(24.dp)
    val scheme = HachimiTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surface)
            .border(1.dp, scheme.outline, shape)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(scheme.primary.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.82f, 0f),
                        radius = size.maxDimension * 0.9f,
                    )
                )
            }
            .padding(if (compact) 20.dp else 24.dp),
    ) {
        val artwork = @Composable { size: androidx.compose.ui.unit.Dp ->
            OriginArtwork(
                seed = work.canonicalTitle.ifBlank { work.displayTitle },
                glyph = work.displayTitle.take(1),
                modifier = Modifier.size(size).clip(RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                glyphStyle = MaterialTheme.typography.displaySmall,
            )
        }
        val info: @Composable () -> Unit = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OriginPill(
                        text = stringResource(Res.string.origin_badge_work),
                        background = scheme.primaryContainer,
                        contentColor = scheme.primary,
                    )
                    work.releaseYear?.let {
                        Text(
                            text = stringResource(Res.string.origin_work_release_year, it),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = work.displayTitle,
                    fontSize = if (compact) 26.sp else 30.sp,
                    lineHeight = if (compact) 32.sp else 36.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (work.artists.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.origin_work_artists) + ": " +
                            work.artists.joinToString(" / ") { it.displayName },
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
                if (aliases.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        aliases.take(4).forEach { alias ->
                            OriginPill(
                                text = alias,
                                background = scheme.onSurface.copy(alpha = 0.05f),
                                contentColor = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                OriginStat(
                    value = formatCompactCount(work.songCount),
                    label = stringResource(Res.string.origin_stat_songs),
                )
                work.referenceUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    TextButton(
                        onClick = { onOpenLink(url) },
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                    ) {
                        Text(stringResource(Res.string.origin_work_open_link))
                    }
                }
            }
        }

        if (compact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                artwork(128.dp)
                info()
            }
        } else {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                artwork(132.dp)
                Box(Modifier.weight(1f)) { info() }
            }
        }
    }
}

/** A centered hint used when one of a detail page's sections has nothing in it. @since 261201 */
@Composable
fun OriginEmptyHint(
    text: String,
    modifier: Modifier = Modifier,
) {
    val scheme = HachimiTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OriginArtwork(
                seed = text,
                glyph = "♪",
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                glyphStyle = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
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
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        } else {
            TextButton(onClick = onClick) {
                Text(stringResource(Res.string.origin_load_more))
            }
        }
    }
}

/** A small rounded label used for aliases and the page's badges. @since 261201 */
@Composable
fun OriginPill(
    text: String,
    background: Color,
    contentColor: Color,
) {
    Surface(
        shape = CircleShape,
        color = background,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A number and its caption, as in the artist header. @since 261201 */
@Composable
private fun OriginStat(
    value: String,
    label: String,
) {
    Column {
        Text(
            text = value,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = HachimiTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = HachimiTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RingedArtistAvatar(
    artist: OriginModule.ArtistBrief,
    size: androidx.compose.ui.unit.Dp,
) {
    val outline = HachimiTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    Box(
        modifier = Modifier
            .size(size)
            .border(
                width = 3.dp,
                brush = Brush.sweepGradient(
                    listOf(
                        HachimiTheme.colorScheme.primary,
                        HachimiTheme.colorScheme.secondary,
                        HachimiTheme.colorScheme.primary,
                    )
                ),
                shape = CircleShape,
            )
            .padding(4.dp),
    ) {
        OriginArtistAvatar(
            artist = artist,
            size = size - 8.dp,
            glyphStyle = MaterialTheme.typography.displaySmall,
        )
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(1.dp, outline, CircleShape)
        )
    }
}

private fun sampleWork() = OriginModule.WorkBrief(
    id = 1,
    displayTitle = "千本樱",
    canonicalTitle = "千本桜",
    releaseYear = 2011,
    referenceUrl = "https://www.nicovideo.jp/watch/sm15630734",
    artists = listOf(
        OriginModule.ArtistBrief(
            id = 1,
            displayName = "黒うさP",
            canonicalName = "Kurousa-P",
            avatarUrl = null,
            status = 1,
            songCount = 3,
        ),
    ),
    status = 1,
    songCount = 3,
)

@Preview
@Composable
private fun PreviewOriginWorkCard() {
    PreviewTheme(background = true) {
        Box(Modifier.padding(16.dp)) {
            OriginWorkCard(work = sampleWork(), onClick = {})
        }
    }
}

@Preview
@Composable
private fun PreviewOriginArtistHeader() {
    PreviewTheme(background = true) {
        Box(Modifier.padding(16.dp)) {
            OriginArtistHeader(
                artist = sampleWork().artists.first(),
                aliases = listOf("Kurousa-P", "黒うさ"),
                workCount = 12,
            )
        }
    }
}

@Preview
@Composable
private fun PreviewOriginWorkHeader() {
    PreviewTheme(background = true) {
        Box(Modifier.padding(16.dp)) {
            OriginWorkHeader(
                work = sampleWork(),
                aliases = listOf("Senbonzakura", "千本桜"),
                onOpenLink = {},
            )
        }
    }
}
