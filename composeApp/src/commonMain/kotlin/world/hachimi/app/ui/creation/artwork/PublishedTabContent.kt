package world.hachimi.app.ui.creation.artwork

import world.hachimi.app.ui.util.loadStateTransition
import world.hachimi.app.ui.component.RefreshingIndicator
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.PlainListSkeleton
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.artwork_badge_platform_hidden
import hachimiworld.composeapp.generated.resources.artwork_badge_private
import hachimiworld.composeapp.generated.resources.artwork_my_songs
import hachimiworld.composeapp.generated.resources.artwork_publish_time
import hachimiworld.composeapp.generated.resources.publish_screen_title_create
import hachimiworld.composeapp.generated.resources.song_cover_cd
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.datetime.LocalDateTime
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.model.GlobalStore
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.PublishedTabViewModel
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.Pagination
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.LocalContentColor
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.TopWithFooter
import world.hachimi.app.ui.util.listTailPadding
import world.hachimi.app.util.YMD
import world.hachimi.app.util.formatTime
import kotlin.time.Instant

@Composable
fun PublishedTabContent(
    vm: PublishedTabViewModel = koinViewModel(),
    global: GlobalStore = koinInject()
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
    ) {
        when (it) {
            InitializeStatus.INIT -> PlainListSkeleton(header = true, headerAction = true)
            InitializeStatus.FAILED -> ErrorPage(onRetry = { vm.retry() })
            InitializeStatus.LOADED -> Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = TopWithFooter
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(AdaptiveScreenMargin),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                modifier = Modifier.weight(1f),
                                text = stringResource(Res.string.artwork_my_songs, vm.total),
                                style = MaterialTheme.typography.titleLarge
                            )

                            Button(onClick = {
                                navigator.push(Route.Root.CreationCenter.Publish)
                            }) {
                                Text(stringResource(Res.string.publish_screen_title_create))
                            }
                        }
                    }
                    items(vm.songs, { it.id }) { item ->
                        ArtworkItem(
                            id = item.id,
                            jmid = item.displayId,
                            coverUrl = item.coverUrl,
                            title = item.title,
                            subtitle = item.subtitle,
                            createTime = item.createTime,
                            isPrivate = item.isPrivate,
                            isHidden = item.isHidden,
                            onClick = { navigator.push(Route.Root.CreationCenter.ArtworkDetail(item.id)) }
                        )
                    }
                    item {
                        Pagination(
                            modifier = Modifier.fillMaxWidth().padding(AdaptiveScreenMargin)
                                .listTailPadding(),
                            total = vm.total.toInt(),
                            currentPage = vm.currentPage,
                            pageSize = vm.pageSize,
                            pageSizeChange = { vm.setPage(it, vm.currentPage) },
                            pageChange = { vm.setPage(vm.pageSize, it) }
                        )
                    }
                }
                RefreshingIndicator(isRefreshing = vm.loading)
            }
        }
    }
}


@Composable
internal fun ArtworkVisibilityBadges(
    isPrivate: Boolean,
    isHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!isPrivate && !isHidden) return
    val colors = HachimiTheme.colorScheme
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(visible = isHidden) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.primary.copy(alpha = 0.14f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.artwork_badge_platform_hidden),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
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
    }
}

@Composable
internal fun ArtworkItem(
    id: Long,
    jmid: String,
    coverUrl: String,
    title: String,
    subtitle: String,
    createTime: Instant,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrivate: Boolean = false,
    isHidden: Boolean = false,
) {
    Row(
        modifier = modifier.clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = jmid, style = MaterialTheme.typography.labelSmall)
                ArtworkVisibilityBadges(isPrivate = isPrivate, isHidden = isHidden)
            }
            Row(
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Surface(Modifier.size(42.dp), RoundedCornerShape(8.dp), LocalContentColor.current.copy(0.12f)) {
                    AsyncImage(
                        modifier = Modifier.fillMaxSize(),
                        model = ImageRequest.Builder(LocalPlatformContext.current)
                            .httpHeaders(CoilHeaders)
                            .data(coverUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(Res.string.song_cover_cd),
                        contentScale = ContentScale.Crop
                    )
                }

                Column(Modifier.padding(start = 16.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = stringResource(Res.string.artwork_publish_time), style = MaterialTheme.typography.bodySmall)
            Text(
                text = formatTime(
                    createTime,
                    distance = true,
                    precise = false,
                    fullFormat = LocalDateTime.Formats.YMD
                ), style = MaterialTheme.typography.bodySmall
            )
        }
    }

}

@Composable
internal fun PublishedArtworkListPreviewContent() {
    val sampleTime = remember { Instant.parse("2026-12-01T00:00:00Z") }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        ArtworkItem(
            id = 1,
            jmid = "JM-KIMI-001",
            coverUrl = "",
            title = "哈基米南北绿豆交响曲",
            subtitle = "公开发布状态",
            createTime = sampleTime,
            isPrivate = false,
            isHidden = false,
            onClick = {},
        )
        ArtworkItem(
            id = 2,
            jmid = "JM-KIMI-002",
            coverUrl = "",
            title = "深夜电音混音实验稿",
            subtitle = "创作者设为仅自己可见",
            createTime = sampleTime,
            isPrivate = true,
            isHidden = false,
            onClick = {},
        )
        ArtworkItem(
            id = 3,
            jmid = "JM-KIMI-003",
            coverUrl = "",
            title = "待替换封面的老作品",
            subtitle = "因举报被平台隐藏",
            createTime = sampleTime,
            isPrivate = false,
            isHidden = true,
            onClick = {},
        )
        ArtworkItem(
            id = 4,
            jmid = "JM-KIMI-004",
            coverUrl = "",
            title = "双重锁定示例作品",
            subtitle = "平台隐藏且曾设为仅自己可见",
            createTime = sampleTime,
            isPrivate = true,
            isHidden = true,
            onClick = {},
        )
    }
}

@Preview(name = "Published List - Light", widthDp = 420)
@Composable
private fun PreviewLight() {
    PreviewTheme(darkTheme = false, background = true) {
        PublishedArtworkListPreviewContent()
    }
}

@Preview(name = "Published List - Dark", widthDp = 420)
@Composable
private fun PreviewDark() {
    PreviewTheme(darkTheme = true, background = true) {
        PublishedArtworkListPreviewContent()
    }
}