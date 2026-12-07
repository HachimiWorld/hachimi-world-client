package world.hachimi.app.ui.creation.publish.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_no_results
import hachimiworld.composeapp.generated.resources.publish_derive_artist_header
import hachimiworld.composeapp.generated.resources.publish_derive_change
import hachimiworld.composeapp.generated.resources.publish_derive_id_header
import hachimiworld.composeapp.generated.resources.publish_derive_id_supporting
import hachimiworld.composeapp.generated.resources.publish_derive_link_header
import hachimiworld.composeapp.generated.resources.publish_derive_manual_fallback
import hachimiworld.composeapp.generated.resources.publish_derive_search_hint
import hachimiworld.composeapp.generated.resources.publish_derive_search_placeholder
import hachimiworld.composeapp.generated.resources.publish_derive_section_title
import hachimiworld.composeapp.generated.resources.publish_derive_selected_badge
import hachimiworld.composeapp.generated.resources.publish_derive_source_manual
import hachimiworld.composeapp.generated.resources.publish_derive_source_site
import hachimiworld.composeapp.generated.resources.publish_derive_title_label
import hachimiworld.composeapp.generated.resources.song_cover_cd
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.model.PublishField
import world.hachimi.app.model.PublishViewModel
import world.hachimi.app.ui.creation.publish.PublishUiActions
import world.hachimi.app.ui.creation.publish.PublishUiState
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LinearProgressIndicator
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.util.formatSongDuration
import kotlin.time.Duration.Companion.seconds

@Composable
fun DeriveWorkSection(
    state: PublishUiState,
    actions: PublishUiActions,
    deriveWorkModifier: Modifier = Modifier,
    deriveLinkModifier: Modifier = Modifier,
) {
    val deriveError = resolveFieldError(state.fieldErrors[PublishField.DERIVE_WORK])
    val deriveLinkError = resolveFieldError(state.fieldErrors[PublishField.DERIVE_LINK])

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
                    text = stringResource(Res.string.publish_derive_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = HachimiTheme.colorScheme.onSurface,
                )
                Text(
                    text = "*",
                    style = MaterialTheme.typography.titleSmall,
                    color = HachimiTheme.colorScheme.primary.copy(alpha = 0.85f),
                )
            }

            TextButton(
                onClick = { actions.onDeriveManualModeChange(!state.deriveManualMode) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    stringResource(
                        if (state.deriveManualMode) Res.string.publish_derive_source_site
                        else Res.string.publish_derive_source_manual
                    )
                )
            }
        }

        if (!state.deriveManualMode) {
            Column(
                modifier = deriveWorkModifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val selected = state.selectedDeriveSong
                if (selected != null) {
                    SelectedDeriveSongCard(
                        song = selected,
                        onClear = { actions.onClearSelectedDeriveSong() },
                    )
                } else {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.deriveSearchQuery,
                        onValueChange = { actions.onDeriveSearchQueryChange(it) },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (state.deriveSearchQuery.isNotEmpty()) {
                                HachimiIconButton(onClick = { actions.onDeriveSearchQueryChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        placeholder = { Text(stringResource(Res.string.publish_derive_search_placeholder)) },
                        supportingText = {
                            Text(
                                text = stringResource(Res.string.publish_derive_search_hint),
                                color = HachimiTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )

                    val showPanel = state.deriveSearching || state.deriveCandidates.isNotEmpty() || state.deriveSearchAttempted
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
                                if (state.deriveSearching) {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = HachimiTheme.colorScheme.primary,
                                    )
                                }
                                if (state.deriveCandidates.isEmpty() && !state.deriveSearching && state.deriveSearchAttempted) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.common_no_results),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = HachimiTheme.colorScheme.onSurfaceVariant,
                                        )
                                        TextButton(
                                            onClick = { actions.onDeriveManualModeChange(true) },
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        ) {
                                            Text(stringResource(Res.string.publish_derive_manual_fallback))
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 260.dp)
                                            .verticalScroll(rememberScrollState())
                                            .padding(vertical = 4.dp),
                                    ) {
                                        state.deriveCandidates.forEachIndexed { idx, hit ->
                                            if (idx > 0) HairlineDivider(Modifier.padding(horizontal = 12.dp))
                                            DeriveSearchCandidateRow(
                                                item = hit,
                                                onClick = { actions.onSelectDeriveSong(hit) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.deriveId.isNotBlank()) {
                        Text(
                            text = "${stringResource(Res.string.publish_derive_selected_badge)}: ${state.deriveId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = HachimiTheme.colorScheme.secondary,
                        )
                    }
                }
                InlineFieldError(deriveError)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                FormItem(
                    modifier = deriveWorkModifier,
                    header = { Text(stringResource(Res.string.publish_derive_id_header)) },
                    required = false,
                    subtitle = { Text(stringResource(Res.string.publish_derive_id_supporting)) },
                ) {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.deriveId,
                        onValueChange = { actions.onDeriveIdChange(it) },
                        singleLine = true,
                        placeholder = { Text("JM-ABCD-001") },
                    )
                }

                FormItem(
                    header = { Text(stringResource(Res.string.publish_derive_title_label)) },
                    required = state.deriveId.isBlank(),
                    error = deriveError,
                ) {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.deriveTitle,
                        onValueChange = { actions.onDeriveTitleChange(it) },
                        singleLine = true,
                    )
                }

                FormItem(
                    header = { Text(stringResource(Res.string.publish_derive_artist_header)) },
                    required = false,
                ) {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.deriveArtist,
                        onValueChange = { actions.onDeriveArtistChange(it) },
                        singleLine = true,
                    )
                }

                FormItem(
                    modifier = deriveLinkModifier,
                    header = { Text(stringResource(Res.string.publish_derive_link_header)) },
                    required = false,
                    error = deriveLinkError,
                ) {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.deriveLink,
                        onValueChange = { actions.onDeriveLinkChange(it) },
                        singleLine = true,
                        placeholder = { Text("https://") },
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedDeriveSongCard(
    song: PublishViewModel.DeriveSongPreview,
    onClear: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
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
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(HachimiTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalPlatformContext.current)
                        .httpHeaders(CoilHeaders)
                        .data(song.coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(Res.string.song_cover_cd),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${song.displayId} · ${song.uploaderName} · ${formatSongDuration(song.durationSeconds.seconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = onClear,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(stringResource(Res.string.publish_derive_change))
            }
        }
    }
}

@Composable
private fun DeriveSearchCandidateRow(
    item: SongModule.SearchSongItem,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(HachimiTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .httpHeaders(CoilHeaders)
                    .data(item.coverArtUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(Res.string.song_cover_cd),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${item.displayId} · ${item.uploaderName}",
                style = MaterialTheme.typography.bodySmall,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = formatSongDuration(item.durationSeconds.seconds),
            style = MaterialTheme.typography.labelSmall,
            color = HachimiTheme.colorScheme.onSurfaceVariant,
        )
    }
}
