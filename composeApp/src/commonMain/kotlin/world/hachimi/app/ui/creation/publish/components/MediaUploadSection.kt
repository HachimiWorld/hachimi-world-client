package world.hachimi.app.ui.creation.publish.components

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import hachimiworld.composeapp.generated.resources.publish_audio_change
import hachimiworld.composeapp.generated.resources.publish_audio_choose
import hachimiworld.composeapp.generated.resources.publish_audio_download
import hachimiworld.composeapp.generated.resources.publish_audio_label
import hachimiworld.composeapp.generated.resources.publish_audio_preview_pause
import hachimiworld.composeapp.generated.resources.publish_audio_preview_play
import hachimiworld.composeapp.generated.resources.publish_audio_remote_badge
import hachimiworld.composeapp.generated.resources.publish_audio_subtitle
import hachimiworld.composeapp.generated.resources.publish_audio_uploading_wait
import hachimiworld.composeapp.generated.resources.publish_cover_change
import hachimiworld.composeapp.generated.resources.publish_cover_choose
import hachimiworld.composeapp.generated.resources.publish_cover_label
import hachimiworld.composeapp.generated.resources.publish_cover_subtitle_8mb
import hachimiworld.composeapp.generated.resources.publish_draft_audio_expired
import hachimiworld.composeapp.generated.resources.publish_draft_audio_no_local_preview
import hachimiworld.composeapp.generated.resources.publish_draft_cover_expired
import hachimiworld.composeapp.generated.resources.publish_draft_cover_restored_label
import hachimiworld.composeapp.generated.resources.publish_draft_media_valid
import hachimiworld.composeapp.generated.resources.song_cover_cd
import org.jetbrains.compose.resources.stringResource
import soup.compose.material.motion.animation.materialFadeThrough
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.model.PublishField
import world.hachimi.app.ui.creation.publish.PublishUiActions
import world.hachimi.app.ui.creation.publish.PublishUiState
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.HachimiSlider
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LinearProgressIndicator
import world.hachimi.app.ui.design.components.SubtleButton
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.util.formatSongDuration
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@Composable
fun MediaUploadSection(
    state: PublishUiState,
    actions: PublishUiActions,
    coverModifier: Modifier = Modifier,
    audioModifier: Modifier = Modifier,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        CoverUploadBlock(
            state = state,
            actions = actions,
            modifier = coverModifier.fillMaxWidth(),
        )
        HairlineDivider()
        AudioUploadBlock(
            state = state,
            actions = actions,
            modifier = audioModifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CoverUploadBlock(
    state: PublishUiState,
    actions: PublishUiActions,
    modifier: Modifier = Modifier,
) {
    val editing = state.editing
    val coverError = resolveFieldError(state.fieldErrors[PublishField.COVER])
    val coverRemaining = state.coverRemainingMinutes
    val hasVisualCover = state.coverImage != null || (editing && !state.coverImageUrl.isNullOrBlank())
    val hasDraftCover = !hasVisualCover && state.coverRestoredFromDraft && state.coverUploaded

    FormItem(
        modifier = modifier,
        header = { Text(stringResource(Res.string.publish_cover_label)) },
        required = true,
        error = coverError,
    ) {
        val showErrorBorder = coverError != null || state.coverDraftExpired
        val boxShape = RoundedCornerShape(12.dp)
        val coverBorderModifier = when {
            showErrorBorder -> Modifier.border(1.dp, MaterialTheme.colorScheme.error, boxShape)
            state.coverImageUploading -> Modifier.border(1.dp, HachimiTheme.colorScheme.primary, boxShape)
            !hasVisualCover && !hasDraftCover -> Modifier.border(
                0.5.dp,
                HachimiTheme.colorScheme.outline.copy(alpha = 0.7f),
                boxShape,
            )
            else -> Modifier
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .size(104.dp)
                    .then(coverBorderModifier)
                    .clip(boxShape)
                    .clickable(enabled = !state.coverImageUploading) { actions.onPickCover() },
                shape = boxShape,
                color = HachimiTheme.colorScheme.background.copy(alpha = 0.7f),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    when {
                        hasVisualCover -> {
                            AsyncImage(
                                model = state.coverImage ?: ImageRequest.Builder(LocalPlatformContext.current)
                                    .httpHeaders(CoilHeaders)
                                    .data(state.coverImageUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = stringResource(Res.string.song_cover_cd),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }

                        hasDraftCover -> {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = HachimiTheme.colorScheme.secondary,
                                    modifier = Modifier.size(24.dp),
                                )
                                Text(
                                    text = stringResource(Res.string.publish_draft_cover_restored_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        else -> {
                            Icon(
                                imageVector = if (state.coverDraftExpired) Icons.Default.Warning else Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                tint = if (state.coverDraftExpired) MaterialTheme.colorScheme.error else HachimiTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    if (state.coverImageUploading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.coverImageUploadProgress <= 0f || state.coverImageUploadProgress >= 1f) {
                                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.5.dp)
                            } else {
                                CircularProgressIndicator(
                                    progress = { state.coverImageUploadProgress },
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp,
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(Res.string.publish_cover_subtitle_8mb),
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                )
                if (hasDraftCover && coverRemaining != null) {
                    Text(
                        text = stringResource(Res.string.publish_draft_media_valid, coverRemaining),
                        style = MaterialTheme.typography.bodySmall,
                        color = HachimiTheme.colorScheme.secondary,
                    )
                }
                if (state.coverDraftExpired && coverError == null) {
                    Text(
                        text = stringResource(Res.string.publish_draft_cover_expired),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                SubtleButton(
                    onClick = { actions.onPickCover() },
                    enabled = !state.coverImageUploading,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        stringResource(
                            if (hasVisualCover || hasDraftCover) Res.string.publish_cover_change
                            else Res.string.publish_cover_choose
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioUploadBlock(
    state: PublishUiState,
    actions: PublishUiActions,
    modifier: Modifier = Modifier,
) {
    val editing = state.editing
    val audioError = resolveFieldError(state.fieldErrors[PublishField.AUDIO])
    val audioRemaining = state.audioRemainingMinutes
    val hasAudio = state.audioUploaded || (editing && !state.audioUrl.isNullOrBlank())

    FormItem(
        modifier = modifier,
        header = { Text(stringResource(Res.string.publish_audio_label)) },
        required = true,
        subtitle = { Text(stringResource(Res.string.publish_audio_subtitle)) },
        error = audioError,
    ) {
        AnimatedContent(
            targetState = Triple(state.audioUploading, hasAudio, state.audioDraftExpired),
            transitionSpec = { materialFadeThrough() },
        ) { (uploading, uploaded, expired) ->
            when {
                uploading -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.publish_audio_uploading_wait),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "${(state.audioUploadProgress * 100).roundToInt().coerceIn(0, 100)}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = HachimiTheme.colorScheme.primary,
                            )
                        }
                        if (state.audioUploadProgress <= 0f || state.audioUploadProgress >= 1f) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = HachimiTheme.colorScheme.primary,
                            )
                        } else {
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { state.audioUploadProgress },
                                modifier = Modifier.fillMaxWidth(),
                                color = HachimiTheme.colorScheme.primary,
                                trackColor = HachimiTheme.colorScheme.outline,
                            )
                        }
                    }
                }

                uploaded -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.LibraryMusic,
                                contentDescription = null,
                                tint = HachimiTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = state.audioFileName.ifBlank {
                                        if (editing) stringResource(Res.string.publish_audio_remote_badge) else ""
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val metaParts = buildList {
                                    if (state.audioDurationSecs > 0) {
                                        add(formatSongDuration(state.audioDurationSecs.seconds))
                                    } else if (editing) {
                                        add(stringResource(Res.string.publish_audio_remote_badge))
                                    }
                                    if (state.audioRestoredFromDraft && audioRemaining != null) {
                                        add(stringResource(Res.string.publish_draft_media_valid, audioRemaining))
                                    }
                                }
                                if (metaParts.isNotEmpty()) {
                                    Text(
                                        text = metaParts.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HachimiTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = { actions.onPickAudio() },
                                    enabled = !state.audioUploading,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(stringResource(Res.string.publish_audio_change))
                                }
                                if (editing && !state.audioUrl.isNullOrBlank()) {
                                    TextButton(
                                        onClick = { actions.onDownloadAudio() },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(stringResource(Res.string.publish_audio_download))
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = state.canPreviewAudio,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            val durationMs = state.audioPreviewDurationMs
                            val positionMs = state.audioPreviewPositionMs
                            val progress = if (durationMs > 0L) {
                                (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HachimiTheme.colorScheme.background.copy(alpha = 0.65f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(HachimiTheme.colorScheme.primaryContainer)
                                        .clickable { actions.onToggleAudioPreview() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (state.isAudioPreviewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = stringResource(
                                            if (state.isAudioPreviewPlaying) Res.string.publish_audio_preview_pause
                                            else Res.string.publish_audio_preview_play
                                        ),
                                        tint = HachimiTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                HachimiSlider(
                                    modifier = Modifier.weight(1f).height(24.dp),
                                    progress = { progress },
                                    onProgressChange = { actions.onSeekAudioPreview(it) },
                                    barColor = HachimiTheme.colorScheme.primary,
                                    thickness = 3.dp,
                                )

                                Text(
                                    text = "${formatSongDuration(positionMs.milliseconds)} / ${formatSongDuration(durationMs.milliseconds)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (!state.canPreviewAudio && state.audioRestoredFromDraft) {
                            Text(
                                text = stringResource(Res.string.publish_draft_audio_no_local_preview),
                                style = MaterialTheme.typography.bodySmall,
                                color = HachimiTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (expired) {
                            Text(
                                text = stringResource(Res.string.publish_draft_audio_expired),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        SubtleButton(
                            onClick = { actions.onPickAudio() },
                            enabled = !state.audioUploading,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(Res.string.publish_audio_choose))
                        }
                    }
                }
            }
        }
    }
}
