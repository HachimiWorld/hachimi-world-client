package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.search_sort_newest
import hachimiworld.composeapp.generated.resources.search_sort_oldest
import hachimiworld.composeapp.generated.resources.search_sort_relevance
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.WebResult
import world.hachimi.app.api.err
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.api.module.PlaylistModule
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.api.module.UserModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger

@KoinViewModel
class SearchViewModel(
    private val global: GlobalStore,
    private val api: ApiClient
) : ViewModel(
    CoroutineScope(Dispatchers.Default)
) {
    @Serializable
    enum class SearchType {
        SONG, USER, ALBUM, PLAYLIST
    }

    enum class SortMethod(
        val labelRes: StringResource,
        val value: String
    ) {
        RELEVANCE(Res.string.search_sort_relevance, SongModule.SearchReq.SORT_BY_RELEVANCE),
        NEWEST(Res.string.search_sort_newest, SongModule.SearchReq.SORT_BY_RELEASE_TIME_DESC),
        OLDEST(Res.string.search_sort_oldest, SongModule.SearchReq.SORT_BY_RELEASE_TIME_ASC),
    }

    data class SearchSongItem(
        val info: SongModule.SearchSongItem,
        val matchTitleRanges: List<IntRange>,
        val matchDescRanges: List<IntRange>,
        val matchSubtitleRanges: List<IntRange>,
        val matchedOriginArtists: List<String>,
        val matchedOriginTitles: List<String>
    ) {
        companion object {
            fun fromItem(query: String, item: SongModule.SearchSongItem): SearchSongItem {
                val matchTitleRanges = query.toRegex(RegexOption.IGNORE_CASE).findAll(item.title).map { it.range }.toList()
                val matchDescRanges = query.toRegex(RegexOption.IGNORE_CASE).findAll(item.description).map { it.range }.toList()
                val matchSubtitleRanges = query.toRegex(RegexOption.IGNORE_CASE).findAll(item.subtitle).map { it.range }.toList()
                val matchedOriginArtists = item.originalArtists.filter { query.toRegex(RegexOption.IGNORE_CASE).find(it) != null }
                val matchedOriginalTitles = item.originalTitles.filter { query.toRegex(RegexOption.IGNORE_CASE).find(it) != null }
                return SearchSongItem(
                    info = item,
                    matchTitleRanges = matchTitleRanges,
                    matchDescRanges = matchDescRanges,
                    matchSubtitleRanges = matchSubtitleRanges,
                    matchedOriginArtists = matchedOriginArtists,
                    matchedOriginTitles = matchedOriginalTitles
                )
            }

            fun fromItem(query: String, item: SongModule.PublicSongDetail): SearchSongItem {
                val matchTitleRanges = query.toRegex(RegexOption.IGNORE_CASE).findAll(item.title).map { it.range }.toList()
                val matchDescRanges = query.toRegex(RegexOption.IGNORE_CASE).findAll(item.description).map { it.range }.toList()
                val matchSubtitleRanges = query.toRegex(RegexOption.IGNORE_CASE).findAll(item.subtitle).map { it.range }.toList()
                val matchedOriginalTitles = item.originInfos.mapNotNull { it.title }.filter { query.toRegex(RegexOption.IGNORE_CASE).find(it) != null }
                val matchedOriginArtists = item.originInfos.mapNotNull { it.artist }.filter { query.toRegex(RegexOption.IGNORE_CASE).find(it) != null }
                return SearchSongItem(
                    info = SongModule.SearchSongItem(
                        id = item.id,
                        displayId = item.displayId,
                        title = item.title,
                        subtitle = item.subtitle,
                        description = item.description,
                        artist = item.uploaderName,
                        durationSeconds = item.durationSeconds,
                        playCount = item.playCount,
                        likeCount = item.likeCount,
                        coverArtUrl = item.coverUrl,
                        audioUrl = item.audioUrl,
                        uploaderUid = item.uploaderUid,
                        uploaderName = item.uploaderName,
                        explicit = item.explicit,
                        originalTitles = item.originInfos.mapNotNull { it.title },
                        originalArtists = item.originInfos.mapNotNull{ it.artist }
                    ),
                    matchTitleRanges = matchTitleRanges,
                    matchDescRanges = matchDescRanges,
                    matchSubtitleRanges = matchSubtitleRanges,
                    matchedOriginArtists = matchedOriginArtists,
                    matchedOriginTitles = matchedOriginalTitles
                )
            }
        }
    }

    var searchType by mutableStateOf(SearchType.SONG)
        private set
    var query by mutableStateOf("")
        private set
    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    var loading by mutableStateOf(false)
    /** The last search didn't come back; the results shown are not the answer to it. @since 261112 */
    var failed by mutableStateOf(false)
        private set
    var songData by mutableStateOf<List<SearchSongItem>>(emptyList())
        private set
    var userData by mutableStateOf<List<UserModule.PublicUserProfile>>(emptyList())
        private set
    var playlistData by mutableStateOf<List<PlaylistModule.PlaylistMetadata>>(emptyList())
        private set
    /** Artists from the origin database whose name matches the query. @since 261201 */
    var originArtists by mutableStateOf<List<OriginModule.ArtistBrief>>(emptyList())
        private set
    /** Origin works whose title or alias matches the query. @since 261204 */
    var originWorks by mutableStateOf<List<OriginModule.WorkBrief>>(emptyList())
        private set
    /** The origin entry the query names exactly, shown large above the rest. @since 261204 */
    val originTopHit: OriginHit?
        get() = pickOriginTopHit(query, originWorks, originArtists)
    /** Matched origin entries other than [originTopHit], works first. @since 261204 */
    val originOtherHits: List<OriginHit>
        get() {
            val top = originTopHit
            return (originWorks.map { OriginHit.Work(it) } + originArtists.map { OriginHit.Artist(it) })
                .filter { it != top }
        }
    var searchProcessingTimeMs by mutableStateOf(0L)
        private set

    var songSortMethod by mutableStateOf<SortMethod>(SortMethod.RELEVANCE)

    fun mounted(query: String, searchType: SearchType) {
        if (this.query != query) {
            this.query = query
            this.searchType = searchType
            clearOrigins()
            search()
        }
    }

    fun dispose() {

    }


    fun search() = viewModelScope.launch {
        when (searchType) {
            SearchType.SONG -> searchSongs()
            SearchType.USER -> searchUsers()
            SearchType.ALBUM -> {}
            SearchType.PLAYLIST -> searchPlaylists()
        }
    }

    fun updateSearchType(type: SearchType) = viewModelScope.launch {
        searchType = type
        if (type != SearchType.SONG) clearOrigins()
        search()
    }

    fun updateSortMethod(method: SortMethod) = viewModelScope.launch {
        songSortMethod = method
        search()
    }

    private suspend fun searchSongs() {
        loading = true
        failed = false
        clearOrigins()
        try {
            val result = mutableListOf<SearchSongItem>()
            // If the query text is display id: JM-ABCD-123, use detail to get information.
            // The `JM-` prefix and dash `-` is optional
            val displayIdPattern = "^(?:JM-)?([A-Z]{3,4})-?(\\d{3})$".toRegex()
            val matchResult = displayIdPattern.find(query.trim().uppercase())
            if (matchResult != null) {
                val part1 = matchResult.groupValues[1]
                val part2 = matchResult.groupValues[2]
                val displayId = "JM-$part1-$part2"
                val resp = api.songModule.detail(displayId)
                if (resp.ok) {
                    val data = resp.ok()
                    result.add(SearchSongItem.fromItem(query, data))
                    searchProcessingTimeMs = 0
                }
            }

            val resp = api.songModule.search(
                SongModule.SearchReq(
                    q = query,
                    limit = null,
                    offset = null,
                    filter = null,
                    sortBy = songSortMethod.value
                )
            )
            if (resp.ok) {
                val data = resp.ok()
                result.addAll(data.hits.map { SearchSongItem.fromItem(query, it) })
                searchProcessingTimeMs = data.processingTimeMs
            } else {
                Logger.w("search", "Song search failed: ${resp.err().msg}")
                failed = true
            }

            songData = result

            // Typing an original's title or an artist's name should surface the entry itself, not
            // only the songs that happen to mention it; a failed lookup must not hide the songs.
            coroutineScope {
                launch {
                    originWorks = searchOrigin("works") { api.originModule.searchWorks(query, limit = 10) }
                        ?.items.orEmpty()
                }
                launch {
                    originArtists = searchOrigin("artists") { api.originModule.searchArtists(query, limit = 10) }
                        ?.items.orEmpty()
                }
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("search", "Failed to search", e)
            failed = true
        } finally {
            loading = false
        }
    }

    /** Plays the songs derived from [hit], the same list its own page would play. @since 261204 */
    fun playOrigin(hit: OriginHit) = viewModelScope.launch {
        try {
            val resp = when (hit) {
                is OriginHit.Work -> api.originModule.listSongsByWork(hit.work.id, limit = OriginPlayLimit)
                is OriginHit.Artist -> api.originModule.listSongsByArtist(hit.artist.id, limit = OriginPlayLimit)
            }
            if (resp.ok) {
                val items = resp.ok().items
                if (items.isNotEmpty()) global.player.playAll(items.map { GlobalStore.MusicQueueItem.fromPublicDetail(it, PlaySource.Search) })
            } else {
                Logger.w("search", "Origin songs failed: ${resp.err().msg}")
                global.alert(resp.err().msg)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.e("search", "Failed to play origin songs", e)
            global.alert(e.message)
        }
    }

    private fun clearOrigins() {
        originWorks = emptyList()
        originArtists = emptyList()
    }

    private suspend inline fun <reified T> searchOrigin(what: String, call: () -> WebResult<T>): T? = try {
        val resp = call()
        if (resp.ok) resp.ok() else {
            Logger.w("search", "Origin $what search failed: ${resp.err().msg}")
            null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Logger.e("search", "Failed to search origin $what", e)
        null
    }

    private suspend fun searchUsers() {
        loading = true
        failed = false
        try {
            val result = mutableListOf<UserModule.PublicUserProfile>()
            if (query.toLongOrNull() != null) {
                val resp = api.userModule.profile(query.toLong())
                if (resp.ok) {
                    val data = resp.ok()
                    result.add(data)
                    searchProcessingTimeMs = 0
                } else {
                    val err = resp.err()
                    global.alert(err.msg)
                }
            }

            val resp = api.userModule.search(
                UserModule.SearchReq(
                    q = query,
                    page = 0,
                    size = 20
                )
            )
            if (resp.ok) {
                val data = resp.ok()
                result.addAll(data.hits)
                searchProcessingTimeMs = data.processingTimeMs
            } else {
                Logger.w("search", "User search failed: ${resp.err().msg}")
                failed = true
            }

            userData = result
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("search", "Failed to search", e)
            failed = true
        } finally {
            loading = false
        }
    }

    private suspend fun searchPlaylists() {
        loading = true
        failed = false
        try {
            val resp = api.playlistModule.search(PlaylistModule.SearchReq(q = query, limit = null, offset = null, sortBy = null, userId = null))
            val data = resp.ok()
            searchProcessingTimeMs = data.processingTimeMs
            playlistData = data.hits
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("search", "Failed to search", e)
            failed = true
        } finally {
            loading = false
        }
    }
}
/** An origin entry in search results. @since 261204 */
sealed interface OriginHit {
    data class Work(val work: OriginModule.WorkBrief) : OriginHit
    data class Artist(val artist: OriginModule.ArtistBrief) : OriginHit
}

private const val OriginPlayLimit = 100L

/**
 * The entry the query names, if any: a work or artist whose display or canonical name equals the
 * query once case, spaces and punctuation are ignored. Works win over artists. A partial match
 * never qualifies, so typing two characters does not put a large card on the page.
 */
internal fun pickOriginTopHit(
    query: String,
    works: List<OriginModule.WorkBrief>,
    artists: List<OriginModule.ArtistBrief>,
): OriginHit? {
    val q = normalizeOriginName(query)
    if (q.isEmpty()) return null
    works.firstOrNull { normalizeOriginName(it.displayTitle) == q || normalizeOriginName(it.canonicalTitle) == q }
        ?.let { return OriginHit.Work(it) }
    artists.firstOrNull { normalizeOriginName(it.displayName) == q || normalizeOriginName(it.canonicalName) == q }
        ?.let { return OriginHit.Artist(it) }
    return null
}

internal fun normalizeOriginName(name: String): String =
    name.lowercase().filter { it.isLetterOrDigit() }
