package world.hachimi.app.ui.creation.publish.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_clear
import hachimiworld.composeapp.generated.resources.publish_lyrics_placeholder
import hachimiworld.composeapp.generated.resources.publish_lyrics_status_lrc
import hachimiworld.composeapp.generated.resources.publish_lyrics_status_malformed
import hachimiworld.composeapp.generated.resources.publish_lyrics_status_plain
import hachimiworld.composeapp.generated.resources.publish_lyrics_subtitle
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.model.LyricsAnalysis
import world.hachimi.app.model.LyricsFormat
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.LocalContentColor
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.design.components.TextField

@Composable
fun LyricsSection(
    lyrics: String,
    analysis: LyricsAnalysis,
    onLyricsChange: (String) -> Unit,
    onClearLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = lyrics,
            onValueChange = onLyricsChange,
            placeholder = { Text(stringResource(Res.string.publish_lyrics_placeholder)) },
            minLines = 5,
            maxLines = 12,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Monospace,
                color = LocalContentColor.current,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val (statusText, statusColor) = when (analysis.format) {
                LyricsFormat.EMPTY -> Pair(
                    stringResource(Res.string.publish_lyrics_subtitle),
                    HachimiTheme.colorScheme.onSurfaceVariant,
                )
                LyricsFormat.LRC -> Pair(
                    stringResource(Res.string.publish_lyrics_status_lrc, analysis.lineCount),
                    HachimiTheme.colorScheme.secondary,
                )
                LyricsFormat.PLAIN_TEXT -> Pair(
                    stringResource(Res.string.publish_lyrics_status_plain, analysis.lineCount),
                    HachimiTheme.colorScheme.onSurfaceVariant,
                )
                LyricsFormat.MALFORMED_LRC -> Pair(
                    stringResource(Res.string.publish_lyrics_status_malformed, analysis.lineCount),
                    HachimiTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = statusColor,
                modifier = Modifier.weight(1f),
            )
            if (lyrics.isNotBlank()) {
                TextButton(
                    onClick = onClearLyrics,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(stringResource(Res.string.common_clear))
                }
            }
        }
    }
}
