package world.hachimi.app.ui.creation.artwork

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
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
import hachimiworld.composeapp.generated.resources.artwork_badge_pending_review
import hachimiworld.composeapp.generated.resources.artwork_badge_platform_hidden
import hachimiworld.composeapp.generated.resources.artwork_badge_private
import hachimiworld.composeapp.generated.resources.artwork_filter_all
import hachimiworld.composeapp.generated.resources.artwork_filter_attention
import hachimiworld.composeapp.generated.resources.artwork_filter_empty
import hachimiworld.composeapp.generated.resources.artwork_filter_private
import hachimiworld.composeapp.generated.resources.artwork_filter_public
import hachimiworld.composeapp.generated.resources.artwork_hidden_alert_action
import hachimiworld.composeapp.generated.resources.artwork_hidden_alert_banner
import hachimiworld.composeapp.generated.resources.artwork_published_empty
import hachimiworld.composeapp.generated.resources.artwork_search_placeholder
import hachimiworld.composeapp.generated.resources.artwork_visibility_public
import hachimiworld.composeapp.generated.resources.publish_screen_title_create
import hachimiworld.composeapp.generated.resources.song_cover_cd
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.model.ArtworkVisibilityFilter
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.PublishedTabViewModel
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.PlainListSkeleton
import world.hachimi.app.ui.component.RefreshingIndicator
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.ui.theme.LocalDarkMode
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.listTailSpacerItem
import world.hachimi.app.ui.util.loadStateTransition
import world.hachimi.app.util.YMD
import world.hachimi.app.util.formatCompactCount
import world.hachimi.app.util.formatTime
import kotlin.time.Instant

@Composable
fun PublishedTabContent(
    vm: PublishedTabViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current

    DisposableEffect(vm) {
        vm.mounted()
        onDispose { vm.dispose() }
    }

    AnimatedContent(
        targetState = vm.initializeStatus,
        transitionSpec = { loadStateTransition() },
        modifier = Modifier.fillMaxSize()
    ) { status ->
        when (status) {
            InitializeStatus.INIT -> PlainListSkeleton(header = false, headerAction = false)
            InitializeStatus.FAILED -> ErrorPage(onRetry = vm::retry)
            InitializeStatus.LOADED -> Box(Modifier.fillMaxSize()) {
                PublishedArtworkWorkspacePane(
                    songs = vm.songs,
                    pendingReviewDisplayIds = vm.pendingReviewDisplayIds,
                    filter = vm.filter,
                    searchQuery = vm.searchQuery,
                    onFilterChange = vm::updateFilter,
                    onSearchQueryChange = vm::updateSearchQuery,
                    onSongClick = { song ->
                        navigator.push(Route.Root.CreationCenter.ArtworkDetail(song.id))
                    },
                    onPublishClick = {
                        navigator.push(Route.Root.CreationCenter.Publish)
                    },
                )
                RefreshingIndicator(isRefreshing = vm.loading)
            }
        }
    }
}

