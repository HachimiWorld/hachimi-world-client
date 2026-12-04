package world.hachimi.app.ui.contributor.origin

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_gov_action_edit
import hachimiworld.composeapp.generated.resources.origin_gov_action_edit_artist_desc
import hachimiworld.composeapp.generated.resources.origin_gov_action_edit_work_desc
import hachimiworld.composeapp.generated.resources.origin_gov_action_link
import hachimiworld.composeapp.generated.resources.origin_gov_action_link_desc
import hachimiworld.composeapp.generated.resources.origin_gov_action_merge
import hachimiworld.composeapp.generated.resources.origin_gov_action_merge_artist_desc
import hachimiworld.composeapp.generated.resources.origin_gov_action_merge_work_desc
import hachimiworld.composeapp.generated.resources.origin_gov_action_verify
import hachimiworld.composeapp.generated.resources.origin_gov_action_verify_desc
import hachimiworld.composeapp.generated.resources.origin_gov_artist_title
import hachimiworld.composeapp.generated.resources.origin_gov_label_source
import hachimiworld.composeapp.generated.resources.origin_gov_label_status
import hachimiworld.composeapp.generated.resources.origin_gov_open_artist_page
import hachimiworld.composeapp.generated.resources.origin_gov_open_work_page
import hachimiworld.composeapp.generated.resources.origin_gov_source_backfill
import hachimiworld.composeapp.generated.resources.origin_gov_source_import
import hachimiworld.composeapp.generated.resources.origin_gov_source_legacy_fallback
import hachimiworld.composeapp.generated.resources.origin_gov_source_manual
import hachimiworld.composeapp.generated.resources.origin_gov_source_unknown
import hachimiworld.composeapp.generated.resources.origin_gov_status_merged
import hachimiworld.composeapp.generated.resources.origin_gov_status_unverified
import hachimiworld.composeapp.generated.resources.origin_gov_status_verified
import hachimiworld.composeapp.generated.resources.origin_gov_work_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.getPlatform
import world.hachimi.app.model.OriginReviewEntry
import world.hachimi.app.model.OriginReviewKind
import world.hachimi.app.model.OriginReviewViewModel
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.PlainListSkeleton
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.component.TitleStyle
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Card
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LocalContentColor
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.origin.components.OriginArtistHeader
import world.hachimi.app.ui.origin.components.OriginWorkHeader
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.InitStatusScaffold
import world.hachimi.app.ui.util.ListTailSpacer

/** The dialog the review page has open; saved so it survives configuration changes. */
private enum class ReviewDialog { NONE, VERIFY, EDIT, LINK, MERGE }

