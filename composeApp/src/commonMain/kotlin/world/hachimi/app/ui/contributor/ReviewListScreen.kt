package world.hachimi.app.ui.contributor

import androidx.compose.foundation.layout.fillMaxWidth
import world.hachimi.app.ui.design.HachimiTheme
import androidx.compose.ui.text.style.TextAlign
import hachimiworld.composeapp.generated.resources.review_list_empty
import world.hachimi.app.ui.util.loadStateTransition
import world.hachimi.app.ui.component.RefreshingIndicator
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.PlainListSkeleton
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.contributor_not_contributor
import hachimiworld.composeapp.generated.resources.review_list_title
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.ReviewViewModel
import world.hachimi.app.nav.HandleNavigationRequests
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.ui.component.Pagination
import world.hachimi.app.ui.component.ReviewItem
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.insets.multiplatformStatusBarsPadding
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.fillMaxWidthIn
import world.hachimi.app.ui.util.listTailPadding

@Composable
fun ReviewListScreen(
    vm: ReviewViewModel = koinViewModel()
) {
    val navigator = LocalNavigator.current
    HandleNavigationRequests(vm.navigationRequests, navigator)

    DisposableEffect(vm) {
        vm.mounted()
        onDispose {
            vm.dispose()
        }
    }

    ScreenScaffold(
        title = { Text(stringResource(Res.string.review_list_title, vm.total), maxLines = 1) },
        showBack = true,
        onBack = navigator::back,
    ) {
        AnimatedContent(vm.initializeStatus, modifier = Modifier.fillMaxSize(), transitionSpec = { loadStateTransition() }) {
            when (it) {
                InitializeStatus.INIT -> PlainListSkeleton(leading = null)

                InitializeStatus.FAILED -> ErrorPage(onRetry = { vm.retry() })
                InitializeStatus.LOADED -> Box(Modifier.fillMaxSize()) {
                    if (vm.isContributor) Content(vm)
                    else NotContributor()
                }
            }
        }
    }
}

@Preview
@Composable
private fun NotContributor() {
    Text(
        modifier = Modifier.fillMaxSize().wrapContentSize(),
        text = stringResource(Res.string.contributor_not_contributor)
    )
}

@Composable
private fun Content(vm: ReviewViewModel) {
    Column(
        Modifier.fillMaxSize()
            .multiplatformStatusBarsPadding()
            .listTailPadding()
            .padding(vertical = 24.dp),
        Arrangement.spacedBy(16.dp)
    ) {
        Box(Modifier.weight(1f)) {
            LazyColumn() {
                if (vm.items.isEmpty()) item(key = "empty") {
                    Text(
                        text = stringResource(Res.string.review_list_empty),
                        modifier = Modifier.animateItem().fillMaxWidth().padding(vertical = 64.dp),
                        textAlign = TextAlign.Center,
                        color = HachimiTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(vm.items, key = { item -> item.reviewId }) { item ->
                    ReviewItem(
                        modifier = Modifier.animateItem().fillMaxWidthIn(),
                        coverUrl = item.coverUrl,
                        title = item.title,
                        subtitle = item.subtitle,
                        artist = item.artist,
                        submitTime = item.submitTime,
                        status = item.status,
                        onClick = { vm.detail(item) },
                        id = item.reviewId,
                        type = item.type
                    )
                }
            }
            RefreshingIndicator(isRefreshing = vm.loading)
        }

        // Pagination
        Pagination(
            modifier = Modifier.padding(horizontal = AdaptiveScreenMargin).fillMaxWidthIn(),
            total = vm.total.toInt(),
            currentPage = vm.currentPage,
            pageSize = vm.pageSize,
            pageSizes = remember { listOf(10, 20, 30) },
            pageSizeChange = { vm.updatePageSize(it) },
            pageChange = { vm.goToPage(it) }
        )
    }
}

