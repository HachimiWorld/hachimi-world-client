package world.hachimi.app.ui.search.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explicit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_explicit_cd
import hachimiworld.composeapp.generated.resources.common_play_count_cd
import hachimiworld.composeapp.generated.resources.search_matched_origin_artist
import hachimiworld.composeapp.generated.resources.search_matched_origin_title
import hachimiworld.composeapp.generated.resources.song_cover_cd
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.model.SearchViewModel
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LocalTextStyle
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.placeholder
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.util.formatCompactCount
import world.hachimi.app.util.formatSongDuration
import kotlin.time.Duration.Companion.seconds

/**
 * A song in the search results, as a row of a track list: the cover, the title over who uploaded
 * it and why it matched, and the duration. The row has no card of its own; it lights up under the
 * pointer, and the cover turns into a play button.
 *
 * The matched part of the query is set in a heavier weight rather than in the accent color, which
 * is kept for the song that is playing.
 */
@Composable
fun SearchSongItem(
    data: SearchViewModel.SearchSongItem,
    modifier: Modifier = Modifier,
    /** Whether this is the song in the player right now. @since 261204 */
    isPlaying: Boolean = false,
    onClick: () -> Unit = {},
) {
    val scheme = HachimiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val wash by animateFloatAsState(if (hovered) 0.06f else 0f)
    val info = data.info

    val titleColor = if (isPlaying) scheme.primary else scheme.onSurface
    val matchStyle = SpanStyle(fontWeight = FontWeight.Bold, color = titleColor)
    val metaMatchStyle = SpanStyle(fontWeight = FontWeight.Medium, color = scheme.onSurface.copy(alpha = 0.86f))
    val reason = matchReason(data, metaMatchStyle)

    Row(
        modifier = modifier
            .clip(RowShape)
            .background(scheme.onSurface.copy(alpha = wash))
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Cover(url = info.coverArtUrl, hovered = hovered, isPlaying = isPlaying)

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = highlight(info.title, data.matchTitleRanges, matchStyle),
                    modifier = Modifier.weight(1f, fill = false),
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isPlaying) titleColor else titleColor.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (info.explicit == true) Icon(
                    imageVector = Icons.Default.Explicit,
                    contentDescription = stringResource(Res.string.common_explicit_cd),
                    modifier = Modifier.padding(start = 6.dp).size(14.dp),
                    tint = scheme.onSurface.copy(alpha = 0.5f),
                )
            }
            Text(
                text = buildAnnotatedString {
                    append(info.uploaderName)
                    if (reason.isNotEmpty()) {
                        append(MetaSeparator)
                        append(reason)
                    }
                },
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = scheme.onSurface.copy(alpha = 0.56f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = formatSongDuration(info.durationSeconds.seconds),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = scheme.onSurface.copy(alpha = 0.6f),
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            )
            // A row of zeros says nothing; the count shows up once someone has listened.
            if (info.playCount > 0) Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = stringResource(Res.string.common_play_count_cd),
                    modifier = Modifier.size(11.dp),
                    tint = scheme.onSurface.copy(alpha = 0.4f),
                )
                Text(
                    text = formatCompactCount(info.playCount),
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = scheme.onSurface.copy(alpha = 0.4f),
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                )
            }
        }
    }
}

/**
 * The stand-in for a [SearchSongItem] while a search runs, the same height and with the cover in
 * the same place.
 *
 * @since 261204
 */
@Composable
fun SearchSongItemSkeleton(modifier: Modifier = Modifier, index: Int = 0) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(CoverSize).placeholder(true, CoverShape))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth(SkeletonTitleWidths[index % SkeletonTitleWidths.size]).height(13.dp).placeholder(true))
            Box(Modifier.fillMaxWidth(0.32f).height(10.dp).placeholder(true))
        }
        Box(Modifier.width(32.dp).height(10.dp).placeholder(true))
    }
}

