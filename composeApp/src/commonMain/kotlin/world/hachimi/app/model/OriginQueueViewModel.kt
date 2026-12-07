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
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger

/** Which kind of origin entry a contributor page is about. @since 261204 */
enum class OriginReviewKind { WORK, ARTIST }

/**
 * The contributor's queue of unverified origin works and artists, entries with more songs first.
 *
 * @since 261204
 */
@KoinViewModel
class OriginQueueViewModel(
    private val api: ApiClient,
    private val global: GlobalStore,
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    var kind by mutableStateOf(OriginReviewKind.WORK)
        private set
    val works = mutableStateListOf<OriginModule.WorkBrief>()
    val artists = mutableStateListOf<OriginModule.ArtistBrief>()
    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    var nextCursor by mutableStateOf<String?>(null)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var loadMoreFailed by mutableStateOf(false)
        private set

    private var loadJob: Job? = null

    /** Reloads on every visit, so entries handled on their page are gone when coming back. */
    fun mounted() {
        if (!global.isLoggedIn) return
        load()
    }

    fun retry() = load()

    fun selectKind(value: OriginReviewKind) {
        if (value == kind) return
        kind = value
        load()
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val current = kind
            val empty = if (current == OriginReviewKind.WORK) works.isEmpty() else artists.isEmpty()
            if (empty) initializeStatus = InitializeStatus.INIT
            loadMoreFailed = false
            try {
                nextCursor = fetch(current, null, replace = true)
                initializeStatus = InitializeStatus.LOADED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e(TAG, "Failed to load the origin queue", e)
                initializeStatus = InitializeStatus.FAILED
            }
        }
    }

    fun loadMore() {
        val cursor = nextCursor ?: return
        if (initializeStatus != InitializeStatus.LOADED || loadingMore) return
        val current = kind
        viewModelScope.launch {
            loadingMore = true
            loadMoreFailed = false
            try {
                val next = fetch(current, cursor, replace = false)
                if (current == kind) nextCursor = next
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e(TAG, "Failed to load more origin entries", e)
                loadMoreFailed = true
            } finally {
                loadingMore = false
            }
        }
    }

    /** Fills the list for [kind] and returns the next cursor. */
    private suspend fun fetch(kind: OriginReviewKind, cursor: String?, replace: Boolean): String? = when (kind) {
        OriginReviewKind.WORK -> {
            val resp = api.originModule.listWorksForContributor(OriginModule.STATUS_UNVERIFIED, cursor, PAGE_SIZE)
            if (!resp.ok) error(resp.err().msg)
            val data = resp.ok()
            if (replace) works.clear()
            val known = works.mapTo(HashSet()) { it.id }
            works.addAll(data.items.filter { known.add(it.id) })
            data.nextCursor
        }
        OriginReviewKind.ARTIST -> {
            val resp = api.originModule.listArtistsForContributor(OriginModule.STATUS_UNVERIFIED, cursor, PAGE_SIZE)
            if (!resp.ok) error(resp.err().msg)
            val data = resp.ok()
            if (replace) artists.clear()
            val known = artists.mapTo(HashSet()) { it.id }
            artists.addAll(data.items.filter { known.add(it.id) })
            data.nextCursor
        }
    }

    private companion object {
        const val TAG = "origin_queue"
        const val PAGE_SIZE = 20L
    }
}
