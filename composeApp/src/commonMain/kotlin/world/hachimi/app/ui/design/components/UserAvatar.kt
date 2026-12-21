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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    val cornerBadgeDp: Dp? = null,
    val cutoutRingDp: Dp = 0.dp,
    val vinylPaddingDp: Dp = 0.dp,
) {
    /** 22dp: inline reply preview, compact bottom bar tab (no badge). */
    Mini(22.dp),

    /** 28dp: secondary comment reply row. */
    Reply(28.dp, cornerBadgeDp = 12.dp, cutoutRingDp = 1.5.dp),

    /** 32dp: desktop side-navigation account entry. */
    Small(32.dp, cornerBadgeDp = 13.dp, cutoutRingDp = 1.5.dp),

    /** 36dp: top-level comment row. */
    Comment(36.dp, cornerBadgeDp = 14.dp, cutoutRingDp = 1.75.dp),

    /** 40dp: moment cards, square composer, message center rows, top bar. */
    Medium(40.dp, cornerBadgeDp = 15.dp, cutoutRingDp = 2.dp),

    /** 44dp: home "recommended creators" card. */
    CreatorCard(44.dp, cornerBadgeDp = 16.dp, cutoutRingDp = 2.dp),

    /** 48dp: compact follower / following list card. */
    CompactList(48.dp, cornerBadgeDp = 17.dp, cutoutRingDp = 2.dp),

    /** 56dp: expanded follower / following list card. */
    List(56.dp, cornerBadgeDp = 18.dp, cutoutRingDp = 2.dp),

    /** 68dp: "Me" screen identity header. */
    ProfileCard(68.dp, cornerBadgeDp = 20.dp, cutoutRingDp = 2.25.dp),

    /** 120dp: user search grid card (corner badge only; vinyl ring stays reserved for profile hero). */
    SearchCard(120.dp, cornerBadgeDp = 24.dp, cutoutRingDp = 2.75.dp),

    /** 120dp: compact user-space profile hero (with vinyl micro-groove ring for creators). */
    HeroCompact(120.dp, cornerBadgeDp = 24.dp, cutoutRingDp = 2.75.dp, vinylPaddingDp = 6.dp),

    /** 180dp: expanded user-space profile hero (with vinyl micro-groove ring for creators). */
    Hero(180.dp, cornerBadgeDp = 30.dp, cutoutRingDp = 3.5.dp, vinylPaddingDp = 7.dp),
    ;

    val hasVinylRing: Boolean get() = vinylPaddingDp > 0.dp
}

private val VinylTrackLight = Color(0xFF221E1A).copy(alpha = 0.18f)
private val VinylInnerLight = Color(0xFF221E1A).copy(alpha = 0.11f)
private val VinylTrackDark = Color(0xFFFFF8EE).copy(alpha = 0.22f)
private val VinylInnerDark = Color(0xFFFFF8EE).copy(alpha = 0.12f)
private const val BADGE_COS_45 = 0.70710677f

