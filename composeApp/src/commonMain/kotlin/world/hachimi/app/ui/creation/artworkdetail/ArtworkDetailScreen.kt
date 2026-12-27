package world.hachimi.app.ui.creation.artworkdetail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import hachimiworld.composeapp.generated.resources.artwork_change_jmid_action
import hachimiworld.composeapp.generated.resources.artwork_change_jmid_title
import hachimiworld.composeapp.generated.resources.artwork_change_jmid_unavailable_text
import hachimiworld.composeapp.generated.resources.artwork_change_jmid_unavailable_title
import hachimiworld.composeapp.generated.resources.artwork_creation_type_derivative
import hachimiworld.composeapp.generated.resources.artwork_creation_type_original
import hachimiworld.composeapp.generated.resources.artwork_creation_type_tertiary
import hachimiworld.composeapp.generated.resources.artwork_creation_type_unknown
import hachimiworld.composeapp.generated.resources.artwork_crew_default_uploader
import hachimiworld.composeapp.generated.resources.artwork_details_title
import hachimiworld.composeapp.generated.resources.artwork_duration_format
import hachimiworld.composeapp.generated.resources.artwork_edit
import hachimiworld.composeapp.generated.resources.artwork_gain_format
import hachimiworld.composeapp.generated.resources.artwork_lyrics_collapse
import hachimiworld.composeapp.generated.resources.artwork_lyrics_empty
import hachimiworld.composeapp.generated.resources.artwork_lyrics_expand
import hachimiworld.composeapp.generated.resources.artwork_make_private
import hachimiworld.composeapp.generated.resources.artwork_make_private_confirm_body
import hachimiworld.composeapp.generated.resources.artwork_make_private_confirm_title
import hachimiworld.composeapp.generated.resources.artwork_make_public
import hachimiworld.composeapp.generated.resources.artwork_make_public_confirm_body
import hachimiworld.composeapp.generated.resources.artwork_make_public_confirm_title
import hachimiworld.composeapp.generated.resources.artwork_new_jmid
import hachimiworld.composeapp.generated.resources.artwork_open_comments
import hachimiworld.composeapp.generated.resources.artwork_play_preview
import hachimiworld.composeapp.generated.resources.artwork_private_notice_body
import hachimiworld.composeapp.generated.resources.artwork_private_notice_title
import hachimiworld.composeapp.generated.resources.artwork_private_under_moderation_note
import hachimiworld.composeapp.generated.resources.artwork_release_date_format
import hachimiworld.composeapp.generated.resources.artwork_section_creation
import hachimiworld.composeapp.generated.resources.artwork_section_crew
import hachimiworld.composeapp.generated.resources.artwork_section_description
import hachimiworld.composeapp.generated.resources.artwork_section_links
import hachimiworld.composeapp.generated.resources.artwork_section_lyrics
import hachimiworld.composeapp.generated.resources.artwork_section_metadata
import hachimiworld.composeapp.generated.resources.artwork_section_tags
import hachimiworld.composeapp.generated.resources.artwork_submissions_for_song_empty
import hachimiworld.composeapp.generated.resources.artwork_tab_archive
import hachimiworld.composeapp.generated.resources.artwork_tab_statistics
import hachimiworld.composeapp.generated.resources.artwork_tab_submissions_log
import hachimiworld.composeapp.generated.resources.common_cancel
import hachimiworld.composeapp.generated.resources.common_change
import hachimiworld.composeapp.generated.resources.common_close
import hachimiworld.composeapp.generated.resources.moderation_reason
import hachimiworld.composeapp.generated.resources.moderation_song_hidden_body
import hachimiworld.composeapp.generated.resources.moderation_song_hidden_title
import hachimiworld.composeapp.generated.resources.moderation_submit_modification
import hachimiworld.composeapp.generated.resources.publish_explicit_no
import hachimiworld.composeapp.generated.resources.publish_explicit_yes
import hachimiworld.composeapp.generated.resources.review_status_approved
import hachimiworld.composeapp.generated.resources.review_status_pending
import hachimiworld.composeapp.generated.resources.review_status_rejected
import hachimiworld.composeapp.generated.resources.review_type_creation
import hachimiworld.composeapp.generated.resources.review_type_modification
import hachimiworld.composeapp.generated.resources.review_unknown
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.CreatorAnalyticsModule
import world.hachimi.app.api.module.PublishModule
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.getPlatform
import world.hachimi.app.model.AnalyticsRangeOption
import world.hachimi.app.model.ArtworkDetailViewModel
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.SongAnalyticsViewModel
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.DetailSkeleton
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.component.TitleStyle
import world.hachimi.app.ui.creation.analytics.sampleSongAnalyticsResp
import world.hachimi.app.ui.creation.analytics.songAnalyticsItems
import world.hachimi.app.ui.creation.artwork.ArtworkCoverThumb
import world.hachimi.app.ui.creation.artwork.ArtworkVisibilityBadges
import world.hachimi.app.ui.creation.artwork.formatDurationMmSs
import world.hachimi.app.ui.creation.artwork.samplePreviewSongs
import world.hachimi.app.ui.creation.publish.components.FormItem
import world.hachimi.app.ui.creation.publish.components.JmidTextField
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.theme.LocalDarkMode
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.contentPaddingForMaxWidth
import world.hachimi.app.ui.util.fillMaxWidthIn
import world.hachimi.app.ui.util.listHeadInsetsSpacerItem
import world.hachimi.app.ui.util.listTailSpacerItem
import world.hachimi.app.ui.util.loadStateTransition
import world.hachimi.app.util.YMD
import world.hachimi.app.util.formatCompactCount
import world.hachimi.app.util.formatTime
import kotlin.math.roundToInt

