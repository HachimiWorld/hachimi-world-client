package world.hachimi.app

import com.sun.jna.Memory
import com.sun.jna.platform.mac.CoreFoundation
import com.sun.jna.platform.mac.CoreFoundation.CFDataRef
import com.sun.jna.platform.mac.CoreFoundation.CFStringRef
import com.sun.jna.platform.mac.IOKit
import com.sun.jna.platform.mac.IOKitUtil
import com.sun.jna.platform.mac.SystemB
import com.sun.jna.platform.unix.LibCAPI.size_t
import io.github.vinceglb.filekit.PlatformFile
import org.jetbrains.skiko.OS
import org.jetbrains.skiko.hostArch
import org.jetbrains.skiko.hostOs
import java.awt.Desktop
import java.io.File
import java.net.URI

object JVMPlatform : Platform {
    override val name: String = "JVM"
    override val platformVersion: String = System.getProperty("java.version")
    override val variant: String = getVariant()
    override val userAgent: String = "HachimiWorld-jvm/${BuildKonfig.VERSION_NAME} (${hostFullName})"
    override val deviceLabel: String by lazy { resolveJvmDeviceLabel() }

    private val appName = BuildKonfig.APP_PACKAGE_NAME

    override fun getCacheDir(): PlatformFile {
        val file = when (hostOs) {
            OS.Windows -> File(System.getenv("LOCALAPPDATA"), "/Cache")
            OS.MacOS -> File(System.getProperty("user.home"), "/Library/Caches")
            OS.Linux -> System.getProperty("XDG_DATA_HOME")?.let { File(it) }
                ?: File(System.getProperty("user.home"), "/.local/cache")
            else -> error("Unsupported os: $hostOs")
        }.resolve(appName).also { if (!it.exists()) it.mkdirs() }
        return PlatformFile(file)
    }

    override fun getDataDir(): PlatformFile {
        val file = when (hostOs) {
            OS.Windows -> File(System.getenv("APPDATA"))
            OS.MacOS -> File(System.getProperty("user.home"), "/Library/Application Support")
            OS.Linux -> System.getProperty("XDG_DATA_HOME")?.let { File(it) }
                ?: File(System.getProperty("user.home"), "/.local/share")
            else -> error("Unsupported os: $hostOs")
        }.resolve(appName).also { if (!it.exists()) it.mkdirs() }
        return PlatformFile(file)
    }

    override fun openUrl(url: String) {
        // Validate URL format to prevent command injection
        // URI constructor will throw if URL is malformed
        val uri = try {
            URI(url)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid URL: $url", e)
        }

        try {
            // Try Desktop.browse() first (works on Windows, macOS, and some Linux desktops)
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(uri)
                return
            }
        } catch (e: Exception) {
            // Desktop.browse() failed, will try fallback methods
        }

        // Fallback for Linux: try xdg-open and common browsers
        if (hostOs == OS.Linux) {
            val commands = listOf(
                listOf("xdg-open", url),
                listOf("gnome-open", url),
                listOf("kde-open", url),
                listOf("firefox", url),
                listOf("chromium", url),
                listOf("google-chrome", url)
            )

            for (command in commands) {
                try {
                    val process = Runtime.getRuntime().exec(command.toTypedArray())
                    // Wait briefly to check if command succeeded
                    if (process.waitFor(100, java.util.concurrent.TimeUnit.MILLISECONDS)) {
                        // Process completed within timeout
                        if (process.exitValue() == 0) {
                            return
                        }
                    } else {
                        // Process is still running (likely succeeded in opening the URL)
                        return
                    }
                } catch (e: Exception) {
                    // Try next command
                }
            }
            throw Exception("Failed to open URL. Please install xdg-utils (xdg-open) or a web browser (firefox, chromium, or google-chrome).")
        } else {
            throw Exception("Desktop browse is not supported on this system")
        }
    }
}

actual fun getPlatform(): Platform = JVMPlatform

private fun getVariant(): String {
    val type = BuildKonfig.BUILD_TYPE
    val platform = when(hostOs) {
        OS.Windows -> "windows"
        OS.MacOS -> "macos"
        OS.Linux -> "linux"
        else -> "unknown"
    }
    return "$type-$platform"
}

internal val hostFullName by lazy {
    "${System.getProperty("os.name")}, ${System.getProperty("os.version")}, ${hostArch.id}"
}

private fun resolveJvmDeviceLabel(): String {
    return when (hostOs) {
        OS.MacOS -> readMacMarketingModel() ?: "Mac (${hostArch.id})"
        OS.Windows -> {
            val osName = System.getProperty("os.name")?.trim().orEmpty().ifEmpty { "Windows" }
            "$osName (${hostArch.id})"
        }
        OS.Linux -> "Linux (${hostArch.id})"
        else -> "${System.getProperty("os.name")?.trim().orEmpty().ifEmpty { "Desktop" }} (${hostArch.id})"
    }
}

private fun readMacMarketingModel(): String? = runCatching {
    // 1. Apple Silicon firmware device tree (`IODeviceTree:/product` -> `"Mac mini (2024)"`, `"MacBook Pro (...)"`)
    val root = IOKitUtil.getRoot()
    if (root != null) {
        try {
            val key = CFStringRef.createCFString("product-name")
            try {
                val cfVal = IOKit.INSTANCE.IORegistryEntrySearchCFProperty(
                    root,
                    "IODeviceTree",
                    key,
                    CoreFoundation.INSTANCE.CFAllocatorGetDefault(),
                    IOKit.kIORegistryIterateRecursively,
                )
                if (cfVal != null) {
                    try {
                        val cf = CoreFoundation.INSTANCE
                        val typeId = cf.CFGetTypeID(cfVal)
                        val name = when (typeId) {
                            cf.CFDataGetTypeID() -> {
                                val data = CFDataRef(cfVal.pointer)
                                val len = data.length
                                if (len > 0) {
                                    val bytes = data.bytePtr.getByteArray(0, len)
                                    val end = bytes.indexOf(0.toByte()).let { if (it >= 0) it else bytes.size }
                                    bytes.decodeToString(0, end).trim()
                                } else {
                                    ""
                                }
                            }
                            cf.CFStringGetTypeID() -> CFStringRef(cfVal.pointer).stringValue().trim()
                            else -> ""
                        }
                        if (name.isNotEmpty()) return@runCatching name
                    } finally {
                        cfVal.release()
                    }
                }
            } finally {
                key.release()
            }
        } finally {
            root.release()
        }
    }

    // 2. Intel Mac fallback via `sysctlbyname("hw.model")` (e.g. "MacBookPro16,1" -> "MacBook Pro")
    val size = size_t.ByReference(128L)
    val buf = Memory(128)
    if (SystemB.INSTANCE.sysctlbyname("hw.model", buf, size, null, size_t(0)) == 0) {
        val raw = buf.getString(0).trim()
        when {
            raw.startsWith("MacBookPro") -> "MacBook Pro"
            raw.startsWith("MacBookAir") -> "MacBook Air"
            raw.startsWith("MacBook") -> "MacBook"
            raw.startsWith("Macmini") -> "Mac mini"
            raw.startsWith("iMacPro") -> "iMac Pro"
            raw.startsWith("iMac") -> "iMac"
            raw.startsWith("MacPro") -> "Mac Pro"
            raw.startsWith("MacStudio") -> "Mac Studio"
            raw.isNotEmpty() -> "Mac ($raw)"
            else -> null
        }
    } else {
        null
    }
}.getOrNull()