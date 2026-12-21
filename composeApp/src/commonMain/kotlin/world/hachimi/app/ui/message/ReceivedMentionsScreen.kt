package world.hachimi.app.ui.message

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.message_channel_mentions
import hachimiworld.composeapp.generated.resources.message_load_error
import hachimiworld.composeapp.generated.resources.message_load_more_failed
import hachimiworld.composeapp.generated.resources.message_mention_action_unknown
import hachimiworld.composeapp.generated.resources.message_mention_in_comment
import hachimiworld.composeapp.generated.resources.message_mention_in_moment
import hachimiworld.composeapp.generated.resources.message_mention_unknown
import hachimiworld.composeapp.generated.resources.message_mentions_empty_subtitle
import hachimiworld.composeapp.generated.resources.message_mentions_empty_title
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.CommentModule
import world.hachimi.app.api.module.MentionActor
import world.hachimi.app.api.module.MentionItem
import world.hachimi.app.api.module.MentionSource
import world.hachimi.app.api.module.MessageModule
import world.hachimi.app.api.module.ReceivedMentionItem
import world.hachimi.app.api.module.UgcPreview
import world.hachimi.app.model.ReceivedMentionsViewModel
import world.hachimi.app.model.commentsRoute
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.LoadMoreItem
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AvatarSize
import world.hachimi.app.ui.design.components.UserAvatar
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.mention.buildMentionAnnotatedString
import world.hachimi.app.ui.message.components.MessageListShown
import world.hachimi.app.ui.message.components.RemoteImage
import world.hachimi.app.ui.message.components.cardItems
import world.hachimi.app.ui.message.components.messageListShown
import world.hachimi.app.ui.message.components.unreadDot
import world.hachimi.app.ui.notification.components.NotificationListSkeleton
import world.hachimi.app.ui.notification.components.NotificationMessageState
import world.hachimi.app.ui.notification.components.RetryLine
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.listTailPadding
import world.hachimi.app.ui.util.listTailSpacerItem
import world.hachimi.app.ui.util.loadStateTransition
import world.hachimi.app.util.YMD
import world.hachimi.app.util.formatTime
import kotlin.time.Instant

/**
 * Standalone screen for "@ 我的" (`Route.Root.ReceivedMentions`).
 *
 * @since 261216
 */
@Composable
fun ReceivedMentionsScreen() {
    val navigator = LocalNavigator.current
    ScreenScaffold(
        title = { Text(stringResource(Res.string.message_channel_mentions), maxLines = 1) },
        showBack = true,
        onBack = navigator::back,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            ReceivedMentionsContent(Modifier.widthIn(max = 720.dp).fillMaxWidth())
        }
    }
}

/**
 * Mentions received in comments and moments, without the toolbar, for embedding in two-pane
 * [MessageCenterScreen] or [ReceivedMentionsScreen].
 *
 * @since 261216
 */
@Composable
fun ReceivedMentionsContent(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        start = AdaptiveScreenMargin,
        top = AdaptiveScreenMargin,
        end = AdaptiveScreenMargin,
    ),
    vm: ReceivedMentionsViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current
    LaunchedEffect(vm) { vm.mounted() }

    AnimatedContent(
        targetState = messageListShown(vm.initializeStatus, vm.items.isEmpty()),
        modifier = modifier,
        transitionSpec = { loadStateTransition() },
    ) { shown ->
        when (shown) {
            MessageListShown.Loading -> NotificationListSkeleton()
            MessageListShown.Failed -> ErrorPage(
                onRetry = { vm.retry() },
                modifier = Modifier.fillMaxSize().listTailPadding(),
                message = stringResource(Res.string.message_load_error),
            )
            MessageListShown.Empty -> {
                NotificationMessageState(
                    title = stringResource(Res.string.message_mentions_empty_title),
                    subtitle = stringResource(Res.string.message_mentions_empty_subtitle),
                    modifier = Modifier.listTailPadding(),
                    icon = Icons.Default.AlternateEmail,
                )
            }
            MessageListShown.Items -> {
                val listState = rememberLazyListState()
                LaunchedEffect(listState.canScrollForward, vm.hasMore, vm.loadingMore, vm.loadMoreFailed) {
                    if (!listState.canScrollForward && vm.hasMore && !vm.loadingMore && !vm.loadMoreFailed) {
                        vm.loadMore()
                    }
                }
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
                    cardItems(items = vm.items.toList(), key = { it.id }) { item ->
                        val destination = item.source.destinationRoute()
                        ReceivedMentionRow(
                            item = item,
                            isNew = vm.isNew(item),
                            onClick = destination?.let { route -> { navigator.push(route) } },
                        )
                    }
                    item(key = "tail") {
                        Box(Modifier.animateItem().animateContentSize()) {
                            when {
                                vm.loadMoreFailed -> RetryLine(
                                    stringResource(Res.string.message_load_more_failed),
                                    onRetry = { vm.loadMore() },
                                )
                                vm.hasMore -> LoadMoreItem(hasMore = true, isLoading = vm.loadingMore)
                            }
                        }
                    }
                    listTailSpacerItem()
                }
            }
        }
    }
}

