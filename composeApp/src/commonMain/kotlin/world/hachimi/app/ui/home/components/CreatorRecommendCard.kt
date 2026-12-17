package world.hachimi.app.ui.home.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explicit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_avatar_cd
import hachimiworld.composeapp.generated.resources.common_empty
import hachimiworld.composeapp.generated.resources.common_explicit_cd
import hachimiworld.composeapp.generated.resources.common_play_cd
import hachimiworld.composeapp.generated.resources.common_play_count_cd
import hachimiworld.composeapp.generated.resources.follow_follow
import hachimiworld.composeapp.generated.resources.follow_following_label
import hachimiworld.composeapp.generated.resources.home_creators_origin_prefix
import hachimiworld.composeapp.generated.resources.home_creators_reason_newcomer
import hachimiworld.composeapp.generated.resources.home_creators_refresh_cd
import hachimiworld.composeapp.generated.resources.home_creators_title
import hachimiworld.composeapp.generated.resources.home_creators_works_count
import hachimiworld.composeapp.generated.resources.home_creators_works_followers
import hachimiworld.composeapp.generated.resources.song_cover_cd
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.api.module.RecommendModule
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.api.module.UserModule
import world.hachimi.app.model.InitializeStatus
import world.hachimi.app.ui.LocalWindowSize
import world.hachimi.app.ui.TestTags
import world.hachimi.app.ui.component.SectionErrorPage
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Button
import world.hachimi.app.ui.design.components.Card
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.HachimiIconButton
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.design.components.placeholder
import world.hachimi.app.ui.theme.PreviewTheme
import world.hachimi.app.ui.util.AdaptiveListSpacing
import world.hachimi.app.ui.util.AdaptiveScreenMargin
import world.hachimi.app.ui.util.WindowSize
import world.hachimi.app.ui.util.horizontalFadingEdges
import world.hachimi.app.ui.util.loadStateTransition
import world.hachimi.app.util.formatCompactCount
import world.hachimi.app.util.formatSongDuration
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

private const val CreatorSkeletonCardCount = 4

/** Fixed card height so cards with 1, 2, or 3 representative tracks align cleanly in the carousel. */
val CreatorRecommendCardHeight = 250.dp

/**
 * Stateless Home section ("幕后神人") rendering the heading, in-place refresh button, and
 * horizontal strip of creator cards (or skeleton / retry / empty states). Kept decoupled from
 * ViewModel/GlobalStore so it can be previewed and reused cleanly.
 *
 * @since 261216
 */
