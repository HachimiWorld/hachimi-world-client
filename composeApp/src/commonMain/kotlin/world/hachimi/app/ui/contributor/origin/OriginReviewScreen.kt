package world.hachimi.app.ui.contributor.origin

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_count_items
import hachimiworld.composeapp.generated.resources.origin_gov_action_edit
import hachimiworld.composeapp.generated.resources.origin_gov_action_edit_artist_desc
import hachimiworld.composeapp.generated.resources.origin_gov_action_edit_work_desc
import hachimiworld.composeapp.generated.resources.origin_gov_action_link
import hachimiworld.composeapp.generated.resources.origin_gov_action_link_artist_desc
import hachimiworld.composeapp.generated.resources.origin_gov_action_link_desc
import hachimiworld.composeapp.generated.resources.origin_gov_action_merge
import hachimiworld.composeapp.generated.resources.origin_gov_action_merge_artist_desc
import hachimiworld.composeapp.generated.resources.origin_gov_action_merge_work_desc
import hachimiworld.composeapp.generated.resources.origin_gov_action_verify
import hachimiworld.composeapp.generated.resources.origin_gov_action_verify_desc
import hachimiworld.composeapp.generated.resources.origin_gov_artist_title
import hachimiworld.composeapp.generated.resources.origin_gov_label_aliases
import hachimiworld.composeapp.generated.resources.origin_gov_label_songs
import hachimiworld.composeapp.generated.resources.origin_gov_label_source
import hachimiworld.composeapp.generated.resources.origin_gov_label_status
import hachimiworld.composeapp.generated.resources.origin_gov_open_artist_page
import hachimiworld.composeapp.generated.resources.origin_gov_open_work_page
import hachimiworld.composeapp.generated.resources.origin_gov_section_actions
import hachimiworld.composeapp.generated.resources.origin_gov_section_info
import hachimiworld.composeapp.generated.resources.origin_gov_source_backfill
import hachimiworld.composeapp.generated.resources.origin_gov_source_import
import hachimiworld.composeapp.generated.resources.origin_gov_source_free_text
import hachimiworld.composeapp.generated.resources.origin_gov_source_manual
import hachimiworld.composeapp.generated.resources.origin_gov_source_unknown
import hachimiworld.composeapp.generated.resources.origin_gov_status_merged
import hachimiworld.composeapp.generated.resources.origin_gov_status_unverified
import hachimiworld.composeapp.generated.resources.origin_gov_status_verified
import hachimiworld.composeapp.generated.resources.origin_gov_work_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.getPlatform
import world.hachimi.app.model.OriginReviewEntry
import world.hachimi.app.model.OriginReviewKind
import world.hachimi.app.model.OriginReviewViewModel
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.nav.Route
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.component.TitleStyle
import world.hachimi.app.ui.component.headingListPadding
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.origin.components.OriginAmbientBackdrop
import world.hachimi.app.ui.origin.components.OriginArtistHeader
import world.hachimi.app.ui.origin.components.OriginDetailSkeleton
import world.hachimi.app.ui.origin.components.OriginSectionHeading
import world.hachimi.app.ui.origin.components.OriginWorkHeader
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveListSpacing
import world.hachimi.app.ui.util.InitStatusScaffold
import world.hachimi.app.ui.util.ListHeadInsetsSpacer
import world.hachimi.app.ui.util.ListTailSpacer
import world.hachimi.app.ui.util.contentPaddingForMaxWidth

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
            initPage = { OriginDetailSkeleton() },
        ) {
            val entry = vm.entry ?: return@InitStatusScaffold
            OriginReviewContent(
                entry = entry,
                working = vm.working,
                onVerify = { dialog = ReviewDialog.VERIFY },
                onEdit = {
                    vm.startEdit()
                    dialog = ReviewDialog.EDIT
                },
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
                onOpenArtist = { navigator.push(Route.Root.ContributorCenter.OriginArtistReview(it)) },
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
                    artists = if (entry.kind == OriginReviewKind.WORK) EditArtistsState(
                        artists = vm.editArtists,
                        query = vm.artistQuery,
                        candidates = vm.artistCandidates,
                        searching = vm.artistSearching,
                        searched = vm.artistSearched,
                        onQueryChange = vm::updateArtistQuery,
                        onAdd = vm::addEditArtist,
                        onRemove = vm::removeEditArtist,
                        onMoveUp = vm::moveEditArtistUp,
                    ) else null,
                    working = vm.working,
                    error = vm.actionError,
                    onSave = { title, year, url -> vm.save(title, year, url, close) },
                    onDismiss = close,
                )
                ReviewDialog.LINK -> LinkExternalDialog(
                    kind = entry.kind,
                    entryId = entry.id,
                    verified = entry.status == OriginModule.STATUS_VERIFIED,
                    providers = vm.externalProviders,
                    provider = vm.externalProvider,
                    query = vm.externalQuery,
                    candidates = vm.externalCandidates,
                    searching = vm.externalSearching,
                    searched = vm.externalSearched,
                    previewing = vm.previewing,
                    preview = vm.preview,
                    previewLoading = vm.previewLoading,
                    working = vm.working,
                    error = vm.actionError,
                    onProviderChange = vm::selectExternalProvider,
                    onQueryChange = vm::updateExternalQuery,
                    onOpenPreview = vm::openPreview,
                    onClosePreview = vm::closePreview,
                    onLink = { vm.link(it, close) },
                    onOpenUrl = ::openExternalUrl,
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
    onOpenArtist: (Long) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        OriginAmbientBackdrop(imageUrl = entry.artist?.avatarUrl)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(contentPaddingForMaxWidth(headingListPadding(headingInPage = true), maxWidth, maxWidth = 880.dp)),
                verticalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
            ) {
                ListHeadInsetsSpacer()
                when {
                    entry.work != null -> OriginWorkHeader(
                        work = entry.work,
                        canonicalSubtitle = canonicalSubtitleOf(entry.title, entry.canonicalTitle),
                        hasSongs = false,
                        onArtistClick = onOpenArtist,
                        onOpenLink = { getPlatform().openUrl(it) },
                        onPlayAll = {},
                    )
                    entry.artist != null -> OriginArtistHeader(
                        artist = entry.artist,
                        canonicalSubtitle = canonicalSubtitleOf(entry.title, entry.canonicalTitle),
                        workCount = null,
                        hasSongs = false,
                        onPlayAll = {},
                    )
                }

                OriginSectionHeading(stringResource(Res.string.origin_gov_section_info))
                EntryFacts(entry)

                OriginSectionHeading(stringResource(Res.string.origin_gov_section_actions))
                ActionList(entry, working, onVerify, onEdit, onLink, onMerge)

                OpenPageLink(
                    text = stringResource(
                        if (entry.kind == OriginReviewKind.WORK) Res.string.origin_gov_open_work_page
                        else Res.string.origin_gov_open_artist_page
                    ),
                    onClick = onOpenPage,
                )
                ListTailSpacer()
            }
        }
    }
}

