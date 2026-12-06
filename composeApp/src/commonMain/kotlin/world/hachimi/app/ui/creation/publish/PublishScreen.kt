package world.hachimi.app.ui.creation.publish

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_add
import hachimiworld.composeapp.generated.resources.common_add_cd
import hachimiworld.composeapp.generated.resources.common_cancel
import hachimiworld.composeapp.generated.resources.common_ok
import hachimiworld.composeapp.generated.resources.common_remove_cd
import hachimiworld.composeapp.generated.resources.platform_bilibili
import hachimiworld.composeapp.generated.resources.platform_douyin
import hachimiworld.composeapp.generated.resources.platform_youtube
import hachimiworld.composeapp.generated.resources.publish_add_link_title
import hachimiworld.composeapp.generated.resources.publish_creation_type_label
import hachimiworld.composeapp.generated.resources.publish_creation_type_subtitle
import hachimiworld.composeapp.generated.resources.publish_description_header
import hachimiworld.composeapp.generated.resources.publish_description_placeholder
import hachimiworld.composeapp.generated.resources.publish_description_subtitle
import hachimiworld.composeapp.generated.resources.publish_draft_autosaved
import hachimiworld.composeapp.generated.resources.publish_draft_discard
import hachimiworld.composeapp.generated.resources.publish_draft_found_desc
import hachimiworld.composeapp.generated.resources.publish_draft_found_title
import hachimiworld.composeapp.generated.resources.publish_draft_reset
import hachimiworld.composeapp.generated.resources.publish_draft_restore
import hachimiworld.composeapp.generated.resources.publish_explicit_label
import hachimiworld.composeapp.generated.resources.publish_explicit_no
import hachimiworld.composeapp.generated.resources.publish_explicit_subtitle
import hachimiworld.composeapp.generated.resources.publish_explicit_yes
import hachimiworld.composeapp.generated.resources.publish_jmid_label
import hachimiworld.composeapp.generated.resources.publish_jmid_set_prefix
import hachimiworld.composeapp.generated.resources.publish_link_bv_placeholder
import hachimiworld.composeapp.generated.resources.publish_link_choose_platform
import hachimiworld.composeapp.generated.resources.publish_link_https_required
import hachimiworld.composeapp.generated.resources.publish_link_invalid_bv
import hachimiworld.composeapp.generated.resources.publish_link_invalid_sm
import hachimiworld.composeapp.generated.resources.publish_link_platform_required
import hachimiworld.composeapp.generated.resources.publish_link_sm_placeholder
import hachimiworld.composeapp.generated.resources.publish_link_url_placeholder
import hachimiworld.composeapp.generated.resources.publish_links_subtitle
import hachimiworld.composeapp.generated.resources.publish_lyrics_import
import hachimiworld.composeapp.generated.resources.publish_lyrics_tool
import hachimiworld.composeapp.generated.resources.publish_modify_comment_supporting
import hachimiworld.composeapp.generated.resources.publish_notice
import hachimiworld.composeapp.generated.resources.publish_notice_collapse
import hachimiworld.composeapp.generated.resources.publish_notice_expand
import hachimiworld.composeapp.generated.resources.publish_notice_title
import hachimiworld.composeapp.generated.resources.publish_screen_title_create
import hachimiworld.composeapp.generated.resources.publish_screen_title_edit
import hachimiworld.composeapp.generated.resources.publish_section_basic
import hachimiworld.composeapp.generated.resources.publish_section_creation
import hachimiworld.composeapp.generated.resources.publish_section_links
import hachimiworld.composeapp.generated.resources.publish_section_lyrics
import hachimiworld.composeapp.generated.resources.publish_section_media
import hachimiworld.composeapp.generated.resources.publish_section_modify_note
import hachimiworld.composeapp.generated.resources.publish_section_rating
import hachimiworld.composeapp.generated.resources.publish_submit_create
import hachimiworld.composeapp.generated.resources.publish_submit_edit
import hachimiworld.composeapp.generated.resources.publish_subtitle_header
import hachimiworld.composeapp.generated.resources.publish_subtitle_placeholder
import hachimiworld.composeapp.generated.resources.publish_subtitle_subtitle
import hachimiworld.composeapp.generated.resources.publish_success_text_create
import hachimiworld.composeapp.generated.resources.publish_success_text_edit
import hachimiworld.composeapp.generated.resources.publish_reset_confirm_action
import hachimiworld.composeapp.generated.resources.publish_reset_confirm_text
import hachimiworld.composeapp.generated.resources.publish_reset_confirm_title
import hachimiworld.composeapp.generated.resources.publish_success_title_create
import hachimiworld.composeapp.generated.resources.publish_success_title_edit
import hachimiworld.composeapp.generated.resources.publish_tags_header
import hachimiworld.composeapp.generated.resources.publish_tags_subtitle
import hachimiworld.composeapp.generated.resources.publish_title_label
import hachimiworld.composeapp.generated.resources.publish_title_placeholder
import hachimiworld.composeapp.generated.resources.publish_title_subtitle
import hachimiworld.composeapp.generated.resources.review_creation_type_derivation
import hachimiworld.composeapp.generated.resources.review_creation_type_derivation_of_derivation
import hachimiworld.composeapp.generated.resources.review_creation_type_original
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.api.module.UserModule
import world.hachimi.app.getPlatform
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.model.PublishDraft
import world.hachimi.app.model.PublishField
import world.hachimi.app.model.PublishFieldError
import world.hachimi.app.model.PublishViewModel
import world.hachimi.app.model.PublishViewModel.CrewItem
import world.hachimi.app.model.PublishViewModel.Type
import world.hachimi.app.model.UserInfo
import world.hachimi.app.model.analyzeLyrics
import world.hachimi.app.nav.HandleNavigationRequests
import world.hachimi.app.nav.LocalNavigator
import world.hachimi.app.ui.LocalWindowSize
import world.hachimi.app.ui.component.LoadingPage
import world.hachimi.app.ui.component.ReloadPage
import world.hachimi.app.ui.component.ScreenScaffold
import world.hachimi.app.ui.component.TitleStyle
import world.hachimi.app.ui.creation.publish.components.AddStaffDialog
import world.hachimi.app.ui.creation.publish.components.AddStaffDialogBody
import world.hachimi.app.ui.creation.publish.components.DeriveWorkSection
import world.hachimi.app.ui.creation.publish.components.FormItem
import world.hachimi.app.ui.creation.publish.components.HairlineDivider
import world.hachimi.app.ui.creation.publish.components.InitJmidDialog
import world.hachimi.app.ui.creation.publish.components.InlineFieldError
import world.hachimi.app.ui.creation.publish.components.JmidTextField
import world.hachimi.app.ui.creation.publish.components.LyricsSection
import world.hachimi.app.ui.creation.publish.components.MediaUploadSection
import world.hachimi.app.ui.creation.publish.components.OriginWorkSection
import world.hachimi.app.ui.creation.publish.components.PrefixInactiveDialog
import world.hachimi.app.ui.creation.publish.components.SectionCard
import world.hachimi.app.ui.creation.publish.components.StaffSectionCard
import world.hachimi.app.ui.creation.publish.components.TagEdit
import world.hachimi.app.ui.creation.publish.components.resolveFieldError
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AccentButton
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.RadioButton
import world.hachimi.app.ui.design.components.Select
import world.hachimi.app.ui.design.components.SubtleButton
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.ListTailSpacer
import world.hachimi.app.ui.util.WindowSize
import world.hachimi.app.ui.util.fillMaxWidthIn
import world.hachimi.app.ui.util.loadStateTransition
import world.hachimi.app.util.HMS
import world.hachimi.app.util.formatTime
import world.hachimi.app.util.singleLined
import kotlin.time.Instant

