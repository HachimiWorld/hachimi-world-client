package world.hachimi.app.ui.creation.artwork

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.artwork_jmid_prefix_badge
import hachimiworld.composeapp.generated.resources.artwork_publish_short
import hachimiworld.composeapp.generated.resources.artwork_tab_analytics
import hachimiworld.composeapp.generated.resources.artwork_tab_published
import hachimiworld.composeapp.generated.resources.artwork_tab_submissions
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.model.PublishedTabViewModel
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.creation.analytics.CreatorAnalyticsTabContent
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.HeadlineTabRow
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.insets.multiplatformStatusBarsPadding
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.fillMaxWidthIn

private enum class Tab(
    val title: StringResource
) {
    Published(Res.string.artwork_tab_published),
    Analytics(Res.string.artwork_tab_analytics),
    PR(Res.string.artwork_tab_submissions),
}

@Composable
fun MyArtworkScreen(
    publishedVm: PublishedTabViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current
    val pagerState = rememberPagerState(pageCount = { Tab.entries.size })
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .fillMaxWidthIn()
            .multiplatformStatusBarsPadding()
    ) {
        val isWide = maxWidth >= 600.dp
        val margin = AdaptiveScreenMargin
        val tabTitles = Tab.entries.map { tab ->
            val base = stringResource(tab.title)
            when (tab) {
                Tab.Published -> if (publishedVm.total > 0) "$base ${publishedVm.total}" else base
                Tab.PR -> if (publishedVm.pendingSubmissionCount > 0) "$base ${publishedVm.pendingSubmissionCount}" else base
                Tab.Analytics -> base
            }
        }

        Column(Modifier.fillMaxSize()) {
            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = margin, start = margin - 12.dp, end = margin),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    HeadlineTabRow(
                        tabs = tabTitles,
                        position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                        onTabSelected = { index ->
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                    )

                    StudioHeaderActions(
                        jmidPrefix = publishedVm.jmidPrefix,
                        onPublishClick = { navigator.push(Route.Root.CreationCenter.Publish) },
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    HeadlineTabRow(
                        tabs = tabTitles,
                        position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                        onTabSelected = { index ->
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = (margin - 12.dp).coerceAtLeast(4.dp)),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = margin, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val prefix = publishedVm.jmidPrefix
                        if (prefix != null) {
                            JmidPrefixWashTag(prefix = prefix)
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        PublishActionButton(
                            compact = true,
                            onClick = { navigator.push(Route.Root.CreationCenter.Publish) },
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) { page ->
                when (page) {
                    0 -> PublishedTabContent(vm = publishedVm)
                    1 -> CreatorAnalyticsTabContent()
                    2 -> PRTabContent()
                }
            }
        }
    }
}

@Composable
internal fun StudioHeaderActions(
    jmidPrefix: String?,
    onPublishClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (jmidPrefix != null) {
            JmidPrefixWashTag(prefix = jmidPrefix)
        }
        PublishActionButton(compact = false, onClick = onPublishClick)
    }
}

@Composable
internal fun JmidPrefixWashTag(
    prefix: String,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.onSurface.copy(alpha = 0.06f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = stringResource(Res.string.artwork_jmid_prefix_badge, prefix),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
internal fun PublishActionButton(
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier,
        color = colors.onSurface,
        contentColor = colors.onSurfaceReverse,
        contentPadding = if (compact) {
            PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        } else {
            PaddingValues(horizontal = 15.dp, vertical = 8.dp)
        },
        shape = RoundedCornerShape(12.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(stringResource(Res.string.artwork_publish_short))
    }
}

@Preview(name = "Creator Header - Wide Light", widthDp = 960, heightDp = 96)
@Composable
private fun PreviewCreatorHeaderWideLight() {
    PreviewTheme(darkTheme = false, background = true) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            HeadlineTabRow(
                tabs = listOf("已发布 4", "播放数据", "我的提交 1"),
                position = { 0f },
                onTabSelected = {},
            )
            StudioHeaderActions(jmidPrefix = "KIMI", onPublishClick = {})
        }
    }
}

@Preview(name = "Creator Header - Compact Dark", widthDp = 390, heightDp = 120)
@Composable
private fun PreviewCreatorHeaderCompactDark() {
    PreviewTheme(darkTheme = true, background = true) {
        Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            HeadlineTabRow(
                tabs = listOf("已发布 4", "播放数据", "我的提交 1"),
                position = { 0f },
                onTabSelected = {},
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                JmidPrefixWashTag(prefix = "KIMI")
                PublishActionButton(compact = true, onClick = {})
            }
        }
    }
}
