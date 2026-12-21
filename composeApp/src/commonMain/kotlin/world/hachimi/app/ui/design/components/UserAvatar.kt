package world.hachimi.app.ui.design.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.theme.LocalDarkMode
import world.hachimi.app.ui.theme.PreviewTheme

/**
 * Standard avatar size tiers. Each tier binds diameter to its allowed creator decoration budget so
 * callers cannot accidentally place a blurry corner badge on a 22dp mini avatar or a vinyl ring on
 * a list row.
 *
 * @since 261218
 */
@Immutable
enum class AvatarSize(
    val dp: Dp,
    val cornerBadgeDp: Dp?,
    val cutoutRingDp: Dp,
    val supportsVinylRing: Boolean,
    val vinylPaddingDp: Dp = 0.dp,
) {
    /** 22dp: inline reply preview, compact bottom bar tab (no badge). */
    Mini(22.dp, cornerBadgeDp = null, cutoutRingDp = 0.dp, supportsVinylRing = false),

    /** 28dp: secondary comment reply row. */
    Reply(28.dp, cornerBadgeDp = 12.dp, cutoutRingDp = 1.5.dp, supportsVinylRing = false),

    /** 32dp: desktop side-navigation account entry. */
    Small(32.dp, cornerBadgeDp = 13.dp, cutoutRingDp = 1.5.dp, supportsVinylRing = false),

    /** 36dp: top-level comment row. */
    Comment(36.dp, cornerBadgeDp = 14.dp, cutoutRingDp = 1.75.dp, supportsVinylRing = false),

    /** 40dp: moment cards, square composer, message center rows, top bar. */
    Medium(40.dp, cornerBadgeDp = 15.dp, cutoutRingDp = 2.dp, supportsVinylRing = false),

    /** 44dp: home "recommended creators" card. */
    CreatorCard(44.dp, cornerBadgeDp = 16.dp, cutoutRingDp = 2.dp, supportsVinylRing = false),

    /** 48dp: compact follower / following list card. */
    CompactList(48.dp, cornerBadgeDp = 17.dp, cutoutRingDp = 2.dp, supportsVinylRing = false),

    /** 56dp: expanded follower / following list card. */
    List(56.dp, cornerBadgeDp = 18.dp, cutoutRingDp = 2.dp, supportsVinylRing = false),

    /** 68dp: "Me" screen identity header. */
    ProfileCard(68.dp, cornerBadgeDp = 20.dp, cutoutRingDp = 2.25.dp, supportsVinylRing = false),

    /** 120dp: user search grid card (corner badge only; vinyl ring stays reserved for profile hero). */
    SearchCard(120.dp, cornerBadgeDp = 24.dp, cutoutRingDp = 2.75.dp, supportsVinylRing = false),

    /** 120dp: compact user-space profile hero (with restrained vinyl micro-groove ring for creators). */
    HeroCompact(120.dp, cornerBadgeDp = 24.dp, cutoutRingDp = 2.75.dp, supportsVinylRing = true, vinylPaddingDp = 6.dp),

    /** 180dp: expanded user-space profile hero (with restrained vinyl micro-groove ring for creators). */
    Hero(180.dp, cornerBadgeDp = 30.dp, cutoutRingDp = 3.5.dp, supportsVinylRing = true, vinylPaddingDp = 7.dp),
}

private val VinylTrackLight = Color(0xFF221E1A).copy(alpha = 0.18f)
private val VinylInnerLight = Color(0xFF221E1A).copy(alpha = 0.11f)
private val VinylTrackDark = Color(0xFFFFF8EE).copy(alpha = 0.22f)
private val VinylInnerDark = Color(0xFFFFF8EE).copy(alpha = 0.12f)
private const val BADGE_COS_45 = 0.70710677f

