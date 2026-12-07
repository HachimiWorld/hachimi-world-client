package world.hachimi.app.ui.creation.publish.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_back
import hachimiworld.composeapp.generated.resources.common_cancel
import hachimiworld.composeapp.generated.resources.common_close
import hachimiworld.composeapp.generated.resources.publish_derive_origin_autofilled
import hachimiworld.composeapp.generated.resources.publish_origin_add_more
import hachimiworld.composeapp.generated.resources.publish_origin_artist_header
import hachimiworld.composeapp.generated.resources.publish_origin_artist_supporting
import hachimiworld.composeapp.generated.resources.publish_origin_external_choose_hint
import hachimiworld.composeapp.generated.resources.publish_origin_external_empty
import hachimiworld.composeapp.generated.resources.publish_origin_external_hint
import hachimiworld.composeapp.generated.resources.publish_origin_external_import_chosen
import hachimiworld.composeapp.generated.resources.publish_origin_external_importing
import hachimiworld.composeapp.generated.resources.publish_origin_external_local_badge
import hachimiworld.composeapp.generated.resources.publish_origin_external_placeholder
import hachimiworld.composeapp.generated.resources.publish_origin_external_provider
import hachimiworld.composeapp.generated.resources.publish_origin_external_search
import hachimiworld.composeapp.generated.resources.publish_origin_external_title
import hachimiworld.composeapp.generated.resources.publish_origin_library_mode
import hachimiworld.composeapp.generated.resources.publish_origin_link_header
import hachimiworld.composeapp.generated.resources.publish_origin_link_supporting
import hachimiworld.composeapp.generated.resources.publish_origin_manual_mode
import hachimiworld.composeapp.generated.resources.publish_origin_remove
import hachimiworld.composeapp.generated.resources.publish_origin_search_empty
import hachimiworld.composeapp.generated.resources.publish_origin_search_empty_hint
import hachimiworld.composeapp.generated.resources.publish_origin_search_hint
import hachimiworld.composeapp.generated.resources.publish_origin_search_placeholder
import hachimiworld.composeapp.generated.resources.publish_origin_section_title
import hachimiworld.composeapp.generated.resources.publish_origin_song_count
import hachimiworld.composeapp.generated.resources.publish_origin_title_label
import hachimiworld.composeapp.generated.resources.publish_origin_title_supporting
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.model.PublishField
import world.hachimi.app.ui.creation.publish.PublishUiActions
import world.hachimi.app.ui.creation.publish.PublishUiState
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AccentButton
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LinearProgressIndicator
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.ui.design.components.ToggleButton
import world.hachimi.app.ui.origin.components.OriginHairline
import world.hachimi.app.ui.origin.components.OriginWorkDisc
import world.hachimi.app.ui.theme.PreviewTheme

/**
 * The original work section: search the origin library, import from an external provider, or enter
 * the origin by hand. The selected work is sent as `origin_work_id`; the text fields still carry the
 * display values so an older server can match them too.
 *
 * @since 261130
 */
