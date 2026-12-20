package world.hachimi.app.model

import androidx.compose.runtime.getValue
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
import world.hachimi.app.api.module.CreatorAnalyticsModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger

private const val TAG = "SongAnalyticsVM"

/**
 * ViewModel for single-song analytics inside `ArtworkDetailScreen` (Statistics tab).
 * @since 261218
 */
@KoinViewModel
class SongAnalyticsViewModel(
    private val api: ApiClient,
    private val global: GlobalStore,
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var selectedRange by mutableStateOf(AnalyticsRangeOption.THIRTY_DAYS)
        private set
    var analytics by mutableStateOf<CreatorAnalyticsModule.SongAnalyticsResp?>(null)
        private set

    private var currentSongId: Long = 0L
    private var displayedRange: AnalyticsRangeOption? = null
    private val rangeCache = mutableMapOf<AnalyticsRangeOption, CreatorAnalyticsModule.SongAnalyticsResp>()
    private var fetchJob: Job? = null

    fun mounted(songId: Long) {
        if (currentSongId != songId) {
            fetchJob?.cancel()
            currentSongId = songId
            displayedRange = null
            rangeCache.clear()
            analytics = null
            initializeStatus = InitializeStatus.INIT
            load(songId, selectedRange)
        } else if (initializeStatus == InitializeStatus.INIT) {
            load(songId, selectedRange)
        }
    }

    fun selectRange(range: AnalyticsRangeOption) {
        if (selectedRange == range && analytics != null) return
        selectedRange = range
        val cached = rangeCache[range]
        if (cached != null) {
            analytics = cached
            displayedRange = range
            initializeStatus = InitializeStatus.LOADED
        }
        if (currentSongId > 0L) {
            load(currentSongId, range)
        }
    }

    fun refresh() {
        if (currentSongId > 0L) {
            load(currentSongId, selectedRange)
        }
    }

    fun retry() {
        if (currentSongId <= 0L) return
        if (initializeStatus == InitializeStatus.FAILED) {
            initializeStatus = InitializeStatus.INIT
        }
        load(currentSongId, selectedRange)
    }

    private fun load(songId: Long, range: AnalyticsRangeOption) {
        fetchJob?.cancel()
        refreshing = true
        fetchJob = viewModelScope.launch {
            try {
                val resp = api.creatorAnalyticsModule.song(
                    CreatorAnalyticsModule.SongAnalyticsReq(
                        songId = songId,
                        range = range.apiValue,
                    )
                )
                if (resp.ok) {
                    val data = resp.ok()
                    if (currentSongId == songId) {
                        rangeCache[range] = data
                        if (selectedRange == range) {
                            analytics = data
                            displayedRange = range
                            initializeStatus = InitializeStatus.LOADED
                        }
                    }
                } else {
                    val err = resp.err()
                    global.alert(err.msg)
                    if (currentSongId == songId && selectedRange == range) {
                        if (analytics == null) {
                            initializeStatus = InitializeStatus.FAILED
                        } else {
                            displayedRange?.let { selectedRange = it }
                        }
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e(TAG, "Failed to load song analytics (songId=$songId, range=${range.apiValue})", e)
                global.alert(e.message)
                if (currentSongId == songId && selectedRange == range) {
                    if (analytics == null) {
                        initializeStatus = InitializeStatus.FAILED
                    } else {
                        displayedRange?.let { selectedRange = it }
                    }
                }
            } finally {
                if (currentSongId == songId && (selectedRange == range || displayedRange == selectedRange)) {
                    refreshing = false
                }
            }
        }
    }
}
