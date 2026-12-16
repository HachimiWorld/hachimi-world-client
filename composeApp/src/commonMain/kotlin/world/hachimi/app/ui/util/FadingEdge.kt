package world.hachimi.app.ui.util

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min
import world.hachimi.app.ui.design.components.BackdropProgression
import world.hachimi.app.ui.design.components.edgeMaskStops

private val StartEdgeMaskStops = edgeMaskStops(nearStart = true)
private val EndEdgeMaskStops = edgeMaskStops(nearStart = false)

fun Modifier.fadingEdges(
    topEdgeHeight: Dp = 72.dp,
    bottomEdgeHeight: Dp = 72.dp,
    progression: BackdropProgression = BackdropProgression.Default,
): Modifier = this
    .graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
    }
    .drawWithCache {
        val topStops = if (progression == BackdropProgression.Default) StartEdgeMaskStops else edgeMaskStops(true, progression)
        val bottomStops = if (progression == BackdropProgression.Default) EndEdgeMaskStops else edgeMaskStops(false, progression)

        val topPx = topEdgeHeight.toPx()
        val topBrush = if (topPx > 0f) {
            Brush.verticalGradient(
                colorStops = topStops,
                startY = 0f,
                endY = topPx,
            )
        } else {
            null
        }

        val bottomPx = bottomEdgeHeight.toPx()
        val bottomBrush = if (bottomPx > 0f) {
            Brush.verticalGradient(
                colorStops = bottomStops,
                startY = size.height - bottomPx,
                endY = size.height,
            )
        } else {
            null
        }

        onDrawWithContent {
            drawContent()
            if (topBrush != null) {
                drawRect(
                    brush = topBrush,
                    blendMode = BlendMode.DstIn,
                )
            }
            if (bottomBrush != null) {
                drawRect(
                    brush = bottomBrush,
                    blendMode = BlendMode.DstIn,
                )
            }
        }
    }

fun Modifier.horizontalFadingEdges(
    startEdgeWidth: Dp = 72.dp,
    endEdgeWidth: Dp = 72.dp,
    progression: BackdropProgression = BackdropProgression.Default,
): Modifier = this
    .graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
    }
    .drawWithCache {
        val startStops = if (progression == BackdropProgression.Default) StartEdgeMaskStops else edgeMaskStops(true, progression)
        val endStops = if (progression == BackdropProgression.Default) EndEdgeMaskStops else edgeMaskStops(false, progression)

        val startPx = startEdgeWidth.toPx()
        val startBrush = if (startPx > 0f) {
            Brush.horizontalGradient(
                colorStops = startStops,
                startX = 0f,
                endX = startPx,
            )
        } else {
            null
        }

        val endPx = endEdgeWidth.toPx()
        val endBrush = if (endPx > 0f) {
            Brush.horizontalGradient(
                colorStops = endStops,
                startX = size.width - endPx,
                endX = size.width,
            )
        } else {
            null
        }

        onDrawWithContent {
            drawContent()
            if (startBrush != null) {
                drawRect(
                    brush = startBrush,
                    blendMode = BlendMode.DstIn,
                )
            }
            if (endBrush != null) {
                drawRect(
                    brush = endBrush,
                    blendMode = BlendMode.DstIn,
                )
            }
        }
    }

fun Modifier.fadingEdges(
    scrollState: ScrollState,
    topEdgeHeight: Dp = 72.dp,
    bottomEdgeHeight: Dp = 72.dp,
    progression: BackdropProgression = BackdropProgression.Default,
): Modifier {
    val topStops = if (progression == BackdropProgression.Default) StartEdgeMaskStops else edgeMaskStops(true, progression)
    val bottomStops = if (progression == BackdropProgression.Default) EndEdgeMaskStops else edgeMaskStops(false, progression)
    return this
        // adding layer fixes issue with blending gradient and content
        .graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
        .drawWithContent {
            drawContent()

            val topStartY = scrollState.value.toFloat()
            val topGradientHeight = min(topEdgeHeight.toPx(), topStartY)
            if (topGradientHeight > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = topStops,
                        startY = topStartY,
                        endY = topStartY + topGradientHeight,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }

            val bottomEndY = size.height - scrollState.maxValue + scrollState.value
            val bottomGradientHeight = min(bottomEdgeHeight.toPx(), (scrollState.maxValue - scrollState.value).toFloat())
            if (bottomGradientHeight > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = bottomStops,
                        startY = bottomEndY - bottomGradientHeight,
                        endY = bottomEndY,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
}
