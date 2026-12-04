package world.hachimi.app.ui.origin.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.player.fullscreen.components.rememberAsyncPainterAndColor
import world.hachimi.app.ui.theme.LocalDarkMode
import world.hachimi.app.ui.theme.PreviewTheme

/**
 * Soft atmospheric backdrop sampled from the artist's portrait or the top derivative cover,
 * echoing the full-screen player's ambient diffusion without introducing a hard box edge.
 *
 * @since 261201
 */
@Composable
fun OriginAmbientBackdrop(
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    val dark = LocalDarkMode.current
    val (_, extracted) = rememberAsyncPainterAndColor(imageUrl)
    val base = if (dark) Color(0xFF423F38) else Color(0xFFD9D5CE)
    val tint by animateColorAsState(
        targetValue = extracted ?: base,
        animationSpec = tween(durationMillis = 550),
    )

    Canvas(modifier.fillMaxWidth().height(340.dp)) {
        val peakAlpha = if (dark) 0.24f else 0.16f
        val midAlpha = if (dark) 0.09f else 0.05f
        // Center the halo so its outer radius reaches exact zero alpha at y = 0,
        // avoiding any horizontal seam below the opaque toolbar.
        val centerY = size.height * 0.46f
        val haloRadius = centerY.coerceAtMost(size.width * 0.55f)
        val center = Offset(size.width * 0.18f, centerY)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to tint.copy(alpha = peakAlpha),
                    0.50f to tint.copy(alpha = midAlpha),
                    1.0f to Color.Transparent,
                ),
                center = center,
                radius = haloRadius,
            ),
            radius = haloRadius,
            center = center,
        )
    }
}

/**
 * An origin artist's portrait: their licensed avatar when available, or a sculpted satin
 * monochrome medallion with subtle top-lit rim depth — matching the player's quiet monochrome
 * contrast rather than loud placeholder gradients.
 *
 * @since 261201
 */
