package world.hachimi.app.ui.origin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_count_items
import hachimiworld.composeapp.generated.resources.origin_work_songs_empty
import hachimiworld.composeapp.generated.resources.origin_work_songs_section
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.getPlatform
import world.hachimi.app.model.GlobalStore
import world.hachimi.app.model.OriginWorkViewModel
import world.hachimi.app.model.fromPublicDetail
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.home.components.SongCard
import world.hachimi.app.ui.origin.components.OriginEmptyHint
import world.hachimi.app.ui.origin.components.OriginLoadMoreRow
import world.hachimi.app.ui.origin.components.OriginSectionHeading
import world.hachimi.app.ui.origin.components.OriginWorkHeader
import world.hachimi.app.ui.util.AdaptiveListSpacing
import world.hachimi.app.ui.util.calculateGridColumns
import world.hachimi.app.ui.util.contentPaddingForMaxWidth
import world.hachimi.app.ui.util.listTailSpacerItem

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

    ScreenScaffold(
        title = { Text(vm.work?.displayTitle ?: "", maxLines = 1) },
        showBack = true,
        onBack = navigator::back,
    ) {
        when {
            vm.loading && vm.work == null -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            vm.failed && vm.work == null -> ErrorPage(onRetry = vm::retry)
            else -> Content(vm, global)
        }
    }
}

@Composable
private fun Content(
    vm: OriginWorkViewModel,
    global: GlobalStore,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            modifier = Modifier.fillMaxSize(),
            columns = calculateGridColumns(maxWidth),
            contentPadding = contentPaddingForMaxWidth(PaddingValues(AdaptiveListSpacing), maxWidth),
            horizontalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
            verticalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
        ) {
            val work = vm.work
            if (work != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OriginWorkHeader(
                        work = work,
                        aliases = aliasesOf(work, vm.names),
                        onOpenLink = { getPlatform().openUrl(it) },
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                OriginSectionHeading(
                    title = stringResource(Res.string.origin_work_songs_section),
                    count = stringResource(Res.string.origin_count_items, vm.songs.size),
                )
            }
            if (vm.songs.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OriginEmptyHint(stringResource(Res.string.origin_work_songs_empty))
                }
            } else {
                items(vm.songs, key = { it.id }) { song ->
                    SongCard(
                        modifier = Modifier.width(180.dp),
                        item = song,
                        onClick = {
                            global.player.insertToQueue(
                                GlobalStore.MusicQueueItem.fromPublicDetail(song),
                                true,
                                false,
                            )
                        },
                    )
                }
            }
            if (vm.songsCursor != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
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

@Composable
private fun aliasesOf(
    work: OriginModule.WorkBrief,
    names: List<OriginModule.NameItem>,
): List<String> = remember(work.id, names) {
    names
        .map { it.name }
        .filter { it != work.displayTitle }
        .distinct()
        .take(6)
}