/**
 * Unified circular user avatar with a neutral placeholder disc and restrained creator
 * identification:
 * - Tiers >= 28dp render a warm-orange cutout honey-dipper badge (derived from the Hachimi World
 *   brand mark) in the bottom-right corner when `isCreator && !isBanned`.
 * - Profile hero tiers ([AvatarSize.HeroCompact], [AvatarSize.Hero]) additionally frame creators
 *   in a subtle vinyl micro-groove double thin ring and use a theme-aware neutral rim otherwise.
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
    val fallbackSemantics = if (avatarUrl.isNullOrBlank() && contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    UserAvatarFrame(
        size = size,
        isCreator = isCreator,
        isBanned = isBanned,
        onClick = onClick,
        modifier = modifier.then(fallbackSemantics),
    ) {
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
private fun UserAvatarFrame(
    size: AvatarSize,
    isCreator: Boolean,
    isBanned: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    avatarContent: @Composable BoxScope.() -> Unit,
) {
    val colors = HachimiTheme.colorScheme
    val isDark = LocalDarkMode.current
    val showCreator = isCreator && !isBanned

    val badgeProgress by animateFloatAsState(
        targetValue = if (showCreator && size.cornerBadgeDp != null) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "creatorBadgeProgress",
    )
    val ringProgress by animateFloatAsState(
        targetValue = if (showCreator && size.hasVinylRing) 1f else 0f,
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

    val corePadding = size.vinylPaddingDp * ringProgress
    val placeholderFill = colors.onSurface.copy(alpha = 0.08f).compositeOver(colors.background)
    val vinylTrackColor = if (isDark) VinylTrackDark else VinylTrackLight
    val vinylInnerColor = if (isDark) VinylInnerDark else VinylInnerLight
    val vinylSheenColor = colors.primary.copy(alpha = if (isDark) 0.52f else 0.42f)

    Box(
        modifier = modifier
            .size(size.dp)
            .then(clickModifier),
        contentAlignment = Alignment.Center,
    ) {
        // Offscreen layer lets BlendMode.Clear punch a transparent cutout ring for any background.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()

                    if (size.hasVinylRing) {
                        drawHeroRing(
                            ringProgress = ringProgress,
                            vinylPaddingPx = size.vinylPaddingDp.toPx(),
                            trackColor = vinylTrackColor,
                            innerColor = vinylInnerColor,
                            sheenColor = vinylSheenColor,
                            neutralRimColor = colors.outline,
                        )
                    }

                    val badgeDp = size.cornerBadgeDp
                    if (badgeDp != null && badgeProgress > 0.01f) {
                        val badgeRadiusPx = badgeDp.toPx() / 2f
                        drawCircle(
                            color = Color.Black,
                            radius = (badgeRadiusPx + size.cutoutRingDp.toPx()) * badgeProgress,
                            center = computeBadgeCenter(this.size, badgeRadiusPx, corePadding.toPx()),
                            blendMode = BlendMode.Clear,
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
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

        val badgeDp = size.cornerBadgeDp
        if (badgeDp != null && badgeProgress > 0.01f) {
            val badgeColor = colors.primary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseRadiusPx = badgeDp.toPx() / 2f
                val badgeRadius = baseRadiusPx * badgeProgress
                val badgeCenter = computeBadgeCenter(this.size, baseRadiusPx, corePadding.toPx())
                drawCircle(
                    color = badgeColor.copy(alpha = badgeProgress),
                    radius = badgeRadius,
                    center = badgeCenter,
                )
                drawHoneyDipperGlyph(
                    center = badgeCenter,
                    badgeRadius = badgeRadius,
                    alpha = badgeProgress,
                )
            }
        }
    }
}

private fun DrawScope.drawHeroRing(
    ringProgress: Float,
    vinylPaddingPx: Float,
    trackColor: Color,
    innerColor: Color,
    sheenColor: Color,
    neutralRimColor: Color,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val outerRadius = size.minDimension / 2f
    val outerStroke = 1.5.dp.toPx()

    if (ringProgress <= 0.01f) {
        drawCircle(
            color = neutralRimColor,
            radius = outerRadius - outerStroke / 2f,
            center = center,
            style = Stroke(width = outerStroke),
        )
        return
    }

    val outerRingR = outerRadius - outerStroke / 2f
    val innerRingR = (outerRadius - vinylPaddingPx * ringProgress + 2.dp.toPx())
        .coerceAtMost(outerRingR - 2.dp.toPx())

    drawCircle(
        color = trackColor.copy(alpha = trackColor.alpha * ringProgress),
        radius = outerRingR,
        center = center,
        style = Stroke(width = outerStroke),
    )
    drawCircle(
        color = innerColor.copy(alpha = innerColor.alpha * ringProgress),
        radius = innerRingR,
        center = center,
        style = Stroke(width = 1.dp.toPx()),
    )

    val sheenTopLeft = Offset(center.x - outerRingR, center.y - outerRingR)
    val sheenSize = Size(outerRingR * 2f, outerRingR * 2f)
    val sheenStroke = Stroke(width = outerStroke, cap = StrokeCap.Round)
    val scaledSheen = sheenColor.copy(alpha = sheenColor.alpha * ringProgress)
    for (startAngle in floatArrayOf(-148f, 32f)) {
        drawArc(
            color = scaledSheen,
            startAngle = startAngle,
            sweepAngle = 56f,
            useCenter = false,
            topLeft = sheenTopLeft,
            size = sheenSize,
            style = sheenStroke,
        )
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
    val offset = (coreRadius * BADGE_COS_45).coerceAtMost(canvasSize.minDimension / 2f - badgeRadiusPx)
    return Offset(cx + offset, cy + offset)
}

/**
 * Verbatim honey-dipper paths from `drawable/icon_vector.xml` (paths 1..6 on a 32x32 viewport,
 * blue halo omitted) parsed once so the badge renders synchronously without drawable load flicker.
 */
