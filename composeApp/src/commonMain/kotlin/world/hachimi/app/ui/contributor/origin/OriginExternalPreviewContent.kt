package world.hachimi.app.ui.contributor.origin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_gov_fact_area
import hachimiworld.composeapp.generated.resources.origin_gov_fact_country
import hachimiworld.composeapp.generated.resources.origin_gov_fact_end_date
import hachimiworld.composeapp.generated.resources.origin_gov_fact_gender
import hachimiworld.composeapp.generated.resources.origin_gov_fact_language
import hachimiworld.composeapp.generated.resources.origin_gov_fact_recording
import hachimiworld.composeapp.generated.resources.origin_gov_label_aliases
import hachimiworld.composeapp.generated.resources.origin_gov_link_conflict
import hachimiworld.composeapp.generated.resources.origin_gov_link_conflict_artist
import hachimiworld.composeapp.generated.resources.origin_gov_link_kind_entry
import hachimiworld.composeapp.generated.resources.origin_gov_link_kind_original
import hachimiworld.composeapp.generated.resources.origin_gov_link_kind_recording
import hachimiworld.composeapp.generated.resources.origin_gov_link_kind_work
import hachimiworld.composeapp.generated.resources.origin_gov_link_local_self
import hachimiworld.composeapp.generated.resources.origin_gov_preview_cover_recording
import hachimiworld.composeapp.generated.resources.origin_gov_preview_effect_artist_unverified
import hachimiworld.composeapp.generated.resources.origin_gov_preview_effect_artist_verified
import hachimiworld.composeapp.generated.resources.origin_gov_preview_effect_work_unverified
import hachimiworld.composeapp.generated.resources.origin_gov_preview_effect_work_unverified_no_artists
import hachimiworld.composeapp.generated.resources.origin_gov_preview_effect_work_verified
import hachimiworld.composeapp.generated.resources.origin_gov_preview_imported
import hachimiworld.composeapp.generated.resources.origin_gov_preview_no_credits
import hachimiworld.composeapp.generated.resources.origin_gov_preview_not_imported
import hachimiworld.composeapp.generated.resources.origin_gov_preview_on_site
import hachimiworld.composeapp.generated.resources.origin_gov_preview_section_credits
import hachimiworld.composeapp.generated.resources.origin_gov_preview_section_facts
import hachimiworld.composeapp.generated.resources.origin_gov_preview_section_links
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.getPlatform
import world.hachimi.app.model.OriginExternalOption
import world.hachimi.app.model.OriginExternalPreview
import world.hachimi.app.model.OriginReviewKind
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LinearProgressIndicator
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.theme.PreviewTheme

/**
 * The details of an external entry, shown before linking it: what the link will change, then everything
 * the provider says about the entry, with its pages to check.
 */
@Composable
internal fun ExternalPreviewContent(
    kind: OriginReviewKind,
    entryId: Long,
    verified: Boolean,
    option: OriginExternalOption,
    preview: OriginExternalPreview?,
    loading: Boolean,
    error: String?,
    onOpenUrl: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PreviewHeader(option, preview)
        AnimatedVisibility(loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = HachimiTheme.colorScheme.primary)
        }
        error?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        if (preview == null) return@Column

        when (preview.localId) {
            null -> EffectText(kind, verified, preview)
            entryId -> Notice(stringResource(Res.string.origin_gov_link_local_self), warning = false)
            else -> Notice(
                stringResource(
                    if (kind == OriginReviewKind.ARTIST) Res.string.origin_gov_link_conflict_artist
                    else Res.string.origin_gov_link_conflict
                ),
                warning = true,
            )
        }

        val details = preview.details
        if (kind == OriginReviewKind.WORK || details.credits.isNotEmpty()) {
            Section(stringResource(Res.string.origin_gov_preview_section_credits)) {
                if (details.credits.isEmpty()) {
                    Muted(stringResource(Res.string.origin_gov_preview_no_credits))
                }
                details.credits.forEach { CreditRow(it, onOpenUrl) }
            }
        }

        val facts = details.facts.filter { it.key != COVER_RECORDING }
        if (preview.names.isNotEmpty() || facts.isNotEmpty() || details.facts.any { it.key == COVER_RECORDING }) {
            Section(stringResource(Res.string.origin_gov_preview_section_facts)) {
                if (preview.names.isNotEmpty()) {
                    FactLine(stringResource(Res.string.origin_gov_label_aliases), preview.names.joinToString("、"))
                }
                facts.forEach { FactLine(factLabel(it.key), it.value) }
                if (details.facts.any { it.key == COVER_RECORDING }) {
                    Muted(stringResource(Res.string.origin_gov_preview_cover_recording))
                }
            }
        }

        if (details.links.isNotEmpty()) {
            Section(stringResource(Res.string.origin_gov_preview_section_links)) {
                details.links.forEach { LinkRow(it, onOpenUrl) }
            }
        }
    }
}

