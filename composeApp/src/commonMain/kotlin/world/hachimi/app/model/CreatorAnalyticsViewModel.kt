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

private const val TAG = "CreatorAnalyticsVM"

/**
 * ViewModel for the Creator Center overview playback analytics tab.
 * @since 261218
 */
@KoinViewModel
class CreatorAnalyticsViewModel(
    private val api: ApiClient,
    private val global: GlobalStore,
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var selectedRange by mutableStateOf(AnalyticsRangeOption.THIRTY_DAYS)
        private set
    var selectedSort by mutableStateOf(AnalyticsSongSort.PERIOD_PLAYS)
        private set
    var overview by mutableStateOf<CreatorAnalyticsModule.OverviewResp?>(null)
        private set

    private var displayedRange: AnalyticsRangeOption? = null
    private val rangeCache = mutableMapOf<AnalyticsRangeOption, CreatorAnalyticsModule.OverviewResp>()
    private var fetchJob: Job? = null

    fun mounted() {
        if (initializeStatus == InitializeStatus.INIT) {
            load(selectedRange, force = false)
        }
    }

    fun selectRange(range: AnalyticsRangeOption) {
        if (selectedRange == range && overview != null) return
        selectedRange = range
        val cached = rangeCache[range]
        if (cached != null) {
            overview = cached
            displayedRange = range
            initializeStatus = InitializeStatus.LOADED
            load(range, force = false)
        } else {
            load(range, force = true)
        }
    }

    fun selectSort(sort: AnalyticsSongSort) {
        selectedSort = sort
    }

    fun refresh() {
        load(selectedRange, force = true)
    }

    fun retry() {
        if (initializeStatus == InitializeStatus.FAILED) {
            initializeStatus = InitializeStatus.INIT
        }
        load(selectedRange, force = true)
    }

    private fun load(range: AnalyticsRangeOption, force: Boolean) {
        fetchJob?.cancel()
        if (overview == null && !force) {
            initializeStatus = InitializeStatus.INIT
        }
        refreshing = true
        fetchJob = viewModelScope.launch {
            try {
                val resp = api.creatorAnalyticsModule.overview(
                    CreatorAnalyticsModule.OverviewReq(range = range.apiValue)
                )
                if (resp.ok) {
                    val data = resp.ok()
                    rangeCache[range] = data
                    if (selectedRange == range) {
                        overview = data
                        displayedRange = range
                        initializeStatus = InitializeStatus.LOADED
                    }
                } else {
                    val err = resp.err()
                    global.alert(err.msg)
                    if (selectedRange == range) {
                        if (overview == null) {
                            initializeStatus = InitializeStatus.FAILED
                        } else {
                            displayedRange?.let { selectedRange = it }
                        }
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e(TAG, "Failed to load creator analytics overview (range=${range.apiValue})", e)
                global.alert(e.message)
                if (selectedRange == range) {
                    if (overview == null) {
                        initializeStatus = InitializeStatus.FAILED
                    } else {
                        displayedRange?.let { selectedRange = it }
                    }
                }
            } finally {
                if (selectedRange == range || displayedRange == selectedRange) {
                    refreshing = false
                }
            }
        }
    }
}
