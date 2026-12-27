package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.artwork_jmid_already_used
import hachimiworld.composeapp.generated.resources.artwork_jmid_prefix_not_set
import hachimiworld.composeapp.generated.resources.artwork_make_private_success
import hachimiworld.composeapp.generated.resources.artwork_make_public_success
import hachimiworld.composeapp.generated.resources.publish_change_success
import hachimiworld.composeapp.generated.resources.publish_jmid_number_format
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.CreatorAnalyticsModule
import world.hachimi.app.api.module.PublishModule
import world.hachimi.app.api.module.ReportModule
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger
import world.hachimi.app.util.singleLined
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "artwork_detail"

@KoinViewModel
class ArtworkDetailViewModel(
    private val global: GlobalStore,
    private val api: ApiClient
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    var songId by mutableStateOf(-1L)
        private set
    var detail by mutableStateOf<SongModule.PublicSongDetail?>(null)
        private set
    /** Why the song is hidden, if it is. Null while unknown. */
    var hiddenReason by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set

    /** Submission/modification reviews associated with this song's display ID. */
    var songReviews by mutableStateOf<List<PublishModule.SongPublishReviewBrief>>(emptyList())
        private set
    /** Lifetime visible comment count for this song, loaded opportunistically. */
    var commentCount by mutableStateOf<Long?>(null)
        private set

    var changeOperating by mutableStateOf(false)
        private set
    var showChangeJmidDialog by mutableStateOf(false)
        private set
    var changeJmidAvailable by mutableStateOf(false)
        private set

    var jmidPrefix by mutableStateOf<String?>(null)
        private set
    var jmidNumber by mutableStateOf<String?>(null)
        private set
    var jmidValid by mutableStateOf<Boolean?>(null)
        private set
    var jmidSupportText by mutableStateOf<String?>(null)
        private set

    /** Target `isPrivate` value awaiting confirmation in dialog (`null` when dialog is closed). */
    var pendingPrivateTarget by mutableStateOf<Boolean?>(null)
        private set
    var visibilityOperating by mutableStateOf(false)
        private set

    fun mounted(songId: Long) {
        if (this.songId != songId) {
            this.songId = songId
            pendingPrivateTarget = null
            songReviews = emptyList()
            commentCount = null
            initializeStatus = InitializeStatus.INIT
            load()
        }
    }

    fun dispose() {}

    fun playPreview() {
        val current = detail ?: return
        val item = GlobalStore.MusicQueueItem.fromPublicDetail(current, playSource = null)
        global.player.insertToQueue(item, instantPlay = true, append = false)
    }

    fun load() {
        loading = true
        viewModelScope.launch {
            try {
                val resp = api.songModule.detailById(songId, auth = true)
                if (resp.ok) {
                    val loaded = resp.ok()
                    detail = loaded
                    hiddenReason = null
                    if (loaded.isHidden) {
                        launch { loadHiddenReason() }
                    }
                    launch { loadSongReviews(loaded.displayId) }
                    launch { loadSupplementalMetrics(loaded.id) }
                    if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.LOADED
                } else {
                    val err = resp.err()
                    global.alert(err.msg)
                    if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.FAILED
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e(TAG, "Failed to fetch detail", e)
                global.alert(e.message)
                if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.FAILED
            } finally {
                loading = false
            }
        }
    }

    private suspend fun loadHiddenReason() {
        try {
            val resp = api.reportModule.hiddenReason(ReportModule.HiddenReasonReq(ReportModule.TARGET_SONG, songId))
            if (resp.ok) hiddenReason = resp.ok().reason
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.e(TAG, "Failed to load why the song is hidden", e)
        }
    }

    private suspend fun loadSongReviews(displayId: String) {
        try {
            val resp = api.publishModule.reviewPage(PublishModule.PageReq(pageIndex = 0L, pageSize = 50L))
            if (resp.ok) {
                songReviews = resp.ok().data.filter {
                    it.displayId.equals(displayId, ignoreCase = true)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(TAG, "Failed to load song submission records", e)
        }
    }

    private suspend fun loadSupplementalMetrics(targetSongId: Long) {
        try {
            val resp = api.creatorAnalyticsModule.song(
                CreatorAnalyticsModule.SongAnalyticsReq(
                    songId = targetSongId,
                    range = CreatorAnalyticsModule.RANGE_30D,
                )
            )
            if (resp.ok) {
                commentCount = resp.ok().summary.lifetimeComments
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(TAG, "Failed to load supplemental song metrics", e)
        }
    }

    fun retry() {
        if (initializeStatus == InitializeStatus.FAILED) {
            initializeStatus = InitializeStatus.INIT
            load()
        }
    }

    fun startChangeJmid() {
        changeOperating = true
        viewModelScope.launch {
            try {
                val resp = api.publishModule.jmidMine()
                if (resp.ok) {
                    val prefix = resp.ok().jmidPrefix
                    if (prefix != null) {
                        jmidPrefix = prefix
                        changeJmidAvailable = true
                        showChangeJmidDialog = true
                    } else {
                        jmidPrefix = null
                        changeJmidAvailable = false
                        showChangeJmidDialog = true
                    }
                } else {
                    val err = resp.err()
                    global.alert(err.msg)
                    changeJmidAvailable = false
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e(TAG, "Failed to fetch detail", e)
                global.alert(e.message)
            } finally {
                changeOperating = false
            }
        }
    }

    private var checkJmidJob: Job? = null
    private val checkJmidMutex = Mutex()

    fun updateJmidNumber(number: String) {
        jmidValid = null
        jmidSupportText = null
        val mappedInput = number.singleLined()
        jmidNumber = mappedInput
        val prefix = jmidPrefix ?: run {
            jmidValid = false
            viewModelScope.launch {
                jmidSupportText = org.jetbrains.compose.resources.getString(Res.string.artwork_jmid_prefix_not_set)
            }
            return
        }

        val jmidFull = "JM-$prefix-$mappedInput"

        if (Regex("\\d{3}").matches(mappedInput)) {
            viewModelScope.launch {
                checkJmidMutex.withLock {
                    checkJmidJob?.cancelAndJoin()
                    checkJmidJob = launch {
                        try {
                            delay(500.milliseconds)
                            try {
                                val resp = api.publishModule.jmidCheck(PublishModule.JmidCheckReq(jmidFull))
                                if (jmidNumber == mappedInput) {
                                    if (resp.ok) {
                                        if (resp.ok().result) {
                                            jmidValid = true
                                            jmidSupportText = null
                                        } else {
                                            jmidValid = false
                                            viewModelScope.launch {
                                                jmidSupportText =
                                                    org.jetbrains.compose.resources.getString(Res.string.artwork_jmid_already_used)
                                            }
                                        }
                                    } else {
                                        jmidValid = false
                                        jmidSupportText = resp.err().msg
                                    }
                                }
                            } catch (e: Throwable) {
                                if (e is CancellationException) throw e
                                Logger.e("publish", "Failed to check jmid", e)
                                jmidValid = false
                                jmidSupportText = e.message
                            }
                        } catch (_: CancellationException) {
                            Logger.i("publish", "Jmid check cancelled")
                        }
                    }
                }
            }
        } else {
            jmidValid = false
            viewModelScope.launch {
                jmidSupportText = org.jetbrains.compose.resources.getString(Res.string.publish_jmid_number_format)
            }
        }
    }

    fun confirmChangeJmid() {
        val prefix = jmidPrefix ?: return
        val number = jmidNumber ?: return
        val currentDetail = detail ?: return
        changeOperating = true

        viewModelScope.launch {
            try {
                val jmid = "JM-$prefix-$number"

                val resp = api.publishModule.changeJmid(
                    PublishModule.ChangeJmidReq(
                        songId = songId,
                        oldJmid = currentDetail.displayId,
                        newJmid = jmid
                    )
                )
                if (resp.ok) {
                    showChangeJmidDialog = false
                    global.alert(Res.string.publish_change_success)
                    load()
                } else {
                    val err = resp.err()
                    global.alert(err.msg)
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e(TAG, "Failed to change jmid", e)
                global.alert(e.message)
            } finally {
                changeOperating = false
            }
        }
    }

    fun cancelChangeJmid() {
        showChangeJmidDialog = false
    }

    fun requestSetPrivate(targetPrivate: Boolean) {
        val current = detail ?: return
        if (current.isHidden || visibilityOperating) return
        pendingPrivateTarget = targetPrivate
    }

    fun dismissSetPrivateDialog() {
        if (!visibilityOperating) {
            pendingPrivateTarget = null
        }
    }

    fun confirmSetPrivate() {
        val targetPrivate = pendingPrivateTarget ?: return
        val current = detail ?: return
        if (current.isHidden || visibilityOperating) return

        visibilityOperating = true
        viewModelScope.launch {
            try {
                val resp = api.songModule.setPrivate(
                    SongModule.SetPrivateReq(
                        songId = current.id,
                        isPrivate = targetPrivate,
                    )
                )
                if (resp.ok) {
                    detail = resp.ok()
                    pendingPrivateTarget = null
                    global.alert(
                        if (targetPrivate) Res.string.artwork_make_private_success
                        else Res.string.artwork_make_public_success
                    )
                } else {
                    global.alert(resp.err().msg)
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e(TAG, "Failed to update song private visibility", e)
                global.alert(e.message)
            } finally {
                visibilityOperating = false
            }
        }
    }
}
