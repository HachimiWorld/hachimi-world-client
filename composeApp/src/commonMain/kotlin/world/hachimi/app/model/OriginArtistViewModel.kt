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
 * An origin artist, their works, and the songs on this site that derive from those works.
 *
 * @since 261201
 */
@KoinViewModel
class OriginArtistViewModel(
    private val api: ApiClient,
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    var artistId by mutableStateOf<Long?>(null)
        private set
    var artist by mutableStateOf<OriginModule.ArtistBrief?>(null)
        private set
    var names by mutableStateOf<List<OriginModule.NameItem>>(emptyList())
        private set
    var songs by mutableStateOf<List<SongModule.PublicSongDetail>>(emptyList())
        private set
    var works by mutableStateOf<List<OriginModule.WorkBrief>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var songsCursor by mutableStateOf<String?>(null)
        private set
    var worksCursor by mutableStateOf<String?>(null)
        private set
    var loadingMoreSongs by mutableStateOf(false)
        private set
    var loadingMoreWorks by mutableStateOf(false)
        private set

    fun mounted(id: Long) {
        if (artistId != id) {
            artistId = id
            load()
        }
    }

    fun retry() = load()

    fun loadMoreSongs() {
        val id = artistId ?: return
        val cursor = songsCursor ?: return
        if (loadingMoreSongs) return
        loadingMoreSongs = true
        viewModelScope.launch {
            try {
                val resp = api.originModule.listSongsByArtist(id, cursor, PageSize.toLong())
                if (resp.ok) {
                    val data = resp.ok()
                    val known = songs.mapTo(mutableSetOf()) { it.id }
                    songs = songs + data.items.filter { known.add(it.id) }
                    songsCursor = data.nextCursor
                } else {
                    Logger.w("origin", "Load more artist songs failed: ${resp.err().msg}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e("origin", "Failed to load more artist songs", e)
            } finally {
                loadingMoreSongs = false
            }
        }
    }

    fun loadMoreWorks() {
        val id = artistId ?: return
        val cursor = worksCursor ?: return
        if (loadingMoreWorks) return
        loadingMoreWorks = true
        viewModelScope.launch {
            try {
                val resp = api.originModule.listWorksByArtist(id, cursor, PageSize.toLong())
                if (resp.ok) {
                    val data = resp.ok()
                    val known = works.mapTo(mutableSetOf()) { it.id }
                    works = works + data.items.filter { known.add(it.id) }
                    worksCursor = data.nextCursor
                } else {
                    Logger.w("origin", "Load more artist works failed: ${resp.err().msg}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e("origin", "Failed to load more artist works", e)
            } finally {
                loadingMoreWorks = false
            }
        }
    }

    /**
     * Fetches the artist, its songs and its works together and shows them at once, so no section shows its
     * empty hint while its items are still on the way. Any request failing fails the page.
     */
    private fun load() {
        val id = artistId ?: return
        viewModelScope.launch {
            loading = true
            failed = false
            try {
                val (detailResp, songsResp, worksResp) = coroutineScope {
                    val detail = async { api.originModule.artistDetail(id) }
                    val songs = async { api.originModule.listSongsByArtist(id, limit = PageSize.toLong()) }
                    val works = async { api.originModule.listWorksByArtist(id, limit = PageSize.toLong()) }
                    Triple(detail.await(), songs.await(), works.await())
                }
                if (!detailResp.ok) {
                    Logger.w("origin", "Artist detail failed: ${detailResp.err().msg}")
                    failed = true
                    return@launch
                }
                if (!songsResp.ok) {
                    Logger.w("origin", "Artist songs failed: ${songsResp.err().msg}")
                    failed = true
                    return@launch
                }
                if (!worksResp.ok) {
                    Logger.w("origin", "Artist works failed: ${worksResp.err().msg}")
                    failed = true
                    return@launch
                }
                val detail = detailResp.ok()
                val songPage = songsResp.ok()
                val workPage = worksResp.ok()
                Snapshot.withMutableSnapshot {
                    artist = detail.artist
                    names = detail.names
                    songs = songPage.items
                    songsCursor = songPage.nextCursor
                    works = workPage.items
                    worksCursor = workPage.nextCursor
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e("origin", "Failed to load artist", e)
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
