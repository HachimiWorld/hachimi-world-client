package world.hachimi.app.ui.creation.artworkdetail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.artwork_badge_private
import hachimiworld.composeapp.generated.resources.artwork_change_jmid_title
import hachimiworld.composeapp.generated.resources.artwork_change_jmid_unavailable_text
import hachimiworld.composeapp.generated.resources.artwork_change_jmid_unavailable_title
import hachimiworld.composeapp.generated.resources.artwork_details_title
import hachimiworld.composeapp.generated.resources.artwork_edit
import hachimiworld.composeapp.generated.resources.artwork_make_private
import hachimiworld.composeapp.generated.resources.artwork_make_private_confirm_body
import hachimiworld.composeapp.generated.resources.artwork_make_private_confirm_title
import hachimiworld.composeapp.generated.resources.artwork_make_public
import hachimiworld.composeapp.generated.resources.artwork_make_public_confirm_body
import hachimiworld.composeapp.generated.resources.artwork_make_public_confirm_title
import hachimiworld.composeapp.generated.resources.artwork_new_jmid
import hachimiworld.composeapp.generated.resources.artwork_private_notice_body
import hachimiworld.composeapp.generated.resources.artwork_private_notice_title
import hachimiworld.composeapp.generated.resources.artwork_private_under_moderation_note
import hachimiworld.composeapp.generated.resources.artwork_tab_detail
import hachimiworld.composeapp.generated.resources.artwork_tab_history
import hachimiworld.composeapp.generated.resources.artwork_tab_statistics
import hachimiworld.composeapp.generated.resources.artwork_visibility_hidden_by_moderation
import hachimiworld.composeapp.generated.resources.artwork_visibility_label
import hachimiworld.composeapp.generated.resources.artwork_visibility_public
import hachimiworld.composeapp.generated.resources.common_cancel
import hachimiworld.composeapp.generated.resources.common_change
import hachimiworld.composeapp.generated.resources.common_close
import hachimiworld.composeapp.generated.resources.moderation_song_hidden_body
import hachimiworld.composeapp.generated.resources.moderation_song_hidden_title
import hachimiworld.composeapp.generated.resources.moderation_submit_modification
import hachimiworld.composeapp.generated.resources.review_id_label
import hachimiworld.composeapp.generated.resources.review_subtitle_label
import hachimiworld.composeapp.generated.resources.review_title_label
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.model.ArtworkDetailViewModel
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.DetailSkeleton
import world.hachimi.app.ui.component.DevelopingPage
import world.hachimi.app.ui.component.ErrorPage
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.component.TitleStyle
import world.hachimi.app.ui.creation.analytics.SongAnalyticsTabContent
import world.hachimi.app.ui.creation.artwork.ArtworkVisibilityBadges
import world.hachimi.app.ui.creation.publish.components.FormItem
import world.hachimi.app.ui.creation.publish.components.JmidTextField
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AccentButton
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LocalContentColor
import world.hachimi.app.ui.design.components.LocalTextStyle
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.report.ModerationNotice
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.fillMaxWidthIn
import world.hachimi.app.ui.util.listTailPadding
import world.hachimi.app.ui.util.loadStateTransition

private enum class Tab(
    val title: StringResource
) {
    Detail(Res.string.artwork_tab_detail),
    Statistics(Res.string.artwork_tab_statistics),
    ChangeHistory(Res.string.artwork_tab_history)
}

