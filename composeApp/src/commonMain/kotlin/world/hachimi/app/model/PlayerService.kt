package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.player_play_failed
import hachimiworld.composeapp.generated.resources.player_song_unavailable
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.UserAgent
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.exhausted
import io.ktor.utils.io.readBuffer
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.Buffer
import kotlinx.io.InternalIoApi
import kotlinx.io.readByteArray
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.PlayHistoryModule.PlayTrigger
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.api.module.UserModule
import world.hachimi.app.api.ok
import world.hachimi.app.getPlatform
import world.hachimi.app.logging.Logger
import world.hachimi.app.model.GlobalStore.MusicQueueItem
import world.hachimi.app.player.PlayEvent
import world.hachimi.app.player.PlayerEngine
import world.hachimi.app.player.SongItem
import world.hachimi.app.storage.MyDataStore
import world.hachimi.app.storage.PreferencesKeys
import world.hachimi.app.storage.SongCache
import kotlin.random.Random

private val downloadHttpClient = HttpClient() {
    install(HttpTimeout) {
        connectTimeoutMillis = 60_000
        requestTimeoutMillis = 60_000
        socketTimeoutMillis = 60_000
    }
    install(UserAgent) {
        agent = getPlatform().userAgent
    }
}

private const val TAG = "PlayerService"

/**
 * TODO(player): There are too fucking many racing conditions here. I think I should totally rewrite this.
 */
