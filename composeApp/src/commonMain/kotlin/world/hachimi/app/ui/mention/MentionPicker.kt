package world.hachimi.app.ui.mention

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.mention_picker_close_cd
import hachimiworld.composeapp.generated.resources.mention_picker_empty
import hachimiworld.composeapp.generated.resources.mention_picker_empty_following
import hachimiworld.composeapp.generated.resources.mention_picker_following
import hachimiworld.composeapp.generated.resources.mention_picker_search
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import world.hachimi.app.model.ActiveMentionQuery
import world.hachimi.app.model.MentionCandidate
import world.hachimi.app.model.MentionCandidatesStore
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.message.components.RemoteImage

/**
 * Candidate list panel for `@` mentions, shared by comment and moment composers.
 * Shows cached following users immediately on bare `@`, and debounces remote `/user/search`
 * when a query is typed.
 *
 * @since 261216
 */
@Composable
fun MentionPickerPanel(
    activeQuery: ActiveMentionQuery?,
    onSelect: (MentionCandidate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    store: MentionCandidatesStore = koinInject(),
) {
    val query = activeQuery?.query
    var results by remember { mutableStateOf<List<MentionCandidate>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    LaunchedEffect(activeQuery != null) {
        if (activeQuery != null) {
            store.ensureFollowingLoaded()
        }
    }

    LaunchedEffect(query, store.following, store.followingLoaded) {
        if (query == null) {
            searching = false
            return@LaunchedEffect
        }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            results = store.following
            searching = store.loadingFollowing && store.following.isEmpty()
            return@LaunchedEffect
        }
        // Show local following matches right away while debouncing remote search.
        results = store.filterFollowing(trimmed)
        searching = true
        delay(SEARCH_DEBOUNCE_MS)
        results = store.search(trimmed)
        searching = false
    }

    val shape = RoundedCornerShape(12.dp)
    val surface = HachimiTheme.colorScheme.surface.compositeOver(HachimiTheme.colorScheme.background)

    AnimatedVisibility(
        visible = activeQuery != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(surface)
                .border(1.dp, HachimiTheme.colorScheme.outline, shape)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (query.isNullOrBlank()) Res.string.mention_picker_following
                        else Res.string.mention_picker_search
                    ),
                    modifier = Modifier.weight(1f),
                    fontSize = 12.sp,
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                )
                if (searching) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(end = 6.dp).size(14.dp),
                        strokeWidth = 1.8.dp,
                    )
                }
                HachimiIconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(Res.string.mention_picker_close_cd),
                        modifier = Modifier.size(16.dp),
                        tint = HachimiTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (results.isEmpty() && !searching) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = stringResource(
                            if (query.isNullOrBlank()) Res.string.mention_picker_empty_following
                            else Res.string.mention_picker_empty
                        ),
                        fontSize = 13.sp,
                        color = HachimiTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (results.isNotEmpty()) {
                LazyColumn(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                ) {
                    items(items = results, key = { it.uid }) { candidate ->
                        MentionCandidateRow(
                            candidate = candidate,
                            onClick = { onSelect(candidate) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MentionCandidateRow(
    candidate: MentionCandidate,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RemoteImage(
            url = candidate.avatarUrl,
            modifier = Modifier.size(28.dp).clip(CircleShape),
        )
        Text(
            text = candidate.username,
            modifier = Modifier.weight(1f).padding(start = 10.dp),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val SEARCH_DEBOUNCE_MS = 250L