@Composable
fun OriginWorkSection(
    state: PublishUiState,
    actions: PublishUiActions,
    originTitleModifier: Modifier = Modifier,
    originLinkModifier: Modifier = Modifier,
) {
    val titleError = resolveFieldError(state.fieldErrors[PublishField.ORIGIN_TITLE])
    val linkError = resolveFieldError(state.fieldErrors[PublishField.ORIGIN_LINK])

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HairlineDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.publish_origin_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = HachimiTheme.colorScheme.onSurface,
                )
                Text(
                    text = "*",
                    style = MaterialTheme.typography.titleSmall,
                    color = HachimiTheme.colorScheme.primary.copy(alpha = 0.85f),
                )
            }
            if (state.originWork == null) {
                TextButton(
                    onClick = { actions.onOriginManualModeChange(!state.originManualMode) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        stringResource(
                            if (state.originManualMode) Res.string.publish_origin_library_mode
                            else Res.string.publish_origin_manual_mode
                        )
                    )
                }
            }
        }

        state.originAutoFilledHint?.let { sourceTitle ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = HachimiTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(Res.string.publish_derive_origin_autofilled, sourceTitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.secondary,
                )
            }
        }

        when {
            state.originWork != null -> {
                SelectedOriginsList(state = state, actions = actions)
                if (state.originAddingMore) {
                    OriginLibrarySearch(
                        state = state,
                        actions = actions,
                        modifier = Modifier,
                        error = null,
                        onCancel = actions.onCancelAddingOrigin,
                    )
                }
            }

            state.originManualMode -> {
                FormItem(
                    modifier = originTitleModifier,
                    header = { Text(stringResource(Res.string.publish_origin_title_label)) },
                    required = true,
                    error = titleError,
                ) {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.originTitle,
                        onValueChange = actions.onOriginTitleChange,
                        singleLine = true,
                        supportingText = {
                            Text(
                                text = stringResource(Res.string.publish_origin_title_supporting),
                                color = HachimiTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                }

                FormItem(
                    header = { Text(stringResource(Res.string.publish_origin_artist_header)) },
                    required = false,
                ) {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.originArtist,
                        onValueChange = actions.onOriginArtistChange,
                        singleLine = true,
                        supportingText = {
                            Text(
                                text = stringResource(Res.string.publish_origin_artist_supporting),
                                color = HachimiTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                }

                FormItem(
                    modifier = originLinkModifier,
                    header = { Text(stringResource(Res.string.publish_origin_link_header)) },
                    required = false,
                    error = linkError,
                ) {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.originLink,
                        onValueChange = actions.onOriginLinkChange,
                        singleLine = true,
                        placeholder = { Text("https://") },
                        supportingText = {
                            Text(
                                text = stringResource(Res.string.publish_origin_link_supporting),
                                color = HachimiTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                }
            }

            else -> OriginLibrarySearch(
                state = state,
                actions = actions,
                modifier = originTitleModifier,
                error = titleError,
                onCancel = null,
            )
        }
    }

    if (state.originExternalDialogVisible) {
        OriginExternalSearchDialog(state = state, actions = actions)
    }
}

/** Searches the origin library, with the way out to an external search. [onCancel] is set when adding another work. */
@Composable
private fun OriginLibrarySearch(
    state: PublishUiState,
    actions: PublishUiActions,
    modifier: Modifier,
    error: String?,
    onCancel: (() -> Unit)?,
) {
    TextField(
        modifier = modifier.fillMaxWidth(),
        value = state.originSearchQuery,
        onValueChange = actions.onOriginSearchQueryChange,
        singleLine = true,
        leadingIcon = {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
        },
        trailingIcon = {
            if (state.originSearchQuery.isNotEmpty()) {
                HachimiIconButton(onClick = { actions.onOriginSearchQueryChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        },
        placeholder = { Text(stringResource(Res.string.publish_origin_search_placeholder)) },
        supportingText = {
            Text(
                text = stringResource(Res.string.publish_origin_search_hint),
                color = HachimiTheme.colorScheme.onSurfaceVariant,
            )
        },
    )

    val showPanel = state.originSearching || state.originCandidates.isNotEmpty() || state.originSearchAttempted
    AnimatedVisibility(
        visible = showPanel,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        val panelShape = RoundedCornerShape(12.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, HachimiTheme.colorScheme.outline.copy(alpha = 0.5f), panelShape),
            shape = panelShape,
            color = HachimiTheme.colorScheme.background,
        ) {
            Column(Modifier.fillMaxWidth()) {
                if (state.originSearching) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = HachimiTheme.colorScheme.primary,
                    )
                }
                if (state.originCandidates.isEmpty() && !state.originSearching && state.originSearchAttempted) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.publish_origin_search_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = HachimiTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.publish_origin_search_empty_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = HachimiTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                    ) {
                        state.originCandidates.forEachIndexed { index, work ->
                            if (index > 0) HairlineDivider(Modifier.padding(horizontal = 12.dp))
                            OriginWorkRow(
                                work = work,
                                onClick = { actions.onSelectOriginWork(work) },
                            )
                        }
                    }
                }
            }
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = actions.onOpenOriginExternal,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(stringResource(Res.string.publish_origin_external_search))
        }
        if (onCancel != null) {
            TextButton(
                onClick = onCancel,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(stringResource(Res.string.common_cancel))
            }
        } else {
            TextButton(
                onClick = { actions.onOriginManualModeChange(true) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(stringResource(Res.string.publish_origin_manual_mode))
            }
        }
    }
    InlineFieldError(error)
}

/** Every chosen origin in one card, one row each, with the way to add another as the last row. */
@Composable
private fun SelectedOriginsList(
    state: PublishUiState,
    actions: PublishUiActions,
) {
    val work = state.originWork ?: return
    val removeLabel = stringResource(Res.string.publish_origin_remove)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Removing the first work moves the next one up; with nothing after it, it goes back to search.
            OriginEntryRow(
                title = work.displayTitle,
                subtitle = workSubtitle(work.artists.map { it.displayName }, work.releaseYear),
                trailing = { RemoveButton(removeLabel, actions.onClearSelectedOriginWork) },
            )
            state.extraOrigins.forEachIndexed { index, extra ->
                OriginRowDivider()
                val extraWork = extra.originWork
                OriginEntryRow(
                    title = extraWork?.displayTitle ?: extra.title ?: extra.songDisplayId.orEmpty(),
                    subtitle = if (extraWork != null) {
                        workSubtitle(extraWork.artists.map { it.displayName }, extraWork.releaseYear)
                    } else {
                        extra.artist?.takeIf { it.isNotBlank() }
                    },
                    trailing = { RemoveButton(removeLabel) { actions.onRemoveExtraOrigin(index) } },
                )
            }
            if (!state.originAddingMore) {
                OriginRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = actions.onStartAddingOrigin)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(OriginRowDiscSize), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = HachimiTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = stringResource(Res.string.publish_origin_add_more),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HachimiTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private val OriginRowDiscSize = 40.dp

private fun workSubtitle(artists: List<String>, year: Int?): String? =
    listOfNotNull(artists.takeIf { it.isNotEmpty() }?.joinToString(", "), year?.toString())
        .joinToString(" · ")
        .ifEmpty { null }

/** Starts under the title, so the discs stay one column. */
@Composable
private fun OriginRowDivider() {
    OriginHairline(Modifier.padding(start = 16.dp + OriginRowDiscSize + 14.dp))
}

@Composable
private fun RemoveButton(label: String, onClick: () -> Unit) {
    HachimiIconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = label,
            tint = HachimiTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** A disc, the title and one grey line; shared by the chosen list and the choice dialog. */
@Composable
private fun OriginEntryRow(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OriginWorkDisc(size = OriginRowDiscSize)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = HachimiTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            detail?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

@Composable
private fun OriginWorkRow(
    work: OriginModule.WorkBrief,
    onClick: () -> Unit,
) {
    val countLabel = stringResource(Res.string.publish_origin_song_count, work.songCount)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = work.displayTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = HachimiTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = work.artists.joinToString(", ") { it.displayName },
                style = MaterialTheme.typography.bodySmall,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = listOfNotNull(work.releaseYear?.toString(), countLabel).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = HachimiTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OriginExternalSearchDialog(
    state: PublishUiState,
    actions: PublishUiActions,
) {
    val error = resolveFieldError(state.originExternalError)
    val choices = state.originExternalChoices
    if (choices != null) {
        OriginExternalChoicesDialog(state = state, actions = actions, choices = choices, error = error)
        return
    }
    AlertDialog(
        onDismissRequest = actions.onCloseOriginExternal,
        title = { Text(stringResource(Res.string.publish_origin_external_title)) },
        confirmButton = {
            TextButton(onClick = actions.onCloseOriginExternal) {
                Text(stringResource(Res.string.common_close))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(Res.string.publish_origin_external_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                )

                if (state.originExternalProviders.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.publish_origin_external_provider),
                            style = MaterialTheme.typography.labelMedium,
                            color = HachimiTheme.colorScheme.onSurfaceVariant,
                        )
                        state.originExternalProviders.forEach { provider ->
                            ToggleButton(
                                selected = provider == state.originExternalProvider,
                                onClick = { actions.onOriginExternalProviderChange(provider) },
                            ) {
                                Text(
                                    text = providerLabel(provider),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }

                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = state.originExternalQuery,
                    onValueChange = actions.onOriginExternalQueryChange,
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (state.originExternalQuery.isNotEmpty()) {
                            HachimiIconButton(onClick = { actions.onOriginExternalQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    placeholder = { Text(stringResource(Res.string.publish_origin_external_placeholder)) },
                )

                if (state.originExternalSearching || state.originExternalImporting) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = HachimiTheme.colorScheme.primary,
                    )
                    if (state.originExternalImporting) {
                        Text(
                            text = stringResource(Res.string.publish_origin_external_importing),
                            style = MaterialTheme.typography.bodySmall,
                            color = HachimiTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (error != null) {
                    InlineFieldError(error)
                }

                if (state.originExternalCandidates.isEmpty() && state.originExternalSearchAttempted && !state.originExternalSearching) {
                    Text(
                        text = stringResource(Res.string.publish_origin_external_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = HachimiTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.originExternalCandidates.forEach { candidate ->
                        ExternalCandidateRow(
                            candidate = candidate,
                            enabled = !state.originExternalImporting,
                            onClick = { actions.onImportOriginExternal(candidate) },
                        )
                    }
                }
            }
        },
    )
}

/** Picks among the works an external recording points at; all start picked. */
@Composable
private fun OriginExternalChoicesDialog(
    state: PublishUiState,
    actions: PublishUiActions,
    choices: List<OriginModule.ExternalWorkChoice>,
    error: String?,
) {
    val chosenCount = choices.count { it.externalId in state.originExternalChosen }
    AlertDialog(
        onDismissRequest = actions.onCloseOriginExternal,
        title = { Text(stringResource(Res.string.publish_origin_external_title)) },
        confirmButton = {
            AccentButton(
                onClick = actions.onConfirmOriginExternalChoices,
                enabled = chosenCount > 0 && !state.originExternalImporting,
            ) {
                Text(stringResource(Res.string.publish_origin_external_import_chosen, chosenCount))
            }
        },
        dismissButton = {
            TextButton(
                onClick = actions.onDismissOriginExternalChoices,
                enabled = !state.originExternalImporting,
            ) {
                Text(stringResource(Res.string.common_back))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(Res.string.publish_origin_external_choose_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                )
                if (state.originExternalImporting) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = HachimiTheme.colorScheme.primary,
                    )
                }
                if (error != null) {
                    InlineFieldError(error)
                }
                choices.forEachIndexed { index, choice ->
                    if (index > 0) OriginRowDivider()
                    ExternalWorkChoiceRow(
                        choice = choice,
                        checked = choice.externalId in state.originExternalChosen,
                        enabled = !state.originExternalImporting,
                        onToggle = { actions.onToggleOriginExternalChoice(choice.externalId) },
                    )
                }
            }
        },
    )
}

@Composable
private fun ExternalWorkChoiceRow(
    choice: OriginModule.ExternalWorkChoice,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    OriginEntryRow(
        title = choice.title,
        subtitle = choice.artistNames.takeIf { it.isNotEmpty() }?.joinToString(", "),
        detail = choice.disambiguation,
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onToggle)
            .alpha(if (checked) 1f else 0.45f),
        trailing = {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = HachimiTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
    )
}

@Composable
private fun ExternalCandidateRow(
    candidate: OriginModule.ExternalCandidate,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = candidate.title,
                style = MaterialTheme.typography.bodyMedium,
                color = HachimiTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = candidate.artistNames.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            candidate.disambiguation?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (candidate.localWorkId != null) {
                Text(
                    text = stringResource(Res.string.publish_origin_external_local_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = HachimiTheme.colorScheme.secondary,
                )
            }
        }
        candidate.releaseYear?.let { year ->
            Text(
                text = year.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun providerLabel(provider: String): String = when (provider) {
    "musicbrainz" -> "MusicBrainz"
    "vocadb" -> "VocaDB"
    else -> provider.replaceFirstChar { it.uppercaseChar() }
}

@Preview
@Composable
private fun PreviewOriginWorkSection() {
    val work = OriginModule.WorkBrief(
        id = 1,
        displayTitle = "千本樱",
        canonicalTitle = "千本桜",
        releaseYear = 2011,
        referenceUrl = "https://www.nicovideo.jp/watch/sm15630734",
        artists = listOf(
            OriginModule.ArtistBrief(
                id = 10,
                displayName = "黒うさP",
                canonicalName = "黒うさP",
                avatarUrl = null,
                status = 1,
                songCount = 3,
            )
        ),
        status = 1,
        songCount = 12,
    )
    PreviewTheme(background = true) {
        OriginWorkSection(
            state = PublishUiState(
                creationType = 1,
                originSearchQuery = "千本",
                originCandidates = listOf(work),
                originSearchAttempted = true,
            ),
            actions = PublishUiActions(),
        )
    }
}