private const val COVER_RECORDING = "cover_recording"

@Composable
private fun PreviewHeader(option: OriginExternalOption, preview: OriginExternalPreview?) {
    val details = preview?.details
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        details?.pictureUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(CircleShape),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = preview?.title ?: option.title,
                style = MaterialTheme.typography.titleMedium,
                color = HachimiTheme.colorScheme.onSurface,
            )
            val meta = if (details != null) {
                listOfNotNull(
                    details.entryType,
                    details.date ?: preview.releaseYear?.toString(),
                    details.lengthSeconds?.let(::formatLength),
                )
            } else {
                listOfNotNull(option.subtitle, option.trailing)
            }
            if (meta.isNotEmpty()) Muted(meta.joinToString(" · "))
            (details?.disambiguation ?: option.note)?.let { Muted(it) }
        }
    }
}

@Composable
private fun EffectText(kind: OriginReviewKind, verified: Boolean, preview: OriginExternalPreview) {
    val text = when (kind) {
        OriginReviewKind.WORK -> {
            val artists = preview.details.credits.filter { it.imported }.map { it.name }.distinct()
            when {
                verified -> stringResource(Res.string.origin_gov_preview_effect_work_verified)
                artists.isEmpty() -> stringResource(Res.string.origin_gov_preview_effect_work_unverified_no_artists, preview.title)
                else -> stringResource(Res.string.origin_gov_preview_effect_work_unverified, preview.title, artists.joinToString("、"))
            }
        }
        OriginReviewKind.ARTIST ->
            if (verified) stringResource(Res.string.origin_gov_preview_effect_artist_verified)
            else stringResource(Res.string.origin_gov_preview_effect_artist_unverified, preview.title)
    }
    Notice(text, warning = false)
}

