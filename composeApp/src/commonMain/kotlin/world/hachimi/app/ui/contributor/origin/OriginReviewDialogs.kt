package world.hachimi.app.ui.contributor.origin

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_cancel
import hachimiworld.composeapp.generated.resources.common_close
import hachimiworld.composeapp.generated.resources.origin_gov_action_link
import hachimiworld.composeapp.generated.resources.origin_gov_action_merge
import hachimiworld.composeapp.generated.resources.origin_gov_action_verify
import hachimiworld.composeapp.generated.resources.origin_gov_edit_artist_title
import hachimiworld.composeapp.generated.resources.origin_gov_edit_work_title
import hachimiworld.composeapp.generated.resources.origin_gov_field_name
import hachimiworld.composeapp.generated.resources.origin_gov_field_title
import hachimiworld.composeapp.generated.resources.origin_gov_field_url
import hachimiworld.composeapp.generated.resources.origin_gov_field_year
import hachimiworld.composeapp.generated.resources.origin_gov_link_artist_hint_unverified
import hachimiworld.composeapp.generated.resources.origin_gov_link_artist_hint_verified
import hachimiworld.composeapp.generated.resources.origin_gov_link_hint_unverified
import hachimiworld.composeapp.generated.resources.origin_gov_link_hint_verified
import hachimiworld.composeapp.generated.resources.origin_gov_link_local_other
import hachimiworld.composeapp.generated.resources.origin_gov_link_local_other_artist
import hachimiworld.composeapp.generated.resources.origin_gov_link_local_self
import hachimiworld.composeapp.generated.resources.origin_gov_merge_artist_hint
import hachimiworld.composeapp.generated.resources.origin_gov_merge_confirm_text
import hachimiworld.composeapp.generated.resources.origin_gov_merge_confirm_title
import hachimiworld.composeapp.generated.resources.origin_gov_merge_work_hint
import hachimiworld.composeapp.generated.resources.origin_gov_save
import hachimiworld.composeapp.generated.resources.origin_gov_search_empty
import hachimiworld.composeapp.generated.resources.origin_gov_search_placeholder
import hachimiworld.composeapp.generated.resources.origin_gov_verify_artist_confirm
import hachimiworld.composeapp.generated.resources.origin_gov_verify_text
import hachimiworld.composeapp.generated.resources.origin_gov_verify_work_confirm
import hachimiworld.composeapp.generated.resources.origin_song_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.model.OriginExternalOption
import world.hachimi.app.model.OriginMergeCandidate
import world.hachimi.app.model.OriginReviewEntry
import world.hachimi.app.model.OriginReviewKind
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AccentButton
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LinearProgressIndicator
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.ui.design.components.ToggleButton
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.loadStateTransition

@Composable
internal fun VerifyDialog(
    kind: OriginReviewKind,
    working: Boolean,
    error: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (kind == OriginReviewKind.WORK) Res.string.origin_gov_verify_work_confirm
                    else Res.string.origin_gov_verify_artist_confirm
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(Res.string.origin_gov_verify_text))
                ErrorText(error)
            }
        },
        confirmButton = {
            AccentButton(onClick = onConfirm, enabled = !working) {
                Text(stringResource(Res.string.origin_gov_action_verify))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.common_cancel)) }
        },
    )
}

/** Title (or name), and for works the release year and reference link. */
@Composable
internal fun EditDialog(
    entry: OriginReviewEntry,
    working: Boolean,
    error: String?,
    onSave: (title: String, releaseYear: Int?, referenceUrl: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val isWork = entry.kind == OriginReviewKind.WORK
    var title by rememberSaveable(entry.id) { mutableStateOf(entry.canonicalTitle) }
    var year by rememberSaveable(entry.id) { mutableStateOf(entry.releaseYear?.toString().orEmpty()) }
    var url by rememberSaveable(entry.id) { mutableStateOf(entry.referenceUrl.orEmpty()) }
    val yearValue = year.toIntOrNull()
    val valid = title.isNotBlank() && (year.isEmpty() || yearValue != null)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (isWork) Res.string.origin_gov_edit_work_title else Res.string.origin_gov_edit_artist_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LabeledField(stringResource(if (isWork) Res.string.origin_gov_field_title else Res.string.origin_gov_field_name)) {
                    TextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                if (isWork) {
                    LabeledField(stringResource(Res.string.origin_gov_field_year)) {
                        TextField(
                            value = year,
                            onValueChange = { value -> year = value.filter { it.isDigit() }.take(4) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    }
                    LabeledField(stringResource(Res.string.origin_gov_field_url)) {
                        TextField(
                            value = url,
                            onValueChange = { url = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        )
                    }
                }
                ErrorText(error)
            }
        },
        confirmButton = {
            AccentButton(
                onClick = { onSave(title, if (isWork) yearValue else null, if (isWork) url else null) },
                enabled = valid && !working,
            ) {
                Text(stringResource(Res.string.origin_gov_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.common_cancel)) }
        },
    )
}

@Composable
private fun LabeledField(label: String, field: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = HachimiTheme.colorScheme.onSurfaceVariant)
        field()
    }
}