/**
 * Unified circular user avatar with consistent placeholder fallback and restrained creator
 * identification:
 * - Tiers >= 28dp render a warm-orange cutout honey-dipper micro-badge (echoing the Hachimi World
 *   brand mark) in the bottom-right corner when `isCreator && !isBanned`.
 * - Profile hero tiers ([AvatarSize.HeroCompact], [AvatarSize.Hero]) additionally frame creators
 *   in a subtle vinyl micro-groove double thin ring and use a theme-aware neutral rim for
 *   non-creators (avoiding harsh white rings in dark mode).
 *
 * @since 261218
 */
@Composable
fun UserAvatar(
    avatarUrl: String?,
    size: AvatarSize,
    modifier: Modifier = Modifier,
    isCreator: Boolean = false,
    isBanned: Boolean = false,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = HachimiTheme.colorScheme
    UserAvatarFrame(
        size = size,
        isCreator = isCreator,
        isBanned = isBanned,
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = if (avatarUrl.isNullOrBlank()) contentDescription else null,
            modifier = Modifier.size(size.dp * 0.50f),
            tint = colors.onSurfaceVariant,
        )
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .httpHeaders(CoilHeaders)
                    .data(avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                filterQuality = FilterQuality.High,
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
internal fun UserAvatarFrame(
    size: AvatarSize,
    isCreator: Boolean,
    isBanned: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    avatarContent: @Composable BoxScope.() -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val isDark = LocalDarkMode.current
    val showCreatorBadge = isCreator && !isBanned && size.cornerBadgeDp != null
    val showVinylRing = isCreator && !isBanned && size.supportsVinylRing

    val badgeProgress by animateFloatAsState(
        targetValue = if (showCreatorBadge) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "creatorBadgeProgress",
    )
    val ringProgress by animateFloatAsState(
        targetValue = if (showVinylRing) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "creatorVinylRingProgress",
    )

    val clickModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = false, radius = size.dp / 2),
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    val corePadding = if (size.supportsVinylRing) size.vinylPaddingDp * ringProgress else 0.dp
    val vinylTrackColor = if (isDark) VinylTrackDark else VinylTrackLight
    val vinylInnerColor = if (isDark) VinylInnerDark else VinylInnerLight
    val vinylSheenColor = colors.primary.copy(alpha = if (isDark) 0.52f else 0.42f)
    val neutralHeroRimColor = colors.outline

    Box(
        modifier = modifier
            .size(size.dp)
            .then(clickModifier),
        contentAlignment = Alignment.Center,
    ) {
        // Offscreen layer holding the avatar core + optional hero vinyl ring so BlendMode.Clear
        // punches a true transparent cutout halo that adapts to any background surface.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()

                    if (size.supportsVinylRing) {
                        val center = Offset(this.size.width / 2f, this.size.height / 2f)
                        val outerRadius = this.size.minDimension / 2f

                        if (ringProgress > 0.01f) {
                            val padPx = size.vinylPaddingDp.toPx() * ringProgress
                            val outerStroke = 1.5.dp.toPx()
                            val innerStroke = 1.dp.toPx()
                            val outerRingR = outerRadius - outerStroke / 2f
                            val innerRingR = (outerRadius - padPx + 2.dp.toPx()).coerceAtMost(outerRingR - 2.dp.toPx())

                            drawCircle(
                                color = vinylTrackColor.copy(alpha = vinylTrackColor.alpha * ringProgress),
                                radius = outerRingR,
                                center = center,
                                style = Stroke(width = outerStroke),
                            )
                            drawCircle(
                                color = vinylInnerColor.copy(alpha = vinylInnerColor.alpha * ringProgress),
                                radius = innerRingR,
                                center = center,
                                style = Stroke(width = innerStroke),
                            )

                            val sheenRadius = outerRingR
                            val sheenTopLeft = Offset(center.x - sheenRadius, center.y - sheenRadius)
                            val sheenSize = Size(sheenRadius * 2f, sheenRadius * 2f)
                            val sheenStroke = Stroke(width = outerStroke, cap = StrokeCap.Round)
                            val sheenColor = vinylSheenColor.copy(alpha = vinylSheenColor.alpha * ringProgress)
                            drawArc(
                                color = sheenColor,
                                startAngle = -148f,
                                sweepAngle = 56f,
                                useCenter = false,
                                topLeft = sheenTopLeft,
                                size = sheenSize,
                                style = sheenStroke,
                            )
                            drawArc(
                                color = sheenColor,
                                startAngle = 32f,
                                sweepAngle = 56f,
                                useCenter = false,
                                topLeft = sheenTopLeft,
                                size = sheenSize,
                                style = sheenStroke,
                            )
                        } else {
                            val rimStroke = 1.5.dp.toPx()
                            drawCircle(
                                color = neutralHeroRimColor,
                                radius = outerRadius - rimStroke / 2f,
                                center = center,
                                style = Stroke(width = rimStroke),
                            )
                        }
                    }

                    val badgeDp = size.cornerBadgeDp
                    if (badgeDp != null && badgeProgress > 0.01f) {
                        val badgeCenter = computeBadgeCenter(
                            canvasSize = this.size,
                            badgeRadiusPx = badgeDp.toPx() / 2f,
                            corePaddingPx = corePadding.toPx(),
                        )
                        val cutoutRadius = (badgeDp.toPx() / 2f + size.cutoutRingDp.toPx()) * badgeProgress
                        drawCircle(
                            color = Color.Black,
                            radius = cutoutRadius,
                            center = badgeCenter,
                            blendMode = BlendMode.Clear,
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val placeholderFill = colors.onSurface.copy(alpha = 0.08f).compositeOver(colors.background)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(corePadding)
                    .clip(CircleShape)
                    .background(placeholderFill),
                contentAlignment = Alignment.Center,
                content = avatarContent,
            )
        }

        // Warm-orange creator honey-dipper badge drawn above the punched cutout.
        val badgeDp = size.cornerBadgeDp
        if (badgeDp != null && badgeProgress > 0.01f) {
            val badgeColor = colors.primary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val badgeRadius = (badgeDp.toPx() / 2f) * badgeProgress
                val badgeCenter = computeBadgeCenter(
                    canvasSize = this.size,
                    badgeRadiusPx = badgeDp.toPx() / 2f,
                    corePaddingPx = corePadding.toPx(),
                )
                drawCircle(
                    color = badgeColor.copy(alpha = badgeProgress),
                    radius = badgeRadius,
                    center = badgeCenter,
                )
                drawHoneyDipperGlyph(
                    center = badgeCenter,
                    badgeRadius = badgeRadius,
                    color = Color.White.copy(alpha = badgeProgress),
                )
            }
        }
    }
}

