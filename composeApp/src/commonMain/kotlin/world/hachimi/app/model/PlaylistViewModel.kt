package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.playlist_login_required
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.PlaylistModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger

@KoinViewModel
class PlaylistViewModel(
    private val api: ApiClient,
    private val global: GlobalStore
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    // Playlist related states
    // Store at here because the footer player is shared across multiple screens
    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    var toBeAddedSongId by mutableStateOf<Long?>(null)
    var showPlaylistDialog by mutableStateOf(false)
    var playlists by mutableStateOf<List<PlaylistModule.PlaylistItem>>(emptyList())
    var playlistIsLoading by mutableStateOf(false)
    var selectedPlaylistId by mutableStateOf<Long?>(null)
    var addingToPlaylistOperating by mutableStateOf(false)
    var containingPlaylist by mutableStateOf(setOf<Long>())
        private set
    var favoritePlaylists by mutableStateOf<List<PlaylistModule.FavoritePlaylistItem>>(emptyList())
        private set
    var favoritePlaylistsLoading by mutableStateOf(false)
        private set
    private var loadedUid: Long? = null

    private fun resetForAccountIfNeeded() {
        val uid = global.userInfo?.uid
        if (loadedUid != uid) {
            loadedUid = uid
            initializeStatus = InitializeStatus.INIT
            playlists = emptyList()
            favoritePlaylists = emptyList()
        }
    }

    fun mounted() {
        resetForAccountIfNeeded()
        viewModelScope.launch {
            launch { refreshPlaylist() }
            launch { refreshFavoritePlaylist() }
        }
    }

    fun dispose() {

    }

    fun retry() {
        loadedUid = global.userInfo?.uid
        initializeStatus = InitializeStatus.INIT

        viewModelScope.launch {
            launch { refreshPlaylist() }
            launch { refreshFavoritePlaylist() }
        }
    }

    fun addToPlaylist(songId: Long) {
        if (!global.isLoggedIn) {
            global.alert(Res.string.playlist_login_required)
            return
        }

        viewModelScope.launch {
            toBeAddedSongId = songId
            selectedPlaylistId = null
            containingPlaylist = emptySet()
            showPlaylistDialog = true
            launch { refreshPlaylist() }
            launch { getContaining(songId) }
        }
    }

    private suspend fun getContaining(songId: Long) {
        try {
            val resp = api.playlistModule.listContaining(PlaylistModule.ListContainingReq(songId))
            if (resp.ok) {
                val data = resp.ok()
                containingPlaylist = data.playlistIds.toSet()
                if (containingPlaylist.contains(selectedPlaylistId)) {
                    selectedPlaylistId = null
                }
            } else {
                global.alert(resp.err().msg)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("player", "Failed to list containing playlist", e)
        }
    }

    private suspend fun refreshPlaylist() {
        playlistIsLoading = true

        try {
            val resp = api.playlistModule.list()
            if (resp.ok) {
                val data = resp.ok()
                playlists = data.playlists
                initializeStatus = InitializeStatus.LOADED
            } else {
                val data = resp.err()
                global.alert(data.msg)
                if (initializeStatus == InitializeStatus.INIT) initializeStatus =
                    InitializeStatus.FAILED
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("player", "Failed to play playlist", e)
            global.alert(e.message)
            if (initializeStatus == InitializeStatus.INIT) initializeStatus =
                InitializeStatus.FAILED
        } finally {
            playlistIsLoading = false
        }
    }

    private suspend fun refreshFavoritePlaylist() {
        favoritePlaylistsLoading = true
        try {
            val resp = api.playlistModule.pageFavorite(
                PlaylistModule.PageFavoritesReq(
                    pageIndex = 0,
                    pageSize = 50
                )
            )
            if (resp.ok) {
                val data = resp.ok()
                favoritePlaylists = data.data
            } else {
                val data = resp.err()
                global.alert(data.msg)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("player", "Failed to refresh favorite playlist", e)
        } finally {
            favoritePlaylistsLoading = false
        }
    }

    fun confirmAddToPlaylist() {
        viewModelScope.launch {
            addingToPlaylistOperating = true
            try {
                val playlistId = selectedPlaylistId ?: return@launch
                val songId = toBeAddedSongId ?: return@launch
                val resp = api.playlistModule.addSong(
                    PlaylistModule.AddSongReq(playlistId = playlistId, songId = songId)
                )
                if (resp.ok) {
                    showPlaylistDialog = false
                    global.events.send(AppEvent.SongAddedToPlaylist(songId, playlistId))
                } else {
                    global.alert(resp.err().msg)
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("player", "Failed to add playlist", e)
                global.alert(e.message)
            } finally {
                addingToPlaylistOperating = false
            }
        }
    }

    fun cancelAddToPlaylist() {
        showPlaylistDialog = false
    }

    var showCreatePlaylistDialog by mutableStateOf(false)
    var createPlaylistName by mutableStateOf("")
    var createPlaylistDescription by mutableStateOf("")
    var createPlaylistPrivate by mutableStateOf(false)
    var createPlaylistOperating by mutableStateOf(false)

    fun createPlaylist() {
        createPlaylistName = ""
        createPlaylistDescription = ""
        createPlaylistPrivate = false
        createPlaylistOperating = false
        showCreatePlaylistDialog = true
    }

    fun confirmCreatePlaylist() {
        if (createPlaylistOperating) return
        viewModelScope.launch {
            createPlaylistOperating = true
            try {
                val isPublic = !createPlaylistPrivate
                val resp = api.playlistModule.create(
                    PlaylistModule.CreatePlaylistReq(
                        name = createPlaylistName,
                        description = createPlaylistDescription.takeIf { it.isNotBlank() },
                        isPublic = isPublic,
                    )
                )
                if (resp.ok) {
                    val created = resp.ok()
                    showCreatePlaylistDialog = false
                    createPlaylistName = ""
                    createPlaylistDescription = ""
                    createPlaylistPrivate = false
                    createPlaylistOperating = false
                    global.events.send(AppEvent.PlaylistCreated(created.id, isPublic))
                    refreshPlaylist()
                } else {
                    val err = resp.err()
                    val message = playlistUpdateErrorMessage(err.code)
                    if (message != null) global.alert(message) else global.alert(err.msg)
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("player", "Failed to create playlist", e)
                global.alert(e.message)
            } finally {
                createPlaylistOperating = false
            }
        }
    }

    fun cancelCreatePlaylist() {
        showCreatePlaylistDialog = false
    }
}