package world.hachimi.app.api

import coil3.network.NetworkHeaders
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.content.ProgressListener
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.cache.HttpCache
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.onUpload
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.InputProvider
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.Source
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNamingStrategy
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import world.hachimi.app.LEGACY_PLACEHOLDER_DEVICE_INFO
import world.hachimi.app.api.module.AuthModule
import world.hachimi.app.api.module.CommentModule
import world.hachimi.app.api.module.CommitteeModule
import world.hachimi.app.api.module.ContributorModule
import world.hachimi.app.api.module.CreatorAnalyticsModule
import world.hachimi.app.api.module.RecommendModule
import world.hachimi.app.api.module.FeedModule
import world.hachimi.app.api.module.MessageModule
import world.hachimi.app.api.module.MomentModule
import world.hachimi.app.api.module.NotificationModule
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.api.module.PlayHistoryModule
import world.hachimi.app.api.module.PlaylistModule
import world.hachimi.app.api.module.PostModule
import world.hachimi.app.api.module.ReportModule
import world.hachimi.app.api.module.PublishModule
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.api.module.UserModule
import world.hachimi.app.api.module.VersionModule
import world.hachimi.app.getPlatform
import world.hachimi.app.logging.Logger
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val TAG = "ApiClient"

/**
 * Auto get refresh token
 */