private fun computeBadgeCenter(
    canvasSize: Size,
    badgeRadiusPx: Float,
    corePaddingPx: Float,
): Offset {
    val cx = canvasSize.width / 2f
    val cy = canvasSize.height / 2f
    val coreRadius = canvasSize.minDimension / 2f - corePaddingPx
    val idealOffset = coreRadius * BADGE_COS_45
    val maxOffset = canvasSize.minDimension / 2f - badgeRadiusPx
    val offset = idealOffset.coerceAtMost(maxOffset)
    return Offset(cx + offset, cy + offset)
}

/**
 * Draws a crisp 45° vector honey dipper (distilled from the Hachimi World brand mark) centered
 * inside the creator corner badge so it stays sharp from 12dp to 30dp across all platforms.
 */
private fun DrawScope.drawHoneyDipperGlyph(
    center: Offset,
    badgeRadius: Float,
    color: Color,
) {
    if (badgeRadius <= 1f) return
    val u = badgeRadius
    val shaftStroke = (u * 0.17f).coerceAtLeast(1.05.dp.toPx())
    val ribStroke = (u * 0.17f).coerceAtLeast(1.05.dp.toPx())

    rotate(degrees = 45f, pivot = center) {
        // Continuous central shaft running from the top rib through the handle
        drawLine(
            color = color,
            start = Offset(center.x, center.y - u * 0.48f),
            end = Offset(center.x, center.y + u * 0.62f),
            strokeWidth = shaftStroke,
            cap = StrokeCap.Round,
        )
        // Three rounded honey-dipper ribs joined by the central shaft
        val ribs = listOf(
            -0.46f to 0.25f,
            -0.17f to 0.39f,
            0.12f to 0.29f,
        )
        for ((yFrac, halfWFrac) in ribs) {
            val y = center.y + u * yFrac
            drawLine(
                color = color,
                start = Offset(center.x - u * halfWFrac, y),
                end = Offset(center.x + u * halfWFrac, y),
                strokeWidth = ribStroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
internal fun PreviewSampleArtwork(colors: List<Color>) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(colors)),
    )
}

@Composable
internal fun UserAvatarShowcasePreviewContent() {
    val colors = HachimiTheme.colorScheme
    Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("尺寸阶梯 · 创作者角标 (22dp–68dp)", fontSize = 13.sp, color = colors.onSurfaceVariant)
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            listOf(
                AvatarSize.Mini to "22",
                AvatarSize.Reply to "28",
                AvatarSize.Small to "32",
                AvatarSize.Comment to "36",
                AvatarSize.Medium to "40",
                AvatarSize.CreatorCard to "44",
                AvatarSize.List to "56",
                AvatarSize.ProfileCard to "68",
            ).forEach { (tier, label) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UserAvatarFrame(
                        size = tier,
                        isCreator = true,
                        isBanned = false,
                        onClick = null,
                    ) {
                        PreviewSampleArtwork(listOf(Color(0xFF455A64), Color(0xFF263238)))
                    }
                    Text("${label}dp", fontSize = 11.sp, color = colors.onSurfaceVariant)
                }
            }
        }

        Text("极端头像底色压测 · 挖空环表现", fontSize = 13.sp, color = colors.onSurfaceVariant)
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                "纯白头像" to listOf(Color(0xFFFFFFFF), Color(0xFFF3F1EE)),
                "纯黑头像" to listOf(Color(0xFF141414), Color(0xFF000000)),
                "同色暖橙" to listOf(Color(0xFFFF8640), Color(0xFFE05A18)),
            ).forEach { (label, gradient) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UserAvatarFrame(
                        size = AvatarSize.List,
                        isCreator = true,
                        isBanned = false,
                        onClick = null,
                    ) {
                        PreviewSampleArtwork(gradient)
                    }
                    Text(label, fontSize = 11.sp, color = colors.onSurfaceVariant)
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                UserAvatar(avatarUrl = null, size = AvatarSize.List, isCreator = true)
                Text("空头像占位", fontSize = 11.sp, color = colors.onSurfaceVariant)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                UserAvatar(avatarUrl = null, size = AvatarSize.List, isCreator = true, isBanned = true)
                Text("封禁隐藏", fontSize = 11.sp, color = colors.onSurfaceVariant)
            }
        }

        Text("个人主页 Hero (120dp) · 创作者黑胶双细环 vs 普通用户", fontSize = 13.sp, color = colors.onSurfaceVariant)
        Row(
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UserAvatarFrame(
                    size = AvatarSize.HeroCompact,
                    isCreator = true,
                    isBanned = false,
                    onClick = null,
                ) {
                    PreviewSampleArtwork(listOf(Color(0xFF3E4C59), Color(0xFF1F2933)))
                }
                Text("创作者 · 黑胶双细环", fontSize = 12.sp, color = colors.onSurface)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UserAvatarFrame(
                    size = AvatarSize.HeroCompact,
                    isCreator = false,
                    isBanned = false,
                    onClick = null,
                ) {
                    PreviewSampleArtwork(listOf(Color(0xFF7B8794), Color(0xFF52606D)))
                }
                Text("普通用户 · 主题细边", fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UserAvatar(
                    avatarUrl = null,
                    size = AvatarSize.HeroCompact,
                    isCreator = true,
                )
                Text("创作者 · 默认占位", fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Preview
@Composable
private fun UserAvatarLightPreview() {
    PreviewTheme(darkTheme = false, background = true) {
        UserAvatarShowcasePreviewContent()
    }
}

@Preview
@Composable
private fun UserAvatarDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) {
        UserAvatarShowcasePreviewContent()
    }
}
