package world.hachimi.app.ui.share

import coil3.PlatformContext
import js.array.toJsArray
import js.buffer.toArrayBuffer
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js
import kotlin.js.unsafeCast
import web.blob.Blob
import web.dom.document
import web.html.HTMLAnchorElement
import web.navigator.navigator
import web.url.URL
import world.hachimi.app.logging.Logger

@OptIn(ExperimentalWasmJsInterop::class)
private fun hasClipboardApi(): Boolean =
    js("typeof navigator !== 'undefined' && navigator != null && navigator.clipboard != null && typeof navigator.clipboard.writeText === 'function'")

@OptIn(ExperimentalWasmJsInterop::class)
private fun copyTextFallback(text: String) {
    js(
        """
        try {
            var textarea = document.createElement("textarea");
            textarea.value = text;
            textarea.style.position = "fixed";
            textarea.style.opacity = "0";
            document.body.appendChild(textarea);
            textarea.focus();
            textarea.select();
            document.execCommand("copy");
            document.body.removeChild(textarea);
        } catch (e) {}
        """
    )
}

@OptIn(ExperimentalWasmJsInterop::class)
actual fun copyToClipboard(context: PlatformContext, text: String) {
    if (hasClipboardApi()) {
        try {
            navigator.clipboard.writeTextAsync(text)
            return
        } catch (e: Throwable) {
            Logger.w("Share", "Clipboard API failed, falling back to execCommand", e)
        }
    }
    copyTextFallback(text)
}

@OptIn(ExperimentalWasmJsInterop::class, ExperimentalUnsignedTypes::class)
actual suspend fun savePosterImage(context: PlatformContext, bytes: ByteArray, fileName: String): Boolean {
    return try {
        val blob = Blob(listOf(bytes.toArrayBuffer()).toJsArray())
        val url = URL.createObjectURL(blob)
        val anchor = document.createElement("a").unsafeCast<HTMLAnchorElement>()
        anchor.href = url
        anchor.download = fileName
        anchor.click()
        URL.revokeObjectURL(url)
        true
    } catch (e: Throwable) {
        false
    }
}

actual val posterClipboardSupported: Boolean = false

actual fun copyPosterToClipboard(context: PlatformContext, bytes: ByteArray): Boolean = false

actual val systemShareSupported: Boolean = false