private object CreatorHoneyDipperPaths {
    const val VIEWPORT_SIZE = 32f
    const val OPTICAL_CENTER_X = 15.4f
    const val OPTICAL_CENTER_Y = 16.0f

    val handleColor = Color(0xFFF3DEC0)
    val coreColor = Color(0xFF9E4B00)
    val ribColor = Color(0xFFFFE6A8)

    val handle: Path = parse(
        "M24.219,9.573C25.129,8.587 25.064,7.054 24.072,6.148C23.081,5.242 21.539,5.307 20.629,6.293L0.642,27.937C-0.269,28.923 -0.203,30.456 0.788,31.362C1.779,32.268 3.321,32.203 4.232,31.217L24.219,9.573Z",
    )
    val core: Path = parse(
        "M26.657,7.894L22.108,3.737C21.109,2.825 19.556,2.89 18.638,3.884L6.284,17.261C5.367,18.255 5.433,19.8 6.431,20.712L10.981,24.87C11.98,25.782 13.533,25.717 14.451,24.723L26.805,11.346C27.722,10.352 27.656,8.807 26.657,7.894Z",
    )
    val ribs: List<Path> = listOf(
        "M15.895,22.772L8.113,15.661C7.121,14.755 5.58,14.82 4.669,15.807L4.665,15.811C3.754,16.797 3.82,18.331 4.811,19.236L12.594,26.348C13.585,27.253 15.127,27.188 16.038,26.202L16.042,26.198C16.952,25.212 16.887,23.678 15.895,22.772Z",
        "M22.214,19.624L10.739,9.139C9.748,8.233 8.206,8.298 7.295,9.284L7.291,9.289C6.38,10.275 6.446,11.809 7.437,12.715L18.913,23.2C19.904,24.105 21.446,24.04 22.356,23.054L22.36,23.05C23.271,22.064 23.206,20.53 22.214,19.624Z",
        "M26.68,14.783L15.205,4.298C14.214,3.392 12.672,3.457 11.761,4.443L11.757,4.448C10.846,5.434 10.912,6.967 11.903,7.873L23.378,18.358C24.37,19.264 25.912,19.199 26.822,18.213L26.826,18.209C27.737,17.222 27.671,15.689 26.68,14.783Z",
        "M29.434,8.392L21.375,1.028C20.384,0.122 18.842,0.187 17.931,1.173L17.927,1.177C17.017,2.163 17.082,3.697 18.073,4.603L26.133,11.967C27.124,12.873 28.666,12.808 29.577,11.822L29.581,11.817C30.491,10.831 30.426,9.297 29.434,8.392Z",
    ).map(::parse)

    private fun parse(pathData: String): Path = PathParser().parsePathString(pathData).toPath()
}

