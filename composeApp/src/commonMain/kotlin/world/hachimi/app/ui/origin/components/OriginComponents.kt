package world.hachimi.app.ui.origin.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_artist_aliases
import hachimiworld.composeapp.generated.resources.origin_load_more
import hachimiworld.composeapp.generated.resources.origin_song_count
import hachimiworld.composeapp.generated.resources.origin_work_artists
import hachimiworld.composeapp.generated.resources.origin_work_open_link
import hachimiworld.composeapp.generated.resources.origin_work_release_year
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LocalContentColor
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.search.components.OriginArtistAvatar
import world.hachimi.app.ui.theme.PreviewTheme

/** A centered hint used when one of a detail page's sections has nothing in it. @since 261201 */
@Composable
fun OriginEmptyHint(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = HachimiTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/** The footer of a cursor list: a spinner while the next page loads, then a load-more button. @since 261201 */
@Composable
fun OriginLoadMoreRow(
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        } else {
            TextButton(onClick = onClick) {
                Text(stringResource(Res.string.origin_load_more))
            }
        }
    }
}

/** A heading over one of a detail page's sections. @since 261201 */
@Composable
fun OriginSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        modifier = modifier,
        style = MaterialTheme.typography.titleMedium,
        color = HachimiTheme.colorScheme.onSurface,
    )
}

/** One original work as a row, for an artist's works. @since 261201 */
@Composable
fun OriginWorkRow(
    work: OriginModule.WorkBrief,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = LocalContentColor.current.copy(alpha = 0.05f),
    ) {
        Row(
            modifier = Modifier.clickable(onClick = onClick).fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = work.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        if (work.artists.isNotEmpty()) {
                            append(work.artists.joinToString(" / ") { it.displayName })
                            append(" · ")
                        }
                        work.releaseYear?.let {
                            append(it)
                            append(" · ")
                        }
                        append(stringResource(Res.string.origin_song_count, work.songCount))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalContentColor.current.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = LocalContentColor.current.copy(alpha = 0.5f),
            )
        }
    }
}

/** The artist's avatar, name, aliases and how many songs on this site use them. @since 261201 */
@Composable
fun OriginArtistHeader(
    artist: OriginModule.ArtistBrief,
    aliases: List<String>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OriginArtistAvatar(artist = artist, size = 88.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = artist.displayName,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (aliases.isNotEmpty()) {
                Text(
                    text = "${stringResource(Res.string.origin_artist_aliases)}: ${aliases.joinToString(" / ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(Res.string.origin_song_count, artist.songCount),
                style = MaterialTheme.typography.bodySmall,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The title, artists, year and reference link of an original work. @since 261201 */
@Composable
fun OriginWorkHeader(
    work: OriginModule.WorkBrief,
    aliases: List<String>,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = work.displayTitle,
            style = MaterialTheme.typography.headlineSmall,
        )
        if (work.artists.isNotEmpty()) {
            Text(
                text = "${stringResource(Res.string.origin_work_artists)}: " +
                    work.artists.joinToString(" / ") { it.displayName },
                style = MaterialTheme.typography.bodyMedium,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (aliases.isNotEmpty()) {
            Text(
                text = "${stringResource(Res.string.origin_artist_aliases)}: ${aliases.joinToString(" / ")}",
                style = MaterialTheme.typography.bodySmall,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            work.releaseYear?.let {
                Text(
                    text = stringResource(Res.string.origin_work_release_year, it),
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(Res.string.origin_song_count, work.songCount),
                style = MaterialTheme.typography.bodySmall,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
            )
        }
        work.referenceUrl?.takeIf { it.isNotBlank() }?.let { url ->
            TextButton(
                onClick = { onOpenLink(url) },
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
            ) {
                Text(stringResource(Res.string.origin_work_open_link))
            }
        }
    }
}

private fun sampleWork() = OriginModule.WorkBrief(
    id = 1,
    displayTitle = "千本樱",
    canonicalTitle = "千本桜",
    releaseYear = 2011,
    referenceUrl = "https://www.nicovideo.jp/watch/sm15630734",
    artists = listOf(
        OriginModule.ArtistBrief(
            id = 1,
            displayName = "黒うさP",
            canonicalName = "Kurousa-P",
            avatarUrl = null,
            status = 1,
            songCount = 3,
        ),
    ),
    status = 1,
    songCount = 3,
)

@Preview
@Composable
private fun PreviewOriginWorkRow() {
    PreviewTheme(background = true) {
        Column(Modifier.padding(16.dp)) {
            OriginWorkRow(
                work = sampleWork(),
                onClick = {},
            )
        }
    }
}

@Preview
@Composable
private fun PreviewOriginWorkHeader() {
    PreviewTheme(background = true) {
        Column(Modifier.padding(16.dp)) {
            OriginWorkHeader(
                work = sampleWork(),
                aliases = listOf("Senbonzakura", "千本桜"),
                onOpenLink = {},
            )
        }
    }
}

@Preview
@Composable
private fun PreviewOriginArtistHeader() {
    PreviewTheme(background = true) {
        Column(Modifier.padding(16.dp)) {
            OriginArtistHeader(
                artist = sampleWork().artists.first(),
                aliases = listOf("Kurousa-P", "黒うさ"),
            )
        }
    }
}
