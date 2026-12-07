package world.hachimi.app.ui.design.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import world.hachimi.app.ui.design.HachimiTheme

// Haze compares the Styles built here by identity, so each one is remembered per surface color
// rather than rebuilt on every recomposition.

/**
 * Frosted glass for cards and the mini player: a heavy blur of what lies behind, tinted with the
 * surface color over an opaque surface background.
 */
@Composable
fun frostedSurfaceStyle(): HazeBlurStyle {
    val surface = HachimiTheme.colorScheme.surface
    return remember(surface) {
        HazeBlurStyle {
            backgroundColor(surface.copy(alpha = 1f))
            blurRadius(80.dp)
            colorEffects(listOf(HazeColorEffect.tint(surface)))
        }
    }
}

/** Frosted glass for small chips over artwork, such as tag badges: a light blur in the surface color. */
@Composable
fun frostedChipStyle(): HazeBlurStyle {
    val surface = HachimiTheme.colorScheme.surface
    return remember(surface) {
        HazeBlurStyle {
            backgroundColor(surface)
            blurRadius(12.dp)
            colorEffects(listOf(HazeColorEffect.tint(surface)))
        }
    }
}
