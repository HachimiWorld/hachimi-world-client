package world.hachimi.app.player

import androidx.compose.runtime.snapshotFlow
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import uniffi.hachimi.MediaControlEvent
import uniffi.hachimi.MediaControls
import uniffi.hachimi.MediaControlsListener
import uniffi.hachimi.MediaInfo
import uniffi.hachimi.PlaybackState
import world.hachimi.app.BuildKonfig
import world.hachimi.app.api.ApiClient
import world.hachimi.app.logging.Logger
import world.hachimi.app.model.PlayerService
import java.net.URI
import java.net.URISyntaxException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import kotlin.io.path.absolutePathString
import kotlin.io.path.deleteIfExists
import kotlin.io.path.writeBytes
import kotlin.math.abs

private const val TAG = "media_controls"

/**
 * Derives the pre-generated R2 baseline JPEG URL (`"$url.jpg"`) when [url] belongs to the
 * configured [assetsBaseUrl] origin, has no query or fragment, and ends with `.webp`
 * (case-insensitive); returns `null` otherwise.
 *
 * @since 261216
 */
internal fun derivedJpegCoverUrl(
    url: String,
    assetsBaseUrl: String = BuildKonfig.ASSETS_BASE_URL,
): String? {
    if (url.isBlank() || assetsBaseUrl.isBlank()) return null
    if ('?' in url || '#' in url) return null

    val targetUri = parseHttpUri(url) ?: return null
    val baseUri = parseHttpUri(assetsBaseUrl.trim()) ?: return null
    if (baseUri.rawQuery != null || baseUri.rawFragment != null) return null

    if (!targetUri.scheme.equals(baseUri.scheme, ignoreCase = true)) return null
    if (!targetUri.host.equals(baseUri.host, ignoreCase = true)) return null
    if (targetUri.effectivePort() != baseUri.effectivePort()) return null
    if (targetUri.rawUserInfo != baseUri.rawUserInfo) return null

    val path = targetUri.rawPath.orEmpty()
    val basePath = baseUri.rawPath.orEmpty().trimEnd('/')
    if (basePath.isNotEmpty() && !path.startsWith("$basePath/")) return null
    if (!path.endsWith(".webp", ignoreCase = true)) return null

    return "$url.jpg"
}

private fun parseHttpUri(raw: String): URI? {
    val uri = try {
        URI(raw)
    } catch (_: URISyntaxException) {
        return null
    }
    val scheme = uri.scheme?.lowercase() ?: return null
    if (scheme != "http" && scheme != "https") return null
    if (uri.host.isNullOrBlank()) return null
    return uri
}

private fun URI.effectivePort(): Int = when {
    port != -1 -> port
    scheme.equals("http", ignoreCase = true) -> 80
    scheme.equals("https", ignoreCase = true) -> 443
    else -> -1
}

internal fun isValidJpegBytes(bytes: ByteArray): Boolean =
    bytes.size >= 4 &&
        bytes[0] == 0xFF.toByte() &&
        bytes[1] == 0xD8.toByte() &&
        bytes[2] == 0xFF.toByte()

internal fun isValidJpegResponse(rawContentType: String?, bytes: ByteArray): Boolean {
    if (!isValidJpegBytes(bytes)) return false
    if (rawContentType.isNullOrBlank()) return true
    val contentType = try {
        ContentType.parse(rawContentType).withoutParameters()
    } catch (_: Throwable) {
        return false
    }
    return contentType == ContentType.Image.JPEG ||
        (contentType.contentType.equals("image", ignoreCase = true) &&
            contentType.contentSubtype.equals("jpg", ignoreCase = true)) ||
        contentType == ContentType.Application.OctetStream
}

internal fun encodeImageAsJpeg(bytes: ByteArray): ByteArray =
    Image.makeFromEncoded(bytes).use { image ->
        image.encodeToData(EncodedImageFormat.JPEG, 90)?.bytes
    } ?: error("Failed to encode cover as JPEG")