@Composable
internal fun LinkExternalDialog(
    kind: OriginReviewKind,
    entryId: Long,
    verified: Boolean,
    providers: List<String>,
    provider: String?,
    query: String,
    candidates: List<OriginExternalOption>,
    searching: Boolean,
    searched: Boolean,
    working: Boolean,
    error: String?,
    onProviderChange: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onPick: (OriginExternalOption) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.origin_gov_action_link)) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.common_close)) }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Hint(
                    stringResource(
                        when (kind) {
                            OriginReviewKind.WORK ->
                                if (verified) Res.string.origin_gov_link_hint_verified else Res.string.origin_gov_link_hint_unverified
                            OriginReviewKind.ARTIST ->
                                if (verified) Res.string.origin_gov_link_artist_hint_verified else Res.string.origin_gov_link_artist_hint_unverified
                        }
                    )
                )
                if (providers.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        providers.forEach {
                            ToggleButton(selected = it == provider, onClick = { onProviderChange(it) }) {
                                Text(
                                    text = providerLabel(it),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
                SearchField(query, onQueryChange)
                AnimatedVisibility(searching || working) {
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = HachimiTheme.colorScheme.primary)
                }
                ErrorText(error)
                ResultList(empty = candidates.isEmpty() && searched && !searching) {
                    candidates.forEach { candidate ->
                        ResultRow(
                            title = candidate.title,
                            subtitle = candidate.subtitle,
                            note = candidate.note,
                            trailing = candidate.trailing,
                            badge = when (candidate.localId) {
                                null -> null
                                entryId -> stringResource(Res.string.origin_gov_link_local_self)
                                else -> stringResource(
                                    if (kind == OriginReviewKind.ARTIST) Res.string.origin_gov_link_local_other_artist
                                    else Res.string.origin_gov_link_local_other
                                )
                            },
                            enabled = !working && candidate.localId != entryId,
                            onClick = { onPick(candidate) },
                        )
                    }
                }
            }
        },
    )
}

