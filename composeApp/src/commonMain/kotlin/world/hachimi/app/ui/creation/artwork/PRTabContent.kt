package world.hachimi.app.ui.creation.artwork

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.artwork_filter_all
import hachimiworld.composeapp.generated.resources.artwork_filter_empty
import hachimiworld.composeapp.generated.resources.artwork_pr_search_placeholder
import hachimiworld.composeapp.generated.resources.artwork_submissions_calm_empty
import hachimiworld.composeapp.generated.resources.publish_screen_title_create
import hachimiworld.composeapp.generated.resources.review_status_approved
import hachimiworld.composeapp.generated.resources.review_status_pending
import hachimiworld.composeapp.generated.resources.review_status_rejected
import hachimiworld.composeapp.generated.resources.review_type_creation
import hachimiworld.composeapp.generated.resources.review_type_modification
import hachimiworld.composeapp.generated.resources.review_unknown
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.PublishModule
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.MyPRViewModel
import world.hachimi.app.model.SubmissionStatusFilter
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.LoadMoreItem
import world.hachimi.app.ui.component.PlainListSkeleton
import world.hachimi.app.ui.component.RefreshingIndicator
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.ui.theme.LocalDarkMode
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.listTailSpacerItem
import world.hachimi.app.ui.util.loadStateTransition
import world.hachimi.app.util.YMD
import world.hachimi.app.util.formatTime
import kotlin.time.Instant

