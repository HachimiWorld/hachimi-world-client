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
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger

/**
 * One origin work and the songs on this site that derive from it.
 *
 * @since 261201
 */
@KoinViewModel
class OriginWorkViewModel(
    private val api: ApiClient,
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    var workId by mutableStateOf<Long?>(null)
        private set
    var work by mutableStateOf<OriginModule.WorkBrief?>(null)
        private set
    var names by mutableStateOf<List<OriginModule.NameItem>>(emptyList())
        private set
    var songs by mutableStateOf<List<SongModule.PublicSongDetail>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var songsCursor by mutableStateOf<String?>(null)
        private set
    var loadingMoreSongs by mutableStateOf(false)
        private set

    fun mounted(id: Long) {
        if (workId != id) {
            workId = id
            load()
        }
    }

    fun retry() = load()

    fun loadMoreSongs() {
        val id = workId ?: return
        val cursor = songsCursor ?: return
        if (loadingMoreSongs) return
        loadingMoreSongs = true
        viewModelScope.launch {
            try {
                val resp = api.originModule.listSongsByWork(id, cursor, PageSize.toLong())
                if (resp.ok) {
                    val data = resp.ok()
                    val known = songs.mapTo(mutableSetOf()) { it.id }
                    songs = songs + data.items.filter { known.add(it.id) }
                    songsCursor = data.nextCursor
                } else {
                    Logger.w("origin", "Load more work songs failed: ${resp.err().msg}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e("origin", "Failed to load more work songs", e)
            } finally {
                loadingMoreSongs = false
            }
        }
    }

    /**
     * Fetches the work and its first page of songs together and shows them at once, so the page never
     * shows its "no songs" hint while the songs are still on the way. Either request failing fails the page.
     */
    private fun load() {
        val id = workId ?: return
        viewModelScope.launch {
            loading = true
            failed = false
            try {
                val (detailResp, songsResp) = coroutineScope {
                    val detail = async { api.originModule.workDetail(id) }
                    val songs = async { api.originModule.listSongsByWork(id, limit = PageSize.toLong()) }
                    detail.await() to songs.await()
                }
                if (!detailResp.ok) {
                    Logger.w("origin", "Work detail failed: ${detailResp.err().msg}")
                    failed = true
                    return@launch
                }
                if (!songsResp.ok) {
                    Logger.w("origin", "Work songs failed: ${songsResp.err().msg}")
                    failed = true
                    return@launch
                }
                val detail = detailResp.ok()
                val songPage = songsResp.ok()
                Snapshot.withMutableSnapshot {
                    work = detail.work
                    names = detail.names
                    songs = songPage.items
                    songsCursor = songPage.nextCursor
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e("origin", "Failed to load work", e)
                failed = true
            } finally {
                loading = false
            }
        }
    }

    private companion object {
        const val PageSize = 30
    }
}
