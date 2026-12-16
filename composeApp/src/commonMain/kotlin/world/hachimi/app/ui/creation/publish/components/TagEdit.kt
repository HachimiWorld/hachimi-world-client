package world.hachimi.app.ui.creation.publish.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import world.hachimi.app.ui.design.components.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_create
import hachimiworld.composeapp.generated.resources.common_no_results
import hachimiworld.composeapp.generated.resources.common_remove_cd
import hachimiworld.composeapp.generated.resources.publish_tags_placeholder
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LinearProgressIndicator
import world.hachimi.app.ui.design.components.LocalTextStyle
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.util.singleLined

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagEdit(
    tags: List<SongModule.TagItem>,
    tagInput: String,
    tagSearching: Boolean,
    tagCandidates: List<SongModule.TagItem>,
    tagCreating: Boolean,
    onTagInputChange: (String) -> Unit,
    onAddTag: () -> Unit,
    onSelectTag: (SongModule.TagItem) -> Unit,
    onRemoveTag: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tags.fastForEachIndexed { index, item ->
                    val chipShape = Capsule()
                    Row(
                        modifier = Modifier
                            .clip(chipShape)
                            .background(HachimiTheme.colorScheme.primaryContainer)
                            .clickable { onRemoveTag(index) }
                            .padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = HachimiTheme.colorScheme.primary,
                        )
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(Res.string.common_remove_cd),
                            tint = HachimiTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }

        val interactionSource = remember { MutableInteractionSource() }
        val focused by interactionSource.collectIsFocusedAsState()

        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = tagInput,
            onValueChange = { onTagInputChange(it.singleLined()) },
            interactionSource = interactionSource,
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.publish_tags_placeholder)) },
            keyboardActions = KeyboardActions(onDone = { onAddTag() }),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            trailingIcon = {
                if (tagCreating) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            },
            enabled = !tagCreating
        )

        val showCandidates = (focused && tagInput.isNotBlank()) || tagSearching || tagCandidates.isNotEmpty()
        AnimatedVisibility(
            visible = showCandidates,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val panelShape = RoundedRectangle(12.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, HachimiTheme.colorScheme.outline.copy(alpha = 0.5f), panelShape),
                shape = panelShape,
                color = HachimiTheme.colorScheme.background,
            ) {
                Column(Modifier.fillMaxWidth()) {
                    if (tagSearching) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = HachimiTheme.colorScheme.primary,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                    ) {
                        if (tagCandidates.isEmpty() && !tagSearching) {
                            Text(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                text = stringResource(Res.string.common_no_results),
                                style = MaterialTheme.typography.bodySmall,
                                color = HachimiTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            tagCandidates.forEachIndexed { idx, item ->
                                if (idx > 0) HairlineDivider(Modifier.padding(horizontal = 14.dp))
                                TagCandidateRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onSelectTag(item) },
                                ) {
                                    Text(item.name)
                                }
                            }
                        }
                        val trimmedInput = tagInput.trim()
                        val exactExists = trimmedInput.isNotEmpty() &&
                            (tagCandidates.any { it.name.equals(trimmedInput, ignoreCase = true) } ||
                                tags.any { it.name.equals(trimmedInput, ignoreCase = true) })
                        if (trimmedInput.isNotEmpty() && !exactExists) {
                            if (tagCandidates.isNotEmpty()) HairlineDivider(Modifier.padding(horizontal = 14.dp))
                            TagCandidateRow(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onAddTag() },
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    tint = HachimiTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${stringResource(Res.string.common_create)} \"$trimmedInput\"",
                                    color = HachimiTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagCandidateRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyMedium) {
            content()
        }
    }
}
