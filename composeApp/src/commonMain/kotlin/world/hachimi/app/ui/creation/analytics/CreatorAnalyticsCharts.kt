package world.hachimi.app.ui.creation.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.analytics_channels_empty
import hachimiworld.composeapp.generated.resources.analytics_channels_sub
import hachimiworld.composeapp.generated.resources.analytics_channels_title
import hachimiworld.composeapp.generated.resources.analytics_empty_action
import hachimiworld.composeapp.generated.resources.analytics_empty_body
import hachimiworld.composeapp.generated.resources.analytics_empty_title
import hachimiworld.composeapp.generated.resources.analytics_kpi_comments_all
import hachimiworld.composeapp.generated.resources.analytics_kpi_comments_period
import hachimiworld.composeapp.generated.resources.analytics_kpi_comments_sub
import hachimiworld.composeapp.generated.resources.analytics_kpi_comments_sub_all
import hachimiworld.composeapp.generated.resources.analytics_kpi_likes_all
import hachimiworld.composeapp.generated.resources.analytics_kpi_likes_period
import hachimiworld.composeapp.generated.resources.analytics_kpi_likes_sub
import hachimiworld.composeapp.generated.resources.analytics_kpi_likes_sub_all
import hachimiworld.composeapp.generated.resources.analytics_kpi_listeners
import hachimiworld.composeapp.generated.resources.analytics_kpi_listeners_all_hint
import hachimiworld.composeapp.generated.resources.analytics_kpi_listeners_sub
import hachimiworld.composeapp.generated.resources.analytics_kpi_plays_lifetime
import hachimiworld.composeapp.generated.resources.analytics_kpi_plays_period
import hachimiworld.composeapp.generated.resources.analytics_kpi_plays_sub_all
import hachimiworld.composeapp.generated.resources.analytics_kpi_plays_sub_period
import hachimiworld.composeapp.generated.resources.analytics_period_empty_hint
import hachimiworld.composeapp.generated.resources.analytics_playlists_item_plays
import hachimiworld.composeapp.generated.resources.analytics_playlists_private_total
import hachimiworld.composeapp.generated.resources.analytics_playlists_sub
import hachimiworld.composeapp.generated.resources.analytics_playlists_title
import hachimiworld.composeapp.generated.resources.analytics_range_30d
import hachimiworld.composeapp.generated.resources.analytics_range_7d
import hachimiworld.composeapp.generated.resources.analytics_range_all
import hachimiworld.composeapp.generated.resources.analytics_refresh
import hachimiworld.composeapp.generated.resources.analytics_scenes_collapse
import hachimiworld.composeapp.generated.resources.analytics_scenes_empty
import hachimiworld.composeapp.generated.resources.analytics_scenes_expand
import hachimiworld.composeapp.generated.resources.analytics_scenes_sub
import hachimiworld.composeapp.generated.resources.analytics_scenes_title
import hachimiworld.composeapp.generated.resources.analytics_song_row_sub
import hachimiworld.composeapp.generated.resources.analytics_song_unpublished_badge
import hachimiworld.composeapp.generated.resources.analytics_songs_sub
import hachimiworld.composeapp.generated.resources.analytics_songs_title
import hachimiworld.composeapp.generated.resources.analytics_sort_lifetime
import hachimiworld.composeapp.generated.resources.analytics_sort_likes
import hachimiworld.composeapp.generated.resources.analytics_sort_period
import hachimiworld.composeapp.generated.resources.analytics_trend_granularity_day
import hachimiworld.composeapp.generated.resources.analytics_trend_granularity_month
import hachimiworld.composeapp.generated.resources.analytics_trend_granularity_week
import hachimiworld.composeapp.generated.resources.analytics_trend_hint
import hachimiworld.composeapp.generated.resources.analytics_trend_peak
import hachimiworld.composeapp.generated.resources.analytics_trend_title
import hachimiworld.composeapp.generated.resources.analytics_trend_tooltip
import hachimiworld.composeapp.generated.resources.analytics_trigger_auto
import hachimiworld.composeapp.generated.resources.analytics_trigger_manual
import hachimiworld.composeapp.generated.resources.analytics_trigger_pending
import hachimiworld.composeapp.generated.resources.analytics_trigger_sample
import hachimiworld.composeapp.generated.resources.analytics_trigger_title
import hachimiworld.composeapp.generated.resources.analytics_web_ref_title
import hachimiworld.composeapp.generated.resources.song_cover_cd
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.api.module.CreatorAnalyticsModule
import world.hachimi.app.model.AnalyticsLabel
import world.hachimi.app.model.AnalyticsRangeOption
import world.hachimi.app.model.AnalyticsSongSort
import world.hachimi.app.model.AnalyticsTone
import world.hachimi.app.model.DisplayChannelItem
import world.hachimi.app.model.DisplaySceneItem
import world.hachimi.app.model.FoldedScenes
import world.hachimi.app.model.TriggerSplit
import world.hachimi.app.model.formatAxisDate
import world.hachimi.app.model.formatCount
import world.hachimi.app.model.formatPerMille
import world.hachimi.app.model.formatPercent
import world.hachimi.app.model.resolveReferrerLabel
import world.hachimi.app.model.resolveSceneLabel
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.theme.LocalDarkMode
import world.hachimi.app.ui.theme.PreviewTheme
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val TabularStyle = TextStyle(fontFeatureSettings = "tnum")