@Composable
fun CreatorRecommendSection(
    status: InitializeStatus,
    loading: Boolean,
    items: List<RecommendModule.RecommendedCreatorItem>,
    selfUid: Long?,
    followLoadingUids: Map<Long, Boolean>,
    playingSongId: Long?,
    onVisible: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onCreatorClick: (RecommendModule.RecommendedCreatorItem) -> Unit,
    onFollowClick: (RecommendModule.RecommendedCreatorItem) -> Unit,
    onSongClick: (RecommendModule.RecommendedCreatorItem, SongModule.PublicSongDetail) -> Unit,
    modifier: Modifier = Modifier,
    scrollResetNonce: Int = 0,
) {
    Column(modifier) {
        Row(
            modifier = Modifier
                .padding(horizontal = AdaptiveScreenMargin)
                .onVisibilityChanged { visible ->
                    if (visible) onVisible()
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.home_creators_title),
                style = MaterialTheme.typography.titleLarge,
            )

            Spacer(Modifier.weight(1f))

            HachimiIconButton(
                enabled = !loading,
                onClick = onRefresh,
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(Res.string.home_creators_refresh_cd),
                )
            }
        }

        Spacer(Modifier.height(AdaptiveListSpacing))

        BoxWithConstraints {
            val cardWidth = if (maxWidth < WindowSize.COMPACT) {
                minOf((maxWidth - AdaptiveScreenMargin * 2 - 36.dp).coerceAtLeast(260.dp), 312.dp)
            } else {
                324.dp
            }

            AnimatedContent(
                status,
                modifier = Modifier.fillMaxWidth().height(CreatorRecommendCardHeight),
                transitionSpec = { loadStateTransition() },
            ) { currentStatus ->
                when (currentStatus) {
                    InitializeStatus.INIT -> LazyRow(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalFadingEdges(
                                startEdgeWidth = AdaptiveScreenMargin,
                                endEdgeWidth = AdaptiveScreenMargin,
                            ),
                        contentPadding = PaddingValues(horizontal = AdaptiveScreenMargin),
                        horizontalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
                        userScrollEnabled = false,
                    ) {
                        items(CreatorSkeletonCardCount) {
                            CreatorRecommendCardSkeleton(Modifier.width(cardWidth))
                        }
                    }

                    InitializeStatus.FAILED -> SectionErrorPage(
                        onRetry = onRetry,
                        modifier = Modifier.fillMaxSize().padding(horizontal = AdaptiveScreenMargin),
                    )

                    InitializeStatus.LOADED -> if (items.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.common_empty))
                        }
                    } else {
                        val listState = rememberLazyListState()
                        LaunchedEffect(scrollResetNonce) {
                            if (scrollResetNonce > 0) {
                                listState.animateScrollToItem(0)
                            }
                        }
                        LazyRow(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalFadingEdges(
                                    startEdgeWidth = AdaptiveScreenMargin,
                                    endEdgeWidth = AdaptiveScreenMargin,
                                ),
                            state = listState,
                            contentPadding = PaddingValues(horizontal = AdaptiveScreenMargin),
                            horizontalArrangement = Arrangement.spacedBy(AdaptiveListSpacing),
                        ) {
                            items(
                                items = items,
                                key = { it.user.uid },
                            ) { item ->
                                CreatorRecommendCard(
                                    item = item,
                                    isSelf = selfUid == item.user.uid,
                                    isFollowLoading = followLoadingUids[item.user.uid] == true,
                                    playingSongId = playingSongId,
                                    onCreatorClick = { onCreatorClick(item) },
                                    onFollowClick = { onFollowClick(item) },
                                    onSongClick = { song -> onSongClick(item, song) },
                                    modifier = Modifier.width(cardWidth),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Creator recommendation card showing creator identity (tap header to open profile space),
 * restrained neutral follow button, and 1–3 representative tracks.
 *
 * @since 261216
 */
@Composable
fun CreatorRecommendCard(
    item: RecommendModule.RecommendedCreatorItem,
    isSelf: Boolean,
    isFollowLoading: Boolean,
    playingSongId: Long?,
    onCreatorClick: () -> Unit,
    onFollowClick: () -> Unit,
    onSongClick: (SongModule.PublicSongDetail) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HachimiTheme.colorScheme
    Card(
        modifier = modifier
            .height(CreatorRecommendCardHeight)
            .testTag(TestTags.CREATOR_RECOMMEND_CARD),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Header: avatar + name + works/followers stats + follow button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCreatorClick)
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CreatorAvatar(avatarUrl = item.user.avatarUrl)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = item.user.username,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (item.reason == RecommendModule.REASON_NEWCOMER) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.secondaryContainer,
                                contentColor = colors.secondary,
                            ) {
                                Text(
                                    text = stringResource(Res.string.home_creators_reason_newcomer),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    color = colors.secondary,
                                )
                            }
                        }
                    }

                    val subtitle = if (item.user.followerCount > 0) {
                        stringResource(
                            Res.string.home_creators_works_followers,
                            item.publicSongCount,
                            formatCompactCount(item.user.followerCount),
                        )
                    } else {
                        stringResource(Res.string.home_creators_works_count, item.publicSongCount)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!isSelf) {
                    CreatorFollowButton(
                        isFollowing = item.user.isFollowing == true,
                        loading = isFollowLoading,
                        onClick = onFollowClick,
                    )
                }
            }

            // Hairline divider
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(1.dp)
                    .background(colors.outline)
            )

            // Representative tracks (1–3 rows; tapping header opens the creator's full space)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                item.songs.take(3).forEach { song ->
                    RepresentativeSongRow(
                        song = song,
                        isPlaying = playingSongId == song.id,
                        onClick = { onSongClick(song) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CreatorAvatar(avatarUrl: String?) {
    val colors = HachimiTheme.colorScheme
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.onSurface.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        if (avatarUrl.isNullOrBlank()) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = stringResource(Res.string.common_avatar_cd),
                modifier = Modifier.size(22.dp),
                tint = colors.onSurfaceVariant,
            )
        } else {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .httpHeaders(CoilHeaders)
                    .data(avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(Res.string.common_avatar_cd),
                modifier = Modifier.fillMaxSize(),
                filterQuality = FilterQuality.High,
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
private fun CreatorFollowButton(
    isFollowing: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    if (loading) {
        Box(
            modifier = Modifier
                .widthIn(min = 60.dp)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp))
        }
    } else if (isFollowing) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .widthIn(min = 60.dp)
                .border(1.dp, colors.outline, RoundedCornerShape(10.dp)),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color.Transparent,
            contentColor = colors.onSurfaceVariant,
        ) {
            Text(
                text = stringResource(Res.string.follow_following_label),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.onSurfaceVariant,
            )
        }
    } else {
        Button(
            onClick = onClick,
            modifier = Modifier.widthIn(min = 60.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            shape = RoundedCornerShape(10.dp),
            color = colors.onSurface.copy(alpha = 0.08f),
            contentColor = colors.onSurface,
        ) {
            Text(
                text = stringResource(Res.string.follow_follow),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
        }
    }
}

@Composable
private fun RepresentativeSongRow(
    song: SongModule.PublicSongDetail,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val originTitle = remember(song.originInfos) {
        song.originInfos.firstOrNull()?.let { info ->
            info.originWork?.displayTitle?.takeIf { it.isNotBlank() }
                ?: info.originWork?.canonicalTitle?.takeIf { it.isNotBlank() }
                ?: info.title?.takeIf { it.isNotBlank() }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.onSurface.copy(alpha = 0.08f)),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .httpHeaders(CoilHeaders)
                    .data(song.coverUrl)
                    .crossfade(true)
                    .placeholderMemoryCacheKey(song.coverUrl)
                    .memoryCacheKey(song.coverUrl)
                    .build(),
                contentDescription = stringResource(Res.string.song_cover_cd),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isPlaying) colors.primary else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (song.explicit == true) {
                    Icon(
                        imageVector = Icons.Default.Explicit,
                        contentDescription = stringResource(Res.string.common_explicit_cd),
                        modifier = Modifier.padding(start = 4.dp).requiredSize(14.dp),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = stringResource(Res.string.common_play_count_cd),
                    modifier = Modifier.size(12.dp),
                    tint = colors.onSurfaceVariant,
                )
                Text(
                    text = formatCompactCount(song.playCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                if (originTitle != null) {
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(Res.string.home_creators_origin_prefix, originTitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else if (song.durationSeconds > 0) {
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = formatSongDuration(song.durationSeconds.seconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }

        Icon(
            imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
            contentDescription = stringResource(Res.string.common_play_cd),
            modifier = Modifier.size(18.dp),
            tint = if (isPlaying) colors.primary else colors.onSurfaceVariant,
        )
    }
}

/**
 * Stand-in for [CreatorRecommendCard] while recommendations load, matching its height and layout.
 *
 * @since 261216
 */
@Composable
fun CreatorRecommendCardSkeleton(modifier: Modifier = Modifier) {
    val colors = HachimiTheme.colorScheme
    Card(
        modifier = modifier.height(CreatorRecommendCardHeight),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp).placeholder(true, CircleShape))
                Column(
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.fillMaxWidth(0.55f).height(14.dp).placeholder(true))
                    Box(Modifier.fillMaxWidth(0.38f).height(10.dp).placeholder(true))
                }
                Box(Modifier.width(56.dp).height(28.dp).placeholder(true, RoundedCornerShape(10.dp)))
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(1.dp)
                    .background(colors.outline)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                repeat(3) { idx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(42.dp).placeholder(true, RoundedCornerShape(8.dp)))
                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val titleWidth = when (idx) {
                                0 -> 0.72f
                                1 -> 0.56f
                                else -> 0.64f
                            }
                            Box(Modifier.fillMaxWidth(titleWidth).height(12.dp).placeholder(true))
                            Box(Modifier.fillMaxWidth(0.42f).height(10.dp).placeholder(true))
                        }
                    }
                }
            }
        }
    }
}