@Composable
fun PRTabContent(
    vm: MyPRViewModel = koinViewModel(),
    scrollState: LazyListState = rememberLazyListState(),
) {
    val navigator = LocalNavigator.current

    DisposableEffect(vm) {
        vm.mounted()
        onDispose { vm.dispose() }
    }

    LaunchedEffect(scrollState.canScrollForward, vm.loading, vm.loadingMore, vm.noMoreData) {
        if (!scrollState.canScrollForward && !vm.loading && !vm.loadingMore && !vm.noMoreData) {
            vm.loadMore()
        }
    }

    AnimatedContent(
        targetState = vm.initializeStatus,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = { loadStateTransition() },
    ) { status ->
        when (status) {
            InitializeStatus.INIT -> PlainListSkeleton(header = false, headerAction = false)
            InitializeStatus.FAILED -> ErrorPage(onRetry = vm::retry)
            InitializeStatus.LOADED -> Box(Modifier.fillMaxSize()) {
                SubmissionsWorkspacePane(
                    items = vm.items,
                    filter = vm.filter,
                    searchQuery = vm.searchQuery,
                    hasMore = !vm.noMoreData,
                    loadingMore = vm.loadingMore,
                    scrollState = scrollState,
                    onFilterChange = vm::updateFilter,
                    onSearchQueryChange = vm::updateSearchQuery,
                    onItemClick = { item ->
                        navigator.push(Route.Root.CreationCenter.ReviewDetail(item.reviewId))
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
internal fun SubmissionsWorkspacePane(
    items: List<PublishModule.SongPublishReviewBrief>,
    filter: SubmissionStatusFilter,
    searchQuery: String,
    hasMore: Boolean,
    loadingMore: Boolean,
    onFilterChange: (SubmissionStatusFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onItemClick: (PublishModule.SongPublishReviewBrief) -> Unit,
    onPublishClick: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: LazyListState = rememberLazyListState(),
) {
    val colors = HachimiTheme.colorScheme
    val margin = AdaptiveScreenMargin

    val allCount = items.size
    val pendingCount = remember(items) {
        items.count { it.status == PublishModule.SongPublishReviewBrief.STATUS_PENDING }
    }
    val approvedCount = remember(items) {
        items.count { it.status == PublishModule.SongPublishReviewBrief.STATUS_APPROVED }
    }
    val rejectedCount = remember(items) {
        items.count { it.status == PublishModule.SongPublishReviewBrief.STATUS_REJECTED }
    }

    val filteredItems = remember(items, filter, searchQuery) {
        val q = searchQuery.trim().removePrefix("#")
        items.filter { item ->
            val matchesFilter = when (filter) {
                SubmissionStatusFilter.ALL -> true
                SubmissionStatusFilter.PENDING -> item.status == PublishModule.SongPublishReviewBrief.STATUS_PENDING
                SubmissionStatusFilter.APPROVED -> item.status == PublishModule.SongPublishReviewBrief.STATUS_APPROVED
                SubmissionStatusFilter.REJECTED -> item.status == PublishModule.SongPublishReviewBrief.STATUS_REJECTED
            }
            if (!matchesFilter) return@filter false
            if (q.isEmpty()) return@filter true
            item.title.contains(q, ignoreCase = true) ||
                item.subtitle.contains(q, ignoreCase = true) ||
                item.displayId.contains(q, ignoreCase = true) ||
                item.reviewId.toString().contains(q)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(margin), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.artwork_submissions_calm_empty),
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
            state = scrollState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = margin, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "pr_toolbar") {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SubmissionFilterPills(
                            filter = filter,
                            allCount = allCount,
                            pendingCount = pendingCount,
                            approvedCount = approvedCount,
                            rejectedCount = rejectedCount,
                            onFilterChange = onFilterChange,
                        )
                        ArtworkInlineSearchField(
                            query = searchQuery,
                            placeholder = stringResource(Res.string.artwork_pr_search_placeholder),
                            onQueryChange = onSearchQueryChange,
                            modifier = Modifier.widthIn(min = 190.dp, max = 230.dp),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SubmissionFilterPills(
                            filter = filter,
                            allCount = allCount,
                            pendingCount = pendingCount,
                            approvedCount = approvedCount,
                            rejectedCount = rejectedCount,
                            onFilterChange = onFilterChange,
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        )
                        ArtworkInlineSearchField(
                            query = searchQuery,
                            placeholder = stringResource(Res.string.artwork_pr_search_placeholder),
                            onQueryChange = onSearchQueryChange,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item(key = "pr_filter_empty") {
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
                items(filteredItems, key = { it.reviewId }) { item ->
                    SubmissionStreamRow(
                        item = item,
                        isWide = isWide,
                        onClick = { onItemClick(item) },
                    )
                }
                if (hasMore && filter == SubmissionStatusFilter.ALL && searchQuery.isBlank()) {
                    item(key = "pr_load_more") {
                        LoadMoreItem(
                            hasMore = true,
                            isLoading = loadingMore,
                        )
                    }
                }
            }

            listTailSpacerItem()
        }
    }
}

@Composable
private fun SubmissionFilterPills(
    filter: SubmissionStatusFilter,
    allCount: Int,
    pendingCount: Int,
    approvedCount: Int,
    rejectedCount: Int,
    onFilterChange: (SubmissionStatusFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SubmissionFilterPill(
            label = "${stringResource(Res.string.artwork_filter_all)} $allCount",
            selected = filter == SubmissionStatusFilter.ALL,
            onClick = { onFilterChange(SubmissionStatusFilter.ALL) },
        )
        SubmissionFilterPill(
            label = "${stringResource(Res.string.review_status_pending)} $pendingCount",
            selected = filter == SubmissionStatusFilter.PENDING,
            onClick = { onFilterChange(SubmissionStatusFilter.PENDING) },
        )
        if (rejectedCount > 0 || filter == SubmissionStatusFilter.REJECTED) {
            SubmissionFilterPill(
                label = "${stringResource(Res.string.review_status_rejected)} $rejectedCount",
                selected = filter == SubmissionStatusFilter.REJECTED,
                onClick = { onFilterChange(SubmissionStatusFilter.REJECTED) },
            )
        }
        SubmissionFilterPill(
            label = "${stringResource(Res.string.review_status_approved)} $approvedCount",
            selected = filter == SubmissionStatusFilter.APPROVED,
            onClick = { onFilterChange(SubmissionStatusFilter.APPROVED) },
        )
    }
}

@Composable
private fun SubmissionFilterPill(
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
internal fun SubmissionStatusBadge(
    status: Int,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    val dark = LocalDarkMode.current
    val (fg, label) = when (status) {
        PublishModule.SongPublishReviewBrief.STATUS_PENDING ->
            (if (dark) Color(0xFF729FF0) else Color(0xFF3465C5)) to stringResource(Res.string.review_status_pending)
        PublishModule.SongPublishReviewBrief.STATUS_APPROVED ->
            (if (dark) Color(0xFF47B868) else Color(0xFF288542)) to stringResource(Res.string.review_status_approved)
        PublishModule.SongPublishReviewBrief.STATUS_REJECTED ->
            (if (dark) Color(0xFFE5695E) else Color(0xFFC43E32)) to stringResource(Res.string.review_status_rejected)
        else -> colors.onSurfaceVariant to stringResource(Res.string.review_unknown)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(fg.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
internal fun SubmissionStreamRow(
    item: PublishModule.SongPublishReviewBrief,
    isWide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    val typeLabel = when (item.type) {
        PublishModule.SongPublishReviewBrief.TYPE_CREATION -> stringResource(Res.string.review_type_creation)
        PublishModule.SongPublishReviewBrief.TYPE_MODIFICATION -> stringResource(Res.string.review_type_modification)
        else -> stringResource(Res.string.review_unknown)
    }
    val timeText = formatTime(
        item.reviewTime ?: item.submitTime,
        distance = true,
        precise = false,
        thresholdDay = 7,
        fullFormat = LocalDateTime.Formats.YMD,
    )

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
            coverUrl = item.coverUrl,
            titleFallback = item.title,
            isPrivate = false,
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
                    text = item.title,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                SubmissionStatusBadge(status = item.status)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.onSurface.copy(alpha = 0.06f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = typeLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            val subMeta = buildString {
                append("#")
                append(item.reviewId)
                if (item.displayId.isNotBlank()) {
                    append(" · ")
                    append(item.displayId)
                }
                if (item.subtitle.isNotBlank()) {
                    append(" · ")
                    append(item.subtitle)
                }
            }
            Text(
                text = subMeta,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!isWide) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        }

        if (isWide) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colors.onSurfaceVariant.copy(alpha = 0.55f),
        )
    }
}

internal fun samplePreviewSubmissions(): List<PublishModule.SongPublishReviewBrief> {
    val t1 = Instant.parse("2026-12-25T11:30:00Z")
    val t2 = Instant.parse("2026-12-22T09:15:00Z")
    val t3 = Instant.parse("2026-12-20T10:00:00Z")
    val t4 = Instant.parse("2026-11-11T10:00:00Z")
    return listOf(
        PublishModule.SongPublishReviewBrief(
            reviewId = 4,
            displayId = "JM-KIMI-007",
            title = "耄耋圆舞曲 Op.2",
            subtitle = "弦乐四重奏重制版（补充 LRC 歌词）",
            artist = "Eletium堆芯",
            coverUrl = "",
            submitTime = t1,
            reviewTime = null,
            status = PublishModule.SongPublishReviewBrief.STATUS_PENDING,
            type = PublishModule.SongPublishReviewBrief.TYPE_MODIFICATION,
        ),
        PublishModule.SongPublishReviewBrief(
            reviewId = 3,
            displayId = "JM-KIMI-015",
            title = "哈基米失重练习曲 (Demo)",
            subtitle = "第二版混音试投",
            artist = "Eletium堆芯",
            coverUrl = "",
            submitTime = t2,
            reviewTime = t2,
            status = PublishModule.SongPublishReviewBrief.STATUS_REJECTED,
            type = PublishModule.SongPublishReviewBrief.TYPE_MODIFICATION,
        ),
        PublishModule.SongPublishReviewBrief(
            reviewId = 2,
            displayId = "JM-KIMI-016",
            title = "曼波夜行电车",
            subtitle = "Citypop Remix",
            artist = "Eletium堆芯",
            coverUrl = "",
            submitTime = t3,
            reviewTime = t3,
            status = PublishModule.SongPublishReviewBrief.STATUS_APPROVED,
            type = PublishModule.SongPublishReviewBrief.TYPE_CREATION,
        ),
        PublishModule.SongPublishReviewBrief(
            reviewId = 1,
            displayId = "JM-KIMI-007",
            title = "耄耋圆舞曲 Op.2",
            subtitle = "弦乐四重奏初版",
            artist = "Eletium堆芯",
            coverUrl = "",
            submitTime = t4,
            reviewTime = t4,
            status = PublishModule.SongPublishReviewBrief.STATUS_APPROVED,
            type = PublishModule.SongPublishReviewBrief.TYPE_CREATION,
        ),
    )
}

@Preview(name = "My Submissions - Desktop Light", widthDp = 960, heightDp = 640)
@Composable
private fun PreviewSubmissionsWideLight() {
    PreviewTheme(darkTheme = false, background = true) {
        SubmissionsWorkspacePane(
            items = samplePreviewSubmissions(),
            filter = SubmissionStatusFilter.ALL,
            searchQuery = "",
            hasMore = false,
            loadingMore = false,
            onFilterChange = {},
            onSearchQueryChange = {},
            onItemClick = {},
            onPublishClick = {},
        )
    }
}

@Preview(name = "My Submissions - Mobile Dark", widthDp = 390, heightDp = 720)
@Composable
private fun PreviewSubmissionsCompactDark() {
    PreviewTheme(darkTheme = true, background = true) {
        SubmissionsWorkspacePane(
            items = samplePreviewSubmissions(),
            filter = SubmissionStatusFilter.ALL,
            searchQuery = "",
            hasMore = false,
            loadingMore = false,
            onFilterChange = {},
            onSearchQueryChange = {},
            onItemClick = {},
            onPublishClick = {},
        )
    }
}