private fun canonicalSubtitleOf(title: String, canonical: String): String? =
    canonical.trim().takeIf { it.isNotEmpty() && !it.equals(title.trim(), ignoreCase = true) }

/** Status, source, aliases and use count, as quiet label/value lines. */
@Composable
private fun EntryFacts(entry: OriginReviewEntry) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp).animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FactRow(stringResource(Res.string.origin_gov_label_status)) { OriginStatusLabel(entry.status, large = true) }
            FactRow(stringResource(Res.string.origin_gov_label_source)) { FactText(stringResource(sourceLabel(entry.createdVia))) }
            FactRow(stringResource(Res.string.origin_gov_label_songs)) {
                FactText(stringResource(Res.string.origin_count_items, entry.songCount))
            }
            if (entry.aliases.isNotEmpty()) {
                FactRow(stringResource(Res.string.origin_gov_label_aliases)) { FactText(entry.aliases.joinToString("、")) }
            }
        }
    }
}

@Composable
private fun FactRow(label: String, value: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            modifier = Modifier.width(104.dp).padding(end = 12.dp),
            fontSize = 13.sp,
            lineHeight = 20.sp,
            color = HachimiTheme.colorScheme.onSurface.copy(alpha = 0.52f),
        )
        Box(Modifier.weight(1f)) { value() }
    }
}

@Composable
private fun FactText(text: String) {
    Text(text = text, fontSize = 13.sp, lineHeight = 20.sp, color = HachimiTheme.colorScheme.onSurface)
}

/** A dot and a word. Only "verified" takes the accent; the rest stay monochrome. */
@Composable
internal fun OriginStatusLabel(status: Int, modifier: Modifier = Modifier, large: Boolean = false) {
    val scheme = HachimiTheme.colorScheme
    val (label, dot) = when (status) {
        OriginModule.STATUS_VERIFIED -> Res.string.origin_gov_status_verified to scheme.primary
        OriginModule.STATUS_MERGED -> Res.string.origin_gov_status_merged to scheme.onSurface.copy(alpha = 0.24f)
        else -> Res.string.origin_gov_status_unverified to scheme.onSurface.copy(alpha = 0.40f)
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(6.dp).background(dot, CircleShape))
        Text(
            text = stringResource(label),
            fontSize = if (large) 13.sp else 12.sp,
            lineHeight = if (large) 20.sp else 16.sp,
            fontWeight = if (large) FontWeight.Normal else FontWeight.Medium,
            color = if (large) scheme.onSurface else scheme.onSurface.copy(alpha = 0.72f),
            maxLines = 1,
        )
    }
}