/** A contributor's page for one origin work or artist. @since 261204 */
@Composable
fun OriginReviewScreen(
    kind: OriginReviewKind,
    id: Long,
    vm: OriginReviewViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current
    LaunchedEffect(vm, kind, id) { vm.mounted(kind, id) }
    LaunchedEffect(vm.finished) { if (vm.finished) navigator.back() }
    var dialog by rememberSaveable { mutableDialog() }
    val close = { dialog = ReviewDialog.NONE }
    LaunchedEffect(dialog) { vm.clearActionError() }

    ScreenScaffold(
        title = {
            Text(
                stringResource(if (kind == OriginReviewKind.WORK) Res.string.origin_gov_work_title else Res.string.origin_gov_artist_title),
                maxLines = 1,
            )
        },
        showBack = true,
        onBack = navigator::back,
        titleStyle = TitleStyle.Compact,
    ) {
        InitStatusScaffold(
            initializeStatus = vm.initializeStatus,
            isLoading = false,
            onRetryClick = vm::retry,
            modifier = Modifier.fillMaxSize(),
            initPage = { PlainListSkeleton(leading = 96.dp, header = true) },
        ) {
            val entry = vm.entry ?: return@InitStatusScaffold
            OriginReviewContent(
                entry = entry,
                working = vm.working,
                onVerify = { dialog = ReviewDialog.VERIFY },
                onEdit = { dialog = ReviewDialog.EDIT },
                onLink = {
                    vm.startExternalSearch()
                    dialog = ReviewDialog.LINK
                },
                onMerge = {
                    vm.startMergeSearch()
                    dialog = ReviewDialog.MERGE
                },
                onOpenPage = {
                    navigator.push(
                        when (entry.kind) {
                            OriginReviewKind.WORK -> Route.Root.OriginWork(entry.id)
                            OriginReviewKind.ARTIST -> Route.Root.OriginArtist(entry.id)
                        }
                    )
                },
            )

            when (dialog) {
                ReviewDialog.NONE -> Unit
                ReviewDialog.VERIFY -> VerifyDialog(
                    kind = entry.kind,
                    working = vm.working,
                    error = vm.actionError,
                    onConfirm = { vm.verify(close) },
                    onDismiss = close,
                )
                ReviewDialog.EDIT -> EditDialog(
                    entry = entry,
                    working = vm.working,
                    error = vm.actionError,
                    onSave = { title, year, url -> vm.save(title, year, url, close) },
                    onDismiss = close,
                )
                ReviewDialog.LINK -> LinkExternalDialog(
                    workId = entry.id,
                    providers = vm.externalProviders,
                    provider = vm.externalProvider,
                    query = vm.externalQuery,
                    candidates = vm.externalCandidates,
                    searching = vm.externalSearching,
                    searched = vm.externalSearched,
                    working = vm.working,
                    error = vm.actionError,
                    onProviderChange = vm::selectExternalProvider,
                    onQueryChange = vm::updateExternalQuery,
                    onPick = { vm.link(it, close) },
                    onDismiss = close,
                )
                ReviewDialog.MERGE -> MergeDialog(
                    kind = entry.kind,
                    sourceTitle = entry.title,
                    query = vm.mergeQuery,
                    candidates = vm.mergeCandidates,
                    searching = vm.mergeSearching,
                    searched = vm.mergeSearched,
                    working = vm.working,
                    error = vm.actionError,
                    onQueryChange = vm::updateMergeQuery,
                    onMerge = { vm.merge(it, close) },
                    onDismiss = close,
                )
            }
        }
    }
}

private fun mutableDialog() = androidx.compose.runtime.mutableStateOf(ReviewDialog.NONE)

@Composable
private fun OriginReviewContent(
    entry: OriginReviewEntry,
    working: Boolean,
    onVerify: () -> Unit,
    onEdit: () -> Unit,
    onLink: () -> Unit,
    onMerge: () -> Unit,
    onOpenPage: () -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(AdaptiveScreenMargin),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                entry.work != null -> OriginWorkHeader(
                    work = entry.work,
                    aliases = entry.aliases.take(6),
                    onOpenLink = { getPlatform().openUrl(it) },
                )
                entry.artist != null -> OriginArtistHeader(
                    artist = entry.artist,
                    aliases = entry.aliases.take(6),
                    workCount = null,
                )
            }

            EntryFacts(entry)

            ActionGrid(entry, working, onVerify, onEdit, onLink, onMerge)

            TextButton(onClick = onOpenPage) {
                Text(
                    stringResource(
                        if (entry.kind == OriginReviewKind.WORK) Res.string.origin_gov_open_work_page
                        else Res.string.origin_gov_open_artist_page
                    )
                )
            }
            ListTailSpacer()
        }
    }
}