/** Search for a target, then confirm in the same dialog. */
@Composable
internal fun MergeDialog(
    kind: OriginReviewKind,
    sourceTitle: String,
    query: String,
    candidates: List<OriginMergeCandidate>,
    searching: Boolean,
    searched: Boolean,
    working: Boolean,
    error: String?,
    onQueryChange: (String) -> Unit,
    onMerge: (OriginMergeCandidate) -> Unit,
    onDismiss: () -> Unit,
) {
    var targetId by rememberSaveable { mutableStateOf<Long?>(null) }
    val target = candidates.firstOrNull { it.id == targetId }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (target == null) Res.string.origin_gov_action_merge else Res.string.origin_gov_merge_confirm_title))
        },
        confirmButton = {
            if (target == null) {
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.common_close)) }
            } else {
                AccentButton(onClick = { onMerge(target) }, enabled = !working) {
                    Text(stringResource(Res.string.origin_gov_action_merge))
                }
            }
        },
        dismissButton = if (target == null) null else {
            { TextButton(onClick = { targetId = null }, enabled = !working) { Text(stringResource(Res.string.common_cancel)) } }
        },
        text = {
            AnimatedContent(target, transitionSpec = { loadStateTransition() }) { picked ->
                if (picked != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(Res.string.origin_gov_merge_confirm_text, sourceTitle, picked.title))
                        ErrorText(error)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Hint(
                            stringResource(
                                if (kind == OriginReviewKind.WORK) Res.string.origin_gov_merge_work_hint
                                else Res.string.origin_gov_merge_artist_hint
                            )
                        )
                        SearchField(query, onQueryChange)
                        AnimatedVisibility(searching) {
                            LinearProgressIndicator(Modifier.fillMaxWidth(), color = HachimiTheme.colorScheme.primary)
                        }
                        ErrorText(error)
                        ResultList(empty = candidates.isEmpty() && searched && !searching) {
                            candidates.forEach { candidate ->
                                ResultRow(
                                    title = candidate.title,
                                    subtitle = candidate.subtitle,
                                    trailing = pluralStringResource(Res.plurals.origin_song_count, candidate.songCount.toInt(), candidate.songCount),
                                    status = if (candidate.verified) OriginModule.STATUS_VERIFIED else OriginModule.STATUS_UNVERIFIED,
                                    enabled = !working,
                                    onClick = { targetId = candidate.id },
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}

/** A failed action or search, kept in the dialog because a toast would sit under the scrim. */
@Composable
private fun ErrorText(error: String?) {
    AnimatedVisibility(error != null) {
        Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = HachimiTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    TextField(
        modifier = Modifier.fillMaxWidth(),
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                HachimiIconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        },
        placeholder = { Text(stringResource(Res.string.origin_gov_search_placeholder)) },
    )
}

@Composable
private fun ResultList(empty: Boolean, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
        if (empty) Hint(stringResource(Res.string.origin_gov_search_empty)) else content()
    }
}

@Composable
private fun ResultRow(
    title: String,
    subtitle: String?,
    trailing: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    badge: String? = null,
    status: Int? = null,
    note: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) HachimiTheme.colorScheme.onSurface else HachimiTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                status?.let { OriginStatusLabel(it) }
            }
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = HachimiTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            note?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = HachimiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            badge?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = HachimiTheme.colorScheme.primary)
            }
        }
        trailing?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = HachimiTheme.colorScheme.onSurfaceVariant)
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
private fun PreviewLinkExternalDialog() {
    PreviewTheme(background = true) {
        LinkExternalDialog(
            kind = OriginReviewKind.WORK,
            entryId = 1,
            verified = false,
            providers = listOf("musicbrainz", "vocadb"),
            provider = "vocadb",
            query = "千本桜",
            candidates = listOf(
                OriginExternalOption.of(OriginModule.ExternalCandidate("vocadb", "8394", "千本桜", listOf("黒うさP", "初音ミク"), 2011, null, null)),
                OriginExternalOption.of(OriginModule.ExternalCandidate("vocadb", "9001", "千本桜 (Remix)", listOf("someone"), 2013, null, 7)),
            ),
            searching = false,
            searched = true,
            working = false,
            error = "This external entry belongs to another work. Merge the two works first.",
            onProviderChange = {},
            onQueryChange = {},
            onPick = {},
            onDismiss = {},
        )
    }
}

@Preview
@Composable
private fun PreviewLinkExternalArtistDialog() {
    PreviewTheme(background = true) {
        LinkExternalDialog(
            kind = OriginReviewKind.ARTIST,
            entryId = 1,
            verified = false,
            providers = listOf("musicbrainz", "vocadb"),
            provider = "musicbrainz",
            query = "TЁЯRA",
            candidates = listOf(
                OriginExternalOption.of(OriginModule.ExternalArtistCandidate("musicbrainz", "a", "TЁЯRA", "NAOKI MAEDA + jun", "Group", "JP")),
                OriginExternalOption.of(OriginModule.ExternalArtistCandidate("musicbrainz", "b", "TЁЯRA underground", null, "Group", "JP", localArtistId = 9)),
                OriginExternalOption.of(OriginModule.ExternalArtistCandidate("musicbrainz", "c", "jun", "BEMANI", "Person", "JP", localArtistId = 1)),
            ),
            searching = false,
            searched = true,
            working = false,
            error = null,
            onProviderChange = {},
            onQueryChange = {},
            onPick = {},
            onDismiss = {},
        )
    }
}

@Preview
@Composable
private fun PreviewMergeDialog() {
    PreviewTheme(background = true, darkTheme = true) {
        MergeDialog(
            kind = OriginReviewKind.WORK,
            sourceTitle = "千本樱",
            query = "千本",
            candidates = listOf(
                OriginMergeCandidate(2, "千本桜", "黒うさP", 40, verified = true),
                OriginMergeCandidate(3, "千本櫻", null, 1, verified = false),
            ),
            searching = false,
            searched = true,
            working = false,
            error = null,
            onQueryChange = {},
            onMerge = {},
            onDismiss = {},
        )
    }
}