private fun sourceLabel(createdVia: String?) = when (createdVia) {
    OriginModule.CREATED_VIA_IMPORT -> Res.string.origin_gov_source_import
    OriginModule.CREATED_VIA_MANUAL -> Res.string.origin_gov_source_manual
    OriginModule.CREATED_VIA_FREE_TEXT -> Res.string.origin_gov_source_free_text
    OriginModule.CREATED_VIA_BACKFILL -> Res.string.origin_gov_source_backfill
    else -> Res.string.origin_gov_source_unknown
}

@Composable
private fun ActionList(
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
            ActionSpec(Icons.Default.Check, Res.string.origin_gov_action_verify, Res.string.origin_gov_action_verify_desc, true, onVerify)
        )
        add(
            ActionSpec(
                Icons.Default.Link, Res.string.origin_gov_action_link,
                if (isWork) Res.string.origin_gov_action_link_desc else Res.string.origin_gov_action_link_artist_desc,
                false, onLink,
            )
        )
        add(
            ActionSpec(
                Icons.AutoMirrored.Filled.MergeType, Res.string.origin_gov_action_merge,
                if (isWork) Res.string.origin_gov_action_merge_work_desc else Res.string.origin_gov_action_merge_artist_desc,
                false, onMerge,
            )
        )
        add(
            ActionSpec(
                Icons.Default.Edit, Res.string.origin_gov_action_edit,
                if (isWork) Res.string.origin_gov_action_edit_work_desc else Res.string.origin_gov_action_edit_artist_desc,
                false, onEdit,
            )
        )
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth < 520.dp) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            actions.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                    row.forEach { action ->
                        ActionCard(action, enabled = !working, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                    repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private data class ActionSpec(
    val icon: ImageVector,
    val title: StringResource,
    val description: StringResource,
    val primary: Boolean,
    val onClick: () -> Unit,
)

/**
 * A borderless frosted row like the catalog cards on the artist page. The main action's icon sits
 * on a solid monochrome disc, the same treatment as the play-all pill.
 */
@Composable
private fun ActionCard(action: ActionSpec, enabled: Boolean, modifier: Modifier = Modifier) {
    val scheme = HachimiTheme.colorScheme
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clickable(enabled = enabled, onClick = action.onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(if (action.primary) scheme.onSurface else scheme.onSurface.copy(alpha = 0.085f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (action.primary) scheme.onSurfaceReverse else scheme.onSurface.copy(alpha = 0.80f),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(action.title),
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                )
                Text(
                    text = stringResource(action.description),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = scheme.onSurface.copy(alpha = 0.56f),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = scheme.onSurface.copy(alpha = 0.40f),
            )
        }
    }
}

@Composable
private fun OpenPageLink(text: String, onClick: () -> Unit) {
    val scheme = HachimiTheme.colorScheme
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(scheme.onSurface.copy(alpha = 0.085f))
            .clickable(onClick = onClick)
            .padding(start = 13.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, color = scheme.onSurface.copy(alpha = 0.85f))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = scheme.onSurface.copy(alpha = 0.50f),
        )
    }
}

private fun previewEntry(kind: OriginReviewKind, status: Int = OriginModule.STATUS_UNVERIFIED): OriginReviewEntry {
    val work = previewWork(1, "千本桜", "黒うさP", 12).copy(status = status, releaseYear = 2011)
    return if (kind == OriginReviewKind.WORK) {
        OriginReviewEntry(
            kind = kind, id = 1, title = work.displayTitle, canonicalTitle = work.canonicalTitle, status = status,
            songCount = 12, createdVia = OriginModule.CREATED_VIA_FREE_TEXT, defaultLocale = null,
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
        OriginReviewContent(previewEntry(OriginReviewKind.WORK), false, {}, {}, {}, {}, {}, {})
    }
}

@Preview
@Composable
private fun PreviewOriginReviewArtistVerified() {
    PreviewTheme(background = true, darkTheme = true) {
        OriginReviewContent(previewEntry(OriginReviewKind.ARTIST, OriginModule.STATUS_VERIFIED), false, {}, {}, {}, {}, {}, {})
    }
}
