package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.core.annotation.Singleton
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.UserModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger

/**
 * Provides `@` mention candidate users: caches the current account's following list for zero-latency
 * suggestions on bare `@`, and searches all users via `/user/search` when typing a query.
 *
 * @since 261216
 */
@Singleton
class MentionCandidatesStore(
    private val api: ApiClient,
    private val global: GlobalStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    var following by mutableStateOf<List<MentionCandidate>>(emptyList())
        private set
    var followingLoaded by mutableStateOf(false)
        private set
    var loadingFollowing by mutableStateOf(false)
        private set

    private var loadedForUid: Long? = null

    init {
        scope.launch {
            snapshotFlow { global.userInfo?.uid }
                .distinctUntilChanged()
                .collect { uid ->
                    if (uid != loadedForUid) {
                        following = emptyList()
                        followingLoaded = false
                        loadingFollowing = false
                        loadedForUid = null
                    }
                }
        }
    }

    /** Ensures the current user's following list (up to 50) is cached in memory. */
    suspend fun ensureFollowingLoaded() {
        val myUid = global.userInfo?.uid ?: return
        if (followingLoaded && loadedForUid == myUid) return
        if (loadingFollowing) return
        loadingFollowing = true
        try {
            val resp = api.userModule.following(UserModule.FollowingReq(limit = FOLLOWING_LIMIT))
            if (resp.ok && global.userInfo?.uid == myUid) {
                following = resp.ok().items
                    .map { it.user }
                    .filter { !it.isBanned && it.uid != myUid }
                    .map { MentionCandidate(it.uid, it.username, it.avatarUrl) }
                followingLoaded = true
                loadedForUid = myUid
            } else if (!resp.ok) {
                Logger.w(TAG, "Failed to load following for mentions: ${resp.err().msg}")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(TAG, "Failed to load following for mentions", e)
        } finally {
            loadingFollowing = false
        }
    }

    /** Local prefix/substring matches from cached following, excluding self. */
    fun filterFollowing(query: String): List<MentionCandidate> {
        val q = query.trim()
        if (q.isEmpty()) return following
        val lower = q.lowercase()
        val prefix = following.filter { it.username.lowercase().startsWith(lower) }
        val contains = following.filter {
            val name = it.username.lowercase()
            !name.startsWith(lower) && name.contains(lower)
        }
        return prefix + contains
    }

    /** Searches users remotely and merges after local following matches without duplicates. */
    suspend fun search(query: String): List<MentionCandidate> {
        val q = query.trim()
        if (q.isEmpty()) return following
        val myUid = global.userInfo?.uid
        val local = filterFollowing(q)
        val resp = try {
            api.userModule.search(UserModule.SearchReq(q = q, page = 0, size = SEARCH_LIMIT))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(TAG, "Mention user search failed", e)
            return local
        }
        if (!resp.ok) {
            Logger.w(TAG, "Mention user search failed: ${resp.err().msg}")
            return local
        }
        val seen = local.mapTo(HashSet()) { it.uid }
        val remote = resp.ok().hits
            .filter { !it.isBanned && it.uid != myUid && seen.add(it.uid) }
            .map { MentionCandidate(it.uid, it.username, it.avatarUrl) }
        return local + remote
    }

    companion object {
        private const val TAG = "mention_candidates"
        private const val FOLLOWING_LIMIT = 50
        private const val SEARCH_LIMIT = 10
    }
}