private fun sampleSong(id: Long, title: String, origin: String?, plays: Long): SongModule.PublicSongDetail {
    val now = Clock.System.now()
    return SongModule.PublicSongDetail(
        id = id,
        displayId = "JM-TEST-00$id",
        title = title,
        subtitle = "",
        description = "",
        durationSeconds = 198,
        tags = emptyList(),
        lyrics = "",
        audioUrl = "",
        coverUrl = "",
        productionCrew = emptyList(),
        creationType = if (origin != null) 1 else 0,
        originInfos = if (origin != null) listOf(
            SongModule.CreationTypeInfo(null, origin, "原唱", null, 0)
        ) else emptyList(),
        uploaderUid = 100,
        uploaderName = "哈基米音乐人",
        playCount = plays,
        likeCount = plays / 20,
        externalLinks = emptyList(),
        createTime = now,
        releaseTime = now,
        explicit = false,
        gain = null,
    )
}

private fun previewCreators(): List<RecommendModule.RecommendedCreatorItem> = listOf(
    RecommendModule.RecommendedCreatorItem(
        user = UserModule.PublicUserProfile(
            uid = 100,
            username = "南北绿豆编曲室",
            avatarUrl = null,
            bio = null,
            gender = null,
            isBanned = false,
            connectedAccounts = emptyList(),
            followerCount = 1280,
            followingCount = 5,
            isFollowing = false,
            isFollowedBy = null,
        ),
        publicSongCount = 14,
        songs = listOf(
            sampleSong(1, "曼波夜曲", "夜に駆ける", 142300),
            sampleSong(2, "基米小步舞曲", "打上花火", 68400),
            sampleSong(3, "深夜哈气循环", null, 23500),
        ),
        reason = null,
    ),
    RecommendModule.RecommendedCreatorItem(
        user = UserModule.PublicUserProfile(
            uid = 150,
            username = "午夜调音猫",
            avatarUrl = null,
            bio = null,
            gender = null,
            isBanned = false,
            connectedAccounts = emptyList(),
            followerCount = 342,
            followingCount = 12,
            isFollowing = true,
            isFollowedBy = null,
        ),
        publicSongCount = 7,
        songs = listOf(
            sampleSong(4, "秋日哈基米小夜曲", "晴天", 41900),
            sampleSong(5, "雨声与白噪音漫游", null, 18200),
            sampleSong(6, "电车驶过站台的瞬间", "打上花火", 9450),
        ),
        reason = null,
    ),
    RecommendModule.RecommendedCreatorItem(
        user = UserModule.PublicUserProfile(
            uid = 200,
            username = "新人哈基米",
            avatarUrl = null,
            bio = null,
            gender = null,
            isBanned = false,
            connectedAccounts = emptyList(),
            followerCount = 0,
            followingCount = 0,
            isFollowing = false,
            isFollowedBy = null,
        ),
        publicSongCount = 1,
        songs = listOf(sampleSong(10, "首支哈基米单曲", "Lemon", 1280)),
        reason = RecommendModule.REASON_NEWCOMER,
    ),
)