@Composable
private fun Cover(url: String, hovered: Boolean, isPlaying: Boolean) {
    Box(
        modifier = Modifier
            .size(CoverSize)
            .clip(CoverShape)
            .background(HachimiTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalPlatformContext.current)
                .httpHeaders(CoilHeaders)
                .data(url)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(Res.string.song_cover_cd),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        AnimatedVisibility(visible = hovered || isPlaying, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)), contentAlignment = Alignment.Center) {
                Icon(
                    // Under the pointer the cover offers to play; otherwise it marks the song that is on.
                    imageVector = if (hovered) Icons.Default.PlayArrow else Icons.Default.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = Color.White,
                )
            }
        }
    }
}

/**
 * Why the song came up when the title alone doesn't say: the original it derives from, its
 * subtitle or its description, in that order. Empty when the title is the reason.
 */
@Composable
private fun matchReason(data: SearchViewModel.SearchSongItem, match: SpanStyle): AnnotatedString {
    data.matchedOriginTitles.firstOrNull()?.let { title ->
        return template(stringResource(Res.string.search_matched_origin_title), title, match)
    }
    data.matchedOriginArtists.firstOrNull()?.let { artist ->
        return template(stringResource(Res.string.search_matched_origin_artist), artist, match)
    }
    if (data.matchSubtitleRanges.isNotEmpty()) return highlight(data.info.subtitle, data.matchSubtitleRanges, match)
    if (data.matchDescRanges.isNotEmpty()) return highlight(data.info.description, data.matchDescRanges, match)
    return AnnotatedString(data.info.subtitle)
}

private fun template(pattern: String, value: String, style: SpanStyle): AnnotatedString {
    val (before, after) = pattern.split("%1\$s", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
    return buildAnnotatedString {
        append(before)
        withStyle(style) { append(value) }
        append(after)
    }
}

private fun highlight(text: String, ranges: List<IntRange>, style: SpanStyle): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (range in ranges.sortedBy { it.first }) {
        val start = range.first.coerceIn(cursor, text.length)
        val end = (range.last + 1).coerceIn(start, text.length)
        append(text.substring(cursor, start))
        withStyle(style) { append(text.substring(start, end)) }
        cursor = end
    }
    append(text.substring(cursor))
}

private val CoverSize = 56.dp
private val CoverShape = RoundedCornerShape(8.dp)
private val RowShape = RoundedCornerShape(12.dp)
private const val MetaSeparator = " · "
private val SkeletonTitleWidths = listOf(0.55f, 0.4f, 0.62f, 0.48f)

private fun sampleItem(
    title: String,
    playCount: Long,
    matchedOrigin: String? = null,
) = SearchViewModel.SearchSongItem(
    info = SongModule.SearchSongItem(
        id = title.hashCode().toLong(),
        displayId = "JM-TEST-001",
        title = title,
        subtitle = "翻唱",
        description = "",
        artist = "",
        durationSeconds = 245,
        playCount = playCount,
        likeCount = 0,
        coverArtUrl = "",
        audioUrl = "",
        uploaderUid = 0,
        uploaderName = "神人36182323",
        explicit = false,
        originalTitles = listOfNotNull(matchedOrigin),
        originalArtists = listOf(),
    ),
    matchTitleRanges = if (matchedOrigin == null) listOf(0..2) else listOf(),
    matchDescRanges = listOf(),
    matchSubtitleRanges = listOf(),
    matchedOriginArtists = listOf(),
    matchedOriginTitles = listOfNotNull(matchedOrigin),
)

@Preview(widthDp = 480)
@Composable
private fun Preview() {
    PreviewTheme(background = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SearchSongItem(sampleItem("千本桜（哈基米版）", playCount = 1234))
            SearchSongItem(sampleItem("哈基千本", playCount = 0, matchedOrigin = "千本桜"), isPlaying = true)
            SearchSongItemSkeleton(index = 1)
        }
    }
}
