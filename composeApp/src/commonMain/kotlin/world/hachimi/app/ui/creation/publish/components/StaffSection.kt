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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_add
import hachimiworld.composeapp.generated.resources.common_add_cd
import hachimiworld.composeapp.generated.resources.common_avatar_cd
import hachimiworld.composeapp.generated.resources.common_cancel
import hachimiworld.composeapp.generated.resources.common_no_results
import hachimiworld.composeapp.generated.resources.common_remove_cd
import hachimiworld.composeapp.generated.resources.publish_add_staff_external
import hachimiworld.composeapp.generated.resources.publish_add_staff_internal
import hachimiworld.composeapp.generated.resources.publish_add_staff_name
import hachimiworld.composeapp.generated.resources.publish_add_staff_role
import hachimiworld.composeapp.generated.resources.publish_add_staff_role_supporting
import hachimiworld.composeapp.generated.resources.publish_add_staff_title
import hachimiworld.composeapp.generated.resources.publish_section_staff
import hachimiworld.composeapp.generated.resources.publish_staff_add_self
import hachimiworld.composeapp.generated.resources.publish_staff_external_badge
import hachimiworld.composeapp.generated.resources.publish_staff_role_arrange
import hachimiworld.composeapp.generated.resources.publish_staff_role_illust
import hachimiworld.composeapp.generated.resources.publish_staff_role_lyrics
import hachimiworld.composeapp.generated.resources.publish_staff_role_mastering
import hachimiworld.composeapp.generated.resources.publish_staff_role_mixing
import hachimiworld.composeapp.generated.resources.publish_staff_role_pv
import hachimiworld.composeapp.generated.resources.publish_staff_role_tuning
import hachimiworld.composeapp.generated.resources.publish_staff_role_vocal
import hachimiworld.composeapp.generated.resources.publish_staff_search_placeholder
import hachimiworld.composeapp.generated.resources.publish_staff_subtitle
import hachimiworld.composeapp.generated.resources.publish_staff_use_self
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.api.module.UserModule
import world.hachimi.app.model.PublishViewModel.CrewItem
import world.hachimi.app.model.UserInfo
import world.hachimi.app.ui.creation.publish.AddStaffDialogState
import world.hachimi.app.ui.creation.publish.PublishUiActions
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.AlertDialog
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LinearProgressIndicator
import world.hachimi.app.ui.design.components.RadioButton
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.TextButton
import world.hachimi.app.ui.design.components.TextField
import world.hachimi.app.ui.design.components.ToggleButton
import world.hachimi.app.util.singleLined

private val PresetRoleResources = listOf(
    Res.string.publish_staff_role_tuning,
    Res.string.publish_staff_role_lyrics,
    Res.string.publish_staff_role_arrange,
    Res.string.publish_staff_role_mixing,
    Res.string.publish_staff_role_vocal,
    Res.string.publish_staff_role_illust,
    Res.string.publish_staff_role_pv,
    Res.string.publish_staff_role_mastering,
)