@Composable
internal fun AnalyticsLabel.resolve(): String = when (this) {
    is AnalyticsLabel.Resource -> stringResource(res)
    is AnalyticsLabel.Raw -> text
}

@Composable
internal fun toneColor(tone: AnalyticsTone): Color {
    val colors = HachimiTheme.colorScheme
    val dark = LocalDarkMode.current
    return when (tone) {
        AnalyticsTone.PRIMARY -> if (dark) Color(0xFFD6D3CC) else Color(0xFF3B3934)
        AnalyticsTone.PRIMARY_SOFT -> colors.onSurface.copy(alpha = if (dark) 0.28f else 0.22f)
        AnalyticsTone.SECONDARY -> if (dark) Color(0xFF8FBF5B) else Color(0xFF5E942A)
        AnalyticsTone.AMBER -> if (dark) Color(0xFF7CA1CC) else Color(0xFF4A6F99)
        AnalyticsTone.SLATE -> if (dark) Color(0xFF8B939E) else Color(0xFF666E78)
    }
}

@Composable
internal fun AnalyticsCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .padding(contentPadding),
    ) {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AnalyticsRangeBar(
    selectedRange: AnalyticsRangeOption,
    onSelectRange: (AnalyticsRangeOption) -> Unit,
    scopeSubtitle: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RangeChip(
                text = stringResource(Res.string.analytics_range_7d),
                selected = selectedRange == AnalyticsRangeOption.SEVEN_DAYS,
                onClick = { onSelectRange(AnalyticsRangeOption.SEVEN_DAYS) },
            )
            RangeChip(
                text = stringResource(Res.string.analytics_range_30d),
                selected = selectedRange == AnalyticsRangeOption.THIRTY_DAYS,
                onClick = { onSelectRange(AnalyticsRangeOption.THIRTY_DAYS) },
            )
            RangeChip(
                text = stringResource(Res.string.analytics_range_all),
                selected = selectedRange == AnalyticsRangeOption.ALL,
                onClick = { onSelectRange(AnalyticsRangeOption.ALL) },
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = scopeSubtitle,
                fontSize = 11.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !refreshing, onClick = onRefresh),
                contentAlignment = Alignment.Center,
            ) {
                if (refreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.8.dp)
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(Res.string.analytics_refresh),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RangeChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) colors.onSurface.copy(alpha = 0.12f) else colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
internal fun AnalyticsKpiGrid(
    summary: CreatorAnalyticsModule.AnalyticsSummary,
    range: AnalyticsRangeOption,
    trendBucketCount: Int,
    granularity: String,
    isWide: Boolean,
    modifier: Modifier = Modifier,
) {
    val isAll = range == AnalyticsRangeOption.ALL
    val estimatedDays = when {
        range == AnalyticsRangeOption.SEVEN_DAYS -> 7L
        range == AnalyticsRangeOption.THIRTY_DAYS -> 30L
        granularity == CreatorAnalyticsModule.GRANULARITY_MONTH -> (trendBucketCount.coerceAtLeast(1) * 30L)
        granularity == CreatorAnalyticsModule.GRANULARITY_WEEK -> (trendBucketCount.coerceAtLeast(1) * 7L)
        else -> trendBucketCount.coerceAtLeast(1).toLong()
    }
    val avgPerDay = if (summary.plays <= 0L) 0L else (summary.plays.toDouble() / estimatedDays).roundToLong()

    val playsLabel = stringResource(
        if (isAll) Res.string.analytics_kpi_plays_lifetime else Res.string.analytics_kpi_plays_period
    )
    val playsValue = formatCount(if (isAll) summary.lifetimePlays else summary.plays)
    val playsSub = if (isAll) {
        stringResource(Res.string.analytics_kpi_plays_sub_all, formatCount(avgPerDay))
    } else {
        stringResource(
            Res.string.analytics_kpi_plays_sub_period,
            formatCount(summary.lifetimePlays),
            formatCount(avgPerDay),
        )
    }

    val uvLabel = stringResource(Res.string.analytics_kpi_listeners)
    val uvValue = summary.uniqueListeners?.let(::formatCount) ?: "—"
    val uvSub = if (summary.uniqueListeners != null) {
        stringResource(
            Res.string.analytics_kpi_listeners_sub,
            formatCount(summary.uniqueSignedListeners ?: 0L),
            formatCount(summary.uniqueAnonymousListeners ?: 0L),
        )
    } else {
        stringResource(Res.string.analytics_kpi_listeners_all_hint)
    }

    val likesLabel = stringResource(
        if (isAll) Res.string.analytics_kpi_likes_all else Res.string.analytics_kpi_likes_period
    )
    val likesValue = if (isAll) formatCount(summary.lifetimeLikes) else "+${formatCount(summary.likes)}"
    val likesSub = if (isAll) {
        stringResource(
            Res.string.analytics_kpi_likes_sub_all,
            formatPerMille(summary.lifetimeLikes, summary.plays),
        )
    } else {
        stringResource(
            Res.string.analytics_kpi_likes_sub,
            formatCount(summary.lifetimeLikes),
            formatPerMille(summary.likes, summary.plays),
        )
    }

    val commentsLabel = stringResource(
        if (isAll) Res.string.analytics_kpi_comments_all else Res.string.analytics_kpi_comments_period
    )
    val commentsValue = if (isAll) formatCount(summary.lifetimeComments) else "+${formatCount(summary.comments)}"
    val commentsSub = if (isAll) {
        stringResource(Res.string.analytics_kpi_comments_sub_all)
    } else {
        stringResource(
            Res.string.analytics_kpi_comments_sub,
            formatCount(summary.lifetimeComments),
        )
    }

    val colors = HachimiTheme.colorScheme
    val dividerColor = colors.onSurface.copy(alpha = 0.06f)

    if (isWide) {
        AnalyticsCard(
            modifier = modifier,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                KpiMetricCell(playsLabel, playsValue, playsSub, Modifier.weight(1f))
                Box(Modifier.width(1.dp).fillMaxHeight().background(dividerColor))
                KpiMetricCell(uvLabel, uvValue, uvSub, Modifier.weight(1f))
                Box(Modifier.width(1.dp).fillMaxHeight().background(dividerColor))
                KpiMetricCell(likesLabel, likesValue, likesSub, Modifier.weight(1f))
                Box(Modifier.width(1.dp).fillMaxHeight().background(dividerColor))
                KpiMetricCell(commentsLabel, commentsValue, commentsSub, Modifier.weight(1f))
            }
        }
    } else {
        AnalyticsCard(
            modifier = modifier,
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    KpiMetricCell(playsLabel, playsValue, playsSub, Modifier.weight(1f))
                    Box(Modifier.width(1.dp).fillMaxHeight().background(dividerColor))
                    KpiMetricCell(uvLabel, uvValue, uvSub, Modifier.weight(1f))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(dividerColor))
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    KpiMetricCell(likesLabel, likesValue, likesSub, Modifier.weight(1f))
                    Box(Modifier.width(1.dp).fillMaxHeight().background(dividerColor))
                    KpiMetricCell(commentsLabel, commentsValue, commentsSub, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun KpiMetricCell(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = TabularStyle,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = TabularStyle,
            fontSize = 11.sp,
            color = colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp,
        )
    }
}

@Composable
internal fun PlaybackTrendCard(
    points: List<CreatorAnalyticsModule.TrendPoint>,
    granularity: String,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    val peak = remember(points) { points.maxOfOrNull { it.plays } ?: 0L }
    val granularityLabel = when (granularity) {
        CreatorAnalyticsModule.GRANULARITY_WEEK -> stringResource(Res.string.analytics_trend_granularity_week)
        CreatorAnalyticsModule.GRANULARITY_MONTH -> stringResource(Res.string.analytics_trend_granularity_month)
        else -> stringResource(Res.string.analytics_trend_granularity_day)
    }

    AnalyticsCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.analytics_trend_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "$granularityLabel · ${stringResource(Res.string.analytics_trend_hint)}",
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val activePoint = selectedIdx?.let { points.getOrNull(it) }
                if (activePoint != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.inverseSurface)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "${activePoint.date}  ${
                                stringResource(
                                    Res.string.analytics_trend_tooltip,
                                    formatCount(activePoint.plays),
                                    formatCount(activePoint.likes),
                                )
                            }",
                            style = TabularStyle,
                            fontSize = 11.sp,
                            color = colors.onSurfaceReverse,
                            maxLines = 1,
                        )
                    }
                } else {
                    Text(
                        text = stringResource(Res.string.analytics_trend_peak, formatCount(peak)),
                        style = TabularStyle,
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            if (points.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(Res.string.analytics_channels_empty),
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
            } else {
                val primary = colors.primary
                val onSurface = colors.onSurface
                val outline = colors.outline
                val bg = colors.background
                val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f) }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.size == 1) {
                                    selectedIdx = 0
                                } else {
                                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    selectedIdx = (fraction * (points.size - 1)).roundToInt()
                                }
                            }
                        }
                        .pointerInput(points) {
                            detectHorizontalDragGestures(
                                onDragEnd = { selectedIdx = null },
                                onDragCancel = { selectedIdx = null },
                                onHorizontalDrag = { change, _ ->
                                    if (points.size == 1) {
                                        selectedIdx = 0
                                    } else {
                                        val fraction =
                                            (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        selectedIdx = (fraction * (points.size - 1)).roundToInt()
                                    }
                                },
                            )
                        },
                ) {
                    val padTop = 10.dp.toPx()
                    val padBottom = 8.dp.toPx()
                    val padHorizontal = 4.dp.toPx()
                    val chartWidth = (size.width - padHorizontal * 2).coerceAtLeast(1f)
                    val chartHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)
                    val maxVal = peak.coerceAtLeast(1L).toFloat()

                    // Subtle horizontal guides (top, mid, baseline)
                    drawLine(
                        color = outline,
                        start = Offset(padHorizontal, padTop),
                        end = Offset(size.width - padHorizontal, padTop),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                    drawLine(
                        color = outline,
                        start = Offset(padHorizontal, padTop + chartHeight / 2f),
                        end = Offset(size.width - padHorizontal, padTop + chartHeight / 2f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                    drawLine(
                        color = outline,
                        start = Offset(padHorizontal, size.height - padBottom),
                        end = Offset(size.width - padHorizontal, size.height - padBottom),
                        strokeWidth = 1.dp.toPx(),
                    )

                    val coords = points.mapIndexed { idx, pt ->
                        val x = if (points.size == 1) {
                            padHorizontal + chartWidth / 2f
                        } else {
                            padHorizontal + (idx.toFloat() / (points.size - 1)) * chartWidth
                        }
                        val y = padTop + (1f - (pt.plays.toFloat() / maxVal)) * chartHeight
                        Offset(x, y)
                    }

                    if (coords.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                lineTo(coords[i].x, coords[i].y)
                            }
                        }
                        val areaPath = Path().apply {
                            addPath(linePath)
                            lineTo(coords.last().x, size.height - padBottom)
                            lineTo(coords.first().x, size.height - padBottom)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(primary.copy(alpha = 0.08f), Color.Transparent),
                                startY = padTop,
                                endY = size.height - padBottom,
                            ),
                        )
                        drawPath(
                            path = linePath,
                            color = primary.copy(alpha = 0.88f),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    } else if (coords.size == 1) {
                        drawCircle(color = primary, radius = 4.dp.toPx(), center = coords.first())
                    }

                    val active = selectedIdx?.let { coords.getOrNull(it) }
                    if (active != null) {
                        drawLine(
                            color = onSurface.copy(alpha = 0.28f),
                            start = Offset(active.x, padTop),
                            end = Offset(active.x, size.height - padBottom),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect,
                        )
                        drawCircle(color = bg, radius = 6.dp.toPx(), center = active)
                        drawCircle(color = primary, radius = 4.dp.toPx(), center = active)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatAxisDate(points.first().date, granularity),
                        style = TabularStyle,
                        fontSize = 10.sp,
                        color = colors.onSurfaceVariant,
                    )
                    if (points.size >= 3) {
                        Text(
                            text = formatAxisDate(points[points.size / 2].date, granularity),
                            style = TabularStyle,
                            fontSize = 10.sp,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    if (points.size >= 2) {
                        Text(
                            text = formatAxisDate(points.last().date, granularity),
                            style = TabularStyle,
                            fontSize = 10.sp,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChannelAndTriggerCard(
    channels: List<DisplayChannelItem>,
    triggers: TriggerSplit,
    totalPlays: Long,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    val channelTotal = channels.sumOf { it.plays }.coerceAtLeast(totalPlays)

    AnalyticsCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(Res.string.analytics_channels_title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(Res.string.analytics_channels_sub, formatCount(channelTotal)),
                    style = TabularStyle,
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant,
                )
            }

            if (channels.isEmpty() || channelTotal <= 0L) {
                Text(
                    text = stringResource(Res.string.analytics_channels_empty),
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant,
                )
            } else {
                // Segmented warm bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.onSurface.copy(alpha = 0.06f)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    channels.forEach { ch ->
                        val weight = (ch.plays.toFloat() / channelTotal.toFloat()).coerceAtLeast(0.015f)
                        Box(
                            modifier = Modifier
                                .weight(weight)
                                .fillMaxHeight()
                                .background(toneColor(ch.tone)),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    channels.forEach { ch ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(toneColor(ch.tone)),
                            )
                            Text(
                                text = ch.label.resolve(),
                                fontSize = 12.sp,
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = formatCount(ch.plays),
                                style = TabularStyle,
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant,
                            )
                            Text(
                                text = formatPercent(ch.plays, channelTotal),
                                style = TabularStyle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(46.dp),
                            )
                        }
                    }
                }
            }

            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outline))

            // Manual vs Autoplay section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.analytics_trigger_title),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                if (triggers.knownPlays > 0L) {
                    Text(
                        text = stringResource(Res.string.analytics_trigger_sample, formatCount(triggers.knownPlays)),
                        style = TabularStyle,
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            if (triggers.knownPlays > 0L) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.onSurface.copy(alpha = 0.06f)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (triggers.manualPlays > 0L) {
                        Box(
                            modifier = Modifier
                                .weight(triggers.manualPlays.toFloat())
                                .fillMaxHeight()
                                .background(toneColor(AnalyticsTone.PRIMARY)),
                        )
                    }
                    if (triggers.autoPlays > 0L) {
                        Box(
                            modifier = Modifier
                                .weight(triggers.autoPlays.toFloat())
                                .fillMaxHeight()
                                .background(toneColor(AnalyticsTone.SECONDARY)),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${stringResource(Res.string.analytics_trigger_manual)} ${
                            formatPercent(triggers.manualPlays, triggers.knownPlays)
                        } (${formatCount(triggers.manualPlays)})",
                        style = TabularStyle,
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = "${stringResource(Res.string.analytics_trigger_auto)} ${
                            formatPercent(triggers.autoPlays, triggers.knownPlays)
                        } (${formatCount(triggers.autoPlays)})",
                        style = TabularStyle,
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
            } else {
                InlineNotice(stringResource(Res.string.analytics_trigger_pending))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SceneBreakdownCard(
    folded: FoldedScenes,
    webReferrers: List<CreatorAnalyticsModule.ReferrerStatItem>,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    var expanded by remember(folded) { mutableStateOf(false) }
    val visibleConcrete = if (expanded || folded.concrete.size <= 7) {
        folded.concrete
    } else {
        folded.concrete.take(7)
    }

    AnalyticsCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(Res.string.analytics_scenes_title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(Res.string.analytics_scenes_sub),
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant,
                )
            }

            if (folded.isEmpty) {
                Text(
                    text = stringResource(Res.string.analytics_scenes_empty),
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    visibleConcrete.forEach { scene ->
                        val relFraction = if (folded.maxConcretePlays > 0L) {
                            (scene.plays.toFloat() / folded.maxConcretePlays.toFloat()).coerceIn(0.04f, 1f)
                        } else 0f
                        SceneBarRow(
                            scene = scene,
                            barFraction = relFraction,
                            totalPlays = folded.totalPlays,
                        )
                    }

                    if (folded.concrete.size > 7) {
                        Text(
                            text = if (expanded) {
                                stringResource(Res.string.analytics_scenes_collapse)
                            } else {
                                stringResource(Res.string.analytics_scenes_expand, folded.concrete.size)
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { expanded = !expanded }
                                .padding(vertical = 2.dp),
                        )
                    }

                    folded.unattributed?.let { unattr ->
                        if (folded.concrete.isNotEmpty()) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outline))
                        }
                        val absFraction = if (folded.totalPlays > 0L) {
                            (unattr.plays.toFloat() / folded.totalPlays.toFloat()).coerceIn(0.06f, 1f)
                        } else 0f
                        SceneBarRow(
                            scene = unattr,
                            barFraction = absFraction,
                            totalPlays = folded.totalPlays,
                        )
                    }
                }
            }

            if (webReferrers.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outline))
                Text(
                    text = stringResource(Res.string.analytics_web_ref_title),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    webReferrers.forEach { ref ->
                        val shape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .clip(shape)
                                .background(colors.onSurface.copy(alpha = 0.055f))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${resolveReferrerLabel(ref).resolve()} · ${formatCount(ref.plays)}",
                                style = TabularStyle,
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SceneBarRow(
    scene: DisplaySceneItem,
    barFraction: Float,
    totalPlays: Long,
) {
    val colors = HachimiTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = scene.label.resolve(),
                fontSize = 12.sp,
                fontWeight = if (scene.isUnattributed) FontWeight.Normal else FontWeight.Medium,
                color = if (scene.isUnattributed) colors.onSurfaceVariant else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Text(
                text = "${formatCount(scene.plays)} · ${formatPercent(scene.plays, totalPlays)}",
                style = TabularStyle,
                fontSize = 11.sp,
                color = colors.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.onSurface.copy(alpha = 0.06f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(toneColor(scene.tone)),
            )
        }
    }
}

@Composable
internal fun TopPlaylistsCard(
    playlists: List<CreatorAnalyticsModule.SourcePlaylistItem>,
    privatePlaylistPlays: Long,
    isWide: Boolean,
    onPlaylistClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (playlists.isEmpty() && privatePlaylistPlays <= 0L) return
    val colors = HachimiTheme.colorScheme

    AnalyticsCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(Res.string.analytics_playlists_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.analytics_playlists_sub),
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
                if (privatePlaylistPlays > 0L) {
                    Text(
                        text = stringResource(
                            Res.string.analytics_playlists_private_total,
                            formatCount(privatePlaylistPlays),
                        ),
                        style = TabularStyle,
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            if (playlists.isNotEmpty()) {
                val rows = if (isWide) playlists.chunked(2) else playlists.map { listOf(it) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { pl ->
                                PlaylistSourceItemRow(
                                    item = pl,
                                    onClick = { onPlaylistClick(pl.playlistId) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (isWide && pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistSourceItemRow(
    item: CreatorAnalyticsModule.SourcePlaylistItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(colors.onSurface.copy(alpha = 0.05f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(8.dp),
            color = colors.onSurface.copy(alpha = 0.07f),
        ) {
            if (!item.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    modifier = Modifier.fillMaxSize(),
                    model = ImageRequest.Builder(LocalPlatformContext.current)
                        .httpHeaders(CoilHeaders)
                        .data(item.coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.QueueMusic,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(Res.string.analytics_playlists_item_plays, formatCount(item.plays)),
                style = TabularStyle,
                fontSize = 11.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SongPerformanceCard(
    songs: List<CreatorAnalyticsModule.CreatorSongStatRow>,
    selectedSort: AnalyticsSongSort,
    onSelectSort: (AnalyticsSongSort) -> Unit,
    onSongClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    AnalyticsCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(Res.string.analytics_songs_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.analytics_songs_sub),
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SortPill(
                        text = stringResource(Res.string.analytics_sort_period),
                        selected = selectedSort == AnalyticsSongSort.PERIOD_PLAYS,
                        onClick = { onSelectSort(AnalyticsSongSort.PERIOD_PLAYS) },
                    )
                    SortPill(
                        text = stringResource(Res.string.analytics_sort_lifetime),
                        selected = selectedSort == AnalyticsSongSort.LIFETIME_PLAYS,
                        onClick = { onSelectSort(AnalyticsSongSort.LIFETIME_PLAYS) },
                    )
                    SortPill(
                        text = stringResource(Res.string.analytics_sort_likes),
                        selected = selectedSort == AnalyticsSongSort.LIKES,
                        onClick = { onSelectSort(AnalyticsSongSort.LIKES) },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                songs.forEachIndexed { idx, song ->
                    SongStatRow(
                        rank = idx + 1,
                        song = song,
                        onClick = { onSongClick(song.songId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SortPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) colors.onSurface.copy(alpha = 0.12f) else colors.onSurface.copy(alpha = 0.045f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SongStatRow(
    rank: Int,
    song: CreatorAnalyticsModule.CreatorSongStatRow,
    onClick: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = rank.toString(),
            style = TabularStyle,
            fontSize = 12.sp,
            fontWeight = if (rank <= 3) FontWeight.Bold else FontWeight.Medium,
            color = if (rank <= 3) colors.onSurface else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(20.dp),
        )
        Surface(
            modifier = Modifier.size(42.dp),
            shape = RoundedCornerShape(8.dp),
            color = colors.onSurface.copy(alpha = 0.08f),
        ) {
            if (song.coverUrl.isNotBlank()) {
                AsyncImage(
                    modifier = Modifier.fillMaxSize(),
                    model = ImageRequest.Builder(LocalPlatformContext.current)
                        .httpHeaders(CoilHeaders)
                        .data(song.coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(Res.string.song_cover_cd),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = song.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (song.isHidden || song.isPrivate) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(colors.onSurface.copy(alpha = 0.08f))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.analytics_song_unpublished_badge),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
            val concreteTopSource = song.topSourceType
                ?.trim()
                ?.takeIf { it.isNotEmpty() && !it.equals(CreatorAnalyticsModule.SOURCE_APP_UNKNOWN, ignoreCase = true) }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = song.displayId,
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                if (concreteTopSource != null && song.plays > 0L) {
                    val srcName = resolveSceneLabel(concreteTopSource, song.topSourceLabel).resolve()
                    val pct = formatPercent(song.topSourcePlays, song.plays)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(colors.onSurface.copy(alpha = 0.06f))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "$srcName $pct",
                            style = TabularStyle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = formatCount(song.plays),
                style = TabularStyle,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(
                    Res.string.analytics_song_row_sub,
                    formatCount(song.likes),
                    formatCount(song.lifetimePlays),
                ),
                style = TabularStyle,
                fontSize = 11.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun InlineNotice(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.onSurface.copy(alpha = 0.05f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            fontSize = 11.sp,
            color = colors.onSurfaceVariant,
            lineHeight = 16.sp,
        )
    }
}

@Composable
internal fun PeriodEmptyNotice(modifier: Modifier = Modifier) {
    InlineNotice(
        text = stringResource(Res.string.analytics_period_empty_hint),
        modifier = modifier,
    )
}

@Composable
internal fun AnalyticsEmptySongsState(
    onPublishClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    AnalyticsCard(modifier = modifier, contentPadding = PaddingValues(horizontal = 24.dp, vertical = 48.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.onSurface.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = stringResource(Res.string.analytics_empty_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(Res.string.analytics_empty_body),
                fontSize = 13.sp,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.widthIn(max = 360.dp),
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onPublishClick,
                color = colors.onSurface,
                contentColor = colors.onSurfaceReverse,
            ) {
                Text(stringResource(Res.string.analytics_empty_action))
            }
        }
    }
}

@Composable
internal fun AnalyticsSkeleton(
    isWide: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    val blockColor = colors.onSurface.copy(alpha = 0.06f)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Range chips skeleton
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) {
                Box(Modifier.size(width = 68.dp, height = 30.dp).clip(RoundedCornerShape(10.dp)).background(blockColor))
            }
        }
        // KPI skeleton
        if (isWide) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(4) {
                    Box(Modifier.weight(1f).height(88.dp).clip(RoundedCornerShape(14.dp)).background(blockColor))
                }
            }
        } else {
            repeat(2) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(2) {
                        Box(Modifier.weight(1f).height(84.dp).clip(RoundedCornerShape(14.dp)).background(blockColor))
                    }
                }
            }
        }
        // Chart skeleton
        Box(Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp)).background(blockColor))
        // Breakdown skeleton
        Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp)).background(blockColor))
    }
}

@Preview
@Composable
private fun PreviewKpiAndTrendLight() {
    PreviewTheme(darkTheme = false, background = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AnalyticsKpiGrid(
                summary = sampleSummary(),
                range = AnalyticsRangeOption.THIRTY_DAYS,
                trendBucketCount = 30,
                granularity = CreatorAnalyticsModule.GRANULARITY_DAY,
                isWide = true,
            )
            PlaybackTrendCard(
                points = sampleTrend(),
                granularity = CreatorAnalyticsModule.GRANULARITY_DAY,
            )
        }
    }
}

@Preview
@Composable
private fun PreviewKpiAndTrendDark() {
    PreviewTheme(darkTheme = true, background = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AnalyticsKpiGrid(
                summary = sampleSummary(),
                range = AnalyticsRangeOption.ALL,
                trendBucketCount = 16,
                granularity = CreatorAnalyticsModule.GRANULARITY_MONTH,
                isWide = false,
            )
            PlaybackTrendCard(
                points = sampleTrend(),
                granularity = CreatorAnalyticsModule.GRANULARITY_DAY,
            )
        }
    }
}

@Preview
@Composable
private fun PreviewEmptyStateLight() {
    PreviewTheme(darkTheme = false, background = true) {
        Box(Modifier.padding(16.dp)) {
            AnalyticsEmptySongsState(onPublishClick = {})
        }
    }
}

@Preview
@Composable
private fun PreviewEmptyStateDark() {
    PreviewTheme(darkTheme = true, background = true) {
        Box(Modifier.padding(16.dp)) {
            AnalyticsEmptySongsState(onPublishClick = {})
        }
    }
}

internal fun sampleSummary() = CreatorAnalyticsModule.AnalyticsSummary(
    plays = 13687,
    lifetimePlays = 105874,
    signedPlays = 4210,
    anonymousPlays = 9477,
    uniqueListeners = 5412,
    uniqueSignedListeners = 1684,
    uniqueAnonymousListeners = 3728,
    likes = 342,
    lifetimeLikes = 699,
    comments = 76,
    lifetimeComments = 112,
)

internal fun sampleTrend() = listOf(
    CreatorAnalyticsModule.TrendPoint("2026-12-08", 390, 9),
    CreatorAnalyticsModule.TrendPoint("2026-12-09", 425, 11),
    CreatorAnalyticsModule.TrendPoint("2026-12-10", 498, 15),
    CreatorAnalyticsModule.TrendPoint("2026-12-11", 462, 12),
    CreatorAnalyticsModule.TrendPoint("2026-12-12", 521, 16),
    CreatorAnalyticsModule.TrendPoint("2026-12-13", 588, 19),
    CreatorAnalyticsModule.TrendPoint("2026-12-14", 470, 11),
    CreatorAnalyticsModule.TrendPoint("2026-12-15", 435, 10),
    CreatorAnalyticsModule.TrendPoint("2026-12-16", 492, 14),
    CreatorAnalyticsModule.TrendPoint("2026-12-17", 548, 17),
)
