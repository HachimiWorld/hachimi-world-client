package world.hachimi.app.ui.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border as foundationBorder
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawModifierNode
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.isUnspecified
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.invalidateSemantics
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.RoundedRectangularShape
import com.kyant.shapes.UnevenRoundedRectangle
import kotlin.math.ceil
import kotlin.math.min
import world.hachimi.app.ui.theme.ContinuousCornerBasedShape

/**
 * Vector inner-stroke border optimized for G2 continuous [RoundedRectangularShape]s.
 *
 * Compose Foundation's built-in `Modifier.border` falls back to `PathOperation.Difference` and a
 * full-size offscreen `ImageBitmap` whenever a [Shape] produces [Outline.Generic] (which all G2
 * continuous rounded shapes do on non-circular bounds). For [RoundedRectangularShape] and
 * [ContinuousCornerBasedShape], we know the exact corner radii and can stroke an inset G2 outline
 * directly on the canvas without offscreen bitmaps or boolean path operations.
 */
@Stable
fun Modifier.border(border: BorderStroke, shape: Shape = RectangleShape): Modifier =
    border(width = border.width, brush = border.brush, shape = shape)

@Stable
fun Modifier.border(width: Dp, color: Color, shape: Shape = RectangleShape): Modifier =
    border(width = width, brush = SolidColor(color), shape = shape)

@Stable
fun Modifier.border(width: Dp, brush: Brush, shape: Shape = RectangleShape): Modifier =
    if (isVectorInsetSupported(shape)) {
        this then RoundedBorderElement(width = width, brush = brush, shape = shape)
    } else {
        foundationBorder(width = width, brush = brush, shape = shape)
    }

private fun isVectorInsetSupported(shape: Shape): Boolean =
    shape is RoundedRectangularShape ||
        shape is ContinuousCornerBasedShape ||
        shape === RectangleShape

