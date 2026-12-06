package world.hachimi.app.ui.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_no_more
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.ui.design.components.CircularProgressIndicator
import world.hachimi.app.ui.design.components.Text

private enum class LoadMoreState { Idle, Loading, End }

/** The end of a paged list: a spinner while the next page loads, then "no more" once there is none. */
@Composable
fun LoadMoreItem(
    modifier: Modifier = Modifier,
    hasMore: Boolean,
    isLoading: Boolean = false,
) {
    val state = when {
        isLoading -> LoadMoreState.Loading
        !hasMore -> LoadMoreState.End
        else -> LoadMoreState.Idle
    }
    Crossfade(state, modifier.fillMaxWidth().height(60.dp)) { shown ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (shown) {
                LoadMoreState.Loading -> CircularProgressIndicator()
                LoadMoreState.End -> Text(
                    text = stringResource(Res.string.common_no_more),
                    style = MaterialTheme.typography.bodySmall,
                )
                LoadMoreState.Idle -> Unit
            }
        }
    }
}