private fun DrawScope.drawHoneyDipperGlyph(
    center: Offset,
    badgeRadius: Float,
    alpha: Float,
) {
    if (badgeRadius <= 1f || alpha <= 0.01f) return
    val scale = (badgeRadius * 1.46f) / CreatorHoneyDipperPaths.VIEWPORT_SIZE
    val left = center.x - CreatorHoneyDipperPaths.OPTICAL_CENTER_X * scale
    val top = center.y - CreatorHoneyDipperPaths.OPTICAL_CENTER_Y * scale

    withTransform({
        translate(left = left, top = top)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        drawPath(CreatorHoneyDipperPaths.handle, CreatorHoneyDipperPaths.handleColor.copy(alpha = alpha))
        drawPath(CreatorHoneyDipperPaths.core, CreatorHoneyDipperPaths.coreColor.copy(alpha = alpha))
        for (rib in CreatorHoneyDipperPaths.ribs) {
            drawPath(rib, CreatorHoneyDipperPaths.ribColor.copy(alpha = alpha))
        }
    }
}

@Composable
private fun PreviewTile(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        content()
        Text(label, fontSize = 11.sp, color = HachimiTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PreviewAvatar(
    size: AvatarSize,
    gradient: List<Color>,
    isCreator: Boolean = true,
) {
    UserAvatarFrame(size = size, isCreator = isCreator, isBanned = false, onClick = null) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(gradient)))
    }
}

@Composable
private fun UserAvatarShowcasePreviewContent() {
    val colors = HachimiTheme.colorScheme
    val slate = listOf(Color(0xFF455A64), Color(0xFF263238))
    Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("尺寸阶梯 · 创作者角标 (22dp–68dp)", fontSize = 13.sp, color = colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
            listOf(
                AvatarSize.Mini,
                AvatarSize.Reply,
                AvatarSize.Small,
                AvatarSize.Comment,
                AvatarSize.Medium,
                AvatarSize.CreatorCard,
                AvatarSize.List,
                AvatarSize.ProfileCard,
            ).forEach { tier ->
                PreviewTile("${tier.dp.value.toInt()}dp") { PreviewAvatar(tier, slate) }
            }
        }

        Text("极端底色 & 占位状态", fontSize = 13.sp, color = colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            PreviewTile("纯白头像") { PreviewAvatar(AvatarSize.List, listOf(Color(0xFFFFFFFF), Color(0xFFF3F1EE))) }
            PreviewTile("纯黑头像") { PreviewAvatar(AvatarSize.List, listOf(Color(0xFF141414), Color(0xFF000000))) }
            PreviewTile("同色暖橙") { PreviewAvatar(AvatarSize.List, listOf(Color(0xFFFF8640), Color(0xFFE05A18))) }
            PreviewTile("空头像占位") { UserAvatar(avatarUrl = null, size = AvatarSize.List, isCreator = true) }
            PreviewTile("封禁隐藏") { UserAvatar(avatarUrl = null, size = AvatarSize.List, isCreator = true, isBanned = true) }
        }

        Text("个人主页 Hero (120dp)", fontSize = 13.sp, color = colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
            PreviewTile("创作者 · 黑胶双细环") { PreviewAvatar(AvatarSize.HeroCompact, listOf(Color(0xFF3E4C59), Color(0xFF1F2933))) }
            PreviewTile("普通用户 · 主题细边") { PreviewAvatar(AvatarSize.HeroCompact, listOf(Color(0xFF7B8794), Color(0xFF52606D)), isCreator = false) }
            PreviewTile("创作者 · 默认占位") { UserAvatar(avatarUrl = null, size = AvatarSize.HeroCompact, isCreator = true) }
        }
    }
}

@Preview
@Composable
private fun UserAvatarLightPreview() {
    PreviewTheme(darkTheme = false, background = true) { UserAvatarShowcasePreviewContent() }
}

@Preview
@Composable
private fun UserAvatarDarkPreview() {
    PreviewTheme(darkTheme = true, background = true) { UserAvatarShowcasePreviewContent() }
}
