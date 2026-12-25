package world.hachimi.app.api.module

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.ok
import java.net.InetSocketAddress
import java.util.Base64
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

class SongVisibilityApiTest {
    private lateinit var server: HttpServer
    private val refreshCalls = AtomicInteger(0)
    private var lastDetailAuthHeader: String? = null
    private var lastSetPrivateBody: String? = null
    private var setPrivateShouldFailHidden = false

    private fun fakeJwt(sub: Long, iat: Long, exp: Long): String {
        val enc = Base64.getUrlEncoder().withoutPadding()
        val header = enc.encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val payload = enc.encodeToString("""{"sub":"$sub","iat":$iat,"exp":$exp}""".toByteArray())
        return "$header.$payload.sig"
    }

    private fun songPayload(isPrivate: Boolean, isHidden: Boolean = false): String = """
        {
            "id": 42,
            "display_id": "JM-KIMI-042",
            "title": "Private Track",
            "subtitle": "",
            "description": "",
            "duration_seconds": 180,
            "tags": [],
            "lyrics": "",
            "audio_url": "https://storage.hachimi.world/songs/42.mp3",
            "cover_url": "https://storage.hachimi.world/covers/42.webp",
            "production_crew": [],
            "creation_type": 1,
            "origin_infos": [],
            "uploader_uid": 1001,
            "uploader_name": "Creator",
            "play_count": 5,
            "like_count": 1,
            "external_links": [],
            "create_time": "2026-12-22T00:00:00Z",
            "release_time": "2026-12-22T00:00:00Z",
            "explicit": false,
            "gain": -6.0,
            "is_private": $isPrivate,
            "is_hidden": $isHidden
        }
    """.trimIndent()

    private fun respondJson(exchange: HttpExchange, body: String, status: Int = 200) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(status, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    @BeforeTest
    fun setUp() {
        refreshCalls.set(0)
        lastDetailAuthHeader = null
        lastSetPrivateBody = null
        setPrivateShouldFailHidden = false

        val now = Clock.System.now().epochSeconds
        val freshJwt = fakeJwt(sub = 1001L, iat = now, exp = now + 300)

        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/auth/refresh_token") { exchange ->
            refreshCalls.incrementAndGet()
            respondJson(
                exchange,
                """{"ok":true,"data":{"access_token":"$freshJwt","refresh_token":"rt-fresh","expires_in":"2027-01-01T00:00:00Z"}}""",
            )
        }
        val detailHandler: (HttpExchange) -> Unit = { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization")
            lastDetailAuthHeader = auth
            // Simulate backend `OptionalClaims`: only a valid non-expired token grants owner access to a private song;
            // an expired token silently degrades to `OptionalClaims(None)` -> `not_found`.
            if (auth == "Bearer $freshJwt") {
                respondJson(exchange, """{"ok":true,"data":${songPayload(isPrivate = true)}}""")
            } else {
                respondJson(exchange, """{"ok":false,"data":{"code":"not_found","msg":"Song not found"}}""")
            }
        }
        server.createContext("/song/detail", detailHandler)
        server.createContext("/song/detail_by_id", detailHandler)
        server.createContext("/song/set_private") { exchange ->
            lastSetPrivateBody = exchange.requestBody.bufferedReader().readText()
            if (setPrivateShouldFailHidden) {
                respondJson(
                    exchange,
                    """{"ok":false,"data":{"code":"song_is_hidden","msg":"This song is hidden by moderation"}}""",
                )
            } else {
                respondJson(exchange, """{"ok":true,"data":${songPayload(isPrivate = true)}}""")
            }
        }
        server.start()
    }

    @AfterTest
    fun tearDown() {
        server.stop(0)
    }

    @Test
    fun detailRefreshesExpiredAccessTokenByDefaultSoOwnerPrivateSongDoesNotSilently404() = runBlocking {
        val now = Clock.System.now().epochSeconds
        val expiredJwt = fakeJwt(sub = 1001L, iat = now - 600, exp = now - 300)
        val api = ApiClient("http://127.0.0.1:${server.address.port}")
        api.setToken(accessToken = expiredJwt, refreshToken = "rt-initial")

        // Call `detail()` WITHOUT explicit `auth = true` (as SongCommentsViewModel / ReviewDetailViewModel do).
        val byDisplayId = api.songModule.detail("JM-KIMI-042")
        assertTrue(byDisplayId.ok, "expired token must be refreshed before hitting OptionalClaims")
        assertTrue(byDisplayId.ok().isPrivate)
        assertEquals(1, refreshCalls.get())

        val byId = api.songModule.detailById(42L)
        assertTrue(byId.ok)
        assertTrue(byId.ok().isPrivate)
    }

    @Test
    fun anonymousVisitorCallsDetailWithoutTriggeringRefreshOrAuthHeader() = runBlocking {
        val api = ApiClient("http://127.0.0.1:${server.address.port}")

        val resp = api.songModule.detail("JM-KIMI-042")
        assertFalse(resp.ok)
        assertEquals("not_found", resp.err().code)
        assertEquals(0, refreshCalls.get())
        assertNull(lastDetailAuthHeader)
    }

    @Test
    fun setPrivateSendsWirePayloadAndHandlesModerationFreezeError() = runBlocking {
        val now = Clock.System.now().epochSeconds
        val validJwt = fakeJwt(sub = 1001L, iat = now, exp = now + 300)
        val api = ApiClient("http://127.0.0.1:${server.address.port}")
        api.setToken(accessToken = validJwt, refreshToken = "rt-valid")

        val okResp = api.songModule.setPrivate(SongModule.SetPrivateReq(songId = 42L, isPrivate = true))
        assertTrue(okResp.ok)
        assertTrue(okResp.ok().isPrivate)
        assertEquals("""{"song_id":42,"is_private":true}""", lastSetPrivateBody)

        setPrivateShouldFailHidden = true
        val blocked = api.songModule.setPrivate(SongModule.SetPrivateReq(songId = 42L, isPrivate = false))
        assertFalse(blocked.ok)
        assertEquals("song_is_hidden", blocked.err().code)
    }
}