@Composable
fun ArtworkDetailScreen(
    songId: Long,
    initialTab: Int = 0,
    vm: ArtworkDetailViewModel = koinViewModel()
) {
    val navigator = LocalNavigator.current

    DisposableEffect(songId, vm) {
        vm.mounted(songId)
        onDispose { vm.dispose() }
    }

    ScreenScaffold(
        titleStyle = TitleStyle.Compact,
        title = { Text(stringResource(Res.string.artwork_details_title), maxLines = 1) },
        showBack = true,
        onBack = navigator::back
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .fillMaxWidthIn()
                .padding(horizontal = AdaptiveScreenMargin)
        ) {
            val pagerState = rememberPagerState(
                initialPage = initialTab.coerceIn(0, Tab.entries.lastIndex),
                pageCount = { Tab.entries.size },
            )
            val scope = rememberCoroutineScope()

            ArtworkStatusNotices(
                isPrivate = vm.detail?.isPrivate == true,
                isHidden = vm.detail?.isHidden == true,
                hiddenReason = vm.hiddenReason,
                onSubmitModification = { navigator.push(Route.Root.CreationCenter.Modify(songId)) },
            )

            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tab.entries.forEachIndexed { index, tab ->
                    val selected = pagerState.currentPage == index
                    if (selected) AccentButton(onClick = {}) {
                        Text(text = stringResource(tab.title), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else Button(onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(index)
                        }
                    }) {
                        Text(text = stringResource(tab.title), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            HorizontalPager(pagerState, modifier = Modifier.fillMaxWidth().weight(1f)) {
                when (it) {
                    0 -> DetailTab(vm)
                    1 -> StatisticsTab(songId)
                    2 -> HistoryTab()
                }
            }
        }
    }

    ArtworkVisibilityConfirmDialog(
        targetPrivate = vm.pendingPrivateTarget,
        operating = vm.visibilityOperating,
        onConfirm = vm::confirmSetPrivate,
        onDismiss = vm::dismissSetPrivateDialog,
    )
}

@Composable
internal fun ArtworkStatusNotices(
    isPrivate: Boolean,
    isHidden: Boolean,
    hiddenReason: String?,
    onSubmitModification: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        AnimatedVisibility(visible = isHidden) {
            Column {
                ModerationNotice(
                    title = stringResource(Res.string.moderation_song_hidden_title),
                    body = stringResource(Res.string.moderation_song_hidden_body),
                    reason = hiddenReason,
                    modifier = Modifier.padding(top = 8.dp),
                    action = {
                        AccentButton(onClick = onSubmitModification) {
                            Text(stringResource(Res.string.moderation_submit_modification))
                        }
                    },
                )
                AnimatedVisibility(visible = isPrivate) {
                    val colors = HachimiTheme.colorScheme
                    Row(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.onSurface.copy(alpha = 0.06f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(Res.string.artwork_private_under_moderation_note),
                            modifier = Modifier.padding(start = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = isPrivate && !isHidden) {
            PrivateArtworkNotice(
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
internal fun PrivateArtworkNotice(
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.onSurface.copy(alpha = 0.06f))
            .padding(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            Icons.Outlined.Lock,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = colors.onSurfaceVariant,
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                stringResource(Res.string.artwork_private_notice_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                stringResource(Res.string.artwork_private_notice_body),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailTab(vm: ArtworkDetailViewModel) {
    AnimatedContent(vm.initializeStatus, transitionSpec = { loadStateTransition() }) {
        when (it) {
            InitializeStatus.INIT -> DetailSkeleton()
            InitializeStatus.FAILED -> ErrorPage(onRetry = { vm.retry() }, modifier = Modifier.fillMaxSize().padding(bottom = 24.dp))
            InitializeStatus.LOADED -> DetailContent(vm)
        }
    }
}

@Composable
private fun StatisticsTab(songId: Long) {
    SongAnalyticsTabContent(songId = songId)
}

@Composable
private fun HistoryTab() {
    DevelopingPage()
}

@Composable
private fun DetailContent(
    vm: ArtworkDetailViewModel,
) {
    val navigator = LocalNavigator.current
    val detail = vm.detail

    if (detail != null) {
        ArtworkDetailBody(
            title = detail.title,
            subtitle = detail.subtitle,
            displayId = detail.displayId,
            isPrivate = detail.isPrivate,
            isHidden = detail.isHidden,
            changeOperating = vm.changeOperating,
            visibilityOperating = vm.visibilityOperating,
            onEditClick = { navigator.push(Route.Root.CreationCenter.Modify(songId = detail.id)) },
            onChangeJmidClick = vm::startChangeJmid,
            onRequestSetPrivate = vm::requestSetPrivate,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .listTailPadding()
                .padding(bottom = 24.dp),
        )
    }

    ChangeJmidDialogHost(vm)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ArtworkDetailBody(
    title: String,
    subtitle: String,
    displayId: String,
    isPrivate: Boolean,
    isHidden: Boolean,
    changeOperating: Boolean,
    visibilityOperating: Boolean,
    onEditClick: () -> Unit,
    onChangeJmidClick: () -> Unit,
    onRequestSetPrivate: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        FlowRow(
            modifier = Modifier.padding(top = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = onEditClick) {
                Text(stringResource(Res.string.artwork_edit))
            }
            if (!isHidden) {
                Button(
                    onClick = { onRequestSetPrivate(!isPrivate) },
                    enabled = !visibilityOperating,
                ) {
                    Icon(
                        imageVector = if (isPrivate) Icons.Outlined.Public else Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (isPrivate) Res.string.artwork_make_public
                            else Res.string.artwork_make_private
                        )
                    )
                }
            }
        }

        PropertyItem(label = { Text(stringResource(Res.string.review_title_label)) }) {
            Text(title)
        }
        PropertyItem(label = { Text(stringResource(Res.string.review_subtitle_label)) }) {
            Text(subtitle)
        }
        PropertyItem(label = { Text(stringResource(Res.string.artwork_visibility_label)) }) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val statusText = when {
                    isHidden -> stringResource(Res.string.artwork_visibility_hidden_by_moderation)
                    isPrivate -> stringResource(Res.string.artwork_badge_private)
                    else -> stringResource(Res.string.artwork_visibility_public)
                }
                ArtworkVisibilityBadges(isPrivate = isPrivate, isHidden = isHidden)
                if (!isPrivate || isHidden) {
                    Text(statusText)
                }
            }
        }
        PropertyItem(
            label = {
                Text(stringResource(Res.string.review_id_label))
                IconButton(onClick = onChangeJmidClick, enabled = !changeOperating) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.common_change))
                }
            }
        ) {
            Text(displayId)
        }
    }
}

@Composable
internal fun ArtworkVisibilityConfirmDialog(
    targetPrivate: Boolean?,
    operating: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (targetPrivate == null) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (targetPrivate) Res.string.artwork_make_private_confirm_title
                    else Res.string.artwork_make_public_confirm_title
                )
            )
        },
        text = {
            Text(
                stringResource(
                    if (targetPrivate) Res.string.artwork_make_private_confirm_body
                    else Res.string.artwork_make_public_confirm_body
                )
            )
        },
        confirmButton = {
            if (targetPrivate) {
                Button(onClick = onConfirm, enabled = !operating) {
                    Text(stringResource(Res.string.artwork_make_private))
                }
            } else {
                AccentButton(onClick = onConfirm, enabled = !operating) {
                    Text(stringResource(Res.string.artwork_make_public))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !operating) {
                Text(stringResource(Res.string.common_cancel))
            }
        },
    )
}

@Composable
private fun PropertyItem(
    label: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyMedium) {
                label()
            }
        }
        Spacer(Modifier.height(8.dp))
        CompositionLocalProvider(
            LocalTextStyle provides MaterialTheme.typography.bodySmall.copy(
                color = LocalContentColor.current.copy(
                    0.7f
                )
            )
        ) {
            content()
        }
    }
}

