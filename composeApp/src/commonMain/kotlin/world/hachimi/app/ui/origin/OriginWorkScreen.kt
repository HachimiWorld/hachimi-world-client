package world.hachimi.app.ui.origin

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_count_items
import hachimiworld.composeapp.generated.resources.origin_work_songs_empty
import hachimiworld.composeapp.generated.resources.origin_work_songs_section
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.getPlatform
import world.hachimi.app.model.GlobalStore
import world.hachimi.app.model.OriginWorkViewModel
import world.hachimi.app.model.PlaySource
import world.hachimi.app.model.fromPublicDetail
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Navigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.component.TitleStyle
import world.hachimi.app.ui.component.headingListPadding
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.home.components.SongCard
import world.hachimi.app.ui.origin.components.OriginAmbientBackdrop
import world.hachimi.app.ui.origin.components.OriginDetailSkeleton
import world.hachimi.app.ui.origin.components.OriginEmptyHint
import world.hachimi.app.ui.origin.components.OriginLoadMoreRow
import world.hachimi.app.ui.origin.components.OriginSectionHeading
import world.hachimi.app.ui.origin.components.OriginWorkHeader
import world.hachimi.app.ui.util.AdaptiveListSpacing
import world.hachimi.app.ui.util.calculateGridColumns
import world.hachimi.app.ui.util.contentPaddingForMaxWidth
import world.hachimi.app.ui.util.listHeadInsetsSpacerItem
import world.hachimi.app.ui.util.listTailSpacerItem
import world.hachimi.app.ui.util.loadStateTransition

private enum class OriginWorkLoadState { Loading, Failed, Loaded }

/** One origin work and the songs on this site derived from it. @since 261201 */
@Composable
fun OriginWorkScreen(
    id: Long,
    vm: OriginWorkViewModel = koinViewModel(),
    global: GlobalStore = koinInject(),
) {
    val navigator = LocalNavigator.current
    LaunchedEffect(vm, id) {
        vm.mounted(id)
    }

    val loadState = when {
        // Nothing is shown until the first load lands, including the frame before it starts.
        vm.work != null -> OriginWorkLoadState.Loaded
        vm.failed -> OriginWorkLoadState.Failed
        else -> OriginWorkLoadState.Loading
    }

    ScreenScaffold(
        title = { Text(vm.work?.displayTitle ?: "", maxLines = 1) },
        showBack = true,
        onBack = navigator::back,
        titleStyle = TitleStyle.Revealed,
        headingInPageOnWide = true,
    ) {
        AnimatedContent(
            targetState = loadState,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = { loadStateTransition() },
        ) { state ->
            when (state) {
                OriginWorkLoadState.Loading -> OriginDetailSkeleton()
                OriginWorkLoadState.Failed -> ErrorPage(onRetry = vm::retry)
                OriginWorkLoadState.Loaded -> Content(vm, global, navigator)
            }
        }
    }
}

@Composable
private fun Content(
    vm: OriginWorkViewModel,
    global: GlobalStore,
    navigator: Navigator,
) {
    val ambientImage = vm.songs.firstOrNull()?.coverUrl?.takeIf { it.isNotBlank() }
    val playSource = PlaySource.origin(vm.workId)
    val playAll: () -> Unit = {
        if (vm.songs.isNotEmpty()) {
            global.player.playAll(vm.songs.map { GlobalStore.MusicQueueItem.fromPublicDetail(it, playSource) })
        }
    }

    Box(Modifier.fillMaxSize()) {
        OriginAmbientBackdrop(imageUrl = ambientImage)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                modifier = Modifier.fillMaxSize(),
                columns = calculateGridColumns(maxWidth),
                contentPadding = contentPaddingForMaxWidth(headingListPadding(headingInPage = true), maxWidth),
                horizontalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
                verticalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
            ) {
                listHeadInsetsSpacerItem()

                val work = vm.work
                if (work != null) {
                    item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                        OriginWorkHeader(
                            work = work,
                            canonicalSubtitle = canonicalSubtitleOf(work.displayTitle, work.canonicalTitle),
                            hasSongs = vm.songs.isNotEmpty(),
                            onArtistClick = { artistId -> navigator.push(Route.Root.OriginArtist(artistId)) },
                            onOpenLink = { getPlatform().openUrl(it) },
                            onPlayAll = playAll,
                        )
                    }
                }

                item(key = "songs_heading", span = { GridItemSpan(maxLineSpan) }) {
                    OriginSectionHeading(
                        title = stringResource(Res.string.origin_work_songs_section),
                        count = stringResource(Res.string.origin_count_items, vm.songs.size),
                    )
                }
                if (vm.songs.isEmpty()) {
                    item(key = "songs_empty", span = { GridItemSpan(maxLineSpan) }) {
                        OriginEmptyHint(stringResource(Res.string.origin_work_songs_empty))
                    }
                } else {
                    items(vm.songs, key = { it.id }) { song ->
                        SongCard(
                            modifier = Modifier.fillMaxWidth(),
                            item = song,
                            onClick = {
                                global.player.insertToQueue(
                                    GlobalStore.MusicQueueItem.fromPublicDetail(song, playSource),
                                    true,
                                    false,
                                )
                            },
                        )
                    }
                }
                if (vm.songsCursor != null) {
                    item(key = "songs_more", span = { GridItemSpan(maxLineSpan) }) {
                        OriginLoadMoreRow(
                            loading = vm.loadingMoreSongs,
                            onClick = vm::loadMoreSongs,
                        )
                    }
                }

                listTailSpacerItem()
            }
        }
    }
}

private fun canonicalSubtitleOf(
    displayTitle: String,
    canonicalTitle: String,
): String? = canonicalTitle.trim().takeIf {
    it.isNotEmpty() && !it.equals(displayTitle.trim(), ignoreCase = true)
}