@Composable
fun PublishScreen(
    songId: Long?,
    reviewId: Long? = null,
    vm: PublishViewModel = koinViewModel(),
) {
    val navigator = LocalNavigator.current

    DisposableEffect(vm, songId, reviewId) {
        vm.mounted(songId, reviewId)
        onDispose { vm.dispose() }
    }
    HandleNavigationRequests(vm.navigationRequests, navigator)

    val state = vm.toUiState()
    val actions = rememberPublishUiActions(
        vm = vm,
        onDownloadAudio = { url -> getPlatform().openUrl(url) },
    )

    val screenTitle = when (vm.initializeStatus) {
        InitializeStatus.LOADED -> if (state.type == Type.CREATE) Res.string.publish_screen_title_create else Res.string.publish_screen_title_edit
        else -> Res.string.publish_screen_title_create
    }.let { stringResource(it) }

    ScreenScaffold(
        titleStyle = TitleStyle.Compact,
        title = { Text(screenTitle, maxLines = 1) },
        showBack = true,
        onBack = navigator::back
    ) {
        AnimatedContent(
            targetState = vm.initializeStatus,
            transitionSpec = { loadStateTransition() },
            modifier = Modifier.fillMaxSize(),
        ) { status ->
            when (status) {
                InitializeStatus.INIT -> LoadingPage()
                InitializeStatus.FAILED -> ReloadPage(onReloadClick = { vm.retry() })
                InitializeStatus.LOADED -> {
                    PublishFormContent(
                        state = state,
                        actions = actions,
                        scrollToField = vm.scrollToField,
                    )
                    PublishDialogs(state = state, actions = actions)
                }
            }
        }
    }

    if (vm.showPrefixInactiveDialog) {
        PrefixInactiveDialog(
            onExit = {
                vm.showPrefixInactiveDialog = false
                navigator.back()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PublishFormContent(
    state: PublishUiState,
    actions: PublishUiActions,
    scrollToField: Flow<PublishField> = emptyFlow(),
) {
    val editing = state.editing
    val isWide = LocalWindowSize.current.width >= WindowSize.COMPACT
    val fieldRequesters = remember { PublishField.entries.associateWith { BringIntoViewRequester() } }
    var noticeExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(scrollToField) {
        scrollToField.collect { field ->
            fieldRequesters[field]?.bringIntoView()
        }
    }

    fun Modifier.fieldAnchor(field: PublishField): Modifier {
        val requester = fieldRequesters[field] ?: return this
        return this.bringIntoViewRequester(requester)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidthIn(maxWidth = 760.dp)
                .padding(AdaptiveScreenMargin),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Draft restore strip (CREATE only)
            val pendingDraft = state.pendingDraft
            AnimatedVisibility(
                visible = !editing && pendingDraft != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                if (pendingDraft != null) {
                    DraftRestoreBanner(
                        savedAtEpochMs = pendingDraft.savedAtEpochMs,
                        isWide = isWide,
                        onRestore = actions.onRestoreDraft,
                        onDiscard = actions.onDiscardDraft,
                    )
                }
            }

            // Quiet inline notice toggle (CREATE only, collapsed by default)
            if (!editing) {
                PublishNoticeRow(
                    expanded = noticeExpanded,
                    onToggle = { noticeExpanded = !noticeExpanded },
                )
            }

            // 1. Media: Cover & Audio
            SectionCard(title = stringResource(Res.string.publish_section_media)) {
                MediaUploadSection(
                    state = state,
                    actions = actions,
                    coverModifier = Modifier.fieldAnchor(PublishField.COVER),
                    audioModifier = Modifier.fieldAnchor(PublishField.AUDIO),
                )
            }

            // 2. Basic info: JMID, Title, Subtitle, Tags, Description
            SectionCard(title = stringResource(Res.string.publish_section_basic)) {
                if (!editing) {
                    FormItem(
                        modifier = Modifier.fieldAnchor(PublishField.JMID),
                        header = { Text(stringResource(Res.string.publish_jmid_label)) },
                        required = true,
                        error = resolveFieldError(state.fieldErrors[PublishField.JMID]),
                    ) {
                        val prefix = state.jmidPrefix
                        if (prefix == null) {
                            SubtleButton(onClick = actions.onShowInitJmidDialog) {
                                Text(stringResource(Res.string.publish_jmid_set_prefix))
                            }
                        } else {
                            JmidTextField(
                                jmidNumber = state.jmidNumber,
                                jmidPrefix = prefix,
                                valid = state.jmidValid,
                                supportText = state.jmidSupportText,
                                onNumberChange = actions.onJmidNumberChange,
                            )
                        }
                    }
                }

                FormItem(
                    modifier = Modifier.fieldAnchor(PublishField.TITLE),
                    header = { Text(stringResource(Res.string.publish_title_label)) },
                    required = true,
                    subtitle = { Text(stringResource(Res.string.publish_title_subtitle)) },
                    error = resolveFieldError(state.fieldErrors[PublishField.TITLE]),
                ) {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.title,
                        onValueChange = actions.onTitleChange,
                        placeholder = { Text(stringResource(Res.string.publish_title_placeholder)) },
                        singleLine = true,
                    )
                }

                FormItem(
                    modifier = Modifier.fieldAnchor(PublishField.SUBTITLE),
                    header = { Text(stringResource(Res.string.publish_subtitle_header)) },
                    required = false,
                    headerEnd = if (state.subtitle.isNotEmpty()) {
                        {
                            Text(
                                text = "${state.subtitle.length}/32",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.subtitle.length > 32) MaterialTheme.colorScheme.error else HachimiTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else null,
                    subtitle = { Text(stringResource(Res.string.publish_subtitle_subtitle)) },
                    error = resolveFieldError(state.fieldErrors[PublishField.SUBTITLE]),
                ) {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.subtitle,
                        onValueChange = actions.onSubtitleChange,
                        placeholder = { Text(stringResource(Res.string.publish_subtitle_placeholder)) },
                        singleLine = true,
                    )
                }

                FormItem(
                    header = { Text(stringResource(Res.string.publish_tags_header)) },
                    required = false,
                    subtitle = { Text(stringResource(Res.string.publish_tags_subtitle)) },
                ) {
                    TagEdit(
                        tags = state.tags,
                        tagInput = state.tagInput,
                        tagSearching = state.tagSearching,
                        tagCandidates = state.tagCandidates,
                        tagCreating = state.tagCreating,
                        onTagInputChange = actions.onTagInputChange,
                        onAddTag = actions.onAddTag,
                        onSelectTag = actions.onSelectTag,
                        onRemoveTag = actions.onRemoveTag,
                    )
                }

                FormItem(
                    modifier = Modifier.fieldAnchor(PublishField.DESCRIPTION),
                    header = { Text(stringResource(Res.string.publish_description_header)) },
                    required = false,
                    headerEnd = if (state.description.isNotEmpty()) {
                        {
                            Text(
                                text = "${state.description.length}/500",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.description.length > 500) MaterialTheme.colorScheme.error else HachimiTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else null,
                    subtitle = { Text(stringResource(Res.string.publish_description_subtitle)) },
                    error = resolveFieldError(state.fieldErrors[PublishField.DESCRIPTION]),
                ) {
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.description,
                        onValueChange = actions.onDescriptionChange,
                        placeholder = { Text(stringResource(Res.string.publish_description_placeholder)) },
                        minLines = 3,
                        maxLines = 6,
                    )
                }
            }

            // 3. Lyrics
            SectionCard(
                title = stringResource(Res.string.publish_section_lyrics),
                optional = true,
                headerAction = {
                    TextButton(
                        onClick = actions.onImportLyrics,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(Res.string.publish_lyrics_import))
                    }
                    TextButton(
                        onClick = { getPlatform().openUrl("https://lrc-maker.github.io/") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(Res.string.publish_lyrics_tool))
                    }
                },
            ) {
                LyricsSection(
                    lyrics = state.lyrics,
                    analysis = state.lyricsAnalysis,
                    onLyricsChange = actions.onLyricsChange,
                    onClearLyrics = actions.onClearLyrics,
                )
            }

            // 4. Creation Type & Origins
            SectionCard(title = stringResource(Res.string.publish_section_creation)) {
                FormItem(
                    header = { Text(stringResource(Res.string.publish_creation_type_label)) },
                    required = true,
                    subtitle = { Text(stringResource(Res.string.publish_creation_type_subtitle)) },
                ) {
                    val options = listOf(
                        0 to stringResource(Res.string.review_creation_type_original),
                        1 to stringResource(Res.string.review_creation_type_derivation),
                        2 to stringResource(Res.string.review_creation_type_derivation_of_derivation),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        options.forEach { (typeValue, label) ->
                            RadioButton(
                                selected = state.creationType == typeValue,
                                onClick = { actions.onCreationTypeChange(typeValue) },
                            ) {
                                Text(label)
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = state.creationType > 0,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    OriginWorkSection(
                        state = state,
                        actions = actions,
                        originTitleModifier = Modifier.fieldAnchor(PublishField.ORIGIN_TITLE),
                        originLinkModifier = Modifier.fieldAnchor(PublishField.ORIGIN_LINK),
                    )
                }

                AnimatedVisibility(
                    visible = state.creationType > 1,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    DeriveWorkSection(
                        state = state,
                        actions = actions,
                        deriveWorkModifier = Modifier.fieldAnchor(PublishField.DERIVE_WORK),
                        deriveLinkModifier = Modifier.fieldAnchor(PublishField.DERIVE_LINK),
                    )
                }
            }

            // 5. Production Crew (Staff)
            StaffSectionCard(
                staffs = state.staffs,
                currentUserInfo = state.currentUserInfo,
                onOpenAddStaff = actions.onOpenAddStaff,
                onRemoveStaff = actions.onRemoveStaff,
            )

            // 6. External Links
            SectionCard(
                title = stringResource(Res.string.publish_section_links),
                optional = true,
                headerAction = {
                    TextButton(
                        onClick = actions.onOpenAddLinkDialog,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.common_add_cd), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(Res.string.common_add))
                    }
                },
            ) {
                Text(
                    text = stringResource(Res.string.publish_links_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                )

                if (state.externalLinks.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        state.externalLinks.fastForEachIndexed { index, item ->
                            if (index > 0) HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = translatePlatformLabel(item.platform),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HachimiTheme.colorScheme.onSurface,
                                    modifier = Modifier.widthIn(min = 64.dp),
                                )
                                Text(
                                    modifier = Modifier.weight(1f),
                                    text = item.url,
                                    maxLines = 1,
                                    overflow = TextOverflow.MiddleEllipsis,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                                )
                                HachimiIconButton(onClick = { actions.onRemoveExternalLink(index) }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = stringResource(Res.string.common_remove_cd),
                                        tint = HachimiTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Explicit Content Rating
            SectionCard(
                title = stringResource(Res.string.publish_section_rating),
                modifier = Modifier.fieldAnchor(PublishField.EXPLICIT),
            ) {
                FormItem(
                    header = { Text(stringResource(Res.string.publish_explicit_label)) },
                    required = true,
                    subtitle = { Text(stringResource(Res.string.publish_explicit_subtitle)) },
                    error = resolveFieldError(state.fieldErrors[PublishField.EXPLICIT]),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = state.explicit == false,
                            onClick = { actions.onExplicitChange(false) },
                        ) {
                            Text(stringResource(Res.string.publish_explicit_no))
                        }
                        RadioButton(
                            selected = state.explicit == true,
                            onClick = { actions.onExplicitChange(true) },
                        ) {
                            Text(stringResource(Res.string.publish_explicit_yes))
                        }
                    }
                }
            }

            // 8. Modify Comment (EDIT / REVIEW_EDIT)
            if (editing) {
                SectionCard(title = stringResource(Res.string.publish_section_modify_note)) {
                    Text(
                        text = stringResource(Res.string.publish_modify_comment_supporting),
                        style = MaterialTheme.typography.bodySmall,
                        color = HachimiTheme.colorScheme.onSurfaceVariant,
                    )
                    TextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = state.comment,
                        onValueChange = actions.onCommentChange,
                        minLines = 3,
                    )
                }
            }

            // Submit & Draft Status Footer
            SubmitFooterBar(
                state = state,
                actions = actions,
                isWide = isWide,
            )

            // Reserve space for MiniPlayer + system navigation bars
            ListTailSpacer()
        }
    }
}

@Composable
internal fun PublishDialogs(
    state: PublishUiState,
    actions: PublishUiActions,
) {
    if (state.showSuccessDialog) {
        AlertDialog(
            onDismissRequest = actions.onCloseSuccessDialog,
            title = {
                Text(
                    stringResource(
                        if (state.type == Type.CREATE) Res.string.publish_success_title_create
                        else Res.string.publish_success_title_edit
                    )
                )
            },
            text = {
                Text(
                    if (state.type == Type.CREATE) {
                        stringResource(Res.string.publish_success_text_create, state.publishedSongId.toString())
                    } else {
                        stringResource(Res.string.publish_success_text_edit)
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = actions.onCloseSuccessDialog) {
                    Text(stringResource(Res.string.common_ok))
                }
            }
        )
    }

    if (state.showResetConfirm) {
        AlertDialog(
            onDismissRequest = actions.onCancelReset,
            title = { Text(stringResource(Res.string.publish_reset_confirm_title)) },
            text = { Text(stringResource(Res.string.publish_reset_confirm_text)) },
            confirmButton = {
                TextButton(onClick = actions.onConfirmReset) {
                    Text(stringResource(Res.string.publish_reset_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = actions.onCancelReset) {
                    Text(stringResource(Res.string.common_cancel))
                }
            },
        )
    }

    AddStaffDialog(state = state.staffDialog, actions = actions)

    if (state.showAddExternalLinkDialog) {
        AddExternalLinkDialog(
            onDismissRequest = actions.onCloseAddLinkDialog,
            onAddLink = { platform, link ->
                actions.onAddExternalLink(platform, link)
                actions.onCloseAddLinkDialog()
            },
        )
    }

    if (state.showInitJmidDialog) {
        InitJmidDialog(
            onDismissRequest = actions.onCancelInitJmid,
            value = state.initJmidInput,
            onValueChange = actions.onInitJmidInputChange,
            valid = state.initJmidValid,
            supportText = state.initJmidSupportText,
            onConfirm = actions.onConfirmInitJmid,
        )
    }
}

@Composable
private fun DraftRestoreBanner(
    savedAtEpochMs: Long,
    isWide: Boolean,
    onRestore: () -> Unit,
    onDiscard: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val timeText = formatTime(
        instant = Instant.fromEpochMilliseconds(savedAtEpochMs),
        distance = true,
        precise = false,
        fullFormat = LocalDateTime.Formats.HMS,
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = HachimiTheme.colorScheme.surface,
    ) {
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    tint = HachimiTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.publish_draft_found_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = HachimiTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.publish_draft_found_desc, timeText),
                        style = MaterialTheme.typography.bodySmall,
                        color = HachimiTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDiscard,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(Res.string.publish_draft_discard))
                    }
                    SubtleButton(
                        onClick = onRestore,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(Res.string.publish_draft_restore))
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = null,
                        tint = HachimiTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp).size(20.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.publish_draft_found_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = HachimiTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.publish_draft_found_desc, timeText),
                            style = MaterialTheme.typography.bodySmall,
                            color = HachimiTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDiscard,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(Res.string.publish_draft_discard))
                    }
                    SubtleButton(
                        onClick = onRestore,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(Res.string.publish_draft_restore))
                    }
                }
            }
        }
    }
}

