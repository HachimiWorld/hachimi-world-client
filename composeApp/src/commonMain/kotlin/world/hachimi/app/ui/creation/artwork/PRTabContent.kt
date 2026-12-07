package world.hachimi.app.ui.creation.artwork

import world.hachimi.app.ui.util.loadStateTransition
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.PlainListSkeleton
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.artwork_all_submissions
import hachimiworld.composeapp.generated.resources.artwork_submissions_empty
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.model.GlobalStore
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.MyPRViewModel
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.LoadMoreItem
import world.hachimi.app.ui.component.ReviewItem
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.listTailSpacerItem

@Composable
fun PRTabContent(
    vm: MyPRViewModel = koinViewModel(),
    global: GlobalStore = koinInject(),
    scrollState: LazyListState = rememberLazyListState()
) {
    val navigator = LocalNavigator.current

    DisposableEffect(vm) {
        vm.mounted()
        onDispose { vm.dispose() }
    }
    LaunchedEffect(scrollState.canScrollForward) {
        if (!scrollState.canScrollForward && !vm.loading) {
            vm.loadMore()
        }
    }
    AnimatedContent(vm.initializeStatus, modifier = Modifier.fillMaxSize(), transitionSpec = { loadStateTransition() }) {
        when (it) {
            InitializeStatus.INIT -> PlainListSkeleton(header = true)
            InitializeStatus.FAILED -> ErrorPage(onRetry = { vm.retry() })
            InitializeStatus.LOADED -> Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(AdaptiveScreenMargin),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = stringResource(Res.string.artwork_all_submissions, vm.total),
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                AnimatedContent(
                    vm.items.isEmpty(),
                    modifier = Modifier.weight(1f),
                    transitionSpec = { loadStateTransition() },
                ) { empty ->
                    if (empty) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.artwork_submissions_empty))
                        }
                    } else LazyColumn(
                        state = scrollState,
                    ) {
                        items(vm.items, key = { item -> item.reviewId }) { item ->
                            ReviewItem(
                                modifier = Modifier.animateItem().fillMaxWidth(),
                                id = item.reviewId,
                                coverUrl = item.coverUrl,
                                title = item.title,
                                subtitle = item.subtitle,
                                artist = item.artist,
                                submitTime = item.submitTime,
                                status = item.status,
                                type = item.type,
                                onClick = {
                                    navigator.push(Route.Root.CreationCenter.ReviewDetail(item.reviewId))
                                }
                            )
                        }
                        item(key = "load_more") {
                            LoadMoreItem(Modifier.animateItem(), hasMore = !vm.noMoreData, isLoading = vm.loadingMore)
                        }
                        listTailSpacerItem()
                    }
                }
            }
        }
    }
}
