package world.hachimi.app.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.intl.Locale
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

actual object LocalAppLocale {
    private val LocalAppLocale = staticCompositionLocalOf { Locale.current }
    actual val current: String
        @Composable get() = LocalAppLocale.current.toString()

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        updateCustomLocale(value?.replace('_', '-'))
        return LocalAppLocale.provides(Locale.current)
    }
}

// Compose Multiplatform 1.13.0+ caches `window.navigator.languages` inside
// `WebPlatformLocaleDelegate` and only refreshes it on `languagechange`.
@OptIn(ExperimentalWasmJsInterop::class)
private fun updateCustomLocale(value: String?) {
    js(
        """
        var current = window.__customLocale == null ? null : window.__customLocale;
        var next = value == null ? null : value;
        if (current !== next) {
            window.__customLocale = next;
            window.dispatchEvent(new Event("languagechange"));
        }
        """
    )
}