@Composable
private fun PublishNoticeRow(
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onToggle)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = HachimiTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(Res.string.publish_notice_title),
                style = MaterialTheme.typography.bodySmall,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(if (expanded) Res.string.publish_notice_collapse else Res.string.publish_notice_expand),
                style = MaterialTheme.typography.labelMedium,
                color = HachimiTheme.colorScheme.primary,
            )
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = HachimiTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = HachimiTheme.colorScheme.surface,
            ) {
                Text(
                    text = stringResource(Res.string.publish_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubmitFooterBar(
    state: PublishUiState,
    actions: PublishUiActions,
    isWide: Boolean,
) {
    val editing = state.editing
    val savedEpoch = state.lastDraftSavedAtEpochMs
    val savedTimeLabel = savedEpoch?.let {
        formatTime(
            instant = Instant.fromEpochMilliseconds(it),
            distance = false,
            fullFormat = LocalDateTime.Formats.HMS,
        )
    }

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!editing && savedTimeLabel != null) {
                    Text(
                        text = stringResource(Res.string.publish_draft_autosaved, savedTimeLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = HachimiTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!editing && state.hasAnyFormContent) {
                    TextButton(
                        onClick = actions.onResetForm,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(stringResource(Res.string.publish_draft_reset))
                    }
                }
            }

            AccentButton(
                onClick = actions.onSubmit,
                enabled = !state.isOperating,
            ) {
                if (state.isOperating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = HachimiTheme.colorScheme.onSurfaceReverse,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    stringResource(
                        if (state.type == Type.CREATE) Res.string.publish_submit_create
                        else Res.string.publish_submit_edit
                    )
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!editing && (savedTimeLabel != null || state.hasAnyFormContent)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (savedTimeLabel != null) {
                        Text(
                            text = stringResource(Res.string.publish_draft_autosaved, savedTimeLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = HachimiTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.hasAnyFormContent) {
                        TextButton(
                            onClick = actions.onResetForm,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(stringResource(Res.string.publish_draft_reset))
                        }
                    }
                }
            }
            AccentButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = actions.onSubmit,
                enabled = !state.isOperating,
            ) {
                if (state.isOperating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = HachimiTheme.colorScheme.onSurfaceReverse,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    stringResource(
                        if (state.type == Type.CREATE) Res.string.publish_submit_create
                        else Res.string.publish_submit_edit
                    )
                )
            }
        }
    }
}

private val presetPlatforms = listOf("bilibili", "niconico", "youtube", "douyin")

@Composable
private fun AddExternalLinkDialog(
    onDismissRequest: () -> Unit,
    onAddLink: (platform: String, url: String) -> Unit,
) {
    var platform by remember { mutableStateOf<String?>(null) }
    var value by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<StringResource?>(null) }

    AlertDialog(
        modifier = Modifier.fillMaxWidth().widthIn(min = 300.dp, max = 400.dp),
        onDismissRequest = onDismissRequest,
        title = {
            Text(stringResource(Res.string.publish_add_link_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Select(
                    value = platform,
                    onValueChange = {
                        platform = it
                        error = null
                    },
                    options = presetPlatforms,
                ) {
                    Text(it?.let { translatePlatformLabel(it) } ?: stringResource(Res.string.publish_link_choose_platform))
                }

                val placeholderRes = when (platform) {
                    "bilibili" -> Res.string.publish_link_bv_placeholder
                    "niconico" -> Res.string.publish_link_sm_placeholder
                    else -> Res.string.publish_link_url_placeholder
                }
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = value,
                    onValueChange = {
                        value = it.singleLined()
                        error = null
                    },
                    placeholder = { Text(stringResource(placeholderRes)) },
                    singleLine = true,
                )
                InlineFieldError(error?.let { stringResource(it) })
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val selectedPlatform = platform
                    var link = value.trim()

                    if (selectedPlatform == null) {
                        error = Res.string.publish_link_platform_required
                        return@TextButton
                    }

                    when (selectedPlatform) {
                        "bilibili" -> {
                            if (link.matches("""BV[1-9A-HJ-NP-Za-km-z]{10}""".toRegex())) {
                                link = "https://www.bilibili.com/video/$link"
                            } else {
                                error = Res.string.publish_link_invalid_bv
                                return@TextButton
                            }
                        }

                        "niconico" -> {
                            if (link.matches("""sm\d+""".toRegex())) {
                                link = "https://www.nicovideo.jp/watch/$link"
                            } else {
                                error = Res.string.publish_link_invalid_sm
                                return@TextButton
                            }
                        }

                        else -> {
                            if (!link.startsWith("https://")) {
                                error = Res.string.publish_link_https_required
                                return@TextButton
                            }
                        }
                    }

                    onAddLink(selectedPlatform, link)
                },
            ) {
                Text(stringResource(Res.string.common_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(Res.string.common_cancel))
            }
        }
    )
}

@Stable
@Composable
fun translatePlatformLabel(label: String): String = when (label) {
    "bilibili" -> stringResource(Res.string.platform_bilibili)
    "douyin" -> stringResource(Res.string.platform_douyin)
    "youtube" -> stringResource(Res.string.platform_youtube)
    "niconico" -> "niconico"
    else -> label
}

@Composable
internal fun PublishPreviewScaffold(
    state: PublishUiState,
    windowSize: DpSize,
    darkTheme: Boolean = false,
) {
    PreviewTheme(darkTheme = darkTheme, background = true) {
        CompositionLocalProvider(LocalWindowSize provides windowSize) {
            ScreenScaffold(
                titleStyle = TitleStyle.Compact,
                title = {
                    Text(
                        text = stringResource(
                            if (state.type == Type.CREATE) Res.string.publish_screen_title_create
                            else Res.string.publish_screen_title_edit
                        ),
                        maxLines = 1,
                    )
                },
                showBack = true,
                onBack = {},
            ) {
                PublishFormContent(
                    state = state,
                    actions = PublishUiActions(),
                    scrollToField = emptyFlow(),
                )
            }
        }
    }
}

internal object PublishPreviewSamples {
    private val sampleUser = UserInfo(
        uid = 10001L,
        name = "东海帝皇制作组",
        avatarUrl = null,
    )

    private val sampleLyrics = "[00:12.30]在风起的时候听见熟悉旋律\n[00:18.50]把此刻的心跳写进节拍里"

    fun emptyCreate(): PublishUiState = PublishUiState(
        type = Type.CREATE,
        jmidPrefix = "HACH",
        jmidNumber = "0042",
        jmidValid = true,
        jmidSupportText = null,
        creationType = 1,
        currentUserInfo = sampleUser,
    )

    fun filledTertiary(): PublishUiState = PublishUiState(
        type = Type.CREATE,
        title = "哈基米世界狂想曲 (Remix)",
        subtitle = "2026 春季赛参赛版本",
        jmidPrefix = "HACH",
        jmidNumber = "0128",
        jmidValid = true,
        jmidSupportText = "编号可用",
        tags = listOf(
            SongModule.TagItem(1L, "电音", null),
            SongModule.TagItem(2L, "鬼畜调教", null),
            SongModule.TagItem(3L, "Vocaloid", null),
        ),
        description = "在原作的基础上重构了副歌和声与 Drum & Bass 节奏段，欢迎试听与二创。",
        lyrics = sampleLyrics,
        lyricsAnalysis = analyzeLyrics(sampleLyrics),
        creationType = 2,
        originTitle = "原曲示例标题 · Original Theme",
        originArtist = "Original Composer",
        originLink = "https://www.bilibili.com/video/BV1xx411c7mD",
        originWorkId = 1L,
        originWork = OriginModule.WorkBrief(
            id = 1L,
            displayTitle = "原曲示例标题 · Original Theme",
            canonicalTitle = "Original Theme",
            releaseYear = 2014,
            referenceUrl = "https://www.bilibili.com/video/BV1xx411c7mD",
            artists = listOf(
                OriginModule.ArtistBrief(
                    id = 11L,
                    displayName = "Original Composer",
                    canonicalName = "Original Composer",
                    avatarUrl = null,
                    status = 1,
                    songCount = 8,
                )
            ),
            status = 1,
            songCount = 27,
        ),
        originAutoFilledHint = "前作二创示例 · Remix v1",
        deriveId = "JM-DEMO-0088",
        selectedDeriveSong = PublishViewModel.DeriveSongPreview(
            displayId = "JM-DEMO-0088",
            title = "前作二创示例 · Remix v1",
            uploaderName = "特雷森音研部",
            coverUrl = "",
            durationSeconds = 214,
        ),
        audioFileName = "hachimi_rhapsody_master_48k.flac",
        audioDurationSecs = 228,
        audioUploaded = true,
        canPreviewAudio = true,
        isAudioPreviewPlaying = false,
        audioPreviewPositionMs = 64_000L,
        audioPreviewDurationMs = 228_000L,
        staffs = listOf(
            CrewItem(role = "调音", uid = 10001L, name = "东海帝皇制作组"),
            CrewItem(role = "混音", uid = 10042L, name = "曼波音频工坊"),
            CrewItem(role = "曲绘", uid = null, name = "特邀画师 A"),
        ),
        externalLinks = listOf(
            SongModule.ExternalLink(platform = "bilibili", url = "https://www.bilibili.com/video/BV1ab4y1c7XY"),
            SongModule.ExternalLink(platform = "youtube", url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
        ),
        explicit = false,
        currentUserInfo = sampleUser,
        pendingDraft = PublishDraft(
            ownerUid = sampleUser.uid,
            savedAtEpochMs = 1_764_000_000_000L,
            title = "上次未完成的草稿",
        ),
        lastDraftSavedAtEpochMs = 1_764_000_000_000L,
        hasAnyFormContent = true,
    )

    fun addStaffDialog(): AddStaffDialogState = AddStaffDialogState(
        visible = true,
        internal = true,
        role = "PV",
        searchQuery = "曼波",
        searching = false,
        searchAttempted = true,
        candidates = listOf(
            UserModule.PublicUserProfile(
                uid = 10042L,
                username = "曼波音频工坊",
                avatarUrl = null,
                bio = null,
                gender = null,
                isBanned = false,
                connectedAccounts = emptyList(),
            ),
            UserModule.PublicUserProfile(
                uid = 10088L,
                username = "曼波小分队",
                avatarUrl = null,
                bio = null,
                gender = null,
                isBanned = false,
                connectedAccounts = emptyList(),
            ),
        ),
        selectedUser = null,
        error = PublishFieldError.Message("请选择一个站内用户"),
        currentUser = sampleUser,
    )
}

@Preview(widthDp = 1200, heightDp = 1800, name = "Publish · Desktop Light")
@Composable
private fun PreviewPublishDesktopLight() {
    PublishPreviewScaffold(
        state = PublishPreviewSamples.emptyCreate(),
        windowSize = DpSize(1200.dp, 800.dp),
        darkTheme = false,
    )
}

@Preview(widthDp = 1200, heightDp = 2900, name = "Publish · Desktop Filled")
@Composable
private fun PreviewPublishDesktopFilled() {
    PublishPreviewScaffold(
        state = PublishPreviewSamples.filledTertiary(),
        windowSize = DpSize(1200.dp, 800.dp),
        darkTheme = false,
    )
}

@Preview(widthDp = 1200, heightDp = 2900, name = "Publish · Desktop Dark")
@Composable
private fun PreviewPublishDesktopDark() {
    PublishPreviewScaffold(
        state = PublishPreviewSamples.filledTertiary(),
        windowSize = DpSize(1200.dp, 800.dp),
        darkTheme = true,
    )
}

@Preview(widthDp = 390, heightDp = 2200, name = "Publish · Mobile Light")
@Composable
private fun PreviewPublishMobileLight() {
    PublishPreviewScaffold(
        state = PublishPreviewSamples.emptyCreate(),
        windowSize = DpSize(390.dp, 800.dp),
        darkTheme = false,
    )
}

@Preview(widthDp = 480, heightDp = 640, name = "Publish · Add Staff Dialog")
@Composable
private fun PreviewAddStaffDialog() {
    PreviewTheme(darkTheme = false, background = true) {
        Surface(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = HachimiTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AddStaffDialogBody(
                    state = PublishPreviewSamples.addStaffDialog(),
                    actions = PublishUiActions(),
                )
            }
        }
    }
}