private fun MentionSource.destinationRoute(): Route? = when (this) {
    is MentionSource.Comment -> data.target.preview.commentsRoute()
    is MentionSource.Moment -> Route.Root.MomentDetail(data.momentId)
    is MentionSource.Unknown -> null
}

@Composable
private fun ReceivedMentionRow(
    item: ReceivedMentionItem,
    isNew: Boolean,
    onClick: (() -> Unit)?,
) {
    val variant = HachimiTheme.colorScheme.onSurfaceVariant
    val primary = HachimiTheme.colorScheme.primary
    val source = item.source

    val actionLabel = stringResource(
        when (source) {
            is MentionSource.Comment -> Res.string.message_mention_in_comment
            is MentionSource.Moment -> Res.string.message_mention_in_moment
            is MentionSource.Unknown -> Res.string.message_mention_action_unknown
        }
    )
    val thumbUrl = when (source) {
        is MentionSource.Comment -> source.data.target.preview.imageUrl
        is MentionSource.Moment -> source.data.imageThumbUrl
        is MentionSource.Unknown -> null
    }
    val contextLabel = when (source) {
        is MentionSource.Comment -> source.data.target.preview.headline.takeIf { it.isNotBlank() }?.let { "《$it》" }
        is MentionSource.Moment, is MentionSource.Unknown -> null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .unreadDot(isNew)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        UserAvatar(
            avatarUrl = item.actor.avatarUrl,
            size = AvatarSize.Medium,
            isCreator = item.actor.isCreator,
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(item.actor.username) }
                        append(" ")
                        withStyle(SpanStyle(color = variant)) { append(actionLabel) }
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatTime(item.createTime, distance = true, precise = false, fullFormat = LocalDateTime.Formats.YMD),
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = variant,
                )
            }
            when (source) {
                is MentionSource.Comment -> {
                    Text(
                        text = buildMentionAnnotatedString(source.data.comment.content, source.data.comment.mentions, primary),
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                is MentionSource.Moment -> {
                    Text(
                        text = buildMentionAnnotatedString(source.data.content, source.data.mentions, primary),
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                is MentionSource.Unknown -> {
                    Text(
                        text = stringResource(Res.string.message_mention_unknown),
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = variant,
                    )
                }
            }
            if (contextLabel != null) {
                Text(
                    text = contextLabel,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = variant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!thumbUrl.isNullOrBlank()) {
            RemoteImage(thumbUrl, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
        }
    }
}

@Preview(widthDp = 360, name = "Mention in comment · New")
@Composable
private fun ReceivedCommentMentionPreview() {
    val content = "@基米观察员 副歌前面那半拍太绝了"
    PreviewTheme(background = true) {
        ReceivedMentionRow(
            item = ReceivedMentionItem(
                id = 1,
                createTime = Instant.parse("2026-12-16T08:00:00Z"),
                actor = MentionActor(2, "循环一下午", null),
                source = MentionSource.Comment(
                    MentionSource.CommentData(
                        comment = CommentModule.CommentItem(
                            id = 10,
                            targetType = CommentModule.TARGET_SONG,
                            targetId = 144,
                            rootId = null,
                            replyToId = null,
                            replyToUser = null,
                            author = CommentModule.CommentUser(2, "循环一下午", null),
                            content = content,
                            mentions = listOf(MentionItem(1, 0, 6)),
                            removed = false,
                            likeCount = 0,
                            liked = false,
                            createTime = Instant.parse("2026-12-16T08:00:00Z"),
                        ),
                        target = MessageModule.ReplyTarget(
                            targetType = CommentModule.TARGET_SONG,
                            targetId = 144,
                            preview = UgcPreview.Song("曼波小队", "", "JM-CBRN-506"),
                        ),
                    ),
                ),
            ),
            isNew = true,
            onClick = {},
        )
    }
}

@Preview(widthDp = 360, name = "Mention in moment")
@Composable
private fun ReceivedMomentMentionPreview() {
    val content = "和 @基米观察员 一起单曲循环"
    PreviewTheme(background = true) {
        ReceivedMentionRow(
            item = ReceivedMentionItem(
                id = 2,
                createTime = Instant.parse("2026-12-16T07:30:00Z"),
                actor = MentionActor(3, "耳机党", null),
                source = MentionSource.Moment(
                    MentionSource.MomentData(
                        momentId = 99,
                        content = content,
                        mentions = listOf(MentionItem(1, 2, 6)),
                        imageThumbUrl = null,
                    ),
                ),
            ),
            isNew = false,
            onClick = {},
        )
    }
}
