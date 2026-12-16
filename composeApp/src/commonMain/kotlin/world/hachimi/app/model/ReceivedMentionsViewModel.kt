package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.MessageModule
import world.hachimi.app.api.module.ReceivedMentionItem
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger
import kotlin.time.Instant

/**
 * Cursor-paged ViewModel for the "@ 我的" (`received_mentions`) message channel.
 *
 * @since 261216
 */
@KoinViewModel
class ReceivedMentionsViewModel(
    private val api: ApiClient,
    private val messageCenter: MessageCenterStore,
) : ViewModel(CoroutineScope(Dispatchers.Default)) {

    /** Newest first. */
    val items = mutableStateListOf<ReceivedMentionItem>()
    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    var hasMore by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var loadMoreFailed by mutableStateOf(false)
        private set
    /** Mentions after this are new. Null if unknown, then nothing is marked new. */
    var newSince by mutableStateOf<Instant?>(null)
        private set

    private var nextCursor: String? = null
    private var loadJob: Job? = null

    fun mounted() {
        if (initializeStatus == InitializeStatus.INIT && loadJob == null) load()
    }

    fun retry() {
        if (initializeStatus == InitializeStatus.FAILED) load()
    }

    private fun load() {
        loadJob = viewModelScope.launch {
            initializeStatus = InitializeStatus.INIT
            try {
                newSince = messageCenter.openChannel(MessageModule.CHANNEL_MENTION)
                val page = fetch(null)
                items.clear()
                items.addAll(page.items)
                nextCursor = page.nextCursor
                hasMore = page.nextCursor != null
                initializeStatus = InitializeStatus.LOADED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e(TAG, "Failed to load received mentions", e)
                initializeStatus = InitializeStatus.FAILED
            }
        }
    }

    fun loadMore() {
        if (initializeStatus != InitializeStatus.LOADED || !hasMore || loadingMore) return
        val cursor = nextCursor ?: return
        viewModelScope.launch {
            loadingMore = true
            loadMoreFailed = false
            try {
                val page = fetch(cursor)
                val known = items.mapTo(HashSet()) { it.id }
                items.addAll(page.items.filter { it.id !in known })
                nextCursor = page.nextCursor
                hasMore = page.nextCursor != null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e(TAG, "Failed to load more received mentions", e)
                loadMoreFailed = true
            } finally {
                loadingMore = false
            }
        }
    }

    private suspend fun fetch(cursor: String?): MessageModule.ReceivedMentionsResp {
        val resp = api.messageModule.receivedMentions(
            MessageModule.ReceivedMentionsReq(
                cursor = cursor,
                limit = PAGE_SIZE,
            )
        )
        if (!resp.ok) error(resp.err().msg)
        return resp.ok()
    }

    fun isNew(item: ReceivedMentionItem): Boolean = newSince?.let { item.createTime > it } ?: false

    companion object {
        private const val TAG = "received_mentions"
        private const val PAGE_SIZE = 20
    }
}
