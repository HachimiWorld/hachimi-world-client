package world.hachimi.app.ui.recentplay

import world.hachimi.app.ui.design.HachimiTheme
import androidx.compose.ui.text.style.TextAlign
import hachimiworld.composeapp.generated.resources.recent_play_empty
import world.hachimi.app.ui.component.SongListSkeleton
import world.hachimi.app.ui.component.LocalPageTitleShown
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.recent_play_title
import hachimiworld.composeapp.generated.resources.song_cover_cd
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.model.RecentPlayViewModel
import world.hachimi.app.ui.component.LoadMoreItem
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.InitStatusScaffold
import world.hachimi.app.ui.util.contentPaddingForMaxWidth
import world.hachimi.app.ui.util.listHeadInsetsSpacerItem
import world.hachimi.app.ui.util.listTailSpacerItem
import world.hachimi.app.util.YMDHM
import world.hachimi.app.util.formatTime
import kotlin.time.Instant

@Composable
fun RecentPlayScreen(
    vm: RecentPlayViewModel = koinViewModel()
) {
    DisposableEffect(vm) {
        vm.mounted()
        onDispose { vm.dispose() }
    }

    val state = rememberLazyListState()
    val titleShown = LocalPageTitleShown.current
    LaunchedEffect(state.canScrollForward, vm.refreshing, vm.hasMore) {
        if (!vm.refreshing && vm.hasMore && !state.canScrollForward) {
            vm.loadMore()
        }
    }

    InitStatusScaffold(
        initializeStatus = vm.initializeStatus,
        isLoading = vm.refreshing,
        onRetryClick = { vm.retry() },
        modifier = Modifier.fillMaxSize(),
        initPage = { SongListSkeleton() },
    ) {
        BoxWithConstraints {
            LazyColumn(
                state = state,
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPaddingForMaxWidth(PaddingValues(AdaptiveScreenMargin), maxWidth)
            ) {
                listHeadInsetsSpacerItem()
                if (!titleShown) item {
                    Text(
                        modifier = Modifier.padding(bottom = 12.dp),
                        text = stringResource(Res.string.recent_play_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                if (vm.history.isEmpty()) item(key = "empty") {
                    Text(
                        text = stringResource(Res.string.recent_play_empty),
                        modifier = Modifier.animateItem().fillMaxWidth().padding(vertical = 64.dp),
                        textAlign = TextAlign.Center,
                        color = HachimiTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(vm.history, key = { item -> item.songInfo.id }) { item ->
                    RecentPlayItem(
                        modifier = Modifier.animateItem().fillMaxWidth().padding(vertical = 4.dp),
                        coverUrl = item.songInfo.coverUrl,
                        title = item.songInfo.title,
                        artist = item.songInfo.uploaderName,
                        playTime = item.playTime,
                        onPlayClick = { vm.play(item) }
                    )
                }
                if (vm.history.isNotEmpty()) item(key = "load_more") {
                    LoadMoreItem(Modifier.animateItem(), hasMore = vm.hasMore, isLoading = vm.loadingMore)
                }
                listTailSpacerItem()
            }
        }
    }
}

@Composable
private fun RecentPlayItem(
    coverUrl: String,
    title: String,
    artist: String,
    playTime: Instant,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.clickable(onClick = onPlayClick).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.onSurface.copy(0.12f),
                shape = RoundedCornerShape(8.dp)
            ) {
                AsyncImage(
                    modifier = Modifier.size(48.dp),
                    model = ImageRequest.Builder(LocalPlatformContext.current)
                        .httpHeaders(CoilHeaders)
                        .data(coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(Res.string.song_cover_cd),
                    contentScale = ContentScale.Crop
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(text = title, style = MaterialTheme.typography.bodyMedium)
                Text(text = artist, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                modifier = Modifier.padding(horizontal = 12.dp),
                text = formatTime(playTime, distance = true, precise = false, fullFormat = LocalDateTime.Formats.YMDHM),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Preview
@Composable
private fun Preview() {
    PreviewTheme(background = true) {
        RecentPlayItem(
            coverUrl = "https://example.com/cover.jpg",
            title = "Test Title",
            artist = "Test Artist",
            playTime = Instant.parse("2023-04-01T00:00:00Z"),
            onPlayClick = {},
            modifier = Modifier.fillMaxWidth()
        )
    }
}