package world.hachimi.app.ui.contributor

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.artwork_lyrics_collapse
import hachimiworld.composeapp.generated.resources.artwork_lyrics_empty
import hachimiworld.composeapp.generated.resources.artwork_lyrics_expand
import hachimiworld.composeapp.generated.resources.common_delete
import hachimiworld.composeapp.generated.resources.common_more
import hachimiworld.composeapp.generated.resources.contributor_submitter
import hachimiworld.composeapp.generated.resources.review_approve
import hachimiworld.composeapp.generated.resources.review_creation_type
import hachimiworld.composeapp.generated.resources.review_decision_comment
import hachimiworld.composeapp.generated.resources.review_description_label
import hachimiworld.composeapp.generated.resources.review_detail_title
import hachimiworld.composeapp.generated.resources.review_discussion_edited
import hachimiworld.composeapp.generated.resources.review_discussion_empty
import hachimiworld.composeapp.generated.resources.review_discussion_input_placeholder
import hachimiworld.composeapp.generated.resources.review_discussion_input_supporting
import hachimiworld.composeapp.generated.resources.review_discussion_send
import hachimiworld.composeapp.generated.resources.review_discussion_sending
import hachimiworld.composeapp.generated.resources.review_discussion_title
import hachimiworld.composeapp.generated.resources.review_discussion_unknown_author
import hachimiworld.composeapp.generated.resources.review_download_audio
import hachimiworld.composeapp.generated.resources.review_duration
import hachimiworld.composeapp.generated.resources.review_empty_value
import hachimiworld.composeapp.generated.resources.review_explicit
import hachimiworld.composeapp.generated.resources.review_external_links
import hachimiworld.composeapp.generated.resources.review_id_label
import hachimiworld.composeapp.generated.resources.review_lyrics
import hachimiworld.composeapp.generated.resources.review_modify_draft
import hachimiworld.composeapp.generated.resources.review_production_crew
import hachimiworld.composeapp.generated.resources.review_reject
import hachimiworld.composeapp.generated.resources.review_status_approved
import hachimiworld.composeapp.generated.resources.review_status_pending
import hachimiworld.composeapp.generated.resources.review_status_rejected
import hachimiworld.composeapp.generated.resources.review_tags
import hachimiworld.composeapp.generated.resources.review_unknown
import hachimiworld.composeapp.generated.resources.review_view_history
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.api.module.PublishModule
import world.hachimi.app.api.module.PublishModule.SongPublishReviewBrief.Companion.STATUS_APPROVED
import world.hachimi.app.api.module.PublishModule.SongPublishReviewBrief.Companion.STATUS_PENDING
import world.hachimi.app.api.module.PublishModule.SongPublishReviewBrief.Companion.STATUS_REJECTED
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.getPlatform
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.ReviewDetailViewModel
import world.hachimi.app.model.ReviewDiff
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.DetailSkeleton
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.Pagination
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.component.TitleStyle
import world.hachimi.app.ui.creation.artwork.ArtworkCoverThumb
import world.hachimi.app.ui.creation.artwork.SubmissionStatusBadge
import world.hachimi.app.ui.creation.artwork.formatDurationMmSs
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.DropdownMenu
import world.hachimi.app.ui.design.components.DropdownMenuItem
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.ui.player.fullscreen.components.AmbientUserChip
import world.hachimi.app.ui.theme.LocalDarkMode
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.contentPaddingForMaxWidth
import world.hachimi.app.ui.util.fillMaxWidthIn
import world.hachimi.app.ui.util.listHeadInsetsSpacerItem
import world.hachimi.app.ui.util.listTailSpacerItem
import world.hachimi.app.ui.util.loadStateTransition
import world.hachimi.app.util.YMD
import world.hachimi.app.util.formatTime
import kotlin.time.Instant

