package world.hachimi.app.ui.design.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import world.hachimi.app.ui.design.HachimiTheme

/**
 * Multi-stop eased gradient backdrop ported from Yawn (`EdgeBackdrop.kt`).
 *
 * Replaces 2-stop linear gradients with a [GRADIENT_STEPS]-step eased curve so edge scrims and
 * content masks fade smoothly without Mach-band creases at either boundary.
 */
@Composable
fun TopBarBackdrop(
    totalHeight: Dp,
    modifier: Modifier = Modifier,
    color: Color = HachimiTheme.colorScheme.background.copy(alpha = BACKDROP_ALPHA),
    progression: BackdropProgression = BackdropProgression.Default,
) {
    EdgeGradient(
        totalHeight = totalHeight,
        color = color,
        top = true,
        progression = progression,
        modifier = modifier,
    )
}

/** Eased gradient behind bottom controls, fading upward into the page content. */
@Composable
fun BottomBarBackdrop(
    totalHeight: Dp,
    modifier: Modifier = Modifier,
    color: Color = HachimiTheme.colorScheme.background.copy(alpha = BACKDROP_ALPHA),
    progression: BackdropProgression = BackdropProgression.Default,
) {
    EdgeGradient(
        totalHeight = totalHeight,
        color = color,
        top = false,
        progression = progression,
        modifier = modifier,
    )
}

@Composable
private fun EdgeGradient(
    totalHeight: Dp,
    color: Color,
    top: Boolean,
    progression: BackdropProgression,
    modifier: Modifier = Modifier,
) {
    val brush = remember(color, top, progression) {
        edgeGradientBrush(color = color, top = top, progression = progression)
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(totalHeight)
            .background(brush),
    )
}

/**
 * Vertical edge scrim brush: [color] stays at full strength for the
 * [BackdropProgression.platformFraction] nearest the edge ([top] or bottom), then fades out along
 * [BackdropProgression.easing] over the remainder of `[startY, endY]`.
 */
fun edgeGradientBrush(
    color: Color,
    top: Boolean,
    startY: Float = 0f,
    endY: Float = Float.POSITIVE_INFINITY,
    progression: BackdropProgression = BackdropProgression.Default,
): Brush = Brush.verticalGradient(
    colorStops = edgeGradientStops(color, nearStart = top, progression = progression),
    startY = startY,
    endY = endY,
)

/**
 * Horizontal edge scrim brush: [color] stays at full strength for the
 * [BackdropProgression.platformFraction] nearest the edge ([start] or end), then fades out along
 * [BackdropProgression.easing] over the remainder of `[startX, endX]`.
 */
fun horizontalEdgeGradientBrush(
    color: Color,
    start: Boolean,
    startX: Float = 0f,
    endX: Float = Float.POSITIVE_INFINITY,
    progression: BackdropProgression = BackdropProgression.Default,
): Brush = Brush.horizontalGradient(
    colorStops = edgeGradientStops(color, nearStart = start, progression = progression),
    startX = startX,
    endX = endX,
)

/**
 * Color stops for a `BlendMode.DstIn` alpha mask along an edge: `alpha = 0` at the outer edge and
 * `alpha = 1` at the inner content boundary, following `1 - easing(u)` so the masked content over a
 * solid background matches [edgeGradientBrush] pixel-for-pixel.
 */
fun edgeMaskStops(
    nearStart: Boolean,
    progression: BackdropProgression = BackdropProgression.Default,
): Array<Pair<Float, Color>> {
    if (progression.platformFraction >= 1f) {
        return arrayOf(0f to Color.Transparent, 1f to Color.Transparent)
    }
    val fadeSpanFraction = 1f - progression.platformFraction
    val fadeStops = Array(GRADIENT_STEPS + 1) { index ->
        val fadeFraction = index.toFloat() / GRADIENT_STEPS
        if (nearStart) {
            val pos = progression.platformFraction + fadeSpanFraction * fadeFraction
            val visibility = 1f - progression.easing.transform(1f - fadeFraction)
            pos to Color.Black.copy(alpha = visibility.coerceIn(0f, 1f))
        } else {
            val pos = fadeSpanFraction * fadeFraction
            val visibility = 1f - progression.easing.transform(fadeFraction)
            pos to Color.Black.copy(alpha = visibility.coerceIn(0f, 1f))
        }
    }
    return if (nearStart) {
        if (progression.platformFraction > 0f) arrayOf(0f to Color.Transparent) + fadeStops else fadeStops
    } else {
        if (progression.platformFraction > 0f) fadeStops + arrayOf(1f to Color.Transparent) else fadeStops
    }
}

private fun edgeGradientStops(
    overlayColor: Color,
    nearStart: Boolean,
    progression: BackdropProgression,
): Array<Pair<Float, Color>> {
    if (progression.platformFraction >= 1f) {
        return arrayOf(0f to overlayColor, 1f to overlayColor)
    }
    val fadeSpanFraction = 1f - progression.platformFraction
    val fadeStops = Array(GRADIENT_STEPS + 1) { index ->
        val fadeFraction = index.toFloat() / GRADIENT_STEPS
        if (nearStart) {
            val pos = progression.platformFraction + fadeSpanFraction * fadeFraction
            val alpha = (overlayColor.alpha * progression.easing.transform(1f - fadeFraction)).coerceIn(0f, 1f)
            pos to overlayColor.copy(alpha = alpha)
        } else {
            val pos = fadeSpanFraction * fadeFraction
            val alpha = (overlayColor.alpha * progression.easing.transform(fadeFraction)).coerceIn(0f, 1f)
            pos to overlayColor.copy(alpha = alpha)
        }
    }
    return if (nearStart) {
        if (progression.platformFraction > 0f) arrayOf(0f to overlayColor) + fadeStops else fadeStops
    } else {
        if (progression.platformFraction > 0f) fadeStops + arrayOf(1f to overlayColor) else fadeStops
    }
}

/** [platformFraction] is the part nearest the edge that stays at full strength before fading. */
@Immutable
data class BackdropProgression(
    val platformFraction: Float = 0f,
    val easing: Easing = DefaultEasing,
) {
    init {
        require(platformFraction in 0f..1f) { "platformFraction must be between 0 and 1." }
    }

    companion object {
        val DefaultEasing: Easing = CubicBezierEasing(0.2f, 0f, 0.7f, 1f)
        val Default = BackdropProgression(platformFraction = 0f, easing = DefaultEasing)
    }
}

const val BACKDROP_ALPHA = 0.45f
private const val GRADIENT_STEPS = 24
