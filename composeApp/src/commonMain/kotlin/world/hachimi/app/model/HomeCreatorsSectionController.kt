package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.RecommendModule
import world.hachimi.app.api.module.UserModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger

/**
 * Self-contained state holder for the Home "幕后神人" creator strip.
 *
 * Composed into [HomeViewModel] so creator loading, in-place refresh, follow/unfollow, and
 * cross-screen [AppEvent.FollowChanged] sync stay decoupled from the rest of Home's sections.
 *
 * @since 261216
 */
class HomeCreatorsSectionController(
    private val api: ApiClient,
    private val global: GlobalStore,
    private val scope: CoroutineScope,
) {
    var status by mutableStateOf(InitializeStatus.INIT)
        private set
    var items by mutableStateOf<List<RecommendModule.RecommendedCreatorItem>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    /** Incremented after a manual refresh succeeds so the horizontal carousel scrolls back to index 0. */
    var scrollNonce by mutableStateOf(0)
        private set
    val followLoadingUids = mutableStateMapOf<Long, Boolean>()
    var unfollowTarget by mutableStateOf<RecommendModule.RecommendedCreatorItem?>(null)
        private set

    private var seedCounter: Int = 0
    private var loadJob: Job? = null
    private var lastLoggedIn: Boolean = global.isLoggedIn

    init {
        scope.launch {
            global.events.events.collect { event ->
                if (event is AppEvent.FollowChanged) {
                    applyFollowChanged(event.targetUid, event.isFollowing, event.followerCount)
                }
            }
        }
    }

    fun mount() {
        if (status == InitializeStatus.INIT && loadJob?.isActive != true) {
            launchLoad(isRefresh = false, alertOnFailure = false)
        }
    }

    fun retry() {
        if (status == InitializeStatus.FAILED) {
            status = InitializeStatus.INIT
            launchLoad(isRefresh = false, alertOnFailure = true)
        }
    }

    fun refresh() {
        if (loading) return
        launchLoad(isRefresh = true, alertOnFailure = true)
    }

    fun onLoginStateChanged(loggedIn: Boolean) {
        if (loggedIn == lastLoggedIn) return
        lastLoggedIn = loggedIn
        if (status != InitializeStatus.INIT) {
            launchLoad(isRefresh = false, alertOnFailure = false)
        }
    }

    fun follow(item: RecommendModule.RecommendedCreatorItem) = scope.launch {
        val uid = item.user.uid
        if (followLoadingUids[uid] == true) return@launch
        followLoadingUids[uid] = true
        try {
            val resp = api.userModule.follow(UserModule.FollowReq(targetUid = uid))
            if (resp.ok) {
                val count = resp.ok().followerCount
                applyFollowChanged(uid, isFollowing = true, followerCount = count)
                global.events.send(AppEvent.FollowChanged(uid, isFollowing = true, followerCount = count))
            } else {
                global.alert(resp.err().msg)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("home", "Failed to follow creator $uid", e)
            global.alert(e.message)
        } finally {
            followLoadingUids.remove(uid)
        }
    }

    fun showUnfollowDialog(item: RecommendModule.RecommendedCreatorItem) {
        unfollowTarget = item
    }

    fun dismissUnfollowDialog() {
        unfollowTarget = null
    }

    fun confirmUnfollow() = scope.launch {
        val target = unfollowTarget ?: return@launch
        val uid = target.user.uid
        if (followLoadingUids[uid] == true) return@launch
        followLoadingUids[uid] = true
        try {
            val resp = api.userModule.unfollow(UserModule.FollowReq(targetUid = uid))
            if (resp.ok) {
                val count = resp.ok().followerCount
                applyFollowChanged(uid, isFollowing = false, followerCount = count)
                global.events.send(AppEvent.FollowChanged(uid, isFollowing = false, followerCount = count))
                dismissUnfollowDialog()
            } else {
                global.alert(resp.err().msg)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("home", "Failed to unfollow creator $uid", e)
            global.alert(e.message)
        } finally {
            followLoadingUids.remove(uid)
        }
    }

    private fun launchLoad(isRefresh: Boolean, alertOnFailure: Boolean) {
        loadJob?.cancel()
        val nextSeedCounter = if (isRefresh) seedCounter + 1 else seedCounter
        val seed = if (nextSeedCounter == 0) null else "h$nextSeedCounter"
        lateinit var job: Job
        job = scope.launch {
            loading = true
            try {
                val resp = api.recommendModule.creators(
                    RecommendModule.CreatorsReq(limit = DEFAULT_LIMIT, seed = seed),
                    auth = global.isLoggedIn,
                )
                if (resp.ok) {
                    items = resp.ok().items
                    seedCounter = nextSeedCounter
                    status = InitializeStatus.LOADED
                    if (isRefresh) {
                        scrollNonce += 1
                    }
                } else {
                    if (alertOnFailure) {
                        global.alert(resp.err().msg)
                    }
                    if (status != InitializeStatus.LOADED) {
                        status = InitializeStatus.FAILED
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("home", "Failed to fetch recommended creators", e)
                if (alertOnFailure) {
                    e.message?.let { global.alert(it) }
                }
                if (status != InitializeStatus.LOADED) {
                    status = InitializeStatus.FAILED
                }
            } finally {
                if (loadJob === job) {
                    loading = false
                }
            }
        }
        loadJob = job
    }

    private fun applyFollowChanged(targetUid: Long, isFollowing: Boolean, followerCount: Long) {
        if (items.none { it.user.uid == targetUid }) return
        items = items.map { item ->
            if (item.user.uid == targetUid) {
                item.copy(
                    user = item.user.copy(
                        isFollowing = isFollowing,
                        followerCount = followerCount,
                    )
                )
            } else {
                item
            }
        }
    }

    companion object {
        private const val DEFAULT_LIMIT = 8
    }
}
