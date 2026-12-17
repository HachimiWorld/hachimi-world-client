package world.hachimi.app.player

import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface
import world.hachimi.app.BuildKonfig
import world.hachimi.app.api.ApiClient
import java.net.InetSocketAddress
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopMediaControlsTest {
    private data class MockResponse(
        val status: Int,
        val contentType: String?,
        val body: ByteArray,
    )

    private lateinit var server: HttpServer
    private lateinit var client: HttpClient
    private val routes = mutableMapOf<String, MockResponse>()
    private val requestedPaths = CopyOnWriteArrayList<String>()
    private val createdFiles = mutableListOf<Path>()

    private val sampleJpegBytes: ByteArray by lazy { createTestImage(EncodedImageFormat.JPEG) }
    private val sampleWebpBytes: ByteArray by lazy { createTestImage(EncodedImageFormat.WEBP) }
    private val samplePngBytes: ByteArray by lazy { createTestImage(EncodedImageFormat.PNG) }

    @BeforeTest
    fun setUp() {
        routes.clear()
        requestedPaths.clear()
        client = HttpClient()
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val path = exchange.requestURI.rawPath
            requestedPaths += path
            val resp = routes[path] ?: MockResponse(404, "text/plain", "not found".toByteArray())
            resp.contentType?.let { exchange.responseHeaders.add("Content-Type", it) }
            exchange.sendResponseHeaders(resp.status, resp.body.size.toLong())
            exchange.responseBody.use { it.write(resp.body) }
        }
        server.start()
    }

    @AfterTest
    fun tearDown() {
        server.stop(0)
        client.close()
        createdFiles.forEach { it.deleteIfExists() }
        createdFiles.clear()
    }

    private fun baseUrl(trailingSlash: Boolean = false): String =
        "http://127.0.0.1:${server.address.port}" + if (trailingSlash) "/" else ""

    private fun createTestImage(format: EncodedImageFormat): ByteArray {
        val surface = Surface.makeRasterN32Premul(16, 16)
        surface.use {
            it.canvas.clear(0xFF336699.toInt())
            it.makeImageSnapshot().use { image ->
                return image.encodeToData(format, 85)!!.bytes
            }
        }
    }

    private fun trackPath(path: String?): Path? = path?.let(Path::of)?.also { createdFiles.add(it) }

    @Test
    fun derivedJpegCoverUrlHandlesValidAndBoundaryCases() {
        val prodAssets = "https://storage.hachimi.world"
        val devAssets = "https://pub-376779eb494c43509954704702c8241a.r2.dev"

        // Default BuildKonfig.ASSETS_BASE_URL integration
        val configuredBase = BuildKonfig.ASSETS_BASE_URL.trimEnd('/')
        assertEquals(
            "$configuredBase/images/cover/from-config.webp.jpg",
            derivedJpegCoverUrl("$configuredBase/images/cover/from-config.webp"),
        )

        // Normal .webp under configured assets origin
        assertEquals(
            "$prodAssets/images/cover/abc123.webp.jpg",
            derivedJpegCoverUrl("$prodAssets/images/cover/abc123.webp", prodAssets),
        )
        assertEquals(
            "$devAssets/images/cover/abc123.webp.jpg",
            derivedJpegCoverUrl("$devAssets/images/cover/abc123.webp", devAssets),
        )

        // Trailing slashes on assetsBaseUrl
        assertEquals(
            "$prodAssets/images/cover/abc123.webp.jpg",
            derivedJpegCoverUrl("$prodAssets/images/cover/abc123.webp", "$prodAssets/"),
        )
        assertEquals(
            "$prodAssets/images/cover/abc123.webp.jpg",
            derivedJpegCoverUrl("$prodAssets/images/cover/abc123.webp", "$prodAssets///"),
        )

        // Case-insensitive .webp extension, scheme, host, and explicit default port
        assertEquals(
            "$prodAssets/images/cover/ABC.WEBP.jpg",
            derivedJpegCoverUrl("$prodAssets/images/cover/ABC.WEBP", prodAssets),
        )
        assertEquals(
            "$prodAssets/images/cover/Mixed.WebP.jpg",
            derivedJpegCoverUrl("$prodAssets/images/cover/Mixed.WebP", prodAssets),
        )
        assertEquals(
            "HTTPS://STORAGE.HACHIMI.WORLD:443/images/cover/abc.webp.jpg",
            derivedJpegCoverUrl("HTTPS://STORAGE.HACHIMI.WORLD:443/images/cover/abc.webp", prodAssets),
        )

        // Query strings and fragments must be rejected
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abc.webp?v=1", prodAssets))
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abc.webp?", prodAssets))
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abc.webp#cover", prodAssets))
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abc.webp#", prodAssets))

        // Non-webp extensions and already-derived .webp.jpg must not double-append .jpg
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abc.jpg", prodAssets))
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abc.jpeg", prodAssets))
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abc.png", prodAssets))
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abc.webp.jpg", prodAssets))
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abc.WEBP.JPG", prodAssets))
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abcwebp", prodAssets))
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abc.webp/", prodAssets))

        // External / mismatched origins (including prefix spoofing, scheme, port, userinfo)
        assertNull(derivedJpegCoverUrl("https://cdn.example.com/images/cover/abc.webp", prodAssets))
        assertNull(derivedJpegCoverUrl("https://storage.hachimi.world.evil.com/images/cover/abc.webp", prodAssets))
        assertNull(derivedJpegCoverUrl("http://storage.hachimi.world/images/cover/abc.webp", prodAssets))
        assertNull(derivedJpegCoverUrl("https://storage.hachimi.world:8443/images/cover/abc.webp", prodAssets))
        assertNull(derivedJpegCoverUrl("https://user@storage.hachimi.world/images/cover/abc.webp", prodAssets))

        // Relative, non-HTTP, and blank inputs
        assertNull(derivedJpegCoverUrl("/images/cover/abc.webp", prodAssets))
        assertNull(derivedJpegCoverUrl("file:///tmp/abc.webp", prodAssets))
        assertNull(derivedJpegCoverUrl("", prodAssets))
        assertNull(derivedJpegCoverUrl("$prodAssets/images/cover/abc.webp", ""))

        // Subpath base URL boundary
        val subpathBase = "https://cdn.example.com/hachimi/"
        assertEquals(
            "https://cdn.example.com/hachimi/images/cover/abc.webp.jpg",
            derivedJpegCoverUrl("https://cdn.example.com/hachimi/images/cover/abc.webp", subpathBase),
        )
        assertNull(derivedJpegCoverUrl("https://cdn.example.com/other/images/cover/abc.webp", subpathBase))
        assertNull(derivedJpegCoverUrl("https://cdn.example.com/hachimi-other/abc.webp", subpathBase))
    }

    @Test
    fun isValidJpegResponseChecksMagicAndContentType() {
        assertTrue(isValidJpegResponse("image/jpeg", sampleJpegBytes))
        assertTrue(isValidJpegResponse("image/jpeg; charset=binary", sampleJpegBytes))
        assertTrue(isValidJpegResponse("image/jpg", sampleJpegBytes))
        assertTrue(isValidJpegResponse("application/octet-stream", sampleJpegBytes))
        assertTrue(isValidJpegResponse(null, sampleJpegBytes))

        assertFalse(isValidJpegResponse("image/webp", sampleJpegBytes))
        assertFalse(isValidJpegResponse("text/html", sampleJpegBytes))
        assertFalse(isValidJpegResponse("invalid content type", sampleJpegBytes))
        assertFalse(isValidJpegResponse("image/jpeg", sampleWebpBytes))
        assertFalse(isValidJpegResponse("image/jpeg", samplePngBytes))
        assertFalse(isValidJpegResponse("image/jpeg", "<html>404</html>".toByteArray()))
        assertFalse(isValidJpegResponse("image/jpeg", byteArrayOf()))
        assertFalse(isValidJpegResponse("image/jpeg", byteArrayOf(0xFF.toByte(), 0xD8.toByte())))
    }

    @Test
    fun prefersDerivedJpegAndSkipsSkiaWhenHit() = runBlocking {
        val coverPath = "/images/cover/hit.webp"
        routes["$coverPath.jpg"] = MockResponse(200, "image/jpeg", sampleJpegBytes)
        routes[coverPath] = MockResponse(200, "image/webp", sampleWebpBytes)

        var transcodeCalls = 0
        val downloader = DesktopCoverDownloader(
            httpClient = client,
            assetsBaseUrl = baseUrl(trailingSlash = true),
            transcodeToJpeg = {
                transcodeCalls++
                error("Skia transcoding must not run on derived JPEG hit")
            },
        )

        val localPath = downloader.downloadCover("${baseUrl()}$coverPath")
        val file = assertNotNull(trackPath(localPath))
        assertTrue(file.exists())
        assertTrue(file.fileName.toString().endsWith(".jpg"))
        assertContentEquals(sampleJpegBytes, file.readBytes())
        assertEquals(0, transcodeCalls)
        assertEquals(listOf("$coverPath.jpg"), requestedPaths.toList())
    }

    @Test
    fun fallsBackToOriginalWebpAndSkiaTranscodeOn404() = runBlocking {
        val coverPath = "/images/cover/unbackfilled.webp"
        routes["$coverPath.jpg"] = MockResponse(404, "application/xml", "<Error/>".toByteArray())
        routes[coverPath] = MockResponse(200, "image/webp", sampleWebpBytes)

        val downloader = DesktopCoverDownloader(
            httpClient = client,
            assetsBaseUrl = baseUrl(),
        )

        val localPath = downloader.downloadCover("${baseUrl()}$coverPath")
        val file = assertNotNull(trackPath(localPath))
        val outputBytes = file.readBytes()
        assertTrue(isValidJpegBytes(outputBytes))
        Image.makeFromEncoded(outputBytes).use { decoded ->
            assertEquals(16, decoded.width)
            assertEquals(16, decoded.height)
        }
        assertEquals(listOf("$coverPath.jpg", coverPath), requestedPaths.toList())
    }

    @Test
    fun fallsBackSafelyOnNon2xxAndInvalidJpegResponses() = runBlocking {
        // Case 1: 500 Internal Server Error on derived JPEG
        val errorCover = "/images/cover/server-error.webp"
        routes["$errorCover.jpg"] = MockResponse(500, "text/plain", "boom".toByteArray())
        routes[errorCover] = MockResponse(200, "image/webp", sampleWebpBytes)

        // Case 2: 200 OK with HTML error/SPA fallback page
        val htmlCover = "/images/cover/html-fallback.webp"
        routes["$htmlCover.jpg"] = MockResponse(200, "text/html", "<!doctype html><html></html>".toByteArray())
        routes[htmlCover] = MockResponse(200, "image/webp", sampleWebpBytes)

        // Case 3: 200 OK claiming image/jpeg but body is WebP bytes
        val lyingCover = "/images/cover/lying-mime.webp"
        routes["$lyingCover.jpg"] = MockResponse(200, "image/jpeg", sampleWebpBytes)
        routes[lyingCover] = MockResponse(200, "image/webp", sampleWebpBytes)

        // Case 4: 200 OK with JPEG bytes but mismatched image/webp Content-Type
        val mismatchedMimeCover = "/images/cover/mismatched-mime.webp"
        routes["$mismatchedMimeCover.jpg"] = MockResponse(200, "image/webp", sampleJpegBytes)
        routes[mismatchedMimeCover] = MockResponse(200, "image/webp", sampleWebpBytes)

        var transcodeCalls = 0
        val downloader = DesktopCoverDownloader(
            httpClient = client,
            assetsBaseUrl = baseUrl(),
            transcodeToJpeg = { bytes ->
                transcodeCalls++
                encodeImageAsJpeg(bytes)
            },
        )

        var previousFile: Path? = null
        for (path in listOf(errorCover, htmlCover, lyingCover, mismatchedMimeCover)) {
            val localPath = downloader.downloadCover("${baseUrl()}$path")
            val currentFile = assertNotNull(trackPath(localPath))
            assertTrue(Files.exists(currentFile))
            assertTrue(isValidJpegBytes(currentFile.readBytes()))
            previousFile?.let { assertFalse(it.exists(), "Previous cover file should be cleaned up") }
            previousFile = currentFile
        }
        assertEquals(4, transcodeCalls)
        assertEquals(
            listOf(
                "$errorCover.jpg", errorCover,
                "$htmlCover.jpg", htmlCover,
                "$lyingCover.jpg", lyingCover,
                "$mismatchedMimeCover.jpg", mismatchedMimeCover,
            ),
            requestedPaths.toList(),
        )
    }

    @Test
    fun skipsDerivedProbeForExternalAndNonWebpUrlsAndReturnsNullWhenAllFail() = runBlocking {
        val pngPath = "/images/cover/custom.png"
        routes[pngPath] = MockResponse(200, "image/png", samplePngBytes)

        val api = ApiClient(baseUrl())
        try {
            val downloader = DesktopCoverDownloader(
                httpClient = api.httpClient,
                assetsBaseUrl = baseUrl(),
            )

            // Non-webp URL skips .jpg probe completely
            val pngLocal = assertNotNull(trackPath(downloader.downloadCover("${baseUrl()}$pngPath")))
            assertTrue(isValidJpegBytes(pngLocal.readBytes()))
            assertEquals(listOf(pngPath), requestedPaths.toList())

            // External origin skips .jpg probe completely
            val externalServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
            val externalPaths = CopyOnWriteArrayList<String>()
            try {
                externalServer.createContext("/") { exchange ->
                    externalPaths += exchange.requestURI.rawPath
                    exchange.responseHeaders.add("Content-Type", "image/webp")
                    exchange.sendResponseHeaders(200, sampleWebpBytes.size.toLong())
                    exchange.responseBody.use { it.write(sampleWebpBytes) }
                }
                externalServer.start()
                val externalUrl = "http://127.0.0.1:${externalServer.address.port}/ext/cover.webp"
                val extLocal = assertNotNull(trackPath(downloader.downloadCover(externalUrl)))
                assertTrue(isValidJpegBytes(extLocal.readBytes()))
                assertEquals(listOf("/ext/cover.webp"), externalPaths.toList())
            } finally {
                externalServer.stop(0)
            }

            // Both derived JPEG and fallback missing -> returns null cleanly
            requestedPaths.clear()
            assertNull(downloader.downloadCover("${baseUrl()}/images/cover/missing.webp"))
            assertEquals(
                listOf("/images/cover/missing.webp.jpg", "/images/cover/missing.webp"),
                requestedPaths.toList(),
            )
        } finally {
            api.httpClient.close()
        }
    }

    @Test
    fun cancellationDuringDerivedProbeDoesNotTriggerFallback() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val release = CountDownLatch(1)
        val slowPaths = CopyOnWriteArrayList<String>()
        val slowServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val executor = Executors.newCachedThreadPool()
        slowServer.executor = executor
        slowServer.createContext("/") { exchange ->
            slowPaths += exchange.requestURI.rawPath
            started.complete(Unit)
            release.await(5, TimeUnit.SECONDS)
            exchange.sendResponseHeaders(404, -1)
            exchange.close()
        }
        slowServer.start()
        try {
            val base = "http://127.0.0.1:${slowServer.address.port}"
            val downloader = DesktopCoverDownloader(httpClient = client, assetsBaseUrl = base)
            var caughtCancellation = false
            val job = launch {
                try {
                    downloader.downloadCover("$base/images/cover/slow.webp")
                } catch (e: CancellationException) {
                    caughtCancellation = true
                    throw e
                }
            }
            withTimeout(5_000) { started.await() }
            job.cancelAndJoin()
            assertTrue(caughtCancellation, "CancellationException should propagate instead of falling back")
            assertEquals(listOf("/images/cover/slow.webp.jpg"), slowPaths.toList())
        } finally {
            release.countDown()
            slowServer.stop(0)
            executor.shutdownNow()
        }
    }
}