@Composable
fun OriginArtistAvatar(
    artist: OriginModule.ArtistBrief,
    size: Dp,
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
) {
    val dark = LocalDarkMode.current
    val scheme = HachimiTheme.colorScheme
    val elevationModifier = if (elevated) {
        Modifier.shadow(
            elevation = 16.dp,
            shape = CircleShape,
            ambientColor = Color.Black.copy(alpha = 0.22f),
            spotColor = Color.Black.copy(alpha = 0.28f),
        )
    } else {
        Modifier
    }

    if (!artist.avatarUrl.isNullOrBlank()) {
        Box(
            modifier = modifier
                .size(size)
                .then(elevationModifier)
                .clip(CircleShape)
                .background(scheme.surface),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .httpHeaders(CoilHeaders)
                    .data(artist.avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = artist.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        val glyph = artist.displayName.trim().take(1).ifEmpty { "♪" }
        val fontSize = (size.value * 0.36f).coerceIn(10f, 40f).sp
        val gradientColors = if (dark) {
            listOf(Color(0xFF45423B), Color(0xFF2D2B26), Color(0xFF1F1E1A))
        } else {
            listOf(Color(0xFFFFFFFF), Color(0xFFF0EDE8), Color(0xFFDFDBD4))
        }

        Box(
            modifier = modifier
                .size(size)
                .then(elevationModifier)
                .clip(CircleShape)
                .background(Brush.linearGradient(gradientColors)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = this.size.minDimension / 2f
                // Subtle machined specular rim highlight on the top arc
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (dark) 0.16f else 0.85f),
                            Color.Transparent,
                            Color.Black.copy(alpha = if (dark) 0.28f else 0.08f),
                        ),
                    ),
                    radius = radius - 0.75.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx()),
                )
                if (size >= 44.dp) {
                    val ringColor = scheme.onSurface.copy(alpha = if (dark) 0.045f else 0.05f)
                    val stroke = Stroke(width = 0.75.dp.toPx())
                    drawCircle(color = ringColor, radius = radius * 0.84f, style = stroke)
                    drawCircle(color = ringColor, radius = radius * 0.70f, style = stroke)
                }
            }
            Text(
                text = glyph,
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

/**
 * A collector's satin-black vinyl pressing with realistic anisotropic studio sheen and a crisp
 * warm-ivory center paper label. Gives coverless original works unmistakable physical craft in
 * both dark and light themes without relying on loud gradients or orange tint pills.
 *
 * @since 261201
 */
@Composable
fun OriginWorkDisc(
    size: Dp,
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    /** Turn the label at 33⅓ rpm, for example while the pointer rests on the card. @since 261204 */
    spinning: Boolean = false,
) {
    val elevationDp = if (elevated) 18.dp else 4.dp
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(spinning) {
        if (spinning) {
            rotation.animateTo(rotation.value + 60f, tween(DiscSpinUpMillis, easing = FastOutLinearInEasing))
            while (true) {
                rotation.animateTo(rotation.value + 360f, tween(DiscRevolutionMillis, easing = LinearEasing))
            }
        } else if (rotation.value % 360f != 0f) {
            // Coast to a stop rather than freezing mid-turn.
            rotation.animateTo(rotation.value + 50f, tween(DiscCoastMillis, easing = LinearOutSlowInEasing))
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = elevationDp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (elevated) 0.30f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (elevated) 0.38f else 0.18f),
            )
            .clip(CircleShape),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Deep obsidian satin vinyl body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF282623),
                        Color(0xFF171614),
                        Color(0xFF0E0D0C),
                    ),
                    center = Offset(center.x * 0.85f, center.y * 0.85f),
                    radius = radius * 1.15f,
                ),
                radius = radius,
                center = center,
            )

            // Anisotropic studio specular light cones across the vinyl grooves
            drawCircle(
                brush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.08f to Color.White.copy(alpha = 0.11f),
                        0.15f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.58f to Color.White.copy(alpha = 0.13f),
                        0.66f to Color.Transparent,
                        1.00f to Color.Transparent,
                    ),
                    center = center,
                ),
                radius = radius * 0.96f,
                center = center,
            )

            // Fine concentric micro-grooves
            val grooveStroke = Stroke(width = 0.65.dp.toPx())
            val grooveRadii = if (size >= 72.dp) {
                floatArrayOf(0.90f, 0.82f, 0.74f, 0.66f, 0.58f, 0.50f)
            } else {
                floatArrayOf(0.84f, 0.70f, 0.56f)
            }
            grooveRadii.forEachIndexed { idx, factor ->
                drawCircle(
                    color = Color.White.copy(alpha = if (idx % 2 == 0) 0.06f else 0.035f),
                    radius = radius * factor,
                    center = center,
                    style = grooveStroke,
                )
            }

            // Outer beveled edge catch-light
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.04f),
                        Color.Black.copy(alpha = 0.45f),
                    ),
                ),
                radius = radius - 0.75.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            // The grooves are concentric and the light is fixed, so only the label shows the turn.
            rotate(rotation.value, pivot = center) {
                // High-contrast warm ivory paper center label (echoes Chip.kt's crisp monochrome craft)
                val labelRadius = radius * 0.34f
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFF6F3EE), Color(0xFFE7E2D8)),
                        start = Offset(center.x - labelRadius, center.y - labelRadius),
                        end = Offset(center.x + labelRadius, center.y + labelRadius),
                    ),
                    radius = labelRadius,
                    center = center,
                )

                // Delicate inner press ring and the faint printed lines of the label
                if (size >= 40.dp) {
                    val ink = Color(0xFF1A1917)
                    drawCircle(
                        color = ink.copy(alpha = 0.14f),
                        radius = labelRadius * 0.78f,
                        center = center,
                        style = Stroke(width = 0.65.dp.toPx()),
                    )
                    val printRadius = labelRadius * 0.56f
                    val printStroke = Stroke(width = (labelRadius * 0.07f).coerceAtLeast(1.dp.toPx()), cap = StrokeCap.Round)
                    drawArc(
                        color = ink.copy(alpha = 0.30f),
                        startAngle = -145f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = Offset(center.x - printRadius, center.y - printRadius),
                        size = Size(printRadius * 2, printRadius * 2),
                        style = printStroke,
                    )
                    drawArc(
                        color = ink.copy(alpha = 0.20f),
                        startAngle = 35f,
                        sweepAngle = 38f,
                        useCenter = false,
                        topLeft = Offset(center.x - printRadius, center.y - printRadius),
                        size = Size(printRadius * 2, printRadius * 2),
                        style = printStroke,
                    )
                }

                // Punched center spindle hole
                val spindleRadius = (radius * 0.085f).coerceAtLeast(1.8.dp.toPx())
                drawCircle(
                    color = Color(0xFF141311),
                    radius = spindleRadius,
                    center = center,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = spindleRadius,
                    center = center,
                    style = Stroke(width = 0.6.dp.toPx()),
                )
            }
        }
    }
}

private const val DiscRevolutionMillis = 1800
private const val DiscSpinUpMillis = 450
private const val DiscCoastMillis = 700

private val PreviewArtist = OriginModule.ArtistBrief(
    id = 1,
    displayName = "周杰伦",
    canonicalName = "Jay Chou",
    avatarUrl = null,
    status = 1,
    songCount = 12,
)

@Preview(name = "Origin emblems · Dark")
@Composable
private fun PreviewOriginEmblemsDark() {
    PreviewTheme(darkTheme = true, background = true) {
        Row(
            Modifier.padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OriginArtistAvatar(artist = PreviewArtist, size = 54.dp)
            OriginArtistAvatar(artist = PreviewArtist, size = 112.dp, elevated = true)
            OriginWorkDisc(size = 46.dp)
            OriginWorkDisc(size = 116.dp, elevated = true)
        }
    }
}

@Preview(name = "Origin emblems · Light")
@Composable
private fun PreviewOriginEmblemsLight() {
    PreviewTheme(darkTheme = false, background = true) {
        Row(
            Modifier.padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OriginArtistAvatar(artist = PreviewArtist, size = 54.dp)
            OriginArtistAvatar(artist = PreviewArtist, size = 112.dp, elevated = true)
            OriginWorkDisc(size = 46.dp)
            OriginWorkDisc(size = 116.dp, elevated = true)
        }
    }
}
