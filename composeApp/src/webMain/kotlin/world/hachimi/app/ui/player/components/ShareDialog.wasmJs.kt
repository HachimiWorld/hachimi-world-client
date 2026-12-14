package world.hachimi.app.ui.player.components

import coil3.PlatformContext
import world.hachimi.app.ui.share.copyToClipboard

actual fun share(context: PlatformContext, text: String): Int {
    copyToClipboard(context, text)
    return 0
}