package world.hachimi.app.ui.contributor.origin

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_gov_artists_empty
import hachimiworld.composeapp.generated.resources.origin_gov_queue_hint
import hachimiworld.composeapp.generated.resources.origin_gov_tab_artists
import hachimiworld.composeapp.generated.resources.origin_gov_tab_works
import hachimiworld.composeapp.generated.resources.origin_gov_title
import hachimiworld.composeapp.generated.resources.origin_gov_works_empty
import hachimiworld.composeapp.generated.resources.origin_song_count
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.model.OriginQueueViewModel
import world.hachimi.app.model.OriginReviewKind
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.LoadMoreItem
import world.hachimi.app.ui.component.PlainListSkeleton
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.TabBar
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.message.components.cardItems
import world.hachimi.app.ui.origin.components.OriginArtistAvatar
import world.hachimi.app.ui.origin.components.OriginArtwork
import world.hachimi.app.ui.origin.components.OriginEmptyHint
import world.hachimi.app.ui.origin.components.OriginPill
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.InitStatusScaffold
import world.hachimi.app.ui.util.listTailSpacerItem
import world.hachimi.app.ui.util.loadStateTransition

private val KINDS = listOf(OriginReviewKind.WORK, OriginReviewKind.ARTIST)

/** The contributor's queue of unverified origin entries. @since 261204 */
@Composable
fun OriginQueueScreen(vm: OriginQueueViewModel = koinViewModel()) {
    val navigator = LocalNavigator.current
    LaunchedEffect(vm) { vm.mounted() }

    ScreenScaffold(
        title = { Text(stringResource(Res.string.origin_gov_title), maxLines = 1) },
        showBack = true,
        onBack = navigator::back,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                TabBar(
                    tabs = listOf(stringResource(Res.string.origin_gov_tab_works), stringResource(Res.string.origin_gov_tab_artists)),
                    selectedIndex = KINDS.indexOf(vm.kind),
                    onTabSelected = { vm.selectKind(KINDS[it]) },
                    modifier = Modifier.padding(horizontal = AdaptiveScreenMargin).padding(top = 8.dp),
                )
                InitStatusScaffold(
                    initializeStatus = vm.initializeStatus,
                    isLoading = false,
                    onRetryClick = vm::retry,
                    modifier = Modifier.fillMaxSize(),
                    initPage = { PlainListSkeleton(leading = 52.dp) },
                ) {
                    AnimatedContent(vm.kind, transitionSpec = { loadStateTransition() }) { kind ->
                        OriginQueueList(
                            kind = kind,
                            works = vm.works.toList(),
                            artists = vm.artists.toList(),
                            hasMore = vm.nextCursor != null,
                            loadingMore = vm.loadingMore,
                            canLoadMore = !vm.loadMoreFailed,
                            onLoadMore = vm::loadMore,
                            onOpenWork = { navigator.push(Route.Root.ContributorCenter.OriginWorkReview(it)) },
                            onOpenArtist = { navigator.push(Route.Root.ContributorCenter.OriginArtistReview(it)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OriginQueueList(
    kind: OriginReviewKind,
    works: List<OriginModule.WorkBrief>,
    artists: List<OriginModule.ArtistBrief>,
    hasMore: Boolean,
    loadingMore: Boolean,
    canLoadMore: Boolean,
    onLoadMore: () -> Unit,
    onOpenWork: (Long) -> Unit,
    onOpenArtist: (Long) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(listState.canScrollForward, hasMore, loadingMore, canLoadMore) {
        if (!listState.canScrollForward && hasMore && !loadingMore && canLoadMore) onLoadMore()
    }
    val empty = if (kind == OriginReviewKind.WORK) works.isEmpty() else artists.isEmpty()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(AdaptiveScreenMargin),
    ) {
        item(key = "hint") {
            Text(
                text = stringResource(Res.string.origin_gov_queue_hint),
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (empty) {
            item(key = "empty") {
                OriginEmptyHint(
                    stringResource(
                        if (kind == OriginReviewKind.WORK) Res.string.origin_gov_works_empty
                        else Res.string.origin_gov_artists_empty
                    )
                )
            }
        }
        when (kind) {
            OriginReviewKind.WORK -> cardItems(works, key = { it.id }) { work ->
                QueueRow(
                    title = work.displayTitle,
                    subtitle = work.artists.joinToString(" / ") { it.displayName }.ifEmpty { null },
                    songCount = work.songCount,
                    onClick = { onOpenWork(work.id) },
                ) {
                    OriginArtwork(
                        seed = work.canonicalTitle.ifBlank { work.displayTitle },
                        glyph = work.displayTitle.take(1),
                        modifier = Modifier.size(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        glyphStyle = MaterialTheme.typography.titleLarge,
                    )
                }
            }
            OriginReviewKind.ARTIST -> cardItems(artists, key = { it.id }) { artist ->
                QueueRow(
                    title = artist.displayName,
                    subtitle = artist.canonicalName.takeIf { it != artist.displayName },
                    songCount = artist.songCount,
                    onClick = { onOpenArtist(artist.id) },
                ) {
                    OriginArtistAvatar(artist, 52.dp, glyphStyle = MaterialTheme.typography.titleLarge)
                }
            }
        }
        if (hasMore) {
            item(key = "more") { LoadMoreItem(hasMore = true, isLoading = loadingMore) }
        }
        listTailSpacerItem()
    }
}

@Composable
private fun QueueRow(
    title: String,
    subtitle: String?,
    songCount: Long,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.let {
                Text(
                    text = it,
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(Modifier.padding(start = 12.dp)) {
            OriginPill(
                text = stringResource(Res.string.origin_song_count, songCount),
                background = if (songCount > 0) HachimiTheme.colorScheme.primaryContainer else HachimiTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                contentColor = if (songCount > 0) HachimiTheme.colorScheme.primary else HachimiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun previewArtist(id: Long, name: String, songs: Long = 3) = OriginModule.ArtistBrief(
    id = id,
    displayName = name,
    canonicalName = name,
    avatarUrl = null,
    status = OriginModule.STATUS_UNVERIFIED,
    songCount = songs,
)

internal fun previewWork(id: Long, title: String, artist: String?, songs: Long) = OriginModule.WorkBrief(
    id = id,
    displayTitle = title,
    canonicalTitle = title,
    releaseYear = null,
    referenceUrl = null,
    artists = listOfNotNull(artist?.let { previewArtist(id * 10, it) }),
    status = OriginModule.STATUS_UNVERIFIED,
    songCount = songs,
)

@Preview
@Composable
private fun PreviewOriginQueueWorks() {
    PreviewTheme(background = true) {
        OriginQueueList(
            kind = OriginReviewKind.WORK,
            works = listOf(
                previewWork(1, "千本桜", "黒うさP", 12),
                previewWork(2, "Tell Your World", "livetune", 4),
                previewWork(3, "不知道叫什么的歌", null, 0),
            ),
            artists = emptyList(),
            hasMore = false,
            loadingMore = false,
            canLoadMore = true,
            onLoadMore = {},
            onOpenWork = {},
            onOpenArtist = {},
        )
    }
}

@Preview
@Composable
private fun PreviewOriginQueueArtistsEmpty() {
    PreviewTheme(background = true, darkTheme = true) {
        OriginQueueList(
            kind = OriginReviewKind.ARTIST,
            works = emptyList(),
            artists = emptyList(),
            hasMore = false,
            loadingMore = false,
            canLoadMore = true,
            onLoadMore = {},
            onOpenWork = {},
            onOpenArtist = {},
        )
    }
}
