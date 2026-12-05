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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_change
import hachimiworld.composeapp.generated.resources.common_close
import hachimiworld.composeapp.generated.resources.publish_derive_origin_autofilled
import hachimiworld.composeapp.generated.resources.publish_origin_artist_header
import hachimiworld.composeapp.generated.resources.publish_origin_artist_supporting
import hachimiworld.composeapp.generated.resources.publish_origin_external_empty
import hachimiworld.composeapp.generated.resources.publish_origin_external_hint
import hachimiworld.composeapp.generated.resources.publish_origin_external_importing
import hachimiworld.composeapp.generated.resources.publish_origin_external_local_badge
import hachimiworld.composeapp.generated.resources.publish_origin_external_placeholder
import hachimiworld.composeapp.generated.resources.publish_origin_external_provider
import hachimiworld.composeapp.generated.resources.publish_origin_external_search
import hachimiworld.composeapp.generated.resources.publish_origin_external_title
import hachimiworld.composeapp.generated.resources.publish_origin_library_mode
import hachimiworld.composeapp.generated.resources.publish_origin_link_header
import hachimiworld.composeapp.generated.resources.publish_origin_link_supporting
import hachimiworld.composeapp.generated.resources.publish_origin_linked_badge
import hachimiworld.composeapp.generated.resources.publish_origin_manual_mode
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
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LinearProgressIndicator
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.ui.design.components.ToggleButton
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
            state.originWork != null -> SelectedOriginWorkCard(
                work = state.originWork,
                onChange = actions.onClearSelectedOriginWork,
            )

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

            else -> {
                TextField(
                    modifier = originTitleModifier.fillMaxWidth(),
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
                    TextButton(
                        onClick = { actions.onOriginManualModeChange(true) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(stringResource(Res.string.publish_origin_manual_mode))
                    }
                }
                InlineFieldError(titleError)
            }
        }
    }

    if (state.originExternalDialogVisible) {
        OriginExternalSearchDialog(state = state, actions = actions)
    }
}

@Composable
private fun SelectedOriginWorkCard(
    work: OriginModule.WorkBrief,
    onChange: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    val countLabel = stringResource(Res.string.publish_origin_song_count, work.songCount)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = HachimiTheme.colorScheme.background.copy(alpha = 0.65f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = work.displayTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HachimiTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (work.artists.isNotEmpty()) {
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
                Text(
                    text = stringResource(Res.string.publish_origin_linked_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = HachimiTheme.colorScheme.secondary,
                )
            }
            TextButton(
                onClick = onChange,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(stringResource(Res.string.common_change))
            }
        }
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
