package world.hachimi.app

import io.github.vinceglb.filekit.PlatformFile
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.Foundation.*
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import platform.posix.uname
import platform.posix.utsname

class IOSPlatform : Platform {
    override val name: String = "ios"
    override val platformVersion: String = UIDevice.currentDevice.systemVersion
    override val variant: String = "${BuildKonfig.BUILD_TYPE}-ios"
    override val userAgent: String = "HachimiWorld-ios/${BuildKonfig.VERSION_NAME} (${UIDevice.currentDevice.model}; ${UIDevice.currentDevice.systemName})"
    override val deviceLabel: String by lazy {
        formatAppleDeviceLabel(
            machineId = readIosMachineIdentifier(),
            fallbackModel = UIDevice.currentDevice.model,
        )
    }

    override fun getCacheDir(): PlatformFile {
        val paths = NSFileManager.defaultManager.URLsForDirectory(
            NSCachesDirectory,
            NSUserDomainMask
        )
        val cachePath = (paths.firstOrNull() as? NSURL)?.path ?: error("Could not get cache directory")
        return PlatformFile(cachePath)
    }

    override fun getDataDir(): PlatformFile {
        val paths = NSFileManager.defaultManager.URLsForDirectory(
            NSDocumentDirectory,
            NSUserDomainMask
        )
        val cachePath = (paths.firstOrNull() as? NSURL)?.path ?: error("Could not get cache directory")
        return PlatformFile(cachePath)
    }

    @Suppress("UNCHECKED_CAST")
    override fun openUrl(url: String) {
        val nsUrl = NSURL.URLWithString(url) ?: return
        UIApplication.sharedApplication.openURL(url = nsUrl, options = emptyMap<Any, Any>() as Map<Any?, *>, completionHandler = null)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun readIosMachineIdentifier(): String? {
    val raw = runCatching {
        memScoped {
            val info = alloc<utsname>()
            if (uname(info.ptr) == 0) info.machine.toKString() else null
        }
    }.getOrNull()

    if (raw == "arm64" || raw == "x86_64") {
        val simId = NSProcessInfo.processInfo.environment["SIMULATOR_MODEL_IDENTIFIER"] as? String
        if (!simId.isNullOrBlank()) return simId
    }
    return raw
}

actual fun getPlatform(): Platform = IOSPlatform()