@Composable
fun ReviewDetailScreen(
    reviewId: Long,
    source: ReviewScreenSource,
    vm: ReviewDetailViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current

    DisposableEffect(vm, reviewId) {
        vm.mounted(reviewId)
        onDispose { vm.dispose() }
    }

    ScreenScaffold(
        titleStyle = TitleStyle.Revealed,
        headingInPageOnWide = true,
        title = {
            Text(
                text = vm.data?.title ?: stringResource(Res.string.review_detail_title),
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

                InitializeStatus.FAILED -> ErrorPage(onRetry = { vm.refresh() })

                InitializeStatus.LOADED -> {
                    val detail = vm.data
                    if (detail != null) {
                        ReviewDetailWorkspace(
                            data = detail,
                            source = source,
                            diff = vm.diff,
                            isContributor = vm.isContributor,
                            operating = vm.operating,
                            reviewCommentInput = vm.reviewCommentInput,
                            onReviewCommentInputChange = { vm.reviewCommentInput = it },
                            onApprove = vm::approve,
                            onReject = vm::reject,
                            onModifyDraft = {
                                navigator.push(Route.Root.CreationCenter.ReviewModify(detail.reviewId))
                            },
                            onDownloadAudio = vm::download,
                            onViewHistory = {
                                when (source) {
                                    ReviewScreenSource.CREATION -> navigator.push(
                                        Route.Root.CreationCenter.ReviewHistory(detail.reviewId)
                                    )
                                    ReviewScreenSource.CONTRIBUTOR -> navigator.push(
                                        Route.Root.ContributorCenter.ReviewHistory(detail.reviewId)
                                    )
                                }
                            },
                            onUserClick = { uid -> navigator.push(Route.Root.PublicUserSpace(uid)) },
                            onOpenUrl = { url -> runCatching { getPlatform().openUrl(url) } },
                            comments = vm.comments,
                            commentTotal = vm.commentTotal,
                            commentPageIndex = vm.commentPageIndex,
                            commentPageSize = vm.commentPageSize,
                            commentsLoading = vm.commentsLoading,
                            commentsSubmitting = vm.commentsSubmitting,
                            deletingCommentId = vm.deletingCommentId,
                            commentInput = vm.commentInput,
                            onCommentInputChange = { vm.commentInput = it },
                            onSendComment = vm::createComment,
                            canDeleteComment = vm::canDeleteComment,
                            onDeleteComment = vm::deleteComment,
                            onUpdateCommentPage = vm::updateCommentPage,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReviewDetailWorkspace(
    data: PublishModule.SongPublishReviewData,
    source: ReviewScreenSource,
    diff: ReviewDiff?,
    isContributor: Boolean,
    operating: Boolean,
    reviewCommentInput: String,
    onReviewCommentInputChange: (String) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onModifyDraft: () -> Unit,
    onDownloadAudio: () -> Unit,
    onViewHistory: () -> Unit,
    onUserClick: (Long) -> Unit,
    onOpenUrl: (String) -> Unit,
    comments: List<PublishModule.ReviewCommentItem>,
    commentTotal: Long,
    commentPageIndex: Int,
    commentPageSize: Int,
    commentsLoading: Boolean,
    commentsSubmitting: Boolean,
    deletingCommentId: Long?,
    commentInput: String,
    onCommentInputChange: (String) -> Unit,
    onSendComment: () -> Unit,
    canDeleteComment: (PublishModule.ReviewCommentItem) -> Boolean,
    onDeleteComment: (Long) -> Unit,
    onUpdateCommentPage: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var lyricsExpanded by remember(data.reviewId) { mutableStateOf(false) }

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

            item(key = "review_hero") {
                ReviewOpenHero(
                    data = data,
                    source = source,
                    isWide = isWide,
                    onModifyDraft = onModifyDraft,
                    onDownloadAudio = onDownloadAudio,
                    onViewHistory = onViewHistory,
                    onSubmitterClick = { onUserClick(data.uploaderUid) },
                )
            }

            if (data.status != STATUS_PENDING || !data.reviewComment.isNullOrBlank()) {
                item(key = "review_verdict") {
                    ReviewDecisionBanner(data = data)
                }
            }

            if (data.status == STATUS_PENDING && isContributor) {
                item(key = "contributor_actions") {
                    ContributorActionPanel(
                        commentInput = reviewCommentInput,
                        onCommentInputChange = onReviewCommentInputChange,
                        operating = operating,
                        onApprove = onApprove,
                        onReject = onReject,
                    )
                }
            }

            if (diff != null) {
                item(key = "review_diff") {
                    ReviewDiffSection(diff = diff)
                }
            }

            item(key = "review_snapshot") {
                ReviewSnapshotGrid(
                    data = data,
                    isWide = isWide,
                    onUserClick = onUserClick,
                    onOpenUrl = onOpenUrl,
                )
            }

            item(key = "review_lyrics") {
                ReviewLyricsPanel(
                    lyrics = data.lyrics,
                    expanded = lyricsExpanded,
                    onToggleExpand = { lyricsExpanded = !lyricsExpanded },
                )
            }

            item(key = "review_discussion") {
                ReviewDiscussionPanel(
                    comments = comments,
                    commentTotal = commentTotal,
                    commentPageIndex = commentPageIndex,
                    commentPageSize = commentPageSize,
                    commentsLoading = commentsLoading,
                    commentsSubmitting = commentsSubmitting,
                    deletingCommentId = deletingCommentId,
                    commentInput = commentInput,
                    onCommentInputChange = onCommentInputChange,
                    onSendComment = onSendComment,
                    canDeleteComment = canDeleteComment,
                    onDeleteComment = onDeleteComment,
                    onUserClick = onUserClick,
                    onUpdateCommentPage = onUpdateCommentPage,
                )
            }

            listTailSpacerItem()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewOpenHero(
    data: PublishModule.SongPublishReviewData,
    source: ReviewScreenSource,
    isWide: Boolean,
    onModifyDraft: () -> Unit,
    onDownloadAudio: () -> Unit,
    onViewHistory: () -> Unit,
    onSubmitterClick: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val coverSize = if (isWide) 84.dp else 72.dp
    val durationStr = remember(data.durationSeconds) { formatDurationMmSs(data.durationSeconds) }
    val submitTimeStr = formatTime(
        data.submitTime,
        distance = true,
        precise = false,
        thresholdDay = 7,
        fullFormat = LocalDateTime.Formats.YMD,
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ArtworkCoverThumb(
                coverUrl = data.coverUrl,
                titleFallback = data.title,
                isPrivate = false,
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
                        text = data.title,
                        modifier = Modifier.weight(1f, fill = false),
                        style = if (isWide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    SubmissionStatusBadge(status = data.status)
                }

                if (data.subtitle.isNotBlank()) {
                    Text(
                        text = data.subtitle,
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
                        text = "#${data.reviewId}  ·  ${data.displayId}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = "$durationStr  ·  $submitTimeStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                    )
                    if (source == ReviewScreenSource.CONTRIBUTOR) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.onSurface.copy(alpha = 0.06f))
                                .clickable(onClick = onSubmitterClick)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${stringResource(Res.string.contributor_submitter)} · ${data.uploaderName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }

            if (isWide) {
                ReviewHeroActions(
                    canModify = source == ReviewScreenSource.CREATION && data.status != STATUS_APPROVED,
                    onModifyDraft = onModifyDraft,
                    onDownloadAudio = onDownloadAudio,
                    onViewHistory = onViewHistory,
                )
            }
        }

        if (!isWide) {
            ReviewHeroActions(
                canModify = source == ReviewScreenSource.CREATION && data.status != STATUS_APPROVED,
                onModifyDraft = onModifyDraft,
                onDownloadAudio = onDownloadAudio,
                onViewHistory = onViewHistory,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewHeroActions(
    canModify: Boolean,
    onModifyDraft: () -> Unit,
    onDownloadAudio: () -> Unit,
    onViewHistory: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val compactPad = PaddingValues(horizontal = 13.dp, vertical = 7.dp)

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (canModify) {
            Button(
                onClick = onModifyDraft,
                color = colors.onSurface,
                contentColor = colors.onSurfaceReverse,
                contentPadding = compactPad,
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(stringResource(Res.string.review_modify_draft))
            }
        }
        Button(onClick = onDownloadAudio, contentPadding = compactPad) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(stringResource(Res.string.review_download_audio))
        }
        Button(onClick = onViewHistory, contentPadding = compactPad) {
            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(stringResource(Res.string.review_view_history))
        }
    }
}

@Composable
private fun ReviewDecisionBanner(
    data: PublishModule.SongPublishReviewData,
) {
    val colors = HachimiTheme.colorScheme
    val dark = LocalDarkMode.current
    val (icon, tint, titleText) = when (data.status) {
        STATUS_APPROVED -> Triple(
            Icons.Filled.CheckCircle,
            if (dark) Color(0xFF47B868) else Color(0xFF288542),
            stringResource(Res.string.review_status_approved),
        )
        STATUS_REJECTED -> Triple(
            Icons.Filled.Cancel,
            if (dark) Color(0xFFE5695E) else Color(0xFFC43E32),
            stringResource(Res.string.review_status_rejected),
        )
        STATUS_PENDING -> Triple(
            Icons.Outlined.Schedule,
            if (dark) Color(0xFF729FF0) else Color(0xFF3465C5),
            stringResource(Res.string.review_status_pending),
        )
        else -> Triple(
            Icons.Outlined.Schedule,
            colors.onSurfaceVariant,
            stringResource(Res.string.review_unknown),
        )
    }
    val reviewedAt = data.reviewTime?.let {
        formatTime(it, distance = true, precise = false, thresholdDay = 7, fullFormat = LocalDateTime.Formats.YMD)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .padding(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = tint,
        )
        Column(
            modifier = Modifier.weight(1f).padding(start = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (reviewedAt != null) {
                    Text(
                        text = reviewedAt,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            if (!data.reviewComment.isNullOrBlank()) {
                Text(
                    text = "${stringResource(Res.string.review_decision_comment)}：${data.reviewComment}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ContributorActionPanel(
    commentInput: String,
    onCommentInputChange: (String) -> Unit,
    operating: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val dark = LocalDarkMode.current
    val rejectTint = if (dark) Color(0xFFE5695E) else Color(0xFFC43E32)

    ReviewSurfacePanel {
        Text(
            text = stringResource(Res.string.review_decision_comment),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
        )
        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = commentInput,
            onValueChange = onCommentInputChange,
            shape = RoundedCornerShape(12.dp),
            containerColor = colors.onSurface.copy(alpha = 0.05f),
            minLines = 2,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onApprove,
                enabled = !operating,
                color = colors.onSurface,
                contentColor = colors.onSurfaceReverse,
            ) {
                Text(stringResource(Res.string.review_approve))
            }
            Button(
                onClick = onReject,
                enabled = !operating,
                color = rejectTint.copy(alpha = 0.14f),
                contentColor = rejectTint,
            ) {
                Text(stringResource(Res.string.review_reject))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewSnapshotGrid(
    data: PublishModule.SongPublishReviewData,
    isWide: Boolean,
    onUserClick: (Long) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val durationStr = remember(data.durationSeconds) { formatDurationMmSs(data.durationSeconds) }

    val leftContent: @Composable () -> Unit = {
        ReviewFieldBlock(title = stringResource(Res.string.review_creation_type)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = creationTypeText(data.creationType),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                data.originInfos.forEach { origin ->
                    val label = listOfNotNull(
                        originTypeText(origin.originType),
                        origin.title?.takeIf { it.isNotBlank() },
                        origin.artist?.takeIf { it.isNotBlank() },
                        origin.songDisplayId?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    val url = origin.url?.takeIf { it.isNotBlank() }
                    if (url != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.onSurface.copy(alpha = 0.055f))
                                .clickable { onOpenUrl(url) }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = colors.onSurfaceVariant,
                            )
                        }
                    } else if (label.isNotBlank()) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        ReviewFieldBlock(title = stringResource(Res.string.review_production_crew)) {
            if (data.productionCrew.isEmpty()) {
                Text(
                    text = data.uploaderName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    data.productionCrew.forEach { member ->
                        val name = member.personName?.takeIf { it.isNotBlank() }
                            ?: member.uid?.let { "UID $it" }.orEmpty()
                        val chipText = if (name.isNotBlank()) "${member.role} · $name" else member.role
                        val uid = member.uid
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.onSurface.copy(alpha = if (uid != null) 0.06f else 0.045f))
                                .then(if (uid != null) Modifier.clickable { onUserClick(uid) } else Modifier)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = chipText,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (uid != null) colors.onSurface else colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (data.tags.isNotEmpty()) {
            ReviewFieldBlock(title = stringResource(Res.string.review_tags)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    data.tags.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.onSurface.copy(alpha = 0.055f))
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "# ${tag.name}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }

    val rightContent: @Composable () -> Unit = {
        ReviewFieldBlock(title = stringResource(Res.string.review_id_label)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = data.displayId,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    color = colors.onSurface,
                )
                Text(
                    text = "${stringResource(Res.string.review_duration)} $durationStr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = "${stringResource(Res.string.review_explicit)}：${explicitText(data.explicit)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }

        if (data.externalLink.isNotEmpty()) {
            ReviewFieldBlock(title = stringResource(Res.string.review_external_links)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    data.externalLink.forEach { link ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.onSurface.copy(alpha = 0.055f))
                                .clickable { onOpenUrl(link.url) }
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

        ReviewFieldBlock(title = stringResource(Res.string.review_description_label)) {
            Text(
                text = data.description.ifBlank { stringResource(Res.string.review_empty_value) },
                style = MaterialTheme.typography.bodyMedium,
                color = if (data.description.isBlank()) colors.onSurfaceVariant else colors.onSurface.copy(alpha = 0.86f),
            )
        }
    }

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ReviewSurfacePanel(modifier = Modifier.weight(1.1f).fillMaxHeight()) { leftContent() }
            ReviewSurfacePanel(modifier = Modifier.weight(1f).fillMaxHeight()) { rightContent() }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ReviewSurfacePanel { leftContent() }
            ReviewSurfacePanel { rightContent() }
        }
    }
}

@Composable
private fun ReviewLyricsPanel(
    lyrics: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    ReviewSurfacePanel {
        ReviewFieldBlock(title = stringResource(Res.string.review_lyrics)) {
            if (lyrics.isBlank()) {
                Text(
                    text = stringResource(Res.string.artwork_lyrics_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            } else {
                val lines = remember(lyrics) { lyrics.lines() }
                val canCollapse = lines.size > 6
                val displayed = remember(lines, expanded) {
                    if (!canCollapse || expanded) lyrics else lines.take(6).joinToString("\n")
                }
                SelectionContainer {
                    Text(
                        text = displayed,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = colors.onSurfaceVariant,
                    )
                }
                if (canCollapse) {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.onSurface.copy(alpha = 0.055f))
                            .clickable(onClick = onToggleExpand)
                            .padding(vertical = 5.dp, horizontal = 10.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (expanded) Res.string.artwork_lyrics_collapse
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

@Composable
private fun ReviewDiscussionPanel(
    comments: List<PublishModule.ReviewCommentItem>,
    commentTotal: Long,
    commentPageIndex: Int,
    commentPageSize: Int,
    commentsLoading: Boolean,
    commentsSubmitting: Boolean,
    deletingCommentId: Long?,
    commentInput: String,
    onCommentInputChange: (String) -> Unit,
    onSendComment: () -> Unit,
    canDeleteComment: (PublishModule.ReviewCommentItem) -> Boolean,
    onDeleteComment: (Long) -> Unit,
    onUserClick: (Long) -> Unit,
    onUpdateCommentPage: (Int, Int) -> Unit,
) {
    val colors = HachimiTheme.colorScheme

    ReviewSurfacePanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(Res.string.review_discussion_title, commentTotal),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (commentsLoading) {
                CircularProgressIndicator(Modifier.size(16.dp))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = commentInput,
                onValueChange = onCommentInputChange,
                shape = RoundedCornerShape(12.dp),
                containerColor = colors.onSurface.copy(alpha = 0.05f),
                placeholder = {
                    Text(
                        text = stringResource(Res.string.review_discussion_input_placeholder),
                        color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                },
                supportingText = {
                    Text(
                        text = stringResource(Res.string.review_discussion_input_supporting),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                },
                minLines = 2,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = onSendComment,
                    enabled = !commentsSubmitting,
                    color = colors.onSurface.copy(alpha = 0.09f),
                    contentColor = colors.onSurface,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    if (commentsSubmitting) {
                        CircularProgressIndicator(Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.review_discussion_sending))
                    } else {
                        Text(stringResource(Res.string.review_discussion_send))
                    }
                }
            }
        }

        if (comments.isEmpty() && !commentsLoading) {
            Text(
                text = stringResource(Res.string.review_discussion_empty),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                comments.forEach { item ->
                    ReviewDiscussionItem(
                        item = item,
                        deleting = deletingCommentId == item.id,
                        canDelete = canDeleteComment(item),
                        onDelete = { onDeleteComment(item.id) },
                        onNavToUserClick = onUserClick,
                    )
                }
            }
        }

        if (commentTotal > commentPageSize) {
            Pagination(
                modifier = Modifier.fillMaxWidth(),
                total = commentTotal.toInt(),
                pageIndex = commentPageIndex,
                pageSize = commentPageSize,
                onPageChange = onUpdateCommentPage,
            )
        }
    }
}

@Composable
private fun ReviewDiscussionItem(
    item: PublishModule.ReviewCommentItem,
    canDelete: Boolean,
    deleting: Boolean,
    onDelete: () -> Unit,
    onNavToUserClick: (Long) -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.onSurface.copy(alpha = 0.045f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val author = item.author
            if (author != null) {
                val avatar = author.avatarUrl?.let {
                    rememberAsyncImagePainter(
                        ImageRequest.Builder(LocalPlatformContext.current)
                            .httpHeaders(CoilHeaders)
                            .crossfade(true)
                            .data(it)
                            .build()
                    )
                }
                AmbientUserChip(
                    onClick = { onNavToUserClick(author.uid) },
                    avatar = avatar,
                    name = author.username,
                )
            } else {
                Text(
                    text = stringResource(Res.string.review_discussion_unknown_author),
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = buildString {
                    append(formatTime(item.createTime, distance = true, precise = false, thresholdDay = 3))
                    if (item.updateTime != item.createTime) {
                        append(" · ")
                        append(stringResource(Res.string.review_discussion_edited))
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )

            if (canDelete) {
                Box {
                    var expanded by remember { mutableStateOf(false) }
                    if (deleting) {
                        CircularProgressIndicator(Modifier.size(14.dp))
                    } else {
                        HachimiIconButton(onClick = { expanded = true }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = stringResource(Res.string.common_more),
                            )
                        }
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                        ) {
                            DropdownMenuItem(
                                onClick = {
                                    expanded = false
                                    onDelete()
                                },
                                text = { Text(stringResource(Res.string.common_delete)) },
                            )
                        }
                    }
                }
            }
        }

        SelectionContainer {
            Text(text = item.content, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ReviewSurfacePanel(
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        content()
    }
}

@Composable
private fun ReviewFieldBlock(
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

internal fun samplePreviewReviewDetail(
    status: Int = STATUS_REJECTED,
    reviewComment: String? = "音频末尾含有约 8 秒空白静音，建议裁切后重新上传提交。",
) = PublishModule.SongPublishReviewData(
    reviewId = 3L,
    submitTime = Instant.parse("2026-12-22T09:15:00Z"),
    reviewTime = if (status == STATUS_PENDING) null else Instant.parse("2026-12-22T14:20:00Z"),
    reviewComment = reviewComment,
    status = status,
    displayId = "JM-KIMI-015",
    title = "哈基米失重练习曲 (Demo)",
    subtitle = "第二版混音试投",
    description = "针对低频合成器与鼓组平衡做了二次混音调整。",
    durationSeconds = 134,
    lyrics = "[00:00.00] 失重节拍 Demo 试听\n[00:08.50] 穿过深夜的站台灯光",
    uploaderUid = 1L,
    uploaderName = "Eletium堆芯",
    audioUrl = "",
    coverUrl = "",
    tags = listOf(SongModule.TagItem(4, "Lo-Fi", null)),
    productionCrew = listOf(
        SongModule.SongProductionCrew(1L, "编曲 / 混音", 1L, "Eletium堆芯"),
        SongModule.SongProductionCrew(2L, "母带处理", null, "Kimi Studio"),
    ),
    creationType = 1,
    originInfos = listOf(
        SongModule.CreationTypeInfo(
            songDisplayId = null,
            title = "曼波之歌",
            artist = "诗歌剧",
            url = "https://www.bilibili.com/video/BV1xx411c7mD",
            originType = 0,
        )
    ),
    externalLink = listOf(
        SongModule.ExternalLink("Bilibili", "https://www.bilibili.com/video/BV1xx411c7mD")
    ),
    explicit = false,
)

internal fun samplePreviewReviewDiff() = ReviewDiff(
    title = null,
    subtitle = ReviewDiff.Change("未定稿混音备份", "第二版混音试投"),
    description = null,
    cover = null,
    audioReplaced = true,
    duration = null,
    creationType = null,
    explicit = null,
    originInfos = null,
    tags = null,
    productionCrew = null,
    lyrics = null,
    externalLinks = null,
)

@Preview(name = "Review Detail - Creator Rejected Dark", widthDp = 960, heightDp = 780)
@Composable
private fun PreviewReviewDetailRejectedDark() {
    PreviewTheme(darkTheme = true, background = true) {
        ReviewDetailWorkspace(
            data = samplePreviewReviewDetail(status = STATUS_REJECTED),
            source = ReviewScreenSource.CREATION,
            diff = samplePreviewReviewDiff(),
            isContributor = false,
            operating = false,
            reviewCommentInput = "",
            onReviewCommentInputChange = {},
            onApprove = {},
            onReject = {},
            onModifyDraft = {},
            onDownloadAudio = {},
            onViewHistory = {},
            onUserClick = {},
            onOpenUrl = {},
            comments = listOf(
                PublishModule.ReviewCommentItem(
                    id = 1L,
                    reviewId = 3L,
                    author = null,
                    content = "收到，今晚把结尾静音段裁掉重新上传。",
                    createTime = Instant.parse("2026-12-22T15:00:00Z"),
                    updateTime = Instant.parse("2026-12-22T15:00:00Z"),
                )
            ),
            commentTotal = 1L,
            commentPageIndex = 0,
            commentPageSize = 20,
            commentsLoading = false,
            commentsSubmitting = false,
            deletingCommentId = null,
            commentInput = "",
            onCommentInputChange = {},
            onSendComment = {},
            canDeleteComment = { true },
            onDeleteComment = {},
            onUpdateCommentPage = { _, _ -> },
        )
    }
}

@Preview(name = "Review Detail - Mobile Pending Light", widthDp = 390, heightDp = 800)
@Composable
private fun PreviewReviewDetailMobileLight() {
    PreviewTheme(darkTheme = false, background = true) {
        ReviewDetailWorkspace(
            data = samplePreviewReviewDetail(status = STATUS_PENDING, reviewComment = null),
            source = ReviewScreenSource.CREATION,
            diff = null,
            isContributor = false,
            operating = false,
            reviewCommentInput = "",
            onReviewCommentInputChange = {},
            onApprove = {},
            onReject = {},
            onModifyDraft = {},
            onDownloadAudio = {},
            onViewHistory = {},
            onUserClick = {},
            onOpenUrl = {},
            comments = emptyList(),
            commentTotal = 0L,
            commentPageIndex = 0,
            commentPageSize = 20,
            commentsLoading = false,
            commentsSubmitting = false,
            deletingCommentId = null,
            commentInput = "",
            onCommentInputChange = {},
            onSendComment = {},
            canDeleteComment = { false },
            onDeleteComment = {},
            onUpdateCommentPage = { _, _ -> },
        )
    }
}
