package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.PublishModule
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger

enum class ArtworkVisibilityFilter {
    ALL,
    PUBLIC,
    PRIVATE,
    ATTENTION,
}

@KoinViewModel
class PublishedTabViewModel(
    private val api: ApiClient,
    private val global: GlobalStore
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    var loading by mutableStateOf(false)
        private set
    var total by mutableStateOf(0L)
        private set
    var songs by mutableStateOf<List<SongModule.PublicSongDetail>>(emptyList())
        private set

    /** Creator's reserved/active JMID prefix (e.g. `"KIMI"`), if any. */
    var jmidPrefix by mutableStateOf<String?>(null)
        private set

    /** Uppercase display IDs of songs that currently have an in-flight modification review. */
    var pendingReviewDisplayIds by mutableStateOf<Set<String>>(emptySet())
        private set

    /** Total number of pending submissions across the creator's account. */
    var pendingSubmissionCount by mutableStateOf(0)
        private set

    var filter by mutableStateOf(ArtworkVisibilityFilter.ALL)
        private set
    var searchQuery by mutableStateOf("")
        private set

    fun mounted() {
        load()
    }

    fun dispose() {}

    fun retry() {
        if (initializeStatus == InitializeStatus.FAILED) {
            initializeStatus = InitializeStatus.INIT
            load()
        }
    }

    fun updateFilter(next: ArtworkVisibilityFilter) {
        filter = next
    }

    fun updateSearchQuery(next: String) {
        searchQuery = next
    }

    fun load() {
        val uid = global.userInfo?.uid ?: return
        loading = true
        viewModelScope.launch {
            try {
                coroutineScope {
                    val firstPageDeferred = async {
                        api.songModule.pageByUser(
                            SongModule.PageByUserReq(userId = uid, page = 0L, size = PAGE_FETCH_SIZE)
                        )
                    }
                    val prefixDeferred = async {
                        runCatching { api.publishModule.jmidMine() }.getOrNull()
                    }
                    val reviewsDeferred = async {
                        runCatching {
                            api.publishModule.reviewPage(PublishModule.PageReq(pageIndex = 0L, pageSize = 50L))
                        }.getOrNull()
                    }

                    val firstResp = firstPageDeferred.await()
                    if (!firstResp.ok) {
                        val err = firstResp.err()
                        global.alert(err.msg)
                        if (initializeStatus == InitializeStatus.INIT) {
                            initializeStatus = InitializeStatus.FAILED
                        }
                        return@coroutineScope
                    }

                    val firstData = firstResp.ok()
                    val allSongs = ArrayList<SongModule.PublicSongDetail>(firstData.songs.size)
                    allSongs.addAll(firstData.songs)

                    // Fetch remaining pages up to MAX_PREFETCH_PAGES so client-side filter & search cover the catalog
                    val totalPages = ((firstData.total + PAGE_FETCH_SIZE - 1) / PAGE_FETCH_SIZE)
                        .coerceAtMost(MAX_PREFETCH_PAGES)
                    for (pageIdx in 1L until totalPages) {
                        val nextResp = runCatching {
                            api.songModule.pageByUser(
                                SongModule.PageByUserReq(userId = uid, page = pageIdx, size = PAGE_FETCH_SIZE)
                            )
                        }.getOrNull()
                        if (nextResp != null && nextResp.ok) {
                            allSongs.addAll(nextResp.ok().songs)
                        } else {
                            break
                        }
                    }

                    val prefixResp = prefixDeferred.await()
                    val resolvedPrefix = if (prefixResp != null && prefixResp.ok) {
                        prefixResp.ok().jmidPrefix
                    } else {
                        jmidPrefix
                    }

                    val reviewsResp = reviewsDeferred.await()
                    val pendingReviews = if (reviewsResp != null && reviewsResp.ok) {
                        reviewsResp.ok().data.filter {
                            it.status == PublishModule.SongPublishReviewBrief.STATUS_PENDING
                        }
                    } else {
                        emptyList()
                    }
                    val pendingDisplaySet = pendingReviews
                        .mapTo(LinkedHashSet()) { it.displayId.uppercase() }

                    Snapshot.withMutableSnapshot {
                        total = firstData.total
                        songs = allSongs.distinctBy { it.id }
                        jmidPrefix = resolvedPrefix
                        pendingReviewDisplayIds = pendingDisplaySet
                        pendingSubmissionCount = pendingReviews.size
                        if (initializeStatus == InitializeStatus.INIT) {
                            initializeStatus = InitializeStatus.LOADED
                        }
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("published", "Failed to fetch published songs", e)
                global.alert(e.message)
                if (initializeStatus == InitializeStatus.INIT) {
                    initializeStatus = InitializeStatus.FAILED
                }
            } finally {
                loading = false
            }
        }
    }

    companion object {
        private const val PAGE_FETCH_SIZE = 50L
        private const val MAX_PREFETCH_PAGES = 4L
    }
}