@Composable
internal fun PublishedArtworkWorkspacePane(
    songs: List<SongModule.PublicSongDetail>,
    pendingReviewDisplayIds: Set<String>,
    filter: ArtworkVisibilityFilter,
    searchQuery: String,
    onFilterChange: (ArtworkVisibilityFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSongClick: (SongModule.PublicSongDetail) -> Unit,
    onPublishClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    val margin = AdaptiveScreenMargin

    val allCount = songs.size
    val publicCount = remember(songs) { songs.count { !it.isPrivate && !it.isHidden } }
    val privateCount = remember(songs) { songs.count { it.isPrivate } }
    val hiddenCount = remember(songs) { songs.count { it.isHidden } }
    val attentionCount = remember(songs, pendingReviewDisplayIds) {
        songs.count { it.isHidden || it.displayId.uppercase() in pendingReviewDisplayIds }
    }

    val filteredSongs = remember(songs, pendingReviewDisplayIds, filter, searchQuery) {
        val q = searchQuery.trim()
        songs.filter { song ->
            val hasPending = song.displayId.uppercase() in pendingReviewDisplayIds
            val matchesFilter = when (filter) {
                ArtworkVisibilityFilter.ALL -> true
                ArtworkVisibilityFilter.PUBLIC -> !song.isPrivate && !song.isHidden
                ArtworkVisibilityFilter.PRIVATE -> song.isPrivate
                ArtworkVisibilityFilter.ATTENTION -> song.isHidden || hasPending
            }
            if (!matchesFilter) return@filter false
            if (q.isEmpty()) return@filter true
            song.title.contains(q, ignoreCase = true) ||
                song.subtitle.contains(q, ignoreCase = true) ||
                song.displayId.contains(q, ignoreCase = true)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        if (songs.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(margin), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.artwork_published_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                    )
                    Button(
                        onClick = onPublishClick,
                        color = colors.onSurface,
                        contentColor = colors.onSurfaceReverse,
                    ) {
                        Text(stringResource(Res.string.publish_screen_title_create))
                    }
                }
            }
            return@BoxWithConstraints
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = margin, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (hiddenCount > 0 && filter != ArtworkVisibilityFilter.ATTENTION) {
                item(key = "hidden_alert") {
                    val dark = LocalDarkMode.current
                    val coralTint = if (dark) Color(0xFFE05D50) else Color(0xFFC94438)
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surface,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = coralTint,
                            )
                            Text(
                                text = stringResource(Res.string.artwork_hidden_alert_banner, hiddenCount),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface,
                            )
                            Button(
                                onClick = { onFilterChange(ArtworkVisibilityFilter.ATTENTION) },
                                color = colors.onSurface.copy(alpha = 0.08f),
                                contentColor = colors.onSurface,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.artwork_hidden_alert_action),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "toolbar") {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        ArtworkFilterPills(
                            filter = filter,
                            allCount = allCount,
                            publicCount = publicCount,
                            privateCount = privateCount,
                            attentionCount = attentionCount,
                            onFilterChange = onFilterChange,
                        )
                        ArtworkInlineSearchField(
                            query = searchQuery,
                            placeholder = stringResource(Res.string.artwork_search_placeholder),
                            onQueryChange = onSearchQueryChange,
                            modifier = Modifier.widthIn(min = 180.dp, max = 220.dp),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ArtworkFilterPills(
                            filter = filter,
                            allCount = allCount,
                            publicCount = publicCount,
                            privateCount = privateCount,
                            attentionCount = attentionCount,
                            onFilterChange = onFilterChange,
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        )
                        ArtworkInlineSearchField(
                            query = searchQuery,
                            placeholder = stringResource(Res.string.artwork_search_placeholder),
                            onQueryChange = onSearchQueryChange,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (filteredSongs.isEmpty()) {
                item(key = "filter_empty") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(Res.string.artwork_filter_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(filteredSongs, key = { it.id }) { song ->
                    ArtworkStreamRow(
                        song = song,
                        hasPendingReview = song.displayId.uppercase() in pendingReviewDisplayIds,
                        isWide = isWide,
                        onClick = { onSongClick(song) },
                    )
                }
            }

            listTailSpacerItem()
        }
    }
}

@Composable
private fun ArtworkFilterPills(
    filter: ArtworkVisibilityFilter,
    allCount: Int,
    publicCount: Int,
    privateCount: Int,
    attentionCount: Int,
    onFilterChange: (ArtworkVisibilityFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SoftFilterPill(
            label = "${stringResource(Res.string.artwork_filter_all)} $allCount",
            selected = filter == ArtworkVisibilityFilter.ALL,
            onClick = { onFilterChange(ArtworkVisibilityFilter.ALL) },
        )
        SoftFilterPill(
            label = "${stringResource(Res.string.artwork_filter_public)} $publicCount",
            selected = filter == ArtworkVisibilityFilter.PUBLIC,
            onClick = { onFilterChange(ArtworkVisibilityFilter.PUBLIC) },
        )
        SoftFilterPill(
            label = "${stringResource(Res.string.artwork_filter_private)} $privateCount",
            selected = filter == ArtworkVisibilityFilter.PRIVATE,
            onClick = { onFilterChange(ArtworkVisibilityFilter.PRIVATE) },
        )
        if (attentionCount > 0 || filter == ArtworkVisibilityFilter.ATTENTION) {
            SoftFilterPill(
                label = "${stringResource(Res.string.artwork_filter_attention)} $attentionCount",
                selected = filter == ArtworkVisibilityFilter.ATTENTION,
                onClick = { onFilterChange(ArtworkVisibilityFilter.ATTENTION) },
            )
        }
    }
}

@Composable
private fun SoftFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val bg = if (selected) colors.onSurface.copy(alpha = 0.11f) else Color.Transparent
    val fg = if (selected) colors.onSurface else colors.onSurfaceVariant
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
internal fun ArtworkInlineSearchField(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    val textStyle = MaterialTheme.typography.bodySmall.copy(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = colors.onSurface,
    )
    BasicTextField(
        value = query,
        onValueChange = { next -> onQueryChange(next.replace("\n", "").replace("\r", "")) },
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.onSurface.copy(alpha = 0.06f)),
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(colors.onSurface),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = colors.onSurfaceVariant.copy(alpha = 0.78f),
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = textStyle,
                            color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onQueryChange("") }
                            .padding(2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    )
}

@Composable
internal fun ArtworkVisibilityBadges(
    isPrivate: Boolean,
    isHidden: Boolean,
    modifier: Modifier = Modifier,
    hasPendingReview: Boolean = false,
    showPublic: Boolean = false,
) {
    val showPubTag = showPublic && !isPrivate && !isHidden
    if (!isPrivate && !isHidden && !hasPendingReview && !showPubTag) return
    val colors = HachimiTheme.colorScheme
    val dark = LocalDarkMode.current
    val coralFg = if (dark) Color(0xFFE5695E) else Color(0xFFC43E32)
    val blueFg = if (dark) Color(0xFF729FF0) else Color(0xFF3465C5)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(visible = isHidden) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(coralFg.copy(alpha = 0.14f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.artwork_badge_platform_hidden),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = coralFg,
                    maxLines = 1,
                )
            }
        }
        AnimatedVisibility(visible = isPrivate) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.onSurface.copy(alpha = 0.08f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.artwork_badge_private),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        AnimatedVisibility(visible = showPubTag) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.onSurface.copy(alpha = 0.07f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.artwork_visibility_public),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        AnimatedVisibility(visible = hasPendingReview) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(blueFg.copy(alpha = 0.14f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.artwork_badge_pending_review),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = blueFg,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun ArtworkStreamRow(
    song: SongModule.PublicSongDetail,
    hasPendingReview: Boolean,
    isWide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    val releaseDateText = formatTime(
        song.releaseTime,
        distance = false,
        precise = false,
        fullFormat = LocalDateTime.Formats.YMD,
    )
    val durationText = remember(song.durationSeconds) { formatDurationMmSs(song.durationSeconds) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ArtworkCoverThumb(
            coverUrl = song.coverUrl,
            titleFallback = song.title,
            isPrivate = song.isPrivate,
            size = 54.dp,
            cornerRadius = 12.dp,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    text = song.title,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ArtworkVisibilityBadges(
                    isPrivate = song.isPrivate,
                    isHidden = song.isHidden,
                    hasPendingReview = hasPendingReview,
                )
            }

            val subMeta = buildString {
                append(song.displayId)
                append(" · ")
                append(durationText)
                if (song.subtitle.isNotBlank()) {
                    append(" · ")
                    append(song.subtitle)
                }
            }
            Text(
                text = subMeta,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!isWide) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    InlineCountMetric(icon = Icons.Default.Headphones, value = formatCompactCount(song.playCount))
                    InlineCountMetric(icon = Icons.Default.Favorite, value = formatCompactCount(song.likeCount))
                    Text(
                        text = releaseDateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                }
            }
        }

        if (isWide) {
            InlineCountMetric(
                icon = Icons.Default.Headphones,
                value = formatCompactCount(song.playCount),
                modifier = Modifier.width(76.dp),
                endAligned = true,
            )
            InlineCountMetric(
                icon = Icons.Default.Favorite,
                value = formatCompactCount(song.likeCount),
                modifier = Modifier.width(68.dp),
                endAligned = true,
            )
            Text(
                text = releaseDateText,
                modifier = Modifier.width(88.dp),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.End,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun ArtworkCoverThumb(
    coverUrl: String,
    titleFallback: String,
    isPrivate: Boolean,
    size: androidx.compose.ui.unit.Dp,
    cornerRadius: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(colors.onSurface.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        val initial = remember(titleFallback) { titleFallback.trim().take(1).ifEmpty { "♪" } }
        Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
        )
        if (coverUrl.isNotBlank()) {
            AsyncImage(
                modifier = Modifier.fillMaxSize(),
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .httpHeaders(CoilHeaders)
                    .data(coverUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(Res.string.song_cover_cd),
                contentScale = ContentScale.Crop,
            )
        }
        if (isPrivate) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f)),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    modifier = Modifier.padding(5.dp).size(13.dp),
                    tint = Color.White.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun InlineCountMetric(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    modifier: Modifier = Modifier,
    endAligned: Boolean = false,
) {
    val colors = HachimiTheme.colorScheme
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (endAligned) Arrangement.End else Arrangement.Start,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            tint = colors.onSurfaceVariant.copy(alpha = 0.72f),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

internal fun formatDurationMmSs(durationSeconds: Int): String {
    val safe = durationSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    val minStr = mins.toString().padStart(2, '0')
    val secStr = secs.toString().padStart(2, '0')
    return "$minStr:$secStr"
}

internal fun samplePreviewSongs(): List<SongModule.PublicSongDetail> {
    val t1 = Instant.parse("2026-12-20T10:00:00Z")
    val t2 = Instant.parse("2026-12-14T10:00:00Z")
    val t3 = Instant.parse("2026-11-29T10:00:00Z")
    val t4 = Instant.parse("2026-11-11T10:00:00Z")
    fun song(
        id: Long,
        jmid: String,
        title: String,
        subtitle: String,
        duration: Int,
        plays: Long,
        likes: Long,
        time: Instant,
        isPrivate: Boolean = false,
        isHidden: Boolean = false,
    ) = SongModule.PublicSongDetail(
        id = id,
        displayId = jmid,
        title = title,
        subtitle = subtitle,
        description = "是一首关于夜晚列车与合成器的哈基米改编小品。",
        durationSeconds = duration,
        tags = listOf(
            SongModule.TagItem(1, "Citypop", null),
            SongModule.TagItem(2, "曼波", null),
        ),
        lyrics = "[00:00.00] 曼波 曼波 欧玛吉利曼波\n[00:08.50] 穿过深夜的站台灯光",
        audioUrl = "",
        coverUrl = "",
        productionCrew = listOf(
            SongModule.SongProductionCrew(id = 1L, role = "编曲 / 混音", uid = 1001L, personName = "Eletium堆芯")
        ),
        creationType = 1,
        originInfos = listOf(
            SongModule.CreationTypeInfo(
                songDisplayId = null,
                title = "曼波之歌",
                artist = "诗歌剧",
                url = null,
                originType = 0,
            )
        ),
        uploaderUid = 1001L,
        uploaderName = "Eletium堆芯",
        playCount = plays,
        likeCount = likes,
        externalLinks = listOf(
            SongModule.ExternalLink(platform = "Bilibili", url = "https://www.bilibili.com/video/BV1xx411c7mD")
        ),
        createTime = time,
        releaseTime = time,
        explicit = false,
        gain = -9.4f,
        isPrivate = isPrivate,
        isHidden = isHidden,
    )

    return listOf(
        song(16, "JM-KIMI-016", "曼波夜行电车", "Citypop Remix", 208, 42810, 3410, t1),
        song(15, "JM-KIMI-015", "哈基米失重练习曲 (Demo)", "未定稿混音备份", 134, 1240, 96, t2, isPrivate = true),
        song(12, "JM-KIMI-012", "南北绿豆进行曲", "铜管乐团高燃版", 171, 18520, 1530, t3, isHidden = true),
        song(7, "JM-KIMI-007", "耄耋圆舞曲 Op.2", "弦乐四重奏重制版", 246, 128400, 11200, t4),
    )
}

@Preview(name = "Published Workspace - Desktop Light", widthDp = 920, heightDp = 620)
@Composable
private fun PreviewPublishedDesktopLight() {
    PreviewTheme(darkTheme = false, background = true) {
        PublishedArtworkWorkspacePane(
            songs = remember { samplePreviewSongs() },
            pendingReviewDisplayIds = setOf("JM-KIMI-007"),
            filter = ArtworkVisibilityFilter.ALL,
            searchQuery = "",
            onFilterChange = {},
            onSearchQueryChange = {},
            onSongClick = {},
            onPublishClick = {},
        )
    }
}

@Preview(name = "Published Workspace - Mobile Dark", widthDp = 390, heightDp = 680)
@Composable
private fun PreviewPublishedMobileDark() {
    PreviewTheme(darkTheme = true, background = true) {
        PublishedArtworkWorkspacePane(
            songs = remember { samplePreviewSongs() },
            pendingReviewDisplayIds = setOf("JM-KIMI-007"),
            filter = ArtworkVisibilityFilter.ALL,
            searchQuery = "",
            onFilterChange = {},
            onSearchQueryChange = {},
            onSongClick = {},
            onPublishClick = {},
        )
    }
}