private data class RoundedBorderElement(
    val width: Dp,
    val brush: Brush,
    val shape: Shape,
) : ModifierNodeElement<RoundedBorderNode>() {

    override fun create(): RoundedBorderNode = RoundedBorderNode(
        width = width,
        brush = brush,
        shape = shape,
    )

    override fun update(node: RoundedBorderNode) {
        var invalidateCache = false
        var invalidateDrawOnly = false

        if (node.width != width) {
            node.width = width
            invalidateCache = true
        }
        if (node.shape != shape) {
            node.shape = shape
            invalidateCache = true
            node.invalidateSemantics()
        }
        if (node.brush != brush) {
            node.brush = brush
            invalidateDrawOnly = true
        }

        if (invalidateCache) {
            node.invalidateDrawCache()
        } else if (invalidateDrawOnly) {
            node.invalidateDrawOnly()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "border"
        properties["width"] = width
        if (brush is SolidColor) {
            properties["color"] = brush.value
            value = brush.value
        } else {
            properties["brush"] = brush
        }
        properties["shape"] = shape
    }
}

private class RoundedBorderNode(
    var width: Dp,
    var brush: Brush,
    var shape: Shape,
) : DelegatingNode(), SemanticsModifierNode {

    override val shouldAutoInvalidate: Boolean = false

    private val drawNode = delegate(
        CacheDrawModifierNode {
            val rawWidthPx = when (width) {
                Dp.Hairline -> 1f
                Dp.Unspecified -> 0f
                else -> if (width.value < 0f) 0f else ceil(width.toPx())
            }
            val minDimension = size.minDimension
            if (rawWidthPx <= 0f || minDimension <= 0f) {
                return@CacheDrawModifierNode onDrawWithContent {
                    drawContent()
                }
            }

            if (rawWidthPx * 2f > minDimension) {
                val fullOutline = shape.createOutline(size, layoutDirection, this)
                return@CacheDrawModifierNode onDrawWithContent {
                    drawContent()
                    val currentBrush = this@RoundedBorderNode.brush
                    if (currentBrush.isDrawable()) {
                        drawOutline(outline = fullOutline, brush = currentBrush, style = Fill)
                    }
                }
            }

            val strokeWidthPx = min(rawWidthPx, ceil(minDimension * 0.5f))
            val halfStroke = strokeWidthPx * 0.5f
            val borderSize = Size(size.width - strokeWidthPx, size.height - strokeWidthPx)
            val insetOutline = createInsetOutline(
                shape = shape,
                outerSize = size,
                borderSize = borderSize,
                halfStroke = halfStroke,
                layoutDirection = layoutDirection,
                density = this,
            )
            val strokeStyle = Stroke(width = strokeWidthPx)

            onDrawWithContent {
                drawContent()
                val currentBrush = this@RoundedBorderNode.brush
                if (currentBrush.isDrawable()) {
                    translate(left = halfStroke, top = halfStroke) {
                        drawOutline(
                            outline = insetOutline,
                            brush = currentBrush,
                            style = strokeStyle,
                        )
                    }
                }
            }
        }
    )

    fun invalidateDrawCache() {
        drawNode.invalidateDrawCache()
    }

    fun invalidateDrawOnly() {
        drawNode.invalidateDraw()
    }

    override fun SemanticsPropertyReceiver.applySemantics() {
        shape = this@RoundedBorderNode.shape
    }
}

private fun Brush.isDrawable(): Boolean =
    this !is SolidColor || (!value.isUnspecified && value.alpha > 0f)

private fun createInsetOutline(
    shape: Shape,
    outerSize: Size,
    borderSize: Size,
    halfStroke: Float,
    layoutDirection: LayoutDirection,
    density: Density,
): Outline {
    if (shape === RectangleShape) {
        return Outline.Rectangle(Rect(0f, 0f, borderSize.width, borderSize.height))
    }

    val topLeft: Float
    val topRight: Float
    val bottomRight: Float
    val bottomLeft: Float
    val style: RoundedCornerStyle

    when (shape) {
        is RoundedRectangularShape -> {
            val shapeStyle = shape.style ?: return Outline.Rectangle(Rect(0f, 0f, borderSize.width, borderSize.height))
            val corners = shape.corners(outerSize, layoutDirection, density)
            topLeft = (corners.topLeft - halfStroke).coerceAtLeast(0f)
            topRight = (corners.topRight - halfStroke).coerceAtLeast(0f)
            bottomRight = (corners.bottomRight - halfStroke).coerceAtLeast(0f)
            bottomLeft = (corners.bottomLeft - halfStroke).coerceAtLeast(0f)
            style = shapeStyle
        }

        is ContinuousCornerBasedShape -> {
            var topStart = shape.topStart.toPx(outerSize, density)
            var topEnd = shape.topEnd.toPx(outerSize, density)
            var bottomEnd = shape.bottomEnd.toPx(outerSize, density)
            var bottomStart = shape.bottomStart.toPx(outerSize, density)
            val minDim = outerSize.minDimension
            if (topStart + bottomStart > minDim) {
                val scale = minDim / (topStart + bottomStart)
                topStart *= scale
                bottomStart *= scale
            }
            if (topEnd + bottomEnd > minDim) {
                val scale = minDim / (topEnd + bottomEnd)
                topEnd *= scale
                bottomEnd *= scale
            }
            val rawTopLeft = if (layoutDirection == LayoutDirection.Ltr) topStart else topEnd
            val rawTopRight = if (layoutDirection == LayoutDirection.Ltr) topEnd else topStart
            val rawBottomRight = if (layoutDirection == LayoutDirection.Ltr) bottomEnd else bottomStart
            val rawBottomLeft = if (layoutDirection == LayoutDirection.Ltr) bottomStart else bottomEnd
            topLeft = (rawTopLeft - halfStroke).coerceAtLeast(0f)
            topRight = (rawTopRight - halfStroke).coerceAtLeast(0f)
            bottomRight = (rawBottomRight - halfStroke).coerceAtLeast(0f)
            bottomLeft = (rawBottomLeft - halfStroke).coerceAtLeast(0f)
            style = RoundedCornerStyle.Continuous
        }

        else -> return shape.createOutline(borderSize, layoutDirection, density)
    }

    return if (topLeft == topRight && topRight == bottomRight && bottomRight == bottomLeft) {
        RoundedRectangle(
            cornerRadius = topLeft.dp,
            style = style,
        ).createOutline(borderSize, LayoutDirection.Ltr, PxDensity)
    } else {
        UnevenRoundedRectangle(
            topStart = topLeft.dp,
            topEnd = topRight.dp,
            bottomEnd = bottomRight.dp,
            bottomStart = bottomLeft.dp,
            style = style,
        ).createOutline(borderSize, LayoutDirection.Ltr, PxDensity)
    }
}

private val PxDensity = Density(1f)
