package world.hachimi.app

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import io.github.vinceglb.filekit.PlatformFile

private val ANDROID_MARKET_NAME_PROPS = listOf(
    "ro.product.marketname",
    "ro.vendor.oplus.market.name",
    "ro.oppo.market.name",
    "ro.vivo.market.name",
    "ro.config.marketing_name",
)

class AndroidPlatform : Platform {
    override val name: String = "Android"
    override val platformVersion: String = Build.VERSION.SDK_INT.toString()
    override val variant: String = "${BuildKonfig.BUILD_TYPE}-android"
    override val userAgent: String = "HachimiWorld-android/${BuildKonfig.VERSION_NAME} (${Build.MANUFACTURER}; ${Build.MODEL}; ${Build.VERSION.RELEASE})"
    override val deviceLabel: String by lazy {
        val marketName = ANDROID_MARKET_NAME_PROPS.firstNotNullOfOrNull { key ->
            readSystemProperty(key)?.takeIf { it.isNotBlank() }
        }
        formatAndroidDeviceLabel(
            marketName = marketName,
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
        )
    }

    override fun getCacheDir(): PlatformFile {
        return PlatformFile(applicationContext.cacheDir)
    }

    override fun getDataDir(): PlatformFile {
        return PlatformFile(applicationContext.filesDir)
    }

    override fun openUrl(url: String) {
        val intent = CustomTabsIntent.Builder().build()
        intent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.launchUrl(applicationContext, url.toUri())
    }
}

@SuppressLint("PrivateApi")
private fun readSystemProperty(key: String): String? = runCatching {
    val clazz = Class.forName("android.os.SystemProperties")
    val getMethod = clazz.getMethod("get", String::class.java, String::class.java)
    (getMethod.invoke(null, key, "") as? String)?.trim()
}.getOrNull()

internal lateinit var applicationContext: Context
    private set

fun initializeGlobalContext(context: Context) {
    applicationContext = context
}

actual fun getPlatform(): Platform = AndroidPlatform()
