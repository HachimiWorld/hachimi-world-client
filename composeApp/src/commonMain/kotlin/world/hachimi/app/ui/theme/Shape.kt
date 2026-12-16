package world.hachimi.app.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.UnevenRoundedRectangle

/**
 * [CornerBasedShape] adapter delegating outline generation to Kyant0/Shapes' G2 continuous
 * [RoundedRectangle] and [UnevenRoundedRectangle], so Material3's [Shapes] tokens also render
 * with G2 continuous curvature.
 */
@Immutable
class ContinuousCornerBasedShape(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
) : CornerBasedShape(
    topStart = topStart,
    topEnd = topEnd,
    bottomEnd = bottomEnd,
    bottomStart = bottomStart,
) {
    constructor(corner: CornerSize) : this(corner, corner, corner, corner)
    constructor(size: Dp) : this(CornerSize(size))

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        return if (topStart == topEnd && topEnd == bottomEnd && bottomEnd == bottomStart) {
            RoundedRectangle(topStart.dp).createOutline(size, layoutDirection, PxDensity)
        } else {
            UnevenRoundedRectangle(
                topStart = topStart.dp,
                topEnd = topEnd.dp,
                bottomEnd = bottomEnd.dp,
                bottomStart = bottomStart.dp,
            ).createOutline(size, layoutDirection, PxDensity)
        }
    }

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ): CornerBasedShape = ContinuousCornerBasedShape(
        topStart = topStart,
        topEnd = topEnd,
        bottomEnd = bottomEnd,
        bottomStart = bottomStart,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ContinuousCornerBasedShape) return false
        if (topStart != other.topStart) return false
        if (topEnd != other.topEnd) return false
        if (bottomEnd != other.bottomEnd) return false
        if (bottomStart != other.bottomStart) return false
        return true
    }

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        return result
    }

    override fun toString(): String {
        return "ContinuousCornerBasedShape(topStart=$topStart, topEnd=$topEnd, bottomEnd=$bottomEnd, bottomStart=$bottomStart)"
    }
}

private val PxDensity = Density(1f)

internal val HachimiMaterialShapes = Shapes(
    extraSmall = ContinuousCornerBasedShape(4.dp),
    small = ContinuousCornerBasedShape(8.dp),
    medium = ContinuousCornerBasedShape(12.dp),
    large = ContinuousCornerBasedShape(16.dp),
    extraLarge = ContinuousCornerBasedShape(28.dp),
)