@Composable
private fun Notice(text: String, warning: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (warning) MaterialTheme.colorScheme.error else HachimiTheme.colorScheme.onSurface,
    )
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = HachimiTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
private fun Muted(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = HachimiTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun CreditRow(credit: OriginModule.ExternalCreditPreview, onOpenUrl: (String) -> Unit) {
    val scheme = HachimiTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = credit.url != null) { credit.url?.let(onOpenUrl) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = credit.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (credit.imported) scheme.onSurface else scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val notes = listOfNotNull(
                credit.roles.joinToString(" / ").ifEmpty { null },
                if (credit.localArtistId != null) stringResource(Res.string.origin_gov_preview_on_site) else null,
            )
            if (notes.isNotEmpty()) Muted(notes.joinToString(" · "))
        }
        Text(
            text = stringResource(if (credit.imported) Res.string.origin_gov_preview_imported else Res.string.origin_gov_preview_not_imported),
            style = MaterialTheme.typography.labelSmall,
            color = if (credit.imported) scheme.primary else scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FactLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            modifier = Modifier.width(88.dp).padding(end = 10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = HachimiTheme.colorScheme.onSurfaceVariant,
        )
        Box(Modifier.weight(1f)) {
            Text(value, style = MaterialTheme.typography.bodySmall, color = HachimiTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun LinkRow(link: OriginModule.ExternalLink, onOpenUrl: (String) -> Unit) {
    val kind = when (link.kind) {
        "entry" -> stringResource(Res.string.origin_gov_link_kind_entry)
        "work" -> stringResource(Res.string.origin_gov_link_kind_work)
        "recording" -> stringResource(Res.string.origin_gov_link_kind_recording)
        "original" -> stringResource(Res.string.origin_gov_link_kind_original)
        else -> null
    }
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(link.url) }.padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = listOfNotNull(link.label, kind).joinToString(" · "),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = if (kind != null) HachimiTheme.colorScheme.primary else HachimiTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = HachimiTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun factLabel(key: String): String = when (key) {
    "recording" -> stringResource(Res.string.origin_gov_fact_recording)
    "language" -> stringResource(Res.string.origin_gov_fact_language)
    "iswc" -> "ISWC"
    "isrc" -> "ISRC"
    "country" -> stringResource(Res.string.origin_gov_fact_country)
    "area" -> stringResource(Res.string.origin_gov_fact_area)
    "gender" -> stringResource(Res.string.origin_gov_fact_gender)
    "end_date" -> stringResource(Res.string.origin_gov_fact_end_date)
    else -> key
}

private fun formatLength(seconds: Int): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

/** Opens a link from the details in the system browser. */
internal fun openExternalUrl(url: String) {
    getPlatform().openUrl(url)
}

private val previewWorkOption = OriginExternalOption(
    provider = "musicbrainz",
    externalId = "461b2b6f",
    title = "華爛漫 –Flowers–",
    subtitle = "TЁЯRA",
    note = null,
    trailing = "2011",
    localId = null,
)

private val previewWork = OriginExternalPreview(
    title = "華爛漫 -Flowers-",
    names = listOf("華爛漫 –Flowers–"),
    releaseYear = 2011,
    localId = null,
    details = OriginModule.ExternalEntryPreview(
        links = listOf(
            OriginModule.ExternalLink("recording", "MusicBrainz", "https://musicbrainz.org/recording/461b2b6f"),
            OriginModule.ExternalLink("work", "MusicBrainz", "https://musicbrainz.org/work/a"),
            OriginModule.ExternalLink("web", "VocaDB", "https://vocadb.net/S/1"),
            OriginModule.ExternalLink("web", "YouTube", "https://youtube.com/watch?v=x"),
        ),
        disambiguation = null,
        entryType = "Song",
        lengthSeconds = 218,
        date = "2011-09-07",
        facts = listOf(
            OriginModule.ExternalFact("recording", "華爛漫 –Flowers–"),
            OriginModule.ExternalFact("isrc", "JPM201100952"),
            OriginModule.ExternalFact("language", "jpn"),
            OriginModule.ExternalFact("iswc", "T-905.735.092-2"),
        ),
        credits = listOf(
            OriginModule.ExternalCreditPreview("jun", listOf("composer", "lyricist"), true, "https://musicbrainz.org/artist/j", 12),
            OriginModule.ExternalCreditPreview("TЁЯRA", listOf("performer"), true, "https://musicbrainz.org/artist/t", null),
            OriginModule.ExternalCreditPreview("前田尚紀", listOf("arranger"), false, "https://musicbrainz.org/artist/m", null),
        ),
        pictureUrl = null,
    ),
)

@Preview
@Composable
private fun PreviewExternalWorkDetails() {
    PreviewTheme(background = true) {
        Box(Modifier.padding(24.dp)) {
            ExternalPreviewContent(
                kind = OriginReviewKind.WORK,
                entryId = 1,
                verified = false,
                option = previewWorkOption,
                preview = previewWork,
                loading = false,
                error = null,
                onOpenUrl = {},
            )
        }
    }
}

@Preview
@Composable
private fun PreviewExternalCoverDetails() {
    PreviewTheme(background = true, darkTheme = true) {
        Box(Modifier.padding(24.dp)) {
            ExternalPreviewContent(
                kind = OriginReviewKind.WORK,
                entryId = 1,
                verified = false,
                option = previewWorkOption.copy(provider = "vocadb", title = "テレストテレス (Cover)"),
                preview = OriginExternalPreview(
                    title = "テレストテレス",
                    names = emptyList(),
                    releaseYear = 2019,
                    localId = 7,
                    details = OriginModule.ExternalEntryPreview(
                        links = listOf(
                            OriginModule.ExternalLink("entry", "VocaDB", "https://vocadb.net/S/2"),
                            OriginModule.ExternalLink("original", "VocaDB", "https://vocadb.net/S/1"),
                        ),
                        disambiguation = null,
                        entryType = "Cover",
                        lengthSeconds = 230,
                        date = "2019-02-01",
                        facts = emptyList(),
                        credits = listOf(
                            OriginModule.ExternalCreditPreview("かいりきベア", listOf("Producer"), false, "https://vocadb.net/Ar/1", 360),
                            OriginModule.ExternalCreditPreview("Some Singer", listOf("Vocalist"), false, "https://vocadb.net/Ar/2", null),
                        ),
                        pictureUrl = null,
                    ),
                ),
                loading = false,
                error = null,
                onOpenUrl = {},
            )
        }
    }
}
