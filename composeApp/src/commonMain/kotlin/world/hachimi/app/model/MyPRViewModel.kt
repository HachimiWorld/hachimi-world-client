package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.PublishModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger

enum class SubmissionStatusFilter {
    ALL,
    PENDING,
    APPROVED,
    REJECTED,
}

@KoinViewModel
class MyPRViewModel(
    private val global: GlobalStore,
    private val api: ApiClient
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    var loading by mutableStateOf(false)
        private set
    var total by mutableStateOf(0L)
        private set
    private val _items = mutableStateListOf<PublishModule.SongPublishReviewBrief>()
    val items: List<PublishModule.SongPublishReviewBrief> = _items

    private var page: Int = 0
    private var pageSize: Int = 50
    var loadingMore by mutableStateOf(false)
        private set
    var noMoreData by mutableStateOf(false)
        private set

    var filter by mutableStateOf(SubmissionStatusFilter.ALL)
        private set
    var searchQuery by mutableStateOf("")
        private set

    fun mounted() {
        refresh()
    }

    fun dispose() {}

    fun updateFilter(next: SubmissionStatusFilter) {
        filter = next
    }

    fun updateSearchQuery(next: String) {
        searchQuery = next
    }

    fun retry() {
        if (initializeStatus == InitializeStatus.FAILED) {
            initializeStatus = InitializeStatus.INIT
            refresh()
        }
    }

    fun refresh() = viewModelScope.launch {
        loading = true
        try {
            val resp = api.publishModule.reviewPage(PublishModule.PageReq(0, pageSize.toLong()))
            if (resp.ok) {
                val data = resp.ok()
                // All at once: a refresh would otherwise show the empty state for a frame
                Snapshot.withMutableSnapshot {
                    page = 0
                    total = data.total
                    _items.clear()
                    _items.addAll(data.data)
                    noMoreData = data.data.size < data.pageSize
                    if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.LOADED
                }
            } else {
                val err = resp.err()
                global.alert(err.msg)
                if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.FAILED
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            global.alert(e.message)
            Logger.e("my_artwork", "Failed to fetch my submissions", e)
            if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.FAILED
        } finally {
            loading = false
        }
    }

    fun loadMore() = viewModelScope.launch {
        if (loadingMore || noMoreData) return@launch
        loadingMore = true
        try {
            val nextPageIndex = page + 1
            val resp = api.publishModule.reviewPage(PublishModule.PageReq(nextPageIndex.toLong(), pageSize.toLong()))
            if (resp.ok) {
                val data = resp.ok()
                Snapshot.withMutableSnapshot {
                    total = data.total
                    _items.addAll(data.data)
                    page = nextPageIndex
                    if (data.data.size < data.pageSize) {
                        noMoreData = true
                    }
                }
            } else {
                val err = resp.err()
                global.alert(err.msg)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            global.alert(e.message)
            Logger.e("my_artwork", "Failed to fetch more submissions", e)
        } finally {
            loadingMore = false
        }
    }
}
