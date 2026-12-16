package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.playlist_reorder_failed
import hachimiworld.composeapp.generated.resources.publish_image_too_large
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.io.Buffer
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.PlaylistModule
import world.hachimi.app.api.module.ReportModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger
import kotlin.time.Duration.Companion.seconds

@KoinViewModel
class PlaylistDetailViewModel(
    private val api: ApiClient,
    private val global: GlobalStore
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    var initStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    var loading by mutableStateOf(false)
        private set
    var playlistId by mutableStateOf<Long?>(null)
    var playlistInfo by mutableStateOf<PlaylistModule.PlaylistItem?>(null)
    var songs by mutableStateOf<List<PlaylistModule.SongItem>>(emptyList())
    /** Songs that were deleted or hidden, shown as unavailable in their place. */
    var unavailableSongs by mutableStateOf<List<PlaylistModule.UnavailableSongItem>>(emptyList())
    /** Why the playlist is hidden, if it is. */
    var hiddenReason by mutableStateOf<String?>(null)

    var showEditDialog by mutableStateOf(false)
    var editName by mutableStateOf("")
    var editDescription by mutableStateOf("")
    var editOperating by mutableStateOf(false)
    var editPrivate by mutableStateOf(true)

    var showDeleteConfirm by mutableStateOf(false)
    var deleteOperating by mutableStateOf(false)
        private set
    /** Set once the playlist is gone, for the screen to leave. @since 261111 */
    var deleted by mutableStateOf(false)
        private set

    var coverUploading by mutableStateOf(false)
    var coverUploadingProgress by mutableStateOf(0f)

    fun mounted(playlistId: Long) {
        if (this.playlistId != playlistId) {
            init()
        } else {
            viewModelScope.launch {
                refresh()
            }
        }
        this.playlistId = playlistId
    }

    fun dispose() {

    }

    fun init() = viewModelScope.launch {
        initStatus = InitializeStatus.INIT
        deleted = false
        refresh()
    }

    fun retry() = viewModelScope.launch {
        initStatus = InitializeStatus.INIT
        refresh()
    }

    fun edit() {
        playlistInfo?.let {
            editName = it.name
            editDescription = it.description ?: ""
            editPrivate = !it.isPublic
            showEditDialog = true
        }
    }

    fun confirmEdit() {
        viewModelScope.launch {
            playlistId?.let { id ->
                editOperating = false
                try {
                    val resp = api.playlistModule.update(
                        PlaylistModule.UpdatePlaylistReq(
                            id = id,
                            name = editName,
                            description = editDescription.takeIf { it.isNotBlank() },
                            isPublic = !editPrivate
                        )
                    )
                    if (resp.ok) {
                        showEditDialog = false
                        refresh()
                    } else {
                        val data = resp.err()
                        val message = playlistUpdateErrorMessage(data.code)
                        if (message != null) global.alert(message) else global.alert(data.msg)
                    }
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    Logger.e("playlist", "Failed to edit playlist", e)
                    global.alert(e.message)
                } finally {
                    editOperating = false
                }
            }
        }
    }

    fun cancelEdit() {
        showEditDialog = false
    }

    fun playAll() {
        viewModelScope.launch {
            val source = playlistId?.let(PlaySource::playlist)
            val items = songs.map {
                GlobalStore.MusicQueueItem(
                    id = it.songId,
                    displayId = it.songDisplayId,
                    name = it.title,
                    artist = it.uploaderName,
                    duration = it.durationSeconds.seconds,
                    coverUrl = it.coverUrl,
                    explicit = null, // TODO: Get explicit from server
                    playSource = source,
                )
            }
            global.player.playAll(items)
        }
    }

    private suspend fun refresh() {
        loading = true
        try {
            val resp = api.playlistModule.detailPrivate(PlaylistModule.PlaylistIdReq(playlistId!!))
            if (resp.ok) {
                val data = resp.ok()
                playlistInfo = data.playlistInfo
                songs = data.songs
                unavailableSongs = data.unavailableSongs
                hiddenReason = if (data.playlistInfo.isHidden) {
                    api.reportModule.hiddenReason(ReportModule.HiddenReasonReq(ReportModule.TARGET_PLAYLIST, data.playlistInfo.id))
                        .takeIf { it.ok }?.ok()?.reason
                } else null
                if (initStatus == InitializeStatus.INIT) {
                    initStatus = InitializeStatus.LOADED
                }
            } else {
                global.alert(resp.err().msg)
                if (initStatus == InitializeStatus.INIT) {
                    initStatus = InitializeStatus.FAILED
                }
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("playlist detail", "Failed to refresh playlist detail", e)
            global.alert(e.message)
        } finally {
            loading = false
        }
    }

    fun editCover() {
        viewModelScope.launch {
            val image = FileKit.openFilePicker(
                type = FileKitType.Image
            )
            if (image != null) {
                // 1. Validate image
                val size = image.size()
                if (size > 4 * 1024 * 1024) {
                    global.alert(Res.string.publish_image_too_large)
                    return@launch
                }
                // TODO[opt]: Here might be a memory copy
                val buffer = Buffer().apply { write(image.readBytes()) }
                // 2. Upload
                try {
                    coverUploading = true
                    val resp = api.playlistModule.setCover(
                        req = PlaylistModule.SetCoverReq(playlistId = playlistId!!),
                        filename = image.name, source = buffer, listener = { sent, total ->
                            val progress = (sent.toDouble() / size).toFloat()
                            coverUploadingProgress = progress.coerceIn(0f, 1f)
                        }
                    )
                    if (resp.ok) {
                        refresh()
                    } else {
                        val error = resp.err()
                        val message = playlistCoverErrorMessage(error.code)
                        if (message != null) global.alert(message) else global.alert(error.msg)
                        return@launch
                    }
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    Logger.e("playlist", "Failed to set cover image", e)
                    global.alert(e.message)
                    return@launch
                } finally {
                    coverUploading = false
                }
            }
        }
    }

    /**
     * Moves [songId] to [target] and saves it. [order] is every song id, unavailable ones included,
     * in the order shown after the move; the list takes it at once and only goes back if saving fails.
     *
     * @since 261111
     */
    fun moveSong(songId: Long, target: Int, order: List<Long>) {
        val playlistId = playlistId ?: return
        val position = order.withIndex().associate { (index, id) -> id to index }
        songs = songs.map { it.copy(orderIndex = position[it.songId] ?: it.orderIndex) }
        unavailableSongs = unavailableSongs.map { it.copy(orderIndex = position[it.songId] ?: it.orderIndex) }
        viewModelScope.launch {
            try {
                val resp = api.playlistModule.changeOrder(
                    PlaylistModule.ChangeOrderReq(playlistId = playlistId, songId = songId, targetOrder = target)
                )
                if (!resp.ok) {
                    global.alert(Res.string.playlist_reorder_failed)
                    refresh()
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("playlist", "Failed to change order", e)
                global.alert(Res.string.playlist_reorder_failed)
                refresh()
            }
        }
    }

    /** @since 261111 */
    fun confirmDelete() {
        val id = playlistId ?: return
        viewModelScope.launch {
            deleteOperating = true
            try {
                val resp = api.playlistModule.delete(PlaylistModule.PlaylistIdReq(id))
                if (resp.ok) {
                    showDeleteConfirm = false
                    showEditDialog = false
                    global.events.send(AppEvent.PlaylistDeleted(id))
                    deleted = true
                } else {
                    global.alert(resp.err().msg)
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("playlist", "Failed to delete playlist", e)
                global.alert(e.message)
            } finally {
                deleteOperating = false
            }
        }
    }

    fun removeFromPlaylist(songId: Long) {
        playlistId?.let { playlistId ->
            viewModelScope.launch {
                api.playlistModule.removeSong(
                    PlaylistModule.AddSongReq(
                        playlistId = playlistId,
                        songId = songId
                    )
                )
                refresh()
            }
        }
    }
}