class ApiClient(
    private val baseUrl: String,
) {
    companion object {
        const val VERSION: Int = 261216

        @OptIn(ExperimentalSerializationApi::class)
        internal val defaultJson = Json {
            // Ignoring unknown keys increases the forward compatibility
            // Compatible schema changes:
            // - Add: Added a new field in a new writer. (by `ignoreUnknownKeys`)
            // Not compatible schema changes:
            // - Delete: Read a missing field without default value.
            // - Rename: Rename a field.
            // - Change primitive data type
            // - Change data type between primitive value, object, array

            // Backward compatibility:
            // - Add: When you read a field that is not present in the old data, should provide a default value.
            //     Generally it is `null`. Set `explicitNulls` to false automatically get the backward compatibility by default for nullable field.
            // - Delete: Do not read a field in the old data anymore. It's compatible by `ignoreUnknownKeys`
            ignoreUnknownKeys = true
            explicitNulls = false

            prettyPrint = false
            namingStrategy = JsonNamingStrategy.SnakeCase
        }
    }

    internal val json = defaultJson

    internal val httpClient = HttpClient {
        install(ContentEncoding) {
            gzip()
        }
        install(ContentNegotiation) {
            json(json)
        }
        install(UserAgent) {
            agent = getPlatform().userAgent
        }
        install(HttpCache)
    }

    private val authLock = Mutex()
    internal var accessToken: String? = null
    internal var refreshToken: String? = null
    internal var deviceInfo: String = LEGACY_PLACEHOLDER_DEVICE_INFO
    internal var fallbackDeviceInfos: List<String> = emptyList()

    /**
     * How far the server clock is ahead of the local clock, in seconds. Negative when the local clock is ahead.
     *
     * Expiry is judged by the server's clock, so a device whose clock runs behind would keep sending an
     * access token the server already treats as expired. We measure the gap from the `iat` of every freshly
     * issued token and judge expiry in server time.
     */
    internal var clockOffsetSeconds: Long = 0
        private set

    /**
     * @param freshlyIssued Whether the tokens were issued by the server just now (e.g. from a login response).
     * Only then can its `iat` tell us how far the local clock is off. Tokens restored from storage are old.
     */
    fun setToken(
        accessToken: String?,
        refreshToken: String?,
        freshlyIssued: Boolean = false,
        deviceInfo: String? = null,
        fallbackDeviceInfos: List<String> = emptyList(),
    ) {
        this.accessToken = accessToken
        this.refreshToken = refreshToken
        if (deviceInfo != null) {
            this.deviceInfo = deviceInfo
        }
        this.fallbackDeviceInfos = fallbackDeviceInfos
        if (freshlyIssued && accessToken != null) updateClockOffset(accessToken)
    }

    private fun updateClockOffset(freshAccessToken: String) {
        val issuedAt = try {
            parseJwtWithoutVerification(freshAccessToken)["iat"]?.jsonPrimitive?.long
        } catch (e: Exception) {
            Logger.w(TAG, "Failed to read iat from access token", e)
            null
        } ?: return
        clockOffsetSeconds = clockOffsetSeconds(issuedAt, Clock.System.now())
        if (kotlin.math.abs(clockOffsetSeconds) >= 60) {
            Logger.i(TAG, "Local clock is off from the server clock by ${clockOffsetSeconds}s")
        }
    }

    private var authListener: AuthenticationListener = DefaultAuthenticationListener

    fun setAuthListener(authenticationListener: AuthenticationListener) {
        this.authListener = authenticationListener
    }

    internal fun buildUrl(path: String): String {
        return baseUrl + path
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun generateRequestId(): String = Uuid.random().toHexDashString()

    private fun HttpRequestBuilder.applyRequestId(id: String) {
        header("X-Request-Id", id)
    }

    internal suspend inline fun <reified T> upload(
        path: String,
        filename: String,
        source: Source,
        listener: ProgressListener? = null,
        auth: Boolean = true,
    ): WebResult<T> = postWith(path, auth) {
        setBody(
            MultiPartFormDataContent(
                formData {
                    append(
                        "image",
                        InputProvider { source },
                        headersOf(HttpHeaders.ContentDisposition, "filename=\"${filename}\"")
                    )
                }
            )
        )
        onUpload(listener)
    }

    internal suspend inline fun <reified T> postWith(
        path: String,
        auth: Boolean = true,
        crossinline block: HttpRequestBuilder.() -> Unit
    ): WebResult<T> =
        // Multipart bodies read their source once, so they can't be sent a second time
        execute("POST", path, auth, retryOnUnauthorized = false) { requestId ->
            httpClient.post(buildUrl(path)) {
                applyAuth()
                applyRequestId(requestId)
                block()
            }.body<HttpResponse>()
        }

    internal suspend inline fun <reified T> post(path: String, body: Any, auth: Boolean = true): WebResult<T> =
        execute("POST", path, auth) { requestId ->
            httpClient.post(buildUrl(path)) {
                applyAuth()
                applyRequestId(requestId)
                contentType(ContentType.Application.Json)
                setBody(body)
            }.body<HttpResponse>()
        }

    internal suspend inline fun <reified T> get(path: String, auth: Boolean = true): WebResult<T> =
        execute("GET", path, auth) { requestId ->
            httpClient.get(buildUrl(path)) {
                applyAuth()
                applyRequestId(requestId)
            }.body<HttpResponse>()
        }

    internal suspend inline fun <reified P, reified T> get(path: String, query: P, auth: Boolean = true): WebResult<T> =
        execute("GET", path, auth) { requestId ->
            httpClient.get(buildUrl(path)) {
                applyAuth()
                applyRequestId(requestId)

                val encoded = json.encodeToJsonElement(query)
                encoded.jsonObject.forEach { (key, value) ->
                    if (value is JsonNull) return@forEach
                    parameter(key, value.jsonPrimitive.content)
                }
            }.body<HttpResponse>()
        }

    /**
     * Refresh the access token if needed, send the request, and if the server still answers 401
     * (e.g. the local clock was too far off to notice the token had expired), refresh once and send it again.
     */
    internal suspend inline fun <reified T> execute(
        method: String,
        path: String,
        auth: Boolean,
        retryOnUnauthorized: Boolean = true,
        crossinline send: suspend (requestId: String) -> HttpResponse,
    ): WebResult<T> = withContext(Dispatchers.Default) {
        if (auth) refreshToken()

        var requestId = generateRequestId()
        Logger.d(TAG, "$method(requestId=$requestId) to $path")
        val sentToken = accessToken
        var resp = send(requestId)

        if (auth && retryOnUnauthorized && sentToken != null && resp.status == HttpStatusCode.Unauthorized) {
            Logger.w(TAG, "Request[$requestId] to $path was rejected with 401, refreshing token and retrying once")
            refreshToken(rejectedAccessToken = sentToken)
            if (accessToken != null && accessToken != sentToken) {
                requestId = generateRequestId()
                Logger.d(TAG, "$method(requestId=$requestId) to $path (retry)")
                resp = send(requestId)
            }
        }

        checkAndDecode<T>(resp, path, requestId)
    }

    // FIXME(api): If any api call triggered refreshing token, and then be canceled manually,
    //  after refreshing request be sent, before the responded token is set to state and be saved,
    //  any further requests will take the old used refresh-token, then cause 401 error.
    //  Update: This issue might be fixed by using `NonCancellable` context
    /**
     * Refresh the access token when it is about to expire in server time.
     *
     * @param rejectedAccessToken The token a request was just rejected with. Refresh now if it is still the
     * current one, whatever its `exp` says. If another request already replaced it, nothing to do.
     */
    internal suspend fun refreshToken(rejectedAccessToken: String? = null) = withContext(Dispatchers.Default + NonCancellable) {
        // Only execute once at the same time
        if (authLock.isLocked) {
            authLock.withLock { }
        } else {
            authLock.withLock {
                val currentToken = accessToken
                if (currentToken != null) {
                    val needsRefresh = if (rejectedAccessToken != null) {
                        currentToken == rejectedAccessToken
                    } else {
                        // Pick exp time from access token
                        val claims = parseJwtWithoutVerification(currentToken)
                        val expiration = claims.getValue("exp").jsonPrimitive.long // In seconds
                        shouldRefreshAccessToken(expiration, Clock.System.now(), clockOffsetSeconds)
                    }

                    if (needsRefresh) {
                        Logger.d(TAG, "Access token expired or about to expire, refreshing token")

                        val currentRefreshToken = refreshToken!!
                        val candidates = buildList {
                            add(deviceInfo)
                            for (fb in fallbackDeviceInfos) {
                                if (fb.isNotBlank() && fb !in this) add(fb)
                            }
                        }

                        var lastHttpResp: HttpResponse? = null
                        var lastDecodedResult: WebResult<AuthModule.TokenPair>? = null
                        var acceptedCandidate: String = deviceInfo

                        for ((index, candidateDevice) in candidates.withIndex()) {
                            val resp = try {
                                authModule.rawRefreshToken(
                                    AuthModule.RefreshTokenReq(
                                        refreshToken = currentRefreshToken,
                                        deviceInfo = candidateDevice,
                                    )
                                )
                            } catch (e: Throwable) {
                                if (e is CancellationException) throw e
                                Logger.e(TAG, "refreshToken: Error requesting to refreshing token", e)
                                error("Error requesting to refreshing token: ${e.message}")
                            }

                            lastHttpResp = resp
                            if (resp.status != HttpStatusCode.OK) {
                                break
                            }

                            val reqId = resp.headers["X-Request-Id"] ?: "unknown"
                            val decoded = checkAndDecode<AuthModule.TokenPair>(resp, "refresh_token", reqId)
                            lastDecodedResult = decoded
                            if (decoded.ok) {
                                acceptedCandidate = candidateDevice
                                break
                            }

                            // Rolling-deploy compatibility: if a newly upgraded client talks to an older
                            // server replica that still enforces exact `"Desktop Client"` equality, fall
                            // back to the legacy stored/placeholder device string without dropping login.
                            val shouldTryNext = decoded.err().code == "inconsistent_device" && index < candidates.lastIndex
                            if (!shouldTryNext) {
                                break
                            }
                            Logger.i(TAG, "refreshToken: Server rejected deviceInfo '$candidateDevice' with inconsistent_device, retrying fallback")
                        }

                        val resp = lastHttpResp!!
                        val requestId = resp.headers["X-Request-Id"] ?: "unknown"
                        if (resp.status == HttpStatusCode.OK) {
                            val result = lastDecodedResult!!

                            if (result.ok) {
                                val data = result.ok()
                                accessToken = data.accessToken
                                refreshToken = data.refreshToken
                                deviceInfo = acceptedCandidate
                                fallbackDeviceInfos = fallbackDeviceInfos.filter { it != acceptedCandidate }
                                updateClockOffset(data.accessToken)
                                authListener.onTokenChange(data.accessToken, data.refreshToken, acceptedCandidate)
                            } else {
                                val data = result.err()
                                Logger.w(TAG, "refreshToken: Refreshing token returns error: ${data.code}, ${data.msg}")
                                authListener.onAuthenticationError(
                                    AuthError.RefreshTokenError(
                                        requestId,
                                        "refresh_token",
                                        data,
                                    )
                                )
                            }
                        } else {
                            Logger.w(TAG, "Refreshing token failed with ${resp.status}")
                            authListener.onAuthenticationError(
                                AuthError.ErrorHttpResponse(
                                    requestId,
                                    "refresh_token",
                                    resp,
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    internal suspend inline fun <reified T> checkAndDecode(
        resp: HttpResponse,
        endpoint: String,
        requestId: String
    ): WebResult<T> {
        if (resp.status == HttpStatusCode.OK) {
            return resp.body<WebResult<T>>()
        } else if (resp.status == HttpStatusCode.Unauthorized) {
            authListener.onAuthenticationError(AuthError.UnauthorizedDuringRequest(requestId, endpoint, resp))
        }
        val content = resp.bodyAsText()
        error("Error response for request[${requestId}]: ${resp.status} ${content.take(100)}")
    }

    internal fun HttpRequestBuilder.applyAuth() {
        if (accessToken != null) {
            header("Authorization", "Bearer $accessToken")
        }
        header(HttpHeaders.Referrer, "https://hachimi.world/")
    }

    val authModule by lazy { AuthModule(this) }
    val userModule by lazy { UserModule(this) }
    val songModule by lazy { SongModule(this) }
    val playHistoryModule by lazy { PlayHistoryModule(this) }
    val publishModule by lazy { PublishModule(this) }
    val playlistModule by lazy { PlaylistModule(this) }
    val versionModule by lazy { VersionModule(this) }
    val contributorModule by lazy { ContributorModule(this) }
    val postModule by lazy { PostModule(this) }
    val notificationModule by lazy { NotificationModule(this) }
    val messageModule by lazy { MessageModule(this) }
    val reportModule by lazy { ReportModule(this) }
    val committeeModule by lazy { CommitteeModule(this) }
    val commentModule by lazy { CommentModule(this) }
    val momentModule by lazy { MomentModule(this) }
    val feedModule by lazy { FeedModule(this) }
    /** @since 261128 */
    val originModule by lazy { OriginModule(this) }
    /** @since 261216 */
    val recommendModule by lazy { RecommendModule(this) }
    /** @since 261218 */
    val creatorAnalyticsModule by lazy { CreatorAnalyticsModule(this) }
}

/** Refresh this long before the access token expires, so it doesn't expire while a request is on its way. */
internal val ACCESS_TOKEN_REFRESH_AHEAD: Duration = 30.seconds

/**
 * @param expiration The access token's `exp`, in epoch seconds of the server clock
 * @param clockOffsetSeconds How far the server clock is ahead of the local clock
 */
internal fun shouldRefreshAccessToken(
    expiration: Long,
    localNow: Instant,
    clockOffsetSeconds: Long,
    refreshAhead: Duration = ACCESS_TOKEN_REFRESH_AHEAD,
): Boolean {
    val serverNow = localNow + clockOffsetSeconds.seconds
    return serverNow >= Instant.fromEpochSeconds(expiration) - refreshAhead
}

/**
 * @param issuedAt The `iat` of a token the server issued just now, in epoch seconds
 * @return How far the server clock is ahead of the local clock, in seconds
 */
internal fun clockOffsetSeconds(issuedAt: Long, localNow: Instant): Long = issuedAt - localNow.epochSeconds

interface AuthenticationListener {
    suspend fun onTokenChange(accessToken: String, refreshToken: String, acceptedDeviceInfo: String)
    suspend fun onAuthenticationError(err: AuthError)
}

/**
 * @return payload
 */
@OptIn(ExperimentalEncodingApi::class)
fun parseJwtWithoutVerification(token: String): JsonObject {
    val jwtParts = token.split(".")
    if (jwtParts.size >= 2) { // Check if token has at least header and payload
        val decoder = Base64.UrlSafe.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL)
        val headerJson = decoder.decode(jwtParts[0]).decodeToString()
        val payloadJson = decoder.decode(jwtParts[1]).decodeToString()

        return Json.parseToJsonElement(payloadJson).jsonObject
    }
    throw IllegalArgumentException("JWT format error")
}

sealed class AuthError {
    /**
     * This error should not happen since we check and refresh tokens before requesting.
     *
     * But could happen when Api Client access a protected endpoint without setting `auth` to `true`
     */
    data class UnauthorizedDuringRequest(val requestId: String, val endpoint: String, val response: HttpResponse) :
        AuthError()

    /**
     * If server returns HTTP status error during refreshing token
     *
     * When this occurs, it's better to report to backend, or retry.
     */
    data class ErrorHttpResponse(val requestId: String, val endpoint: String, val response: HttpResponse) : AuthError()

    /**
     * If the refresh token request returns an error, such as
     * - `invalid_refresh_token`
     * - `inconsistent_device`
     * - `token_revoked`?
     *
     * When this occurs, should let the user to re-log in
     */
    data class RefreshTokenError(val requestId: String, val endpoint: String, val error: CommonError) : AuthError()

    /**
     * Unknown exception during authentication procedure
     */
    data class UnknownError(val requestId: String, val endpoint: String, val exception: Throwable) : AuthError()
}

object DefaultAuthenticationListener : AuthenticationListener {
    override suspend fun onTokenChange(accessToken: String, refreshToken: String, acceptedDeviceInfo: String) {

    }

    override suspend fun onAuthenticationError(err: AuthError) {
        error("Authentication error: $err")
    }
}

@Serializable
data class WebResp<T, E>(
    val ok: Boolean,
    val data: JsonElement
) {
    companion object {
        @OptIn(ExperimentalSerializationApi::class)
        val json = Json {
            ignoreUnknownKeys = true
            prettyPrint = false
            namingStrategy = JsonNamingStrategy.SnakeCase
        }
    }

    @Deprecated("Use ok() instead", ReplaceWith("ok()"))
    inline fun <reified U : T> okData(): U {
        return json.decodeFromJsonElement<U>(this.data)
    }

    @Deprecated("Use ok() instead", ReplaceWith("err()"))
    inline fun <reified D : E> errData(): E {
        return json.decodeFromJsonElement<D>(this.data)
    }
}

typealias WebResult<T> = WebResp<T, CommonError>

@Serializable
data class CommonError(
    val code: String,
    val msg: String
)

// Ohh! I like extension function! :p
inline fun <reified T> WebResp<T, *>.ok(): T {
    if (!ok) error("Trying to decode ok data with error response!")
    return WebResp.json.decodeFromJsonElement<T>(this.data)
}

inline fun <reified E> WebResp<*, E>.err(): E {
    if (ok) error("Trying to decode error data with ok response!")
    return WebResp.json.decodeFromJsonElement<E>(this.data)
}

val CoilHeaders = NetworkHeaders.Builder().apply {
    set(HttpHeaders.UserAgent, getPlatform().userAgent)
    set(HttpHeaders.Referrer, "https://hachimi.world/")
}.build()