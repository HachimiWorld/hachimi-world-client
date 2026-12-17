package world.hachimi.app.model

import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.auth_auth_token_invalid
import hachimiworld.composeapp.generated.resources.auth_login
import hachimiworld.composeapp.generated.resources.common_unknown_error
import hachimiworld.composeapp.generated.resources.global_error_check_min_api_failed
import hachimiworld.composeapp.generated.resources.need_login_message
import hachimiworld.composeapp.generated.resources.player_load_failed
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.compose.resources.StringResource
import org.koin.core.annotation.Singleton
import world.hachimi.app.LEGACY_PLACEHOLDER_DEVICE_INFO
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.AuthError
import world.hachimi.app.api.AuthenticationListener
import world.hachimi.app.api.err
import world.hachimi.app.api.module.AuthModule
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.api.ok
import world.hachimi.app.api.parseJwtWithoutVerification
import world.hachimi.app.currentDeviceInfo
import world.hachimi.app.logging.Logger
import world.hachimi.app.nav.NavigationRequest
import world.hachimi.app.nav.Route
import world.hachimi.app.player.PlayerEngine
import world.hachimi.app.storage.MyDataStore
import world.hachimi.app.storage.PreferencesKeys
import world.hachimi.app.storage.SongCache
import world.hachimi.app.update.UpdateManager
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Global shared data and logic. Can work without UI displaying (But still requires compose snapshot runtime)
 *
 * // TODO: Decouple the logics here
 */