@Composable
private fun ChangeJmidDialogHost(
    vm: ArtworkDetailViewModel
) {
    if (vm.showChangeJmidDialog) {
        if (vm.changeJmidAvailable) {
            AlertDialog(
                modifier = Modifier.width(300.dp),
                title = { Text(stringResource(Res.string.artwork_change_jmid_title)) },
                onDismissRequest = { vm.cancelChangeJmid() },
                confirmButton = {
                    Button(
                        onClick = { vm.confirmChangeJmid() },
                        enabled = vm.jmidValid == true && !vm.changeOperating
                    ) {
                        Text(stringResource(Res.string.common_change))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { vm.cancelChangeJmid() }) {
                        Text(stringResource(Res.string.common_cancel))
                    }
                },
                text = {
                    FormItem(header = { Text(stringResource(Res.string.artwork_new_jmid)) }) {
                        JmidTextField(
                            vm.jmidNumber,
                            vm.jmidPrefix!!,
                            vm.jmidValid,
                            vm.jmidSupportText,
                            vm::updateJmidNumber
                        )
                    }
                }
            )
        } else {
            AlertDialog(
                title = { Text(stringResource(Res.string.artwork_change_jmid_unavailable_title)) },
                text = { Text(stringResource(Res.string.artwork_change_jmid_unavailable_text)) },
                onDismissRequest = { vm.cancelChangeJmid() },
                confirmButton = {
                    TextButton(onClick = { vm.cancelChangeJmid() }) {
                        Text(stringResource(Res.string.common_close))
                    }
                }
            )
        }
    }
}

