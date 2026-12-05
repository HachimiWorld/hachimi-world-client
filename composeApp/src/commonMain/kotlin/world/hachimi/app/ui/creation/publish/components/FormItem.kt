package world.hachimi.app.ui.creation.publish.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.publish_badge_optional
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.model.PublishFieldError
import world.hachimi.app.ui.LocalWindowSize
import world.hachimi.app.ui.design.HachimiTheme
import world.hachimi.app.ui.design.components.Icon
import world.hachimi.app.ui.design.components.LocalContentColor
import world.hachimi.app.ui.design.components.Surface
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.ui.util.WindowSize

@Composable
fun resolveFieldError(error: PublishFieldError?): String? = when (error) {
    null -> null
    is PublishFieldError.Message -> error.text
    is PublishFieldError.Resource -> stringResource(error.res, *error.args.toTypedArray())
}

@Composable
fun FormItem(
    header: @Composable RowScope.() -> Unit,
    subtitle: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
    required: Boolean? = null,
    headerEnd: (@Composable RowScope.() -> Unit)? = null,
    error: String? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(
                    LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(
                        color = HachimiTheme.colorScheme.onSurface,
                    )
                ) {
                    header()
                }
                if (required == true) {
                    Text(
                        text = "*",
                        style = MaterialTheme.typography.labelLarge,
                        color = HachimiTheme.colorScheme.primary.copy(alpha = 0.85f),
                    )
                } else if (required == false) {
                    Text(
                        text = stringResource(Res.string.publish_badge_optional),
                        style = MaterialTheme.typography.labelSmall,
                        color = HachimiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    )
                }
            }
            headerEnd?.invoke(this)
        }
        subtitle?.let {
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.bodySmall.copy(
                    color = HachimiTheme.colorScheme.onSurfaceVariant,
                ),
                LocalContentColor provides HachimiTheme.colorScheme.onSurfaceVariant,
            ) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    it()
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        content()
        InlineFieldError(error)
    }
}

@Composable
fun InlineFieldError(
    error: String?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = error != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Error,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = error.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/**
 * Settings-style section container:
 * section title sits outside on the warm canvas above a clean borderless rounded surface card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    optional: Boolean = false,
    headerAction: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isWide = LocalWindowSize.current.width >= WindowSize.COMPACT
    val innerPadding = if (isWide) 20.dp else 16.dp
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = HachimiTheme.colorScheme.onSurface,
                )
                if (optional) {
                    Text(
                        text = stringResource(Res.string.publish_badge_optional),
                        style = MaterialTheme.typography.labelSmall,
                        color = HachimiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    )
                }
            }
            if (headerAction != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = headerAction,
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = HachimiTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(innerPadding),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                content = content,
            )
        }
    }
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(HachimiTheme.colorScheme.outline.copy(alpha = 0.45f)),
    )
}