@Preview(name = "Creator card · 3 songs · light")
@Composable
private fun PreviewCreatorCardLight() {
    PreviewTheme(darkTheme = false, background = true) {
        CreatorRecommendCard(
            item = previewCreators()[0],
            isSelf = false,
            isFollowLoading = false,
            playingSongId = 1,
            onCreatorClick = {},
            onFollowClick = {},
            onSongClick = {},
            modifier = Modifier.padding(16.dp).width(324.dp),
        )
    }
}

@Preview(name = "Creator card · 3 songs followed · dark")
@Composable
private fun PreviewCreatorCardFollowedDark() {
    PreviewTheme(darkTheme = true, background = true) {
        CreatorRecommendCard(
            item = previewCreators()[1],
            isSelf = false,
            isFollowLoading = false,
            playingSongId = null,
            onCreatorClick = {},
            onFollowClick = {},
            onSongClick = {},
            modifier = Modifier.padding(16.dp).width(324.dp),
        )
    }
}

@Preview(name = "Creator card · 1 song newcomer · light")
@Composable
private fun PreviewCreatorCardNewcomerLight() {
    PreviewTheme(darkTheme = false, background = true) {
        CreatorRecommendCard(
            item = previewCreators()[2],
            isSelf = false,
            isFollowLoading = false,
            playingSongId = null,
            onCreatorClick = {},
            onFollowClick = {},
            onSongClick = {},
            modifier = Modifier.padding(16.dp).width(324.dp),
        )
    }
}

