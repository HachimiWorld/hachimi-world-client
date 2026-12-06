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
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.PublishModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger
import world.hachimi.app.nav.NavigationRequest
import world.hachimi.app.nav.Route

@KoinViewModel
class ReviewViewModel(
    private val api: ApiClient,
    private val global: GlobalStore
): ViewModel(CoroutineScope(Dispatchers.Default)) {
    private val _navigationRequests = MutableSharedFlow<NavigationRequest>(
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navigationRequests = _navigationRequests.asSharedFlow()

    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    var loading by mutableStateOf(false)
        private set
    var isContributor by mutableStateOf(false)
        private set
    val items = mutableStateListOf<PublishModule.SongPublishReviewBrief>()
    var total by mutableStateOf(0L)
        private set
    var totalPage by mutableStateOf(0)
        private set
    var currentPage by mutableStateOf(0)
        private set
    var pageSize by mutableStateOf(10)
        private set

    fun mounted() {
        if (initializeStatus == InitializeStatus.INIT) {
            load()
        } else {
            load()
        }
    }

    fun dispose() {

    }

    fun retry() {
        initializeStatus = InitializeStatus.INIT
        load()
    }

    private var loadingJob: Job? = null
    private val loadingMutex = Mutex()

    fun load() = viewModelScope.launch {
        loadingMutex.withLock {
            loadingJob?.cancelAndJoin()
            loadingJob = launch {
                loading = true
                try {
                    val resp = api.publishModule.reviewPageContributor(PublishModule.PageReq(currentPage.toLong(), pageSize.toLong()))
                    if (resp.ok) {
                        val data = resp.ok()
                        isContributor = true
                        // All at once: a refresh would otherwise show the empty state for a frame
                        Snapshot.withMutableSnapshot {
                            total = data.total
                            items.clear()
                            items.addAll(data.data)
                        }
                        totalPage = (total / pageSize).toInt() + if (total % pageSize > 0) 1 else 0
                    } else {
                        val data = resp.err()
                        if (data.code == "permission_denied") {
                            isContributor = false
                        } else {
                            global.alert(data.msg)
                            if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.FAILED
                            return@launch
                        }
                    }
                } catch (_: CancellationException) {
                    return@launch
                } catch (e: Throwable) {
                    Logger.e("review", "Failed to fetch review", e)
                    global.alert(e.message)
                    if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.FAILED
                    return@launch
                } finally {
                    loading = false
                }

                if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.LOADED
            }
        }
    }

    fun goToPage(pageIndex: Int) {
        currentPage = pageIndex
        items.clear()
        load()
    }

    fun detail(item: PublishModule.SongPublishReviewBrief) {
        _navigationRequests.tryEmit(
            NavigationRequest.Push(Route.Root.ContributorCenter.ReviewDetail(item.reviewId))
        )
    }

    fun updatePageSize(pageSize: Int) {
        this.pageSize = pageSize
        goToPage(0)
    }
}