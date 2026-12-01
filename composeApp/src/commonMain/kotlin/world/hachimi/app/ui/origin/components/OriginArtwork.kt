package world.hachimi.app.ui.origin.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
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

// The muted palette the app already uses for cover placeholders; origin works have no
// commercial artwork, so each one gets a deterministic typographic tile instead.
private val ArtworkPalettes = listOf(
    listOf(Color(0xFFF2C14E), Color(0xFFE88FB0)),
    listOf(Color(0xFFE88FB0), Color(0xFF5DB3A0)),
    listOf(Color(0xFF5DB3A0), Color(0xFFF2C14E)),
    listOf(Color(0xFFF2C14E), Color(0xFF5DB3A0)),
)

private fun paletteFor(seed: String): List<Color> {
    val index = ((seed.hashCode() % ArtworkPalettes.size) + ArtworkPalettes.size) % ArtworkPalettes.size
    return ArtworkPalettes[index]
}

/**
 * A typographic tile for an origin work or artist: a deterministic gradient with the first
 * character of the name. It stands in for artwork, not a commercial cover.
 *
 * @since 261201
 */
@Composable
fun OriginArtwork(
    seed: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    glyph: String = seed.take(1),
    glyphStyle: TextStyle = MaterialTheme.typography.headlineMedium,
) {
    val palette = remember(seed) { paletteFor(seed) }
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(palette))
            .drawBehind {
                // A soft highlight in the top-left and a quiet shade at the bottom give the
                // flat gradient some depth without adding another colour.
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(0.30f), Color.Transparent),
                        center = Offset(size.width * 0.12f, 0f),
                        radius = size.maxDimension * 1.15f,
                    )
                )
                val stripeGap = size.minDimension * 0.16f
                var x = -size.height
                while (x < size.width) {
                    drawLine(
                        color = Color.White.copy(0.07f),
                        start = Offset(x, size.height),
                        end = Offset(x + size.height, 0f),
                        strokeWidth = 2.dp.toPx(),
                    )
                    x += stripeGap
                }
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(0.20f)),
                    )
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            style = glyphStyle.copy(
                shadow = Shadow(
                    color = Color.Black.copy(0.24f),
                    offset = Offset(0f, 2f),
                    blurRadius = 10f,
                )
            ),
            color = Color.White.copy(0.94f),
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

/**
 * An origin artist's avatar, or a typographic tile when no licensed avatar is available.
 *
 * @since 261201
 */
@Composable
fun OriginArtistAvatar(
    artist: OriginModule.ArtistBrief,
    size: Dp,
    modifier: Modifier = Modifier,
    glyphStyle: TextStyle = MaterialTheme.typography.headlineSmall,
) {
    val outline = HachimiTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    if (artist.avatarUrl.isNullOrBlank()) {
        OriginArtwork(
            seed = artist.canonicalName.ifBlank { artist.displayName },
            glyph = artist.displayName.take(1),
            modifier = modifier.size(size),
            shape = CircleShape,
            glyphStyle = glyphStyle,
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, outline, CircleShape)
                .background(HachimiTheme.colorScheme.background),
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
    }
}