@Composable
private fun EntryFacts(entry: OriginReviewEntry) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FactRow(stringResource(Res.string.origin_gov_label_status)) {
                StatusPill(entry.status)
            }
            FactRow(stringResource(Res.string.origin_gov_label_source)) {
                Text(
                    text = stringResource(sourceLabel(entry.createdVia)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun FactRow(label: String, value: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            modifier = Modifier.widthIn(min = 64.dp).padding(end = 16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = HachimiTheme.colorScheme.onSurfaceVariant,
        )
        Box(Modifier.weight(1f)) { value() }
    }
}

@Composable
internal fun StatusPill(status: Int) {
    val scheme = HachimiTheme.colorScheme
    val (label, background, content) = when (status) {
        OriginModule.STATUS_VERIFIED -> Triple(Res.string.origin_gov_status_verified, scheme.primaryContainer, scheme.primary)
        OriginModule.STATUS_MERGED -> Triple(Res.string.origin_gov_status_merged, scheme.onSurface.copy(alpha = 0.05f), scheme.onSurfaceVariant)
        else -> Triple(Res.string.origin_gov_status_unverified, scheme.onSurface.copy(alpha = 0.08f), scheme.onSurface)
    }
    Surface(shape = CircleShape, color = background, contentColor = content) {
        Text(
            text = stringResource(label),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

private fun sourceLabel(createdVia: String?) = when (createdVia) {
    OriginModule.CREATED_VIA_IMPORT -> Res.string.origin_gov_source_import
    OriginModule.CREATED_VIA_MANUAL -> Res.string.origin_gov_source_manual
    OriginModule.CREATED_VIA_LEGACY_FALLBACK -> Res.string.origin_gov_source_legacy_fallback
    OriginModule.CREATED_VIA_BACKFILL -> Res.string.origin_gov_source_backfill
    else -> Res.string.origin_gov_source_unknown
}

@Composable
private fun ActionGrid(
    entry: OriginReviewEntry,
    working: Boolean,
    onVerify: () -> Unit,
    onEdit: () -> Unit,
    onLink: () -> Unit,
    onMerge: () -> Unit,
) {
    val isWork = entry.kind == OriginReviewKind.WORK
    val actions = buildList {
        if (entry.status == OriginModule.STATUS_UNVERIFIED) add(
            ActionSpec(Icons.Default.Verified, Res.string.origin_gov_action_verify, Res.string.origin_gov_action_verify_desc, true, onVerify)
        )
        add(
            ActionSpec(
                Icons.Default.Edit, Res.string.origin_gov_action_edit,
                if (isWork) Res.string.origin_gov_action_edit_work_desc else Res.string.origin_gov_action_edit_artist_desc,
                false, onEdit,
            )
        )
        if (isWork) add(
            ActionSpec(Icons.Default.Link, Res.string.origin_gov_action_link, Res.string.origin_gov_action_link_desc, false, onLink)
        )
        add(
            ActionSpec(
                Icons.AutoMirrored.Filled.MergeType, Res.string.origin_gov_action_merge,
                if (isWork) Res.string.origin_gov_action_merge_work_desc else Res.string.origin_gov_action_merge_artist_desc,
                false, onMerge,
            )
        )
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth < 520.dp) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            actions.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { action ->
                        ActionCard(action, enabled = !working, modifier = Modifier.weight(1f))
                    }
                    repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private data class ActionSpec(
    val icon: ImageVector,
    val title: org.jetbrains.compose.resources.StringResource,
    val description: org.jetbrains.compose.resources.StringResource,
    val primary: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun ActionCard(action: ActionSpec, enabled: Boolean, modifier: Modifier = Modifier) {
    val scheme = HachimiTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (action.primary) scheme.primaryContainer else scheme.surface,
        contentColor = if (action.primary) scheme.primary else scheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .clickable(enabled = enabled, onClick = action.onClick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(action.icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(
                    text = stringResource(action.title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(action.description),
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalContentColor.current.copy(alpha = 0.68f),
                )
            }
        }
    }
}

private fun previewEntry(kind: OriginReviewKind, status: Int = OriginModule.STATUS_UNVERIFIED): OriginReviewEntry {
    val work = previewWork(1, "千本桜", "黒うさP", 12).copy(status = status, releaseYear = 2011)
    return if (kind == OriginReviewKind.WORK) {
        OriginReviewEntry(
            kind = kind, id = 1, title = work.displayTitle, canonicalTitle = work.canonicalTitle, status = status,
            songCount = 12, createdVia = OriginModule.CREATED_VIA_LEGACY_FALLBACK, defaultLocale = null,
            releaseYear = 2011, referenceUrl = null, aliases = listOf("Senbonzakura"), work = work, artist = null,
        )
    } else {
        val artist = previewArtist(2, "黒うさP", 30).copy(status = status)
        OriginReviewEntry(
            kind = kind, id = 2, title = artist.displayName, canonicalTitle = artist.canonicalName, status = status,
            songCount = 30, createdVia = OriginModule.CREATED_VIA_BACKFILL, defaultLocale = null,
            releaseYear = null, referenceUrl = null, aliases = listOf("Kurousa-P"), work = null, artist = artist,
        )
    }
}

@Preview
@Composable
private fun PreviewOriginReviewWork() {
    PreviewTheme(background = true) {
        OriginReviewContent(previewEntry(OriginReviewKind.WORK), false, {}, {}, {}, {}, {})
    }
}

@Preview
@Composable
private fun PreviewOriginReviewArtistVerified() {
    PreviewTheme(background = true, darkTheme = true) {
        OriginReviewContent(previewEntry(OriginReviewKind.ARTIST, OriginModule.STATUS_VERIFIED), false, {}, {}, {}, {}, {})
    }
}