private enum class DetailTab(
    val title: StringResource
) {
    Archive(Res.string.artwork_tab_archive),
    Statistics(Res.string.artwork_tab_statistics),
    Submissions(Res.string.artwork_tab_submissions_log),
}

@Composable
fun ArtworkDetailScreen(
    songId: Long,
    initialTab: Int = 0,
    vm: ArtworkDetailViewModel = koinViewModel(),
    analyticsVm: SongAnalyticsViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current
    var selectedTab by rememberSaveable(songId) {
        mutableIntStateOf(initialTab.coerceIn(0, DetailTab.entries.lastIndex))
    }

    DisposableEffect(songId, vm) {
        vm.mounted(songId)
        onDispose { vm.dispose() }
    }

    LaunchedEffect(songId, selectedTab, analyticsVm) {
        if (selectedTab == DetailTab.Statistics.ordinal) {
            analyticsVm.mounted(songId)
        }
    }

    ScreenScaffold(
        titleStyle = TitleStyle.Revealed,
        headingInPageOnWide = true,
        title = {
            Text(
                text = vm.detail?.title ?: stringResource(Res.string.artwork_details_title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        showBack = true,
        onBack = navigator::back,
    ) {
        AnimatedContent(
            targetState = vm.initializeStatus,
            transitionSpec = { loadStateTransition() },
            modifier = Modifier.fillMaxSize(),
        ) { status ->
            when (status) {
                InitializeStatus.INIT -> Box(
                    Modifier.fillMaxSize().fillMaxWidthIn().padding(horizontal = AdaptiveScreenMargin)
                ) {
                    DetailSkeleton()
                }

                InitializeStatus.FAILED -> ErrorPage(
                    onRetry = { vm.retry() },
                    modifier = Modifier.fillMaxSize().padding(bottom = 24.dp),
                )

                InitializeStatus.LOADED -> {
                    val detail = vm.detail
                    if (detail != null) {
                        ArtworkDetailWorkspace(
                            detail = detail,
                            hiddenReason = vm.hiddenReason,
                            commentCount = vm.commentCount,
                            songReviews = vm.songReviews,
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
                            changeOperating = vm.changeOperating,
                            visibilityOperating = vm.visibilityOperating,
                            analyticsInitializeStatus = analyticsVm.initializeStatus,
                            analytics = analyticsVm.analytics,
                            analyticsRange = analyticsVm.selectedRange,
                            analyticsRefreshing = analyticsVm.refreshing,
                            onSelectAnalyticsRange = analyticsVm::selectRange,
                            onRefreshAnalytics = analyticsVm::refresh,
                            onRetryAnalytics = analyticsVm::retry,
                            onPlayClick = vm::playPreview,
                            onEditClick = { navigator.push(Route.Root.CreationCenter.Modify(songId = detail.id)) },
                            onChangeJmidClick = vm::startChangeJmid,
                            onRequestSetPrivate = vm::requestSetPrivate,
                            onOpenComments = { navigator.push(Route.Root.SongComments(detail.displayId)) },
                            onOriginWorkClick = { workId -> navigator.push(Route.Root.OriginWork(workId)) },
                            onUserClick = { uid -> navigator.push(Route.Root.PublicUserSpace(uid)) },
                            onTagClick = { tag -> navigator.push(Route.Root.Home.Category(tag.name, tag.id)) },
                            onExternalLinkClick = { url -> runCatching { getPlatform().openUrl(url) } },
                            onReviewClick = { reviewId ->
                                navigator.push(Route.Root.CreationCenter.ReviewDetail(reviewId))
                            },
                            onPlaylistClick = { playlistId ->
                                navigator.push(Route.Root.PublicPlaylist(playlistId))
                            },
                        )
                    }
                }
            }
        }
    }

    ChangeJmidDialogHost(vm)

    ArtworkVisibilityConfirmDialog(
        targetPrivate = vm.pendingPrivateTarget,
        operating = vm.visibilityOperating,
        onConfirm = vm::confirmSetPrivate,
        onDismiss = vm::dismissSetPrivateDialog,
    )
}

@Composable
internal fun ArtworkDetailWorkspace(
    detail: SongModule.PublicSongDetail,
    hiddenReason: String?,
    commentCount: Long?,
    songReviews: List<PublishModule.SongPublishReviewBrief>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    changeOperating: Boolean,
    visibilityOperating: Boolean,
    analyticsInitializeStatus: InitializeStatus,
    analytics: CreatorAnalyticsModule.SongAnalyticsResp?,
    analyticsRange: AnalyticsRangeOption,
    analyticsRefreshing: Boolean,
    onSelectAnalyticsRange: (AnalyticsRangeOption) -> Unit,
    onRefreshAnalytics: () -> Unit,
    onRetryAnalytics: () -> Unit,
    onPlayClick: () -> Unit,
    onEditClick: () -> Unit,
    onChangeJmidClick: () -> Unit,
    onRequestSetPrivate: (Boolean) -> Unit,
    onOpenComments: () -> Unit,
    onOriginWorkClick: (Long) -> Unit,
    onUserClick: (Long) -> Unit,
    onTagClick: (SongModule.TagItem) -> Unit,
    onExternalLinkClick: (String) -> Unit,
    onReviewClick: (Long) -> Unit,
    onPlaylistClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasPendingReview = remember(songReviews) {
        songReviews.any { it.status == PublishModule.SongPublishReviewBrief.STATUS_PENDING }
    }
    var lyricsExpanded by remember(detail.id) { mutableStateOf(false) }

    val tabLabels = DetailTab.entries.map { tab ->
        val base = stringResource(tab.title)
        if (tab == DetailTab.Submissions && songReviews.isNotEmpty()) {
            "$base ${songReviews.size}"
        } else {
            base
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp
        val contentPad = contentPaddingForMaxWidth(
            PaddingValues(horizontal = AdaptiveScreenMargin, vertical = 12.dp),
            maxWidth,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPad,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            listHeadInsetsSpacerItem()

            item(key = "header") {
                ArtworkOpenHero(
                    detail = detail,
                    hasPendingReview = hasPendingReview,
                    commentCount = commentCount,
                    isWide = isWide,
                    changeOperating = changeOperating,
                    visibilityOperating = visibilityOperating,
                    onPlayClick = onPlayClick,
                    onEditClick = onEditClick,
                    onChangeJmidClick = onChangeJmidClick,
                    onRequestSetPrivate = onRequestSetPrivate,
                    onOpenComments = onOpenComments,
                )
            }

            if (detail.isHidden || detail.isPrivate) {
                item(key = "status_notice") {
                    ArtworkStatusNotices(
                        isPrivate = detail.isPrivate,
                        isHidden = detail.isHidden,
                        hiddenReason = hiddenReason,
                    )
                }
            }

            item(key = "tabs") {
                ArtworkSectionTabBar(
                    tabs = tabLabels,
                    selectedIndex = selectedTab.coerceIn(0, DetailTab.entries.lastIndex),
                    onTabSelected = onSelectTab,
                )
            }

            when (DetailTab.entries[selectedTab.coerceIn(0, DetailTab.entries.lastIndex)]) {
                DetailTab.Archive -> artworkArchiveItems(
                    detail = detail,
                    isWide = isWide,
                    lyricsExpanded = lyricsExpanded,
                    onToggleLyrics = { lyricsExpanded = !lyricsExpanded },
                    onOriginWorkClick = onOriginWorkClick,
                    onUserClick = onUserClick,
                    onTagClick = onTagClick,
                    onExternalLinkClick = onExternalLinkClick,
                )

                DetailTab.Statistics -> songAnalyticsItems(
                    initializeStatus = analyticsInitializeStatus,
                    analytics = analytics,
                    selectedRange = analyticsRange,
                    refreshing = analyticsRefreshing,
                    isWide = isWide,
                    onSelectRange = onSelectAnalyticsRange,
                    onRefresh = onRefreshAnalytics,
                    onRetry = onRetryAnalytics,
                    onPlaylistClick = onPlaylistClick,
                )

                DetailTab.Submissions -> artworkSubmissionItems(
                    reviews = songReviews,
                    onReviewClick = onReviewClick,
                )
            }

            listTailSpacerItem()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ArtworkOpenHero(
    detail: SongModule.PublicSongDetail,
    hasPendingReview: Boolean,
    commentCount: Long?,
    isWide: Boolean,
    changeOperating: Boolean,
    visibilityOperating: Boolean,
    onPlayClick: () -> Unit,
    onEditClick: () -> Unit,
    onChangeJmidClick: () -> Unit,
    onRequestSetPrivate: (Boolean) -> Unit,
    onOpenComments: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    val coverSize = if (isWide) 88.dp else 72.dp
    val releaseDate = formatTime(
        detail.releaseTime,
        distance = false,
        precise = false,
        fullFormat = LocalDateTime.Formats.YMD,
    )
    val durationStr = remember(detail.durationSeconds) { formatDurationMmSs(detail.durationSeconds) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ArtworkCoverThumb(
                coverUrl = detail.coverUrl,
                titleFallback = detail.title,
                isPrivate = detail.isPrivate,
                size = coverSize,
                cornerRadius = 16.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = detail.title,
                        modifier = Modifier.weight(1f, fill = false),
                        style = if (isWide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ArtworkVisibilityBadges(
                        isPrivate = detail.isPrivate,
                        isHidden = detail.isHidden,
                        hasPendingReview = hasPendingReview,
                        showPublic = true,
                    )
                }

                if (detail.subtitle.isNotBlank()) {
                    Text(
                        text = detail.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = detail.displayId,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                        color = colors.onSurfaceVariant,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.onSurface.copy(alpha = 0.06f))
                            .clickable(enabled = !changeOperating, onClick = onChangeJmidClick)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(11.dp),
                                tint = colors.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(Res.string.artwork_change_jmid_action),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = "$durationStr  ·  $releaseDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                    )
                }
            }

            if (isWide) {
                HeroActionButtons(
                    isPrivate = detail.isPrivate,
                    isHidden = detail.isHidden,
                    commentCount = commentCount,
                    visibilityOperating = visibilityOperating,
                    onPlayClick = onPlayClick,
                    onEditClick = onEditClick,
                    onRequestSetPrivate = onRequestSetPrivate,
                    onOpenComments = onOpenComments,
                )
            }
        }

        if (!isWide) {
            HeroActionButtons(
                isPrivate = detail.isPrivate,
                isHidden = detail.isHidden,
                commentCount = commentCount,
                visibilityOperating = visibilityOperating,
                onPlayClick = onPlayClick,
                onEditClick = onEditClick,
                onRequestSetPrivate = onRequestSetPrivate,
                onOpenComments = onOpenComments,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroActionButtons(
    isPrivate: Boolean,
    isHidden: Boolean,
    commentCount: Long?,
    visibilityOperating: Boolean,
    onPlayClick: () -> Unit,
    onEditClick: () -> Unit,
    onRequestSetPrivate: (Boolean) -> Unit,
    onOpenComments: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val compactPad = PaddingValues(horizontal = 13.dp, vertical = 7.dp)
    val commentsLabel = buildString {
        append(stringResource(Res.string.artwork_open_comments))
        if (commentCount != null && commentCount > 0L) {
            append(" ")
            append(formatCompactCount(commentCount))
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(onClick = onPlayClick, contentPadding = compactPad) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(Res.string.artwork_play_preview))
        }
        Button(
            onClick = onEditClick,
            color = colors.onSurface,
            contentColor = colors.onSurfaceReverse,
            contentPadding = compactPad,
        ) {
            Text(
                stringResource(
                    if (isHidden) Res.string.moderation_submit_modification else Res.string.artwork_edit
                )
            )
        }
        if (!isHidden) {
            Button(
                onClick = { onRequestSetPrivate(!isPrivate) },
                enabled = !visibilityOperating,
                contentPadding = compactPad,
            ) {
                Icon(
                    imageVector = if (isPrivate) Icons.Outlined.Public else Icons.Outlined.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    stringResource(
                        if (isPrivate) Res.string.artwork_make_public else Res.string.artwork_make_private
                    )
                )
            }
        }
        Button(onClick = onOpenComments, contentPadding = compactPad) {
            Icon(Icons.AutoMirrored.Outlined.Comment, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(commentsLabel)
        }
    }
}

/**
 * Left-aligned section tab bar sitting flush with the content grid (no extra 16.dp leading indent),
 * with a quiet full-width hairline beneath it so the header and active tab body stay cleanly separated.
 *
 * @since 261225
 */
@Composable
private fun ArtworkSectionTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedIndex == index
                val textColor by animateColorAsState(
                    if (isSelected) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.72f)
                )
                val barColor by animateColorAsState(
                    if (isSelected) colors.onSurface else Color.Transparent
                )
                Column(
                    modifier = Modifier
                        .clickable(indication = null, interactionSource = null) { onTabSelected(index) }
                        .padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.5.dp)
                            .background(barColor, RoundedCornerShape(2.dp)),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.onSurface.copy(alpha = 0.07f)),
        )
    }
}

private fun LazyListScope.artworkArchiveItems(
    detail: SongModule.PublicSongDetail,
    isWide: Boolean,
    lyricsExpanded: Boolean,
    onToggleLyrics: () -> Unit,
    onOriginWorkClick: (Long) -> Unit,
    onUserClick: (Long) -> Unit,
    onTagClick: (SongModule.TagItem) -> Unit,
    onExternalLinkClick: (String) -> Unit,
) {
    item(key = "archive_overview") {
        val colors = HachimiTheme.colorScheme
        val releaseDate = formatTime(
            detail.releaseTime,
            distance = false,
            precise = false,
            fullFormat = LocalDateTime.Formats.YMD,
        )
        val durationStr = remember(detail.durationSeconds) { formatDurationMmSs(detail.durationSeconds) }
        val creationTypeLabel = when (detail.creationType) {
            PublishModule.SongPublishReviewData.CREATION_TYPE_ORIGINAL -> stringResource(Res.string.artwork_creation_type_original)
            PublishModule.SongPublishReviewData.CREATION_TYPE_DERIVATION -> stringResource(Res.string.artwork_creation_type_derivative)
            PublishModule.SongPublishReviewData.CREATION_TYPE_DERIVATION_OF_DERIVATION -> stringResource(Res.string.artwork_creation_type_tertiary)
            else -> stringResource(Res.string.artwork_creation_type_unknown)
        }

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ArchiveSurfacePanel(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
                    CreationAndOriginBlock(
                        creationTypeLabel = creationTypeLabel,
                        origins = detail.originInfos,
                        onOriginWorkClick = onOriginWorkClick,
                    )
                    ProductionCrewBlock(
                        crew = detail.productionCrew,
                        uploaderName = detail.uploaderName,
                        onUserClick = onUserClick,
                    )
                    if (detail.tags.isNotEmpty()) {
                        TagsBlock(tags = detail.tags, onTagClick = onTagClick)
                    }
                }

                ArchiveSurfacePanel(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    ReleaseMetadataBlock(
                        releaseDate = releaseDate,
                        durationStr = durationStr,
                        gain = detail.gain,
                        explicit = detail.explicit,
                    )
                    if (detail.externalLinks.isNotEmpty()) {
                        ExternalLinksBlock(
                            links = detail.externalLinks,
                            onExternalLinkClick = onExternalLinkClick,
                        )
                    }
                    if (detail.description.isNotBlank()) {
                        ArchiveSection(title = stringResource(Res.string.artwork_section_description)) {
                            Text(
                                text = detail.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface.copy(alpha = 0.86f),
                            )
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ArchiveSurfacePanel {
                    CreationAndOriginBlock(
                        creationTypeLabel = creationTypeLabel,
                        origins = detail.originInfos,
                        onOriginWorkClick = onOriginWorkClick,
                    )
                    ProductionCrewBlock(
                        crew = detail.productionCrew,
                        uploaderName = detail.uploaderName,
                        onUserClick = onUserClick,
                    )
                    if (detail.tags.isNotEmpty()) {
                        TagsBlock(tags = detail.tags, onTagClick = onTagClick)
                    }
                }
                ArchiveSurfacePanel {
                    ReleaseMetadataBlock(
                        releaseDate = releaseDate,
                        durationStr = durationStr,
                        gain = detail.gain,
                        explicit = detail.explicit,
                    )
                    if (detail.externalLinks.isNotEmpty()) {
                        ExternalLinksBlock(
                            links = detail.externalLinks,
                            onExternalLinkClick = onExternalLinkClick,
                        )
                    }
                    if (detail.description.isNotBlank()) {
                        ArchiveSection(title = stringResource(Res.string.artwork_section_description)) {
                            Text(
                                text = detail.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface.copy(alpha = 0.86f),
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "archive_lyrics") {
        val colors = HachimiTheme.colorScheme
        ArchiveSurfacePanel {
            ArchiveSection(title = stringResource(Res.string.artwork_section_lyrics)) {
                if (detail.lyrics.isBlank()) {
                    Text(
                        text = stringResource(Res.string.artwork_lyrics_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    val lines = remember(detail.lyrics) { detail.lyrics.lines() }
                    val canCollapse = lines.size > 6
                    val displayedText = remember(lines, lyricsExpanded) {
                        if (!canCollapse || lyricsExpanded) detail.lyrics
                        else lines.take(6).joinToString("\n")
                    }
                    Text(
                        text = displayedText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = colors.onSurfaceVariant,
                    )
                    if (canCollapse) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.onSurface.copy(alpha = 0.055f))
                                .clickable(onClick = onToggleLyrics)
                                .padding(vertical = 5.dp, horizontal = 10.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    if (lyricsExpanded) Res.string.artwork_lyrics_collapse
                                    else Res.string.artwork_lyrics_expand
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveSurfacePanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreationAndOriginBlock(
    creationTypeLabel: String,
    origins: List<SongModule.CreationTypeInfo>,
    onOriginWorkClick: (Long) -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    ArchiveSection(title = stringResource(Res.string.artwork_section_creation)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = creationTypeLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            origins.forEach { origin ->
                val work = origin.originWork
                if (work != null) {
                    val artistJoin = work.artists.joinToString(" / ") { it.displayName }
                    val label = if (artistJoin.isNotBlank()) {
                        "${work.displayTitle} · $artistJoin"
                    } else {
                        work.displayTitle
                    }
                    SoftClickableChip(
                        text = label,
                        onClick = { onOriginWorkClick(work.id) },
                    )
                } else {
                    val fallbackText = listOfNotNull(
                        origin.title?.takeIf { it.isNotBlank() },
                        origin.artist?.takeIf { it.isNotBlank() },
                        origin.songDisplayId?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (fallbackText.isNotBlank()) {
                        Text(
                            text = fallbackText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductionCrewBlock(
    crew: List<SongModule.SongProductionCrew>,
    uploaderName: String,
    onUserClick: (Long) -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    ArchiveSection(title = stringResource(Res.string.artwork_section_crew)) {
        if (crew.isEmpty()) {
            Text(
                text = stringResource(Res.string.artwork_crew_default_uploader, uploaderName),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                crew.forEach { member ->
                    val name = member.personName?.takeIf { it.isNotBlank() } ?: member.uid?.let { "UID $it" }.orEmpty()
                    val text = if (name.isNotBlank()) "${member.role} · $name" else member.role
                    val targetUid = member.uid
                    if (targetUid != null) {
                        SoftClickableChip(text = text, onClick = { onUserClick(targetUid) })
                    } else {
                        SoftStaticChip(text = text)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsBlock(
    tags: List<SongModule.TagItem>,
    onTagClick: (SongModule.TagItem) -> Unit,
) {
    ArchiveSection(title = stringResource(Res.string.artwork_section_tags)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tags.forEach { tag ->
                SoftClickableChip(
                    text = "# ${tag.name}",
                    onClick = { onTagClick(tag) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExternalLinksBlock(
    links: List<SongModule.ExternalLink>,
    onExternalLinkClick: (String) -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    ArchiveSection(title = stringResource(Res.string.artwork_section_links)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            links.forEach { link ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.onSurface.copy(alpha = 0.055f))
                        .clickable { onExternalLinkClick(link.url) }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = link.platform.ifBlank { link.url },
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReleaseMetadataBlock(
    releaseDate: String,
    durationStr: String,
    gain: Float?,
    explicit: Boolean?,
) {
    val colors = HachimiTheme.colorScheme
    ArchiveSection(title = stringResource(Res.string.artwork_section_metadata)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(Res.string.artwork_release_date_format, releaseDate),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Text(
                text = stringResource(Res.string.artwork_duration_format, durationStr),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (gain != null) {
                val rounded = ((gain * 10f).roundToInt() / 10f).toString()
                Text(
                    text = stringResource(Res.string.artwork_gain_format, rounded),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            if (explicit != null) {
                Text(
                    text = stringResource(
                        if (explicit) Res.string.publish_explicit_yes else Res.string.publish_explicit_no
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ArchiveSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant.copy(alpha = 0.76f),
        )
        content()
    }
}

@Composable
private fun SoftClickableChip(
    text: String,
    onClick: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.onSurface.copy(alpha = 0.055f))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface,
        )
    }
}

@Composable
private fun SoftStaticChip(
    text: String,
) {
    val colors = HachimiTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.onSurface.copy(alpha = 0.045f))
            .padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurfaceVariant,
        )
    }
}

private fun LazyListScope.artworkSubmissionItems(
    reviews: List<PublishModule.SongPublishReviewBrief>,
    onReviewClick: (Long) -> Unit,
) {
    if (reviews.isEmpty()) {
        item(key = "submissions_empty") {
            val colors = HachimiTheme.colorScheme
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .padding(vertical = 40.dp, horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.artwork_submissions_for_song_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        return
    }

    items(reviews, key = { "review_${it.reviewId}" }) { item ->
        ArtworkSubmissionRow(
            item = item,
            onClick = { onReviewClick(item.reviewId) },
        )
    }
}

@Composable
private fun ArtworkSubmissionRow(
    item: PublishModule.SongPublishReviewBrief,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    val dark = LocalDarkMode.current
    val statusColor = when (item.status) {
        PublishModule.SongPublishReviewBrief.STATUS_PENDING -> if (dark) Color(0xFF729FF0) else Color(0xFF3465C5)
        PublishModule.SongPublishReviewBrief.STATUS_APPROVED -> if (dark) Color(0xFF47B868) else Color(0xFF288542)
        PublishModule.SongPublishReviewBrief.STATUS_REJECTED -> if (dark) Color(0xFFE5695E) else Color(0xFFC43E32)
        else -> colors.onSurfaceVariant
    }
    val statusIcon = when (item.status) {
        PublishModule.SongPublishReviewBrief.STATUS_PENDING -> Icons.Outlined.Schedule
        PublishModule.SongPublishReviewBrief.STATUS_APPROVED -> Icons.Filled.CheckCircle
        PublishModule.SongPublishReviewBrief.STATUS_REJECTED -> Icons.Filled.Cancel
        else -> Icons.Outlined.Schedule
    }
    val statusText = when (item.status) {
        PublishModule.SongPublishReviewBrief.STATUS_PENDING -> stringResource(Res.string.review_status_pending)
        PublishModule.SongPublishReviewBrief.STATUS_APPROVED -> stringResource(Res.string.review_status_approved)
        PublishModule.SongPublishReviewBrief.STATUS_REJECTED -> stringResource(Res.string.review_status_rejected)
        else -> stringResource(Res.string.review_unknown)
    }
    val typeText = when (item.type) {
        PublishModule.SongPublishReviewBrief.TYPE_CREATION -> stringResource(Res.string.review_type_creation)
        PublishModule.SongPublishReviewBrief.TYPE_MODIFICATION -> stringResource(Res.string.review_type_modification)
        else -> stringResource(Res.string.review_unknown)
    }
    val submitDate = formatTime(
        item.submitTime,
        distance = true,
        precise = false,
        fullFormat = LocalDateTime.Formats.YMD,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = statusIcon,
            contentDescription = statusText,
            modifier = Modifier.size(18.dp),
            tint = statusColor,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "#${item.reviewId}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.onSurface.copy(alpha = 0.06f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = typeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = buildString {
                    append(item.title)
                    if (item.subtitle.isNotBlank()) {
                        append(" · ")
                        append(item.subtitle)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = submitDate,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant.copy(alpha = 0.78f),
            maxLines = 1,
        )
    }
}

@Composable
internal fun ArtworkStatusNotices(
    isPrivate: Boolean,
    isHidden: Boolean,
    hiddenReason: String?,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    val dark = LocalDarkMode.current
    val coralTint = if (dark) Color(0xFFE5695E) else Color(0xFFC43E32)

    Column(modifier = modifier) {
        AnimatedVisibility(visible = isHidden) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Default.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = coralTint,
                    )
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            text = stringResource(Res.string.moderation_song_hidden_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(Res.string.moderation_song_hidden_body),
                            modifier = Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        if (!hiddenReason.isNullOrBlank()) {
                            Text(
                                text = stringResource(Res.string.moderation_reason, hiddenReason),
                                modifier = Modifier.padding(top = 4.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = isPrivate) {
                    Row(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(Res.string.artwork_private_under_moderation_note),
                            modifier = Modifier.padding(start = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = isPrivate && !isHidden) {
            PrivateArtworkNotice()
        }
    }
}

@Composable
internal fun PrivateArtworkNotice(
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            Icons.Outlined.Lock,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colors.onSurfaceVariant,
        )
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                stringResource(Res.string.artwork_private_notice_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                stringResource(Res.string.artwork_private_notice_body),
                modifier = Modifier.padding(top = 3.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun ArtworkVisibilityConfirmDialog(
    targetPrivate: Boolean?,
    operating: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (targetPrivate == null) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (targetPrivate) Res.string.artwork_make_private_confirm_title
                    else Res.string.artwork_make_public_confirm_title
                )
            )
        },
        text = {
            Text(
                stringResource(
                    if (targetPrivate) Res.string.artwork_make_private_confirm_body
                    else Res.string.artwork_make_public_confirm_body
                )
            )
        },
        confirmButton = {
            val colors = HachimiTheme.colorScheme
            Button(
                onClick = onConfirm,
                enabled = !operating,
                color = colors.onSurface,
                contentColor = colors.onSurfaceReverse,
            ) {
                Text(
                    stringResource(
                        if (targetPrivate) Res.string.artwork_make_private else Res.string.artwork_make_public
                    )
                )
            }
        },
        dismissButton = {
            val colors = HachimiTheme.colorScheme
            Button(
                onClick = onDismiss,
                enabled = !operating,
                color = Color.Transparent,
                contentColor = colors.onSurfaceVariant,
            ) {
                Text(stringResource(Res.string.common_cancel))
            }
        },
    )
}

@Composable
private fun ChangeJmidDialogHost(
    vm: ArtworkDetailViewModel
) {
    if (vm.showChangeJmidDialog) {
        val prefix = vm.jmidPrefix
        if (vm.changeJmidAvailable && prefix != null) {
            AlertDialog(
                modifier = Modifier.width(300.dp),
                title = { Text(stringResource(Res.string.artwork_change_jmid_title)) },
                onDismissRequest = { vm.cancelChangeJmid() },
                confirmButton = {
                    val colors = HachimiTheme.colorScheme
                    Button(
                        onClick = { vm.confirmChangeJmid() },
                        enabled = vm.jmidValid == true && !vm.changeOperating,
                        color = colors.onSurface,
                        contentColor = colors.onSurfaceReverse,
                    ) {
                        Text(stringResource(Res.string.common_change))
                    }
                },
                dismissButton = {
                    val colors = HachimiTheme.colorScheme
                    Button(
                        onClick = { vm.cancelChangeJmid() },
                        color = Color.Transparent,
                        contentColor = colors.onSurfaceVariant,
                    ) {
                        Text(stringResource(Res.string.common_cancel))
                    }
                },
                text = {
                    FormItem(header = { Text(stringResource(Res.string.artwork_new_jmid)) }) {
                        JmidTextField(
                            vm.jmidNumber,
                            prefix,
                            vm.jmidValid,
                            vm.jmidSupportText,
                            vm::updateJmidNumber
                        )
                    }
                }
            )
        } else {
            AlertDialog(
                title = { Text(stringResource(Res.string.artwork_change_jmid_unavailable_title)) },
                text = { Text(stringResource(Res.string.artwork_change_jmid_unavailable_text)) },
                onDismissRequest = { vm.cancelChangeJmid() },
                confirmButton = {
                    Button(onClick = { vm.cancelChangeJmid() }) {
                        Text(stringResource(Res.string.common_close))
                    }
                }
            )
        }
    }
}

@Composable
internal fun ArtworkDetailPreviewShowcase(
    isPrivate: Boolean,
    isHidden: Boolean,
    hiddenReason: String? = null,
    initialTab: Int = 0,
) {
    val sampleList = remember { samplePreviewSongs() }
    val base = remember(sampleList, isHidden, isPrivate) {
        when {
            isHidden -> sampleList.firstOrNull { it.isHidden } ?: sampleList.first()
            isPrivate -> sampleList.firstOrNull { it.isPrivate } ?: sampleList.first()
            else -> sampleList.first()
        }
    }
    val detail = remember(base, isPrivate, isHidden) {
        base.copy(isPrivate = isPrivate, isHidden = isHidden)
    }
    val sampleReviews = remember(detail.displayId) {
        listOf(
            PublishModule.SongPublishReviewBrief(
                reviewId = 2194L,
                displayId = detail.displayId,
                title = detail.title,
                subtitle = detail.subtitle,
                artist = detail.uploaderName,
                coverUrl = "",
                submitTime = detail.createTime,
                reviewTime = detail.releaseTime,
                status = PublishModule.SongPublishReviewBrief.STATUS_APPROVED,
                type = PublishModule.SongPublishReviewBrief.TYPE_CREATION,
            )
        )
    }
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    ArtworkDetailWorkspace(
        detail = detail,
        hiddenReason = hiddenReason,
        commentCount = 24L,
        songReviews = sampleReviews,
        selectedTab = selectedTab,
        onSelectTab = { selectedTab = it },
        changeOperating = false,
        visibilityOperating = false,
        analyticsInitializeStatus = InitializeStatus.LOADED,
        analytics = remember { sampleSongAnalyticsResp() },
        analyticsRange = AnalyticsRangeOption.THIRTY_DAYS,
        analyticsRefreshing = false,
        onSelectAnalyticsRange = {},
        onRefreshAnalytics = {},
        onRetryAnalytics = {},
        onPlayClick = {},
        onEditClick = {},
        onChangeJmidClick = {},
        onRequestSetPrivate = {},
        onOpenComments = {},
        onOriginWorkClick = {},
        onUserClick = {},
        onTagClick = {},
        onExternalLinkClick = {},
        onReviewClick = {},
        onPlaylistClick = {},
    )
}

@Preview(name = "Artwork Detail - Desktop Public Archive Light", widthDp = 960, heightDp = 720)
@Composable
private fun PreviewArtworkDetailPublicLight() {
    PreviewTheme(darkTheme = false, background = true) {
        ArtworkDetailPreviewShowcase(isPrivate = false, isHidden = false, initialTab = 0)
    }
}

@Preview(name = "Artwork Detail - Desktop Hidden Analytics Dark", widthDp = 960, heightDp = 780)
@Composable
private fun PreviewArtworkDetailHiddenStatsDark() {
    PreviewTheme(darkTheme = true, background = true) {
        ArtworkDetailPreviewShowcase(
            isPrivate = false,
            isHidden = true,
            hiddenReason = "伴奏采样来源链接缺失，请补充原曲出处说明后提交修改审核。",
            initialTab = 1,
        )
    }
}

@Preview(name = "Artwork Detail - Mobile Private Archive Dark", widthDp = 390, heightDp = 760)
@Composable
private fun PreviewArtworkDetailPrivateDark() {
    PreviewTheme(darkTheme = true, background = true) {
        ArtworkDetailPreviewShowcase(isPrivate = true, isHidden = false, initialTab = 0)
    }
}

@Preview(name = "Artwork Detail - Mobile Analytics Light", widthDp = 390, heightDp = 820)
@Composable
private fun PreviewArtworkDetailStatsMobileLight() {
    PreviewTheme(darkTheme = false, background = true) {
        ArtworkDetailPreviewShowcase(isPrivate = false, isHidden = false, initialTab = 1)
    }
}

@Preview(name = "Artwork Detail - Moderation + Private Dark", widthDp = 960, heightDp = 720)
@Composable
private fun PreviewArtworkDetailDualHiddenDark() {
    PreviewTheme(darkTheme = true, background = true) {
        ArtworkDetailPreviewShowcase(
            isPrivate = true,
            isHidden = true,
            hiddenReason = "封面图片含有第三方水印，请更换后重新提交审核。",
            initialTab = 0,
        )
    }
}