/**
 * Downloads a cover image as a local JPEG file for system media controls, preferring pre-generated
 * R2 JPEG derivatives to avoid Skia decoding/re-encoding and falling back to transcoding [url].
 *
 * @since 261216
 */
internal class DesktopCoverDownloader(
    private val httpClient: HttpClient,
    private val assetsBaseUrl: String = BuildKonfig.ASSETS_BASE_URL,
    private val transcodeToJpeg: (ByteArray) -> ByteArray = ::encodeImageAsJpeg,
) {
    private var coverFile: Path? = null

    suspend fun downloadCover(url: String): String? = withContext(Dispatchers.IO) {
        try {
            val jpeg = derivedJpegCoverUrl(url, assetsBaseUrl)
                ?.let { jpegUrl -> tryDownloadDerivedJpeg(jpegUrl, originalUrl = url) }
                ?: downloadAndTranscodeCover(url)
            val file = Files.createTempFile("hachimi-cover-", ".jpg")
            file.toFile().deleteOnExit()
            try {
                file.writeBytes(jpeg)
            } catch (e: Throwable) {
                file.deleteIfExists()
                throw e
            }
            // Keep only the current cover, which the system may read lazily
            coverFile?.deleteIfExists()
            coverFile = file
            file.absolutePathString()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(TAG, "Failed to download cover: $url", e)
            null
        }
    }

    private suspend fun tryDownloadDerivedJpeg(jpegUrl: String, originalUrl: String): ByteArray? {
        return try {
            httpClient.prepareGet(jpegUrl).execute { response ->
                if (!response.status.isSuccess()) {
                    Logger.d(
                        TAG,
                        "Derived JPEG cover returned HTTP ${response.status.value}, falling back to $originalUrl",
                    )
                    return@execute null
                }
                val bytes = response.bodyAsBytes()
                val rawContentType = response.headers[HttpHeaders.ContentType]
                if (!isValidJpegResponse(rawContentType, bytes)) {
                    Logger.d(
                        TAG,
                        "Derived JPEG cover was invalid (contentType=$rawContentType, size=${bytes.size}), falling back to $originalUrl",
                    )
                    return@execute null
                }
                bytes
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.d(TAG, "Derived JPEG cover request failed (${e.message}), falling back to $originalUrl")
            null
        }
    }

    private suspend fun downloadAndTranscodeCover(url: String): ByteArray {
        val bytes = httpClient.prepareGet(url).execute { response ->
            if (!response.status.isSuccess()) {
                error("Unexpected HTTP ${response.status.value} for cover: $url")
            }
            response.bodyAsBytes()
        }
        // Covers are WebP, which Windows and some Linux desktops cannot decode without extra codecs
        return transcodeToJpeg(bytes)
    }
}

/**
 * Bridges the player to the system media controls: SMTC on Windows, Now Playing on macOS and MPRIS on Linux.
 *
 * @since 261005
 */
class DesktopMediaControls(
    private val player: PlayerService,
    private val api: ApiClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var controls: MediaControls? = null

    /**
     * Called when the system asks to bring the app to the front (MPRIS only).
     */
    var onRaise: (() -> Unit)? = null

    private data class Metadata(
        val title: String,
        val author: String,
        val coverUrl: String?,
        val durationMillis: Long,
    )

    private data class SentPlayback(val playing: Boolean, val positionMillis: Long, val sentAtNanos: Long)

    // Forces the next playback sync, e.g. after the metadata was replaced
    @Volatile
    private var lastPlayback: SentPlayback? = null
    private val coverDownloader = DesktopCoverDownloader(api.httpClient)

    fun initialize() {
        if (controls != null) return
        controls = try {
            val dbusName = when (BuildKonfig.BUILD_TYPE) {
                "release" -> "hachimi_world"
                else -> "hachimi_world_${BuildKonfig.BUILD_TYPE}"
            }
            MediaControls(displayName = BuildKonfig.APP_NAME, dbusName = dbusName, listener = Listener())
        } catch (e: Throwable) {
            Logger.e(TAG, "Failed to initialize system media controls", e)
            return
        }
        scope.launch { syncMetadata() }
        scope.launch { syncPlayback() }
    }

    private suspend fun syncMetadata() {
        snapshotFlow {
            val state = player.playerState
            if (state.hasSong) Metadata(
                title = state.displayedTitle,
                author = state.displayedAuthor,
                coverUrl = state.displayedCover,
                durationMillis = state.displayedDurationMillis,
            ) else null
        }.distinctUntilChanged().collectLatest { metadata ->
            val controls = controls ?: return@collectLatest
            if (metadata == null) {
                controls.setMetadata(null)
                return@collectLatest
            }
            controls.setMetadata(metadata.toMediaInfo(coverPath = null))
            lastPlayback = null
            // The system cannot always load our cover URLs, so hand it a local file
            val coverPath = metadata.coverUrl?.let { downloadCover(it) } ?: return@collectLatest
            controls.setMetadata(metadata.toMediaInfo(coverPath = coverPath))
            lastPlayback = null
        }
    }

    private fun Metadata.toMediaInfo(coverPath: String?) = MediaInfo(
        title = title,
        artist = author,
        coverPath = coverPath,
        duration = durationMillis.takeIf { it > 0 }?.let { Duration.ofMillis(it) },
    )

    private suspend fun downloadCover(url: String): String? = coverDownloader.downloadCover(url)

    /**
     * Systems extrapolate the position while playing, so it is only sent when the state changes or drifts, e.g. after a seek.
     */
    private suspend fun syncPlayback() {
        while (scope.isActive) {
            val controls = controls ?: return
            val state = player.playerState
            val now = System.nanoTime()
            val position = state.displayedCurrentMillis
            val last = lastPlayback

            if (!state.hasSong) {
                if (last != null) {
                    controls.setPlayback(PlaybackState.Stopped)
                    lastPlayback = null
                }
            } else {
                val playing = state.isPlaying
                val expected = last?.let {
                    if (it.playing) it.positionMillis + (now - it.sentAtNanos) / 1_000_000 else it.positionMillis
                }
                if (last == null || last.playing != playing || abs(position - expected!!) > 1500) {
                    val duration = Duration.ofMillis(position.coerceAtLeast(0))
                    controls.setPlayback(
                        if (playing) PlaybackState.Playing(duration) else PlaybackState.Paused(duration)
                    )
                    lastPlayback = SentPlayback(playing, position, now)
                }
            }
            delay(250)
        }
    }

    private fun seekTo(millis: Long) {
        val duration = player.playerState.displayedDurationMillis
        if (duration <= 0) return
        player.setSongProgress((millis.toFloat() / duration).coerceIn(0f, 1f))
    }

    private inner class Listener : MediaControlsListener {
        override fun onEvent(event: MediaControlEvent) {
            Logger.d(TAG, "Event: $event")
            val state = player.playerState
            when (event) {
                MediaControlEvent.Play -> if (!state.isPlaying) player.playOrPause()
                MediaControlEvent.Pause, MediaControlEvent.Stop -> if (state.isPlaying) player.playOrPause()
                MediaControlEvent.Toggle -> player.playOrPause()
                MediaControlEvent.Next -> player.next()
                MediaControlEvent.Previous -> player.previous()
                is MediaControlEvent.SetPosition -> seekTo(event.position.toMillis())
                is MediaControlEvent.SeekBy -> {
                    val offset = event.offset?.toMillis() ?: 10_000L
                    seekTo(state.displayedCurrentMillis + if (event.forward) offset else -offset)
                }
                MediaControlEvent.Raise -> onRaise?.invoke()
            }
        }

        override fun onError(message: String) {
            Logger.w(TAG, message)
        }
    }
}