@Singleton
class GlobalStore(
    private val dataStore: MyDataStore,
    private val api: ApiClient,
    private val engine: PlayerEngine,
    songCache: SongCache
) {
    var initialized by mutableStateOf(false)
    val settings by lazy { Settings(dataStore, player) }
    var isLoggedIn by mutableStateOf(false)
        private set
    var userInfo by mutableStateOf<UserInfo?>(null)
        private set
    var currentJti: String? = null
        private set
    var playerExpanded by mutableStateOf(false)
        private set
    val events = AppEvents()
    val player = PlayerService(this, dataStore, api, engine, songCache)
    val like = CurrentSongLike(this, api)
    val starPrompt = StarPrompt(dataStore, events.events) {
        updates.prompt != null || showKidsDialog || showApiVersionIncompatible
    }
    private val scope = CoroutineScope(Dispatchers.Default)
    val snackbarHostState = SnackbarHostState()
    private val _appNavigationRequests = MutableSharedFlow<NavigationRequest>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val appNavigationRequests = _appNavigationRequests.asSharedFlow()

    @Serializable
    data class MusicQueueItem(
        val id: Long,
        val displayId: String,
        val name: String,
        val artist: String,
        val duration: Duration,
        val coverUrl: String,
        val explicit: Boolean?,
        /**
         * Where this queue entry originated from, used for `/play_history/touch*` attribution.
         * @since 261216
         */
        val playSource: PlaySource? = null,
    )

    fun initialize() = scope.launch {
        if (!initialized) {
            launch(Dispatchers.Default) {
                coroutineScope {
                    launch { settings.loadSettings() }
                    launch { loadLoginStatus() }
                    launch {
                        try {
                            player.initialize()
                        } catch (e: Throwable) {
                            if (e is CancellationException) throw e
                            Logger.e("global", "Failed to initialize player", e)
                            alert(Res.string.player_load_failed)
                        }
                    }
                }
                initialized = true
            }
        }
        launch { checkMinApiVersion() }
        events.send(AppEvent.AppLaunched)
        like.start()
        updates.start()
    }

    private suspend fun loadLoginStatus() {
        val uid = dataStore.get(PreferencesKeys.USER_UID)
        val username = dataStore.get(PreferencesKeys.USER_NAME)
        val avatar = dataStore.get(PreferencesKeys.USER_AVATAR)
        val accessToken = dataStore.get(PreferencesKeys.AUTH_ACCESS_TOKEN)
        val refreshToken = dataStore.get(PreferencesKeys.AUTH_REFRESH_TOKEN)
        val storedDeviceInfo = dataStore.get(PreferencesKeys.AUTH_DEVICE_INFO)
        val latestDeviceInfo = currentDeviceInfo()
        val fallbacks = listOfNotNull(storedDeviceInfo, LEGACY_PLACEHOLDER_DEVICE_INFO)
            .distinct()
            .filter { it != latestDeviceInfo }

        if (uid != null && username != null && accessToken != null && refreshToken != null) {
            api.setToken(
                accessToken = accessToken,
                refreshToken = refreshToken,
                deviceInfo = latestDeviceInfo,
                fallbackDeviceInfos = fallbacks,
            )
            currentJti = extractJti(refreshToken)
            api.setAuthListener(object : AuthenticationListener {
                override suspend fun onTokenChange(
                    accessToken: String,
                    refreshToken: String,
                    acceptedDeviceInfo: String,
                ) {
                    dataStore.set(PreferencesKeys.AUTH_ACCESS_TOKEN, accessToken)
                    dataStore.set(PreferencesKeys.AUTH_REFRESH_TOKEN, refreshToken)
                    if (acceptedDeviceInfo != LEGACY_PLACEHOLDER_DEVICE_INFO) {
                        dataStore.set(PreferencesKeys.AUTH_DEVICE_INFO, acceptedDeviceInfo)
                    }
                    currentJti = extractJti(refreshToken)
                }

                override suspend fun onAuthenticationError(err: AuthError) {
                    // TODO: Should we process other errors?
                    when (err) {
                        is AuthError.RefreshTokenError -> {
                            logoutInternal(navigateHome = false)
                            alert(Res.string.auth_auth_token_invalid)
                            recordAuthEntry(AuthSource.TokenExpired)
                            replaceAppRoutes(Route.Root.Home.Main, Route.Auth())
                        }

                        is AuthError.ErrorHttpResponse -> {}
                        is AuthError.UnknownError -> {}
                        is AuthError.UnauthorizedDuringRequest -> {}
                    }
                }
            })
            isLoggedIn = true
            userInfo = UserInfo(uid, username, avatarUrl = avatar)
        }
    }

    private fun extractJti(token: String): String? {
        return try {
            parseJwtWithoutVerification(token)["jti"]?.jsonPrimitive?.content
        } catch (_: Exception) { null }
    }

    fun logout() = scope.launch {
        logoutInternal()
    }

    fun requestAppNavigation(request: NavigationRequest) {
        _appNavigationRequests.tryEmit(request)
    }

    private fun replaceAppRoutes(vararg routes: NavKey) {
        requestAppNavigation(NavigationRequest.Replace(routes.toList()))
    }

    private suspend fun logoutInternal(navigateHome: Boolean = true) {
        api.setToken(null, null)
        dataStore.delete(PreferencesKeys.USER_UID)
        dataStore.delete(PreferencesKeys.USER_NAME)
        dataStore.delete(PreferencesKeys.USER_AVATAR)
        dataStore.delete(PreferencesKeys.AUTH_ACCESS_TOKEN)
        dataStore.delete(PreferencesKeys.AUTH_REFRESH_TOKEN)
        dataStore.delete(PreferencesKeys.AUTH_DEVICE_INFO)
        isLoggedIn = false
        userInfo = null
        currentJti = null
        if (navigateHome) {
            replaceAppRoutes(Route.Root.Home.Main)
        }
    }

    //    @Deprecated("Use alert with i18n instead")
    fun alert(text: String?) {
        scope.launch {
            snackbarHostState.showSnackbar(
                text?.take(64) ?: org.jetbrains.compose.resources.getString(Res.string.common_unknown_error),
            )
        }
    }

    fun alert(text: StringResource, vararg params: Any) {
        // Resolve a StringResource to a localized String and delegate to the existing alert(text: String?)
        scope.launch {
            try {
                val resolved = org.jetbrains.compose.resources.getString(text, *params)
                alert(resolved)
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                // Fallback to a simple unknown error message if getString isn't available on the platform
                alert("Unknown Error")
            }
        }
    }

    private var pendingAuthSource: AuthSource? = null
    /** Preserves an inviter UID from an external referral URL across in-session browsing before signup. */
    var sessionInviterUid: Long? = null
        private set

    /** Records a strongly typed [AuthSource] touchpoint before navigating to [Route.Auth]. @since 261217 */
    fun recordAuthEntry(source: AuthSource) {
        pendingAuthSource = source
        source.inviterUid?.takeIf { it > 0 }?.let { sessionInviterUid = it }
    }

    /** Records an inviter UID received on an incoming [Route.Auth] URL so browsing first doesn't drop referral credit. @since 261217 */
    fun rememberInviterUid(inviterUid: Long?) {
        inviterUid?.takeIf { it > 0 }?.let { sessionInviterUid = it }
    }

    /** Reads and resets the last recorded in-app [AuthSource]. @since 261217 */
    fun consumeAuthSource(): AuthSource? {
        val source = pendingAuthSource
        pendingAuthSource = null
        return source
    }

    /** Pushes [Route.Auth] from non-Composable stores while recording [source]. @since 261217 */
    fun openAuth(initialLogin: Boolean = true, source: AuthSource? = null) {
        if (source != null) {
            recordAuthEntry(source)
        }
        requestAppNavigation(NavigationRequest.Push(Route.Auth(initialLogin = initialLogin)))
    }

    /**
     * Shows a calm login prompt toast with an actionable button that navigates straight to [Route.Auth],
     * preserving the user's underlying screen so they return right here after signing in.
     *
     * @since 261217
     */
    fun promptLogin(source: AuthSource) {
        scope.launch {
            try {
                val msg = org.jetbrains.compose.resources.getString(Res.string.need_login_message)
                val action = org.jetbrains.compose.resources.getString(Res.string.auth_login)
                val result = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = action,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    openAuth(initialLogin = true, source = source)
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                alert(Res.string.need_login_message)
            }
        }
    }

    fun expandPlayer() {
        playerExpanded = true
    }

    fun shrinkPlayer() {
        playerExpanded = false
    }

    fun setLoginUser(uid: Long, name: String, avatarUrl: String?, update: Boolean) {
        Snapshot.withMutableSnapshot {
            if (update && userInfo == null) {
                return
            }
            userInfo = UserInfo(
                uid = uid,
                name = name,
                avatarUrl = avatarUrl
            )
            isLoggedIn = true
        }
        scope.launch {
            dataStore.set(PreferencesKeys.USER_NAME, name)
            dataStore.set(PreferencesKeys.USER_UID, uid)

            avatarUrl?.let {
                dataStore.set(PreferencesKeys.USER_AVATAR, avatarUrl)
            }
        }
    }


    var showApiVersionIncompatible by mutableStateOf(false)
        private set
    var serverVersion by mutableStateOf("")
    var serverMinVersion by mutableStateOf("")
    val clientApiVersion by mutableStateOf(ApiClient.VERSION)

    private suspend fun checkMinApiVersion() {
        try {
            val resp = api.versionModule.server()
            // We assume it won't return false
            val data = resp.ok()
            serverVersion = data.version.toString()
            serverMinVersion = data.minVersion.toString()

            if (ApiClient.VERSION < data.minVersion) {
                showApiVersionIncompatible = true
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("player", "Failed to check min API version", e)
            alert(Res.string.global_error_check_min_api_failed)
        }
    }

    val updates = UpdateManager(
        api = api,
        dataStore = dataStore,
        alert = { alert(it) },
        alertText = { alert(it) },
    )

    var showKidsDialog by mutableStateOf(false)
        private set

    private val kidsContMutex = Mutex()
    private var kidsCont: Continuation<Boolean>? = null

    suspend fun askKidsPlay(): Boolean {
        return kidsContMutex.withLock {
            showKidsDialog = true
            val result = suspendCoroutine<Boolean> { cont ->
                kidsCont = cont
            }
            kidsCont = null
            result
        }
    }

    fun confirmKidsPlay(choice: Boolean) {
        showKidsDialog = false
        kidsCont?.resume(choice)
    }
}

fun GlobalStore.MusicQueueItem.Companion.fromPublicDetail(
    value: SongModule.PublicSongDetail,
    playSource: PlaySource? = null,
): GlobalStore.MusicQueueItem {
    return GlobalStore.MusicQueueItem(
        id = value.id,
        displayId = value.displayId,
        name = value.title,
        artist = value.uploaderName,
        duration = value.durationSeconds.seconds,
        coverUrl = value.coverUrl,
        explicit = value.explicit,
        playSource = playSource,
    )
}

fun GlobalStore.MusicQueueItem.Companion.fromSearchSongItem(
    value: SongModule.SearchSongItem,
    playSource: PlaySource? = null,
): GlobalStore.MusicQueueItem {
    return GlobalStore.MusicQueueItem(
        id = value.id,
        displayId = value.displayId,
        name = value.title,
        artist = value.uploaderName,
        duration = value.durationSeconds.seconds,
        coverUrl = value.coverArtUrl,
        explicit = value.explicit,
        playSource = playSource,
    )
}