class PlayerService(
    private val global: GlobalStore,
    private val dataStore: MyDataStore,
    private val api: ApiClient,
    private val engine: PlayerEngine,
    private val songCache: SongCache
) {
    val playerState = PlayerUIState()
    var musicQueue by mutableStateOf<List<MusicQueueItem>>(emptyList())
        private set
    private var shuffledQueue = emptyList<MusicQueueItem>()
    private var shuffleIndex = -1

    var shuffleMode by mutableStateOf(false)
    var repeatMode by mutableStateOf(false)
    private val queueMutex = Mutex()
    private val previewMutex = Mutex()
    private val scope = CoroutineScope(Dispatchers.Default)
    private val profileCache = mutableMapOf<Long, UserModule.PublicUserProfile?>()

    var isPreviewActive by mutableStateOf(false)
        private set
    var previewIsPlaying by mutableStateOf(false)
        private set
    var previewCurrentMillis by mutableStateOf(0L)
        private set
    var previewDurationMillis by mutableStateOf(0L)
        private set
    var previewId by mutableStateOf<String?>(null)
        private set
    private var savedQueueSongIdForPreview: Long? = null
    private var savedQueueWasPlayingForPreview = false

    init {
        engine.addListener(object : PlayerEngine.Listener {
            override fun onEvent(event: PlayEvent) {
                if (isPreviewActive) {
                    when (event) {
                        PlayEvent.End -> {
                            previewIsPlaying = false
                            previewCurrentMillis = previewDurationMillis
                        }

                        is PlayEvent.Error -> {
                            previewIsPlaying = false
                            global.alert(event.e.message)
                        }

                        PlayEvent.Pause -> {
                            previewIsPlaying = false
                        }

                        PlayEvent.Play -> {
                            previewIsPlaying = true
                        }

                        is PlayEvent.Seek -> {
                            previewCurrentMillis = event.position.coerceAtLeast(0L)
                        }
                    }
                    return
                }

                when (event) {
                    PlayEvent.End -> {
                        playerState.isPlaying = false
                        playerState.readySongInfo?.id?.let { global.events.send(AppEvent.SongCompleted(it)) }
                        autoNext()
                    }

                    is PlayEvent.Error -> {
                        global.alert(event.e.message)
                    }

                    PlayEvent.Pause -> {
                        playerState.isPlaying = false
                    }

                    PlayEvent.Play -> {
                        playerState.isPlaying = true
                    }

                    is PlayEvent.Seek -> {

                    }
                }
            }
        })
    }

    suspend fun initialize() {
        engine.initialize()
        Logger.i(TAG, "Inner player initialized")
        restorePlayerState()

        // Apply initial replay gain toggle immediately for the current runtime.
        engine.setReplayGainEnabled(global.settings.enableLoudnessNormalization)

        startSyncingJob()
    }

    private fun startSyncingJob() {
        scope.launch(Dispatchers.Default) {
            while (isActive) {
                if (isPreviewActive) {
                    val playing = engine.isPlaying()
                    previewIsPlaying = playing
                    if (playing) {
                        previewCurrentMillis = engine.currentPosition().coerceAtLeast(0L)
                    }
                } else {
                    if (engine.isPlaying()) {
                        val currentPosition = engine.currentPosition()
                        playerState.updateCurrentMillis(currentPosition)
                    }
                    playerState.isPlaying = engine.isPlaying()
                    if (engine.supportRemotePlay && engine.isPlaying()) {
                        playerState.downloadProgress = engine.bufferedProgress()
                    }
                }
                delay(100)
            }
        }
    }

    private var playerMutex = Mutex()
    private var playerJobSign: Int = 0

    /**
     * This is only for play current song. Not interested in the music queue.
     */
    private suspend fun play(
        item: MusicQueueItem,
        instantPlay: Boolean,
        sign: Int,
        trigger: PlayTrigger,
        sourceOverride: PlaySource?,
    ) = coroutineScope {
        engine.stop()
        playerMutex.withLock {
            playerJobSign = sign
        }

        val effectiveSource = sourceOverride ?: item.playSource
        playerState.downloadProgress = 0f
        playerState.updatePreviewMetadata(
            PlayerUIState.PreviewMetadata(
                id = item.id,
                displayId = item.displayId,
                title = item.name,
                author = item.artist,
                coverUrl = item.coverUrl,
                duration = item.duration,
                explicit = item.explicit
            )
        )
        playerState.fetchingMetadata = true

        val songItem = getSongItemCacheable(
            songId = item.id,
            jmid = item.displayId,
            onMetadata = { songInfo ->
                playerMutex.withLock {
                    val authorProfile = profileCache[songInfo.uploaderUid]

                    if (playerJobSign == sign) {
                        playerState.updateSongInfo(songInfo)
                        playerState.fetchingMetadata = false
                        playerState.hasSong = true
                        playerState.updateCurrentMillis(0L)
                        playerState.updateAuthorProfile(authorProfile)
                    }
                    if (authorProfile == null) {
                        loadAuthorProfileAsync(sign, songInfo.uploaderUid)
                    }
                }
            },
            onProgress = { progress ->
                playerMutex.withLock {
                    if (playerJobSign == sign) {
                        playerState.buffering = true
                        playerState.downloadProgress = progress
                    }
                }
            }
        )

        if (playerJobSign == sign) {
            engine.prepare(songItem, autoPlay = instantPlay)

            // Touch in the global scope. Only a real play should enter the play history; a paused
            // restore (app startup, leaving the publish preview) is not a listen.
            if (instantPlay) {
                val touchReq = effectiveSource.toTouchReq(
                    songId = songItem.id.toLong(),
                    trigger = trigger,
                )
                scope.launch {
                    try {
                        if (global.isLoggedIn) {
                            api.playHistoryModule.touch(touchReq)
                        } else {
                            api.playHistoryModule.touchAnonymous(touchReq)
                        }
                    } catch (e: Throwable) {
                        if (e is CancellationException) throw e
                        Logger.e(TAG, "Failed to touch song", e)
                    }
                }
            }
        }
    }

    private suspend fun playWithRetry(
        maxAttempts: Int = 5,
        item: MusicQueueItem,
        instantPlay: Boolean,
        trigger: PlayTrigger,
        sourceOverride: PlaySource?,
    ) {
        var attempt = 0
        var delay = 1000L // Start with 1 second delay
        var lastError: Throwable? = null
        val sign = Random.nextInt()

        try {
            while (attempt < maxAttempts) {
                try {
                    play(item, instantPlay, sign, trigger, sourceOverride)
                    return
                } catch (_: CancellationException) {
                    // It's canceled, do not retry anymore
                    Logger.i(TAG, "Preparing cancelled")
                    return
                } catch (e: SongUnavailableException) {
                    Logger.i(TAG, "Song ${e.songId} is no longer available")
                    skipUnavailable(item)
                    return
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    lastError = e
                    attempt++
                    if (attempt == maxAttempts) {
                        break
                    }
                    // Add jitter by randomizing delay by ±30%
                    val jitter = (delay * 0.7 + Random.nextFloat() * (delay * 0.6)).toLong()
                    delay *= 2 // Exponential backoff
                    Logger.w("player", "Retry attempt $attempt after ${jitter}ms delay", e)
                    delay(jitter)
                }
            }
        } finally {
            playerMutex.withLock {
                if (playerJobSign == sign) {
                    playerState.fetchingMetadata = false
                    playerState.buffering = false
                }
            }
        }

        Logger.e(TAG, "Failed to play song", lastError)
        global.alert(Res.string.player_play_failed, lastError?.message ?: "")
    }

    /** Drops a song that was deleted or hidden from the queue, and plays the one after it. */
    private suspend fun skipUnavailable(item: MusicQueueItem) {
        val next = queueMutex.withLock {
            val order = if (shuffleMode) shuffledQueue else musicQueue
            val index = order.indexOfFirst { it.id == item.id }
            musicQueue = musicQueue.filterNot { it.id == item.id }
            shuffledQueue = shuffledQueue.filterNot { it.id == item.id }
            val remaining = order.filterNot { it.id == item.id }
            if (remaining.isEmpty()) null else remaining[index.coerceIn(0, remaining.lastIndex)]
        }
        songCache.delete(item.id.toString())
        songCache.delete(item.displayId)
        global.alert(Res.string.player_song_unavailable)
        if (next == null) {
            engine.stop()
            playerState.clear()
        } else {
            playSongInQueue(next.id, trigger = PlayTrigger.AUTO)
        }
    }

    private var playPrepareJob: Job? = null

    private fun loadAuthorProfileAsync(sign: Int, uid: Long) {
        scope.launch {
            try {
                val resp = api.userModule.profile(uid)

                if (resp.ok) {
                    val data = resp.ok()
                    profileCache[uid] = data
                    playerMutex.withLock {
                        if (playerJobSign == sign) {
                            playerState.updateAuthorProfile(data)
                        }
                    }
                }
            } catch (_: CancellationException) {
                return@launch
            } catch (e: Exception) {
                Logger.e(TAG, "Failed to load author profile", e)
                return@launch
            }
        }
    }

    fun playSongInQueue(
        id: Long,
        instantPlay: Boolean = true,
        trigger: PlayTrigger = PlayTrigger.MANUAL,
        sourceOverride: PlaySource? = null,
    ) = scope.launch {
        previewMutex.withLock {
            clearPreviewState()
        }
        if (playPrepareJob?.isActive == true) {
            // We don't use cancelAndJoin because we want the operation to be instant
            Logger.d(TAG, "Cancel prepare job")
            playPrepareJob?.cancel()
        }
        val song = queueMutex.withLock {
            val index = musicQueue.indexOfFirst { it.id == id }
            if (index != -1) {
                musicQueue[index]
            } else {
                null
            }
        }
        if (song != null) {
            playPrepareJob = scope.launch {
                Logger.d(TAG, "playSongInQueue: Playing song $song")
                playWithRetry(5, song, instantPlay, trigger, sourceOverride)
                savePlayerState()
            }
        }
    }

    // TODO[refactor](player): Should queue be a builtin feature in player? To make GlobalStore more clear
    fun queuePrevious(trigger: PlayTrigger = PlayTrigger.MANUAL) = scope.launch {
        val targetSong = queueMutex.withLock {
            if (musicQueue.isNotEmpty()) {
                val currentSongId =
                    if (playerState.fetchingMetadata) playerState.previewMetadata?.id else playerState.songInfo?.id

                val currentIndex = musicQueue.indexOfFirst {
                    it.id == currentSongId
                }
                val targetIdx = when {
                    currentIndex == -1 -> 0 // First
                    currentIndex == 0 -> musicQueue.lastIndex // Ring
                    else -> currentIndex - 1 // Previous
                }
                val targetSong = musicQueue[targetIdx]
                return@withLock targetSong
            }
            return@withLock null
        }
        targetSong?.let {
            playSongInQueue(it.id, trigger = trigger)
        }
    }

    fun queueNext(trigger: PlayTrigger = PlayTrigger.MANUAL) = scope.launch {
        val targetSong = queueMutex.withLock {
            if (musicQueue.isNotEmpty()) {
                // Get current song index (including the fetching/buffering)
                val currentSongId =
                    if (playerState.fetchingMetadata) playerState.previewMetadata?.id else playerState.songInfo?.id

                val currentIndex = musicQueue.indexOfFirst {
                    it.id == currentSongId
                }
                val targetIdx = when {
                    currentIndex == -1 -> 0 // First
                    currentIndex >= musicQueue.lastIndex -> 0 // Ring
                    else -> currentIndex + 1 // Next
                }
                val targetSong = musicQueue[targetIdx]
                return@withLock targetSong
            }
            return@withLock null
        }

        targetSong?.let {
            playSongInQueue(it.id, trigger = trigger)
        }
    }

    private var fetchMetadataJob: Job? = null

    fun insertToQueueWithFetch(
        songDisplayId: String,
        instantPlay: Boolean,
        append: Boolean,
        playSource: PlaySource? = null,
    ) {
        if (fetchMetadataJob?.isActive == true) {
            fetchMetadataJob?.cancel()
        }

        fetchMetadataJob = scope.launch {
            playerState.fetchingMetadata = true
            try {
                val resp = api.songModule.detail(songDisplayId, auth = global.isLoggedIn)
                val data = if (resp.ok) {
                    val data = resp.ok<SongModule.PublicSongDetail>()
                    songCache.saveMetadata(data)
                    data
                } else {
                    val err = resp.err()
                    global.alert(err.msg)
                    return@launch
                }

                val item = MusicQueueItem.fromPublicDetail(data, playSource)
                insertToQueue(item, instantPlay, append).join()
            } catch (e: CancellationException) {
                // Do nothing, it's just cancelled
                Logger.i(TAG, "Cancelled")
            } catch (e: Throwable) {
                global.alert(e.message)
                Logger.e(TAG, "Failed to insert song to music queue", e)
            } finally {
                fetchMetadataJob = null
                playerState.fetchingMetadata = false
            }
        }
    }

    /**
     * Add song to queue
     * @param instantPlay instantly play after inserting
     * @param append appends to tail or insert after current playing
     */
    fun insertToQueue(
        item: MusicQueueItem,
        instantPlay: Boolean,
        append: Boolean
    ) = scope.launch {
        if (item.explicit == true && global.settings.kidsMode) {
            if (!global.askKidsPlay()) {
                return@launch
            }
        }

        queueMutex.withLock {
            val indexInQueue = musicQueue.indexOfFirst { it.id == item.id }

            if (indexInQueue != -1) {
                // If the song is already in the queue, refresh its playSource so re-triggering from
                // a new entry point attributes this playback to the new entry rather than the old one.
                if (musicQueue[indexInQueue].playSource != item.playSource) {
                    musicQueue = musicQueue.toMutableList().apply {
                        this[indexInQueue] = this[indexInQueue].copy(playSource = item.playSource)
                    }
                    shuffledQueue = shuffledQueue.map {
                        if (it.id == item.id) it.copy(playSource = item.playSource) else it
                    }
                }
            } else {
                // Add to queue
                val currentPlayingIndex = musicQueue.indexOfFirst { it.id == playerState.songInfo?.id }

                val queue = musicQueue.toMutableList()
                val shuffledQueue = shuffledQueue.toMutableList()

                if (append) {
                    // Append to tail
                    queue.add(item)
                    // Randomly add to shuffled queue
                    shuffledQueue.add(Random.nextInt(shuffleIndex, shuffledQueue.size + 1), item)
                } else {
                    // Insert to next
                    queue.add(currentPlayingIndex + 1, item)
                    shuffledQueue.add(shuffleIndex + 1, item)
                }
                musicQueue = queue
                this@PlayerService.shuffledQueue = shuffledQueue
            }
        }

        if (instantPlay) {
            playerState.hasSong = true
            playSongInQueue(item.id, trigger = PlayTrigger.MANUAL)
        }
    }

    fun playAll(items: List<MusicQueueItem>, filterExplicit: Boolean = global.settings.kidsMode) = scope.launch {
        replaceQueue(if (filterExplicit) items.filter { it.explicit != true } else items)
        next(trigger = PlayTrigger.MANUAL)
    }

    suspend fun replaceQueue(items: List<MusicQueueItem>) {
        previewMutex.withLock {
            clearPreviewState()
        }
        queueMutex.withLock {
            engine.stop()
            musicQueue = items
            shuffledQueue = items.shuffled()
            shuffleIndex = -1
        }
    }

    fun removeFromQueue(id: Long) = scope.launch {
        queueMutex.withLock {
            val currentPlayingIndex = musicQueue.indexOfFirst { it.id == playerState.songInfo?.id }
            val targetIndex = musicQueue.indexOfFirst { it.id == id }

            if (currentPlayingIndex == targetIndex) {
                if (musicQueue.size > 1) {
                    queueNext(trigger = PlayTrigger.AUTO)
                } else {
                    engine.stop()
                    playerState.clear()
                }
            }
            musicQueue = musicQueue.toMutableList().apply {
                removeAt(targetIndex)
            }.toList()
            shuffledQueue = shuffledQueue.toMutableList().apply {
                removeAll { it.id == id }
            }.toList()
        }
    }

    fun playOrPause() = scope.launch {
        if (isPreviewActive) {
            val resumeSongId = previewMutex.withLock {
                val id = savedQueueSongIdForPreview ?: playerState.songInfo?.id
                clearPreviewState()
                id
            }
            if (resumeSongId != null) {
                playSongInQueue(resumeSongId, instantPlay = true, trigger = PlayTrigger.AUTO)
            } else {
                engine.stop()
            }
            return@launch
        }
        // TODO: Redownload, if the song download failed
        if (!playerState.fetchingMetadata && !playerState.buffering) {
            if (engine.isPlaying()) {
                engine.pause()
            } else {
                engine.play()
            }
        }
    }

    fun setSongProgress(progress: Float) = scope.launch {
        if (isPreviewActive) return@launch
        if (!playerState.fetchingMetadata && !playerState.buffering) {
            playerState.songInfo?.let { songInfo ->
                val millis = (progress * (songInfo.durationSeconds * 1000L)).toLong()
                engine.seek(millis, true)

                // Update UI instantly
                // FIXME(player): This might be overwrite by progress syncing job
                playerState.updateCurrentMillis(millis)
            }
        }
    }

    fun startPreview(item: SongItem) = scope.launch {
        previewMutex.withLock {
            playPrepareJob?.cancel()
            fetchMetadataJob?.cancel()
            if (!isPreviewActive) {
                savedQueueSongIdForPreview = playerState.songInfo?.id
                savedQueueWasPlayingForPreview = playerState.isPlaying
            }
            playerState.isPlaying = false
            isPreviewActive = true
            previewIsPlaying = false
            previewId = item.id
            previewCurrentMillis = 0L
            previewDurationMillis = item.durationSeconds * 1000L
            try {
                engine.stop()
                engine.prepare(item, autoPlay = true)
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e(TAG, "Failed to start audio preview", e)
                clearPreviewState()
                global.alert(Res.string.player_play_failed, e.message ?: "")
            }
        }
    }

    fun togglePreviewPlayPause() = scope.launch {
        previewMutex.withLock {
            if (!isPreviewActive) return@launch
            if (engine.isPlaying()) {
                engine.pause()
            } else {
                if (previewDurationMillis > 0L && previewCurrentMillis >= previewDurationMillis - 200L) {
                    engine.seek(0L, autoStart = true)
                    previewCurrentMillis = 0L
                } else {
                    engine.play()
                }
            }
        }
    }

    fun seekPreview(progress: Float) = scope.launch {
        previewMutex.withLock {
            if (!isPreviewActive || previewDurationMillis <= 0L) return@launch
            val targetMs = (progress.coerceIn(0f, 1f) * previewDurationMillis).toLong()
            val shouldPlay = engine.isPlaying()
            engine.seek(targetMs, autoStart = shouldPlay)
            previewCurrentMillis = targetMs
        }
    }

    fun stopPreview(restoreQueueSong: Boolean = true) = scope.launch {
        val songToRestore = previewMutex.withLock {
            if (!isPreviewActive) return@launch
            val savedId = savedQueueSongIdForPreview
            val wasPlaying = savedQueueWasPlayingForPreview
            clearPreviewState()
            engine.stop()
            if (restoreQueueSong) savedId?.let { it to wasPlaying } else null
        }
        songToRestore?.let { (songId, wasPlaying) ->
            playSongInQueue(songId, instantPlay = wasPlaying, trigger = PlayTrigger.AUTO)
        }
    }

    private fun clearPreviewState() {
        isPreviewActive = false
        previewIsPlaying = false
        previewCurrentMillis = 0L
        previewDurationMillis = 0L
        previewId = null
        savedQueueSongIdForPreview = null
        savedQueueWasPlayingForPreview = false
    }

    fun updateVolume(volume: Float) = scope.launch {
        playerState.volume = volume
        engine.setVolume(volume)
        dataStore.set(PreferencesKeys.PLAYER_VOLUME, volume)
    }

    private suspend fun getSongItemCacheable(
        songId: Long,
        jmid: String,
        onMetadata: suspend (SongDetailInfo) -> Unit,
        onProgress: suspend (Float) -> Unit
    ): SongItem = coroutineScope {
        val cacheFromId = songCache.get(songId.toString())
        val cacheFromJmid = songCache.get(jmid)
        val cache = cacheFromId ?: cacheFromJmid
        val metadata: SongDetailInfo

        if (cache != null && !isCacheOutdated(cache)) {
            Logger.i(TAG, "Cache hit")
            val buffer = Buffer()
            metadata = cache.metadata
            onMetadata(cache.metadata)
            onProgress(1f)
            cache.audio.use {
                it.transferTo(buffer)
            }
            val coverBytes: ByteArray = cache.cover.readByteArray()
            val audioBytes: ByteArray = buffer.readByteArray()

            if (cacheFromId == null && cacheFromJmid != null) {
                // Migrate to id
                Logger.i(TAG, "Migrating cache from jmid to id")
                songCache.save(SongCache.Item(
                    key = songId.toString(),
                    metadata = metadata,
                    audio = Buffer().also { it.write(audioBytes) },
                    cover = Buffer().also { it.write(coverBytes) }
                ))
                songCache.delete(jmid)
            }

            // Get the latest data and update the cache
            fetchCacheAsync(songId, cache, jmid)

            val filename = metadata.audioUrl.substringAfterLast("/")
            val extension = filename.substringAfterLast(".")
            val item = SongItem.Local(
                id = metadata.id.toString(),
                title = metadata.title,
                artist = metadata.uploaderName,
                audioBytes = audioBytes,
                coverBytes = coverBytes,
                format = extension,
                durationSeconds = metadata.durationSeconds,
                replayGainDB = metadata.gain ?: 0f
            )
            return@coroutineScope item
        } else {
            Logger.i(TAG, "Cache not hit, getting metadata")

            onProgress(0f)
            val metadata = songCache.getMetadata(songId.toString()) ?: run {
                // Send the token so uploaders can still play their own hidden songs
                val resp = api.songModule.detailById(songId, auth = global.isLoggedIn)
                if (!resp.ok) {
                    if (resp.err().code == "not_found") throw SongUnavailableException(songId)
                    error(resp.err().msg)
                }
                resp.ok()
            }
            onMetadata(metadata)

            val filename = metadata.audioUrl.substringAfterLast("/")
            val extension = filename.substringAfterLast(".")

            if (engine.supportRemotePlay) {
                Logger.i(TAG, "Remote play")

                val item = SongItem.Remote(
                    id = metadata.id.toString(),
                    title = metadata.title,
                    artist = metadata.uploaderName,
                    audioUrl = metadata.audioUrl,
                    coverUrl = metadata.coverUrl,
                    format = extension,
                    durationSeconds = metadata.durationSeconds,
                    replayGainDB = metadata.gain ?: 0f
                )

                // TODO: Reuse the cached data from player core
                cacheInBackground(metadata)
                return@coroutineScope item
            } else {
                Logger.i(TAG, "Starting full download")

                val coverBytesAsync = async { api.httpClient.get(metadata.coverUrl).bodyAsBytes() }
                val audioBuffer = downloadAudio(metadata.audioUrl, onProgress)
                val coverBytes = coverBytesAsync.await()

                val cacheItem = SongCache.Item(
                    key = songId.toString(),
                    metadata = metadata,
                    audio = audioBuffer.copy(),
                    cover = Buffer().also { it.write(coverBytes) }
                )
                songCache.save(cacheItem)
                Logger.i(TAG, "Full download completed")

                val item = SongItem.Local(
                    id = metadata.id.toString(),
                    title = metadata.title,
                    artist = metadata.uploaderName,
                    audioBytes = audioBuffer.readByteArray(),
                    coverBytes = coverBytes,
                    format = extension,
                    durationSeconds = metadata.durationSeconds,
                    replayGainDB = metadata.gain ?: 0f
                )
                return@coroutineScope item
            }
        }
    }

    @OptIn(InternalIoApi::class)
    private fun isCacheOutdated(cache: SongCache.Item): Boolean {
        // Magic content length for the anti hotlink mp3 file
        if (cache.audio.peek().buffer.size == 2680727L) {
            return true
        } else {
            return false
        }
    }

    private suspend fun downloadAudio(url: String, onProgress: suspend (Float) -> Unit): Buffer {
        // Do not use HttpCache plugin because it will affect the progress (Bugs)
        val statement = downloadHttpClient.prepareGet(url) {
            headers[HttpHeaders.UserAgent] = getPlatform().userAgent
            headers[HttpHeaders.Referrer] = "https://hachimi.world/"
        }

        // FIXME(wasm)(player): Due to the bugs of ktor client, we can't get the content length header in wasm target
        //  KTOR-8377 JS/WASM: response doesn't contain the Content-Length header in a browser
        //  https://youtrack.jetbrains.com/issue/KTOR-8377/JS-WASM-response-doesnt-contain-the-Content-Length-header-in-a-browser
        //  KTOR-7934 JS/WASM fails with "IllegalStateException: Content-Length mismatch" on requesting gzipped content
        //  https://youtrack.jetbrains.com/issue/KTOR-7934/JS-WASM-fails-with-IllegalStateException-Content-Length-mismatch-on-requesting-gzipped-content
        var headContentLength: Long? = null
        // Workaround for wasm, we can use HEAD request to get the content length
        if (getPlatform().name.startsWith("Web")) {
            val resp = api.httpClient.head(url)
            headContentLength = resp.headers[HttpHeaders.ContentLength]?.toLongOrNull() ?: 0L
            Logger.i(TAG, "Head content length: $headContentLength bytes")
        }
        val buffer = statement.execute { resp ->
            val contentLength = resp.headers[HttpHeaders.ContentLength]?.toLongOrNull()
            Logger.i(TAG, "Content length: $contentLength bytes")

            val bestContentLength = contentLength ?: headContentLength
            val channel = resp.body<ByteReadChannel>()

            val buffer = if (bestContentLength != null) {
                val buffer = Buffer()
                var count = 0L
                while (!channel.exhausted()) {
                    val chunk = channel.readRemaining(1024 * 8)
                    count += chunk.transferTo(buffer)
                    val progress = count.toFloat() / bestContentLength
                    onProgress(progress.coerceIn(0f, 1f))
                }
                buffer
            } else {
                Logger.i(TAG, "Content-Length not found, progress is disabled")
                channel.readBuffer()
            }

            buffer
        }
        return buffer
    }

    private var cacheQueueMutex = Mutex()
    private var cacheQueue = ArrayDeque<Job>()
    private suspend fun cacheInBackground(metadata: SongModule.PublicSongDetail) {
        cacheQueueMutex.withLock {
            if (cacheQueue.size >= 3) {
                try {
                    cacheQueue.removeFirstOrNull()?.cancel()
                    Logger.d(TAG, "Cancelled background downloading task")
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    Logger.w(TAG, "Failed to cancel background downloading task", e)
                }
            }
        }

        val job = scope.launch {
            try {
                Logger.d(TAG, "Caching ${metadata.id} in background")
                val audioBuffer = downloadAudio(metadata.audioUrl, onProgress = {
                    // Do nothing
                })
                val coverBytes = api.httpClient.get(metadata.coverUrl).bodyAsBytes()

                val cacheItem = SongCache.Item(
                    key = metadata.id.toString(),
                    metadata = metadata,
                    audio = audioBuffer,
                    cover = Buffer().also { it.write(coverBytes) }
                )
                songCache.save(cacheItem)
                Logger.d(TAG, "Caching ${metadata.id} completed")
            } catch (e: CancellationException) {
                Logger.w(TAG, "Caching ${metadata.id} cancelled")
            } catch (e: Throwable) {
                Logger.e(TAG, "Failed to cache ${metadata.id}", e)
            }
        }

        cacheQueueMutex.withLock {
            cacheQueue.addLast(job)
        }
    }

    private fun fetchCacheAsync(songId: Long, cache: SongCache.Item, jmid: String) = scope.launch {
        try {
            Logger.i(TAG, "Fetching cache")
            val resp = api.songModule.detailById(songId, auth = global.isLoggedIn)
            if (!resp.ok) {
                if (resp.err().code == "not_found") {
                    // Deleted or hidden: don't keep playing it from the cache
                    songCache.delete(songId.toString())
                    songCache.delete(jmid)
                }
                Logger.e(TAG, "Failed to refresh song metadata: ${resp.err().msg}")
                return@launch
            }

            val data = resp.ok()
            if (cache.metadata != data) {
                Logger.i(TAG, "Metadata updated, invalidate cache")
                // If the audio file has updated, just invalidate the cache
                if (cache.metadata.audioUrl != data.audioUrl || cache.metadata.coverUrl != data.coverUrl) {
                    songCache.delete(songId.toString())
                    songCache.delete(jmid)
                }
                // Update the metadata
                songCache.saveMetadata(data)
            } else {
                Logger.i(TAG, "Metadata already up to date")
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e(TAG, "Failed to refresh song metadata", e)
        }
    }

    fun previous(trigger: PlayTrigger = PlayTrigger.MANUAL) = scope.launch {
        if (shuffleMode) {
            queueMutex.withLock {
                if (shuffledQueue.isEmpty()) return@withLock
                val index = if (shuffleIndex <= 0) {
                    shuffledQueue.lastIndex
                } else {
                    shuffleIndex - 1
                }
                val song = shuffledQueue[index]
                shuffleIndex = index
                playSongInQueue(song.id, trigger = trigger)
            }
            /*// Play the previously played song, (not a song in music queue)
            val index = if (historyCursor > 0) {
                playHistory.lastIndex
            } else {
                historyCursor
            }
            val previousSong = playHistory[index]
            historyCursor = index

            playSongInQueue(previousSong.songId)*/
        } else {
            // Play previous song in the queue
            queuePrevious(trigger = trigger)
        }
    }

    fun next(trigger: PlayTrigger = PlayTrigger.MANUAL) = scope.launch {
        Logger.i(TAG, "next clicked")
        if (shuffleMode) {
            queueMutex.withLock {
                if (shuffledQueue.isEmpty()) return@withLock
                val index = if (shuffleIndex >= shuffledQueue.lastIndex) {
                    0
                } else {
                    shuffleIndex + 1
                }
                val song = shuffledQueue[index]
                shuffleIndex = index
                playSongInQueue(song.id, trigger = trigger)
            }

            /*if (historyCursor >= playHistory.lastIndex) {
                // Get new random song
                val queue = musicQueue.map { it.id }.toSet()
                val played = playHistory.map { it.songId }.toSet()
                val remain = queue - played
                val randomSongId = remain.random()
                playSongInQueue(randomSongId).join()
            } else {
                val song = playHistory[historyCursor + 1]
                playSongInQueue(song.songId).join()
                historyCursor += 1
            }*/
        } else {
            queueNext(trigger = trigger)
        }
    }

    /**
     * Automatically play next song, generally triggered by player service.
     *
     * Only the autoNext abides by the `repeatMode`
     */
    private fun autoNext() = scope.launch {
        if (repeatMode) {
            // Just play this song
            playerState.songInfo?.id?.let {
                playSongInQueue(it, trigger = PlayTrigger.AUTO).join()
            }
        } else {
            next(trigger = PlayTrigger.AUTO)
        }
    }

    fun updateShuffleMode(value: Boolean) {
        shuffleMode = value
    }

    fun updateRepeatMode(value: Boolean) {
        repeatMode = value
    }

    fun clearQueue() = scope.launch {
        previewMutex.withLock {
            clearPreviewState()
        }
        queueMutex.withLock {
            musicQueue = emptyList()
            shuffledQueue = emptyList()
            shuffleIndex = -1

            engine.stop()
            playerState.clear()
            savePlayerState()
        }
    }

    @Serializable
    data class PlayerStatePersistence(
        val playingSongId: Long?,
        val queue: List<MusicQueueItem>
    )

    suspend fun restorePlayerState() {
        val volume = dataStore.get(PreferencesKeys.PLAYER_VOLUME) ?: 1f
        playerState.volume = volume
        engine.setVolume(volume)

        val data = dataStore.get(PreferencesKeys.PLAYER_MUSIC_QUEUE) ?: run {
            Logger.i(TAG, "Music queue was not found")
            return
        }

        val result = try {
            PersistenceJson.decodeFromString<PlayerStatePersistence>(data)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.w(TAG, "Failed to restore music queue", e)
            return
        }

        replaceQueue(result.queue)
        result.playingSongId?.let {
            playSongInQueue(it, instantPlay = false)
        }
    }

    suspend fun savePlayerState() {
        val playingSongId = playerState.songInfo?.id
        val data = PlayerStatePersistence(playingSongId, musicQueue)
        dataStore.set(PreferencesKeys.PLAYER_MUSIC_QUEUE, PersistenceJson.encodeToString(data))
    }

    suspend fun setReplayGainEnabled(enabled: Boolean) {
        engine.setReplayGainEnabled(enabled)
    }

    companion object {
        @OptIn(ExperimentalSerializationApi::class)
        internal val PersistenceJson = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    }
}
/** The server no longer serves the song: it was deleted or hidden. */
private class SongUnavailableException(val songId: Long) : Exception("Song $songId is no longer available")