@Composable
internal fun ArtworkDetailPreviewShowcase(
    isPrivate: Boolean,
    isHidden: Boolean,
    hiddenReason: String? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        ArtworkStatusNotices(
            isPrivate = isPrivate,
            isHidden = isHidden,
            hiddenReason = hiddenReason,
            onSubmitModification = {},
        )
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccentButton(onClick = {}) { Text(stringResource(Res.string.artwork_tab_detail)) }
            Button(onClick = {}) { Text(stringResource(Res.string.artwork_tab_statistics)) }
            Button(onClick = {}) { Text(stringResource(Res.string.artwork_tab_history)) }
        }
        ArtworkDetailBody(
            title = "哈基米南北绿豆交响曲",
            subtitle = "深夜混音版 · 2026",
            displayId = "JM-KIMI-002",
            isPrivate = isPrivate,
            isHidden = isHidden,
            changeOperating = false,
            visibilityOperating = false,
            onEditClick = {},
            onChangeJmidClick = {},
            onRequestSetPrivate = {},
        )
    }
}

@Preview(name = "Artwork Detail - Public Light", widthDp = 440)
@Composable
private fun PreviewArtworkDetailPublicLight() {
    PreviewTheme(darkTheme = false, background = true) {
        ArtworkDetailPreviewShowcase(isPrivate = false, isHidden = false)
    }
}

@Preview(name = "Artwork Detail - Private Light", widthDp = 440)
@Composable
private fun PreviewArtworkDetailPrivateLight() {
    PreviewTheme(darkTheme = false, background = true) {
        ArtworkDetailPreviewShowcase(isPrivate = true, isHidden = false)
    }
}

@Preview(name = "Artwork Detail - Private Dark", widthDp = 440)
@Composable
private fun PreviewArtworkDetailPrivateDark() {
    PreviewTheme(darkTheme = true, background = true) {
        ArtworkDetailPreviewShowcase(isPrivate = true, isHidden = false)
    }
}

@Preview(name = "Artwork Detail - Moderation + Private Dark", widthDp = 520)
@Composable
private fun PreviewArtworkDetailDualHiddenDark() {
    PreviewTheme(darkTheme = true, background = true) {
        ArtworkDetailPreviewShowcase(
            isPrivate = true,
            isHidden = true,
            hiddenReason = "封面图片含有第三方水印，请更换后重新提交审核。",
        )
    }
}

@Preview(name = "Confirm Make Private Dialog - Light", widthDp = 440)
@Composable
private fun PreviewMakePrivateConfirmLight() {
    PreviewTheme(darkTheme = false, background = true) {
        ArtworkVisibilityConfirmDialog(
            targetPrivate = true,
            operating = false,
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Confirm Make Public Dialog - Dark", widthDp = 440)
@Composable
private fun PreviewMakePublicConfirmDark() {
    PreviewTheme(darkTheme = true, background = true) {
        ArtworkVisibilityConfirmDialog(
            targetPrivate = false,
            operating = false,
            onConfirm = {},
            onDismiss = {},
        )
    }
}