@Preview(name = "Creator card · 1 song newcomer · dark")
@Composable
private fun PreviewCreatorCardNewcomerDark() {
    PreviewTheme(darkTheme = true, background = true) {
        CreatorRecommendCard(
            item = previewCreators()[2],
            isSelf = false,
            isFollowLoading = false,
            playingSongId = null,
            onCreatorClick = {},
            onFollowClick = {},
            onSongClick = {},
            modifier = Modifier.padding(16.dp).width(324.dp),
        )
    }
}

@Preview(name = "Creator card skeleton · light")
@Composable
private fun PreviewCreatorCardSkeletonLight() {
    PreviewTheme(darkTheme = false, background = true) {
        CreatorRecommendCardSkeleton(Modifier.padding(16.dp).width(324.dp))
    }
}

@Preview(name = "Creator card skeleton · dark")
@Composable
private fun PreviewCreatorCardSkeletonDark() {
    PreviewTheme(darkTheme = true, background = true) {
        CreatorRecommendCardSkeleton(Modifier.padding(16.dp).width(324.dp))
    }
}

@Preview(name = "幕后神人 section · light", widthDp = 1120, heightDp = 340)
@Composable
private fun PreviewCreatorSectionLight() {
    CompositionLocalProvider(LocalWindowSize provides DpSize(1120.dp, 340.dp)) {
        PreviewTheme(darkTheme = false, background = true) {
            CreatorRecommendSection(
                status = InitializeStatus.LOADED,
                loading = false,
                items = previewCreators(),
                selfUid = null,
                followLoadingUids = emptyMap(),
                playingSongId = 1,
                onVisible = {},
                onRefresh = {},
                onRetry = {},
                onCreatorClick = {},
                onFollowClick = {},
                onSongClick = { _, _ -> },
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    }
}

@Preview(name = "幕后神人 section · dark", widthDp = 1120, heightDp = 340)
@Composable
private fun PreviewCreatorSectionDark() {
    CompositionLocalProvider(LocalWindowSize provides DpSize(1120.dp, 340.dp)) {
        PreviewTheme(darkTheme = true, background = true) {
            CreatorRecommendSection(
                status = InitializeStatus.LOADED,
                loading = false,
                items = previewCreators(),
                selfUid = null,
                followLoadingUids = emptyMap(),
                playingSongId = 1,
                onVisible = {},
                onRefresh = {},
                onRetry = {},
                onCreatorClick = {},
                onFollowClick = {},
                onSongClick = { _, _ -> },
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    }
}
