package world.hachimi.app.player

import web.mediasession.MediaSession
import web.mediasession.MediaSessionAction
import web.mediasession.nexttrack
import web.mediasession.pause
import web.mediasession.play
import web.mediasession.previoustrack
import web.mediasession.stop
import web.navigator.navigator
import world.hachimi.app.logging.Logger
import world.hachimi.app.model.PlayerService
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

// Android WebViews (e.g. WeChat XWeb, QQ TBS X5) omit `navigator.mediaSession`.
// Reading kotlin-wrappers' non-null `navigator.mediaSession` directly throws NPE in Kotlin/Wasm.
@OptIn(ExperimentalWasmJsInterop::class)
internal fun hasMediaSession(): Boolean =
    js("typeof navigator !== 'undefined' && navigator != null && 'mediaSession' in navigator && navigator.mediaSession != null")

class WebPlayerHelper(
    private val playerService: PlayerService
) {
    fun initialize() {
        if (!hasMediaSession()) return
        try {
            val mediaSession = navigator.mediaSession
            mediaSession.setActionHandlerSafely(MediaSessionAction.play) {
                playerService.playOrPause()
            }
            mediaSession.setActionHandlerSafely(MediaSessionAction.pause) {
                // Damn. I should separate it to play()/pause()
                playerService.playOrPause()
            }
            mediaSession.setActionHandlerSafely(MediaSessionAction.stop) {
                playerService.playOrPause()
            }
            mediaSession.setActionHandlerSafely(MediaSessionAction.previoustrack) {
                playerService.previous()
            }
            mediaSession.setActionHandlerSafely(MediaSessionAction.nexttrack) {
                playerService.next()
            }
        } catch (e: Throwable) {
            Logger.w("player", "Failed to initialize MediaSession handlers", e)
        }
    }

    private fun MediaSession.setActionHandlerSafely(
        action: MediaSessionAction,
        handler: () -> Unit
    ) {
        try {
            setActionHandler(action) { handler() }
        } catch (e: Throwable) {
            Logger.w("player", "MediaSession action not supported: $action", e)
        }
    }
}

