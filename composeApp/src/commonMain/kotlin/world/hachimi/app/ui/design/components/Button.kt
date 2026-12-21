package world.hachimi.app.ui.design.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.theme.PreviewTheme

val buttonLabelTextStyle = TextStyle(
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 24.sp
)

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    shape: Shape = RoundedCornerShape(12.dp),
    color: Color = HachimiTheme.colorScheme.surface,
    contentColor: Color = HachimiTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    loading: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    // Disabled buttons drop their own colors, so an accent button doesn't still look pressable;
    // loading buttons keep a softened tint of their own color with a spinner instead of turning flat gray.
    val onSurface = HachimiTheme.colorScheme.onSurface
    val containerColor = when {
        loading -> if (color == Color.Transparent) color else color.copy(alpha = 0.72f)
        enabled || color == Color.Transparent -> color
        else -> onSurface.copy(alpha = 0.08f)
    }
    val labelColor = if (enabled || loading) contentColor else onSurface.copy(alpha = 0.38f)
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        contentColor = labelColor,
    ) {
        Row(
            Modifier.clickable(onClick = onClick, enabled = enabled && !loading, role = Role.Button).padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(
                LocalContentColor provides labelColor,
                LocalTextStyle provides buttonLabelTextStyle
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = labelColor,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                content()
            }
        }
    }
}

@Composable
fun AccentButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    shape: Shape = RoundedCornerShape(12.dp),
    enabled: Boolean = true,
    loading: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        contentPadding = contentPadding,
        shape = shape,
        color = HachimiTheme.colorScheme.primary,
        contentColor = HachimiTheme.colorScheme.onSurfaceReverse,
        enabled = enabled,
        loading = loading,
        content = content
    )
}

@Composable
fun SubtleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    shape: Shape = RoundedCornerShape(12.dp),
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        contentPadding = contentPadding,
        shape = shape,
        color = HachimiTheme.colorScheme.primaryContainer,
        contentColor = HachimiTheme.colorScheme.primary,
        enabled = enabled,
        content = content
    )
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    shape: Shape = RoundedCornerShape(12.dp),
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        contentPadding = contentPadding,
        shape = shape,
        color = Color.Transparent,
        contentColor = HachimiTheme.colorScheme.primary,
        enabled = enabled,
        content = content
    )
}

@Preview
@Composable
private fun PreviewButton() {
    PreviewTheme(background = true) {
        Button(onClick = {}) {
            Text("Button")
        }
    }
}

@Preview
@Composable
private fun PreviewAccentButton() {
    PreviewTheme(background = true) {
        AccentButton(onClick = {}) {
            Text("Button")
        }
    }
}

@Preview(name = "AccentButton · Loading Light")
@Composable
private fun PreviewAccentButtonLoadingLight() {
    PreviewTheme(darkTheme = false, background = true) {
        AccentButton(onClick = {}, loading = true) {
            Text("登录")
        }
    }
}

@Preview(name = "AccentButton · Loading Dark")
@Composable
private fun PreviewAccentButtonLoadingDark() {
    PreviewTheme(darkTheme = true, background = true) {
        AccentButton(onClick = {}, loading = true) {
            Text("登录")
        }
    }
}

@Preview
@Composable
private fun PreviewSubtleButton() {
    PreviewTheme(background = true) {
        SubtleButton(onClick = {}) {
            Text("Button")
        }
    }
}

@Preview
@Composable
private fun PreviewTextButton() {
    PreviewTheme(background = true) {
        TextButton(onClick = {}) {
            Text("Button")
        }
    }
}