@Composable
fun StaffSectionCard(
    staffs: List<CrewItem>,
    currentUserInfo: UserInfo?,
    onOpenAddStaff: (prefillSelf: Boolean) -> Unit,
    onRemoveStaff: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = stringResource(Res.string.publish_section_staff),
        modifier = modifier,
        optional = true,
        headerAction = {
            if (currentUserInfo != null) {
                TextButton(
                    onClick = { onOpenAddStaff(true) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(Res.string.publish_staff_add_self))
                }
            }
            TextButton(
                onClick = { onOpenAddStaff(false) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.common_add_cd), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(Res.string.common_add))
            }
        },
    ) {
        Text(
            text = stringResource(Res.string.publish_staff_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = HachimiTheme.colorScheme.onSurfaceVariant,
        )

        if (staffs.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                staffs.fastForEachIndexed { index, item ->
                    if (index > 0) HairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SmallUserAvatar(avatarUrl = item.avatarUrl, size = 32.dp)

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.role,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HachimiTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = item.name ?: "UID ${item.uid}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HachimiTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = if (item.uid != null) {
                                    "UID ${item.uid}"
                                } else {
                                    stringResource(Res.string.publish_staff_external_badge)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = HachimiTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        HachimiIconButton(onClick = { onRemoveStaff(index) }) {
                            Icon(
                                imageVector = Icons.Default.Close,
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
}

@Composable
fun AddStaffDialog(
    state: AddStaffDialogState,
    actions: PublishUiActions,
) {
    if (!state.visible) return

    val canConfirm = !state.operating && state.role.isNotBlank() && if (state.internal) {
        state.selectedUser != null || state.searchQuery.trim().toLongOrNull() != null
    } else {
        state.externalName.isNotBlank()
    }

    AlertDialog(
        modifier = Modifier.fillMaxWidth().widthIn(min = 300.dp, max = 440.dp),
        onDismissRequest = { actions.onCancelAddStaff() },
        title = {
            Text(stringResource(Res.string.publish_add_staff_title))
        },
        text = {
            AddStaffDialogBody(state = state, actions = actions)
        },
        confirmButton = {
            TextButton(
                onClick = { actions.onConfirmAddStaff() },
                enabled = canConfirm,
            ) {
                if (state.operating) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(stringResource(Res.string.common_add))
            }
        },
        dismissButton = {
            TextButton(onClick = { actions.onCancelAddStaff() }) {
                Text(stringResource(Res.string.common_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddStaffDialogBody(
    state: AddStaffDialogState,
    actions: PublishUiActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.role,
            onValueChange = { actions.onStaffRoleChange(it.singleLined()) },
            placeholder = { Text(stringResource(Res.string.publish_add_staff_role)) },
            singleLine = true,
            supportingText = {
                Text(
                    text = stringResource(Res.string.publish_add_staff_role_supporting),
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                )
            },
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PresetRoleResources.forEach { roleRes ->
                val roleLabel = stringResource(roleRes)
                ToggleButton(
                    selected = state.role == roleLabel,
                    onClick = { actions.onStaffRoleChange(roleLabel) },
                    activeColor = HachimiTheme.colorScheme.primaryContainer,
                    activeContentColor = HachimiTheme.colorScheme.primary,
                    inactiveColor = HachimiTheme.colorScheme.background,
                    inactiveContentColor = HachimiTheme.colorScheme.onSurfaceVariant,
                ) {
                    Text(
                        text = roleLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = state.internal,
                onClick = { actions.onStaffTypeChange(true) },
            ) {
                Text(stringResource(Res.string.publish_add_staff_internal))
            }
            RadioButton(
                selected = !state.internal,
                onClick = { actions.onStaffTypeChange(false) },
            ) {
                Text(stringResource(Res.string.publish_add_staff_external))
            }
        }

        if (state.internal) {
            val selectedUser = state.selectedUser
            if (selectedUser != null) {
                val cardShape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(HachimiTheme.colorScheme.background)
                        .border(0.5.dp, HachimiTheme.colorScheme.outline.copy(alpha = 0.6f), cardShape)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmallUserAvatar(avatarUrl = selectedUser.avatarUrl, size = 36.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedUser.username,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "UID: ${selectedUser.uid}",
                            style = MaterialTheme.typography.bodySmall,
                            color = HachimiTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HachimiIconButton(onClick = { actions.onClearSelectedStaffUser() }) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = state.searchQuery,
                    onValueChange = { actions.onStaffSearchQueryChange(it) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            HachimiIconButton(onClick = { actions.onStaffSearchQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    placeholder = { Text(stringResource(Res.string.publish_staff_search_placeholder)) },
                    singleLine = true,
                )

                state.currentUser?.let { me ->
                    TextButton(
                        onClick = { actions.onUseCurrentUserForStaff() },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.publish_staff_use_self, me.name))
                    }
                }

                val showResults = state.searching || state.candidates.isNotEmpty() || state.searchAttempted
                AnimatedVisibility(
                    visible = showResults,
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
                            if (state.searching) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = HachimiTheme.colorScheme.primary,
                                )
                            }
                            if (state.candidates.isEmpty() && !state.searching && state.searchAttempted) {
                                Text(
                                    text = stringResource(Res.string.common_no_results),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp),
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 180.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = 4.dp),
                                ) {
                                    state.candidates.forEachIndexed { idx, user ->
                                        if (idx > 0) HairlineDivider(Modifier.padding(horizontal = 12.dp))
                                        StaffCandidateRow(
                                            user = user,
                                            onClick = { actions.onSelectStaffCandidate(user) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = state.externalName,
                onValueChange = { actions.onStaffExternalNameChange(it.singleLined()) },
                placeholder = { Text(stringResource(Res.string.publish_add_staff_name)) },
                singleLine = true,
            )
        }

        InlineFieldError(resolveFieldError(state.error))
    }
}

@Composable
private fun StaffCandidateRow(
    user: UserModule.PublicUserProfile,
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
        SmallUserAvatar(avatarUrl = user.avatarUrl, size = 32.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = user.username,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "UID: ${user.uid}",
                style = MaterialTheme.typography.bodySmall,
                color = HachimiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SmallUserAvatar(
    avatarUrl: String?,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(HachimiTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            tint = HachimiTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(size * 0.55f),
        )
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .httpHeaders(CoilHeaders)
                    .data(avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(Res.string.common_avatar_cd),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}
