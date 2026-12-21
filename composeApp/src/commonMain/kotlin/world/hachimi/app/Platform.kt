package world.hachimi.app

import io.github.vinceglb.filekit.PlatformFile

internal const val LEGACY_PLACEHOLDER_DEVICE_INFO = "Desktop Client"

interface Platform {
    val name: String
    val platformVersion: String
    val variant: String
    val userAgent: String
    /** Human-readable device / model name shown in Device Management (`device_info`). @since 261217 */
    val deviceLabel: String
    fun getCacheDir(): PlatformFile
    fun getDataDir(): PlatformFile
    fun openUrl(url: String)
}

expect fun getPlatform(): Platform

/**
 * Human-readable client device label recorded on refresh tokens (`device_info`).
 * @since 261217
 */
fun currentDeviceInfo(): String {
    return getPlatform().deviceLabel.trim().ifEmpty { "Unknown Device" }.take(120)
}

private val KNOWN_ANDROID_BRAND_PREFIXES = listOf(
    "xiaomi", "redmi", "poco", "black shark",
    "oppo", "oneplus", "realme",
    "vivo", "iqoo",
    "huawei", "honor",
    "samsung", "galaxy",
    "google", "pixel",
    "sony", "xperia",
    "meizu", "nubia", "redmagic", "motorola", "moto", "asus", "rog", "nothing", "lenovo",
)

/**
 * Formats an Android device's marketing/model identifiers into a clean human-readable phone name
 * (e.g. `"Xiaomi 14"`, `"Redmi K70 Pro"`, `"Google Pixel 9"`, `"Samsung SM-S9280"`).
 *
 * @since 261217
 */
internal fun formatAndroidDeviceLabel(
    marketName: String?,
    manufacturer: String?,
    model: String?,
): String {
    val cleanMarket = marketName?.trim().orEmpty()
    val cleanManufacturer = prettifyBrandName(manufacturer?.trim().orEmpty())
    val cleanModel = model?.trim().orEmpty()

    if (cleanMarket.isNotEmpty()) {
        val lowerMarket = cleanMarket.lowercase()
        val hasBrand = (cleanManufacturer.isNotEmpty() && lowerMarket.contains(cleanManufacturer.lowercase())) ||
            KNOWN_ANDROID_BRAND_PREFIXES.any { lowerMarket.startsWith(it) }
        return if (hasBrand || cleanManufacturer.isEmpty()) {
            cleanMarket
        } else {
            "$cleanManufacturer $cleanMarket"
        }
    }

    if (cleanModel.isEmpty()) {
        return cleanManufacturer.ifEmpty { "Android" }
    }
    if (cleanManufacturer.isEmpty() || cleanModel.startsWith(cleanManufacturer, ignoreCase = true)) {
        return cleanModel
    }
    val lowerModel = cleanModel.lowercase()
    if (KNOWN_ANDROID_BRAND_PREFIXES.any { lowerModel.startsWith(it) }) {
        return cleanModel
    }
    return "$cleanManufacturer $cleanModel"
}

private fun prettifyBrandName(raw: String): String {
    if (raw.isEmpty()) return ""
    // Preserve all-uppercase or camelCase brands like "HUAWEI", "OPPO", "OnePlus", "iQOO", "vivo";
    // capitalize lowercase-only manufacturer strings like "samsung" or "google".
    val isAllLower = raw.all { !it.isLetter() || it.isLowerCase() }
    if (raw.equals("vivo", ignoreCase = true)) return "vivo"
    if (raw.equals("iqoo", ignoreCase = true)) return "iQOO"
    if (raw.equals("realme", ignoreCase = true)) return "realme"
    return if (isAllLower) {
        raw.replaceFirstChar { it.uppercaseChar() }
    } else {
        raw
    }
}

/**
 * Maps an iOS / iPadOS `uname` hardware identifier (`iPhone16,1`, `iPad16,3`, etc.) to a marketing
 * model name, degrading gracefully for future unmapped Apple hardware.
 *
 * @since 261217
 */
internal fun formatAppleDeviceLabel(
    machineId: String?,
    fallbackModel: String,
): String {
    val id = machineId?.trim().orEmpty()
    APPLE_DEVICE_NAMES[id]?.let { return it }

    val cleanFallback = fallbackModel.trim().ifEmpty { "iPhone" }
    if (id.startsWith("iPhone") || id.startsWith("iPad") || id.startsWith("iPod")) {
        return "$cleanFallback ($id)"
    }
    return cleanFallback
}

private val APPLE_DEVICE_NAMES = mapOf(
    // iPhone 12 series
    "iPhone13,1" to "iPhone 12 mini",
    "iPhone13,2" to "iPhone 12",
    "iPhone13,3" to "iPhone 12 Pro",
    "iPhone13,4" to "iPhone 12 Pro Max",
    // iPhone 13 series
    "iPhone14,4" to "iPhone 13 mini",
    "iPhone14,5" to "iPhone 13",
    "iPhone14,2" to "iPhone 13 Pro",
    "iPhone14,3" to "iPhone 13 Pro Max",
    "iPhone14,6" to "iPhone SE (3rd generation)",
    // iPhone 14 series
    "iPhone14,7" to "iPhone 14",
    "iPhone14,8" to "iPhone 14 Plus",
    "iPhone15,2" to "iPhone 14 Pro",
    "iPhone15,3" to "iPhone 14 Pro Max",
    // iPhone 15 series
    "iPhone15,4" to "iPhone 15",
    "iPhone15,5" to "iPhone 15 Plus",
    "iPhone16,1" to "iPhone 15 Pro",
    "iPhone16,2" to "iPhone 15 Pro Max",
    // iPhone 16 series
    "iPhone17,3" to "iPhone 16",
    "iPhone17,4" to "iPhone 16 Plus",
    "iPhone17,1" to "iPhone 16 Pro",
    "iPhone17,2" to "iPhone 16 Pro Max",
    "iPhone17,5" to "iPhone 16e",
    // iPhone 17 series
    "iPhone18,1" to "iPhone 17 Pro",
    "iPhone18,2" to "iPhone 17 Pro Max",
    "iPhone18,3" to "iPhone 17",
    "iPhone18,4" to "iPhone Air",
)

/**
 * Extracts a concise `"<Browser> (<OS>)"` label from a browser `navigator.userAgent` string
 * without pinning volatile minor browser version numbers.
 *
 * @since 261217
 */
internal fun parseWebBrowserDeviceLabel(userAgent: String): String {
    val ua = userAgent.trim()
    if (ua.isEmpty()) return "Web Browser"

    val browser = when {
        "Edg/" in ua || "EdgiOS/" in ua || "EdgA/" in ua -> "Edge"
        "OPR/" in ua || "Opera" in ua -> "Opera"
        "FxiOS/" in ua || "Firefox/" in ua -> "Firefox"
        "CriOS/" in ua || "Chrome/" in ua || "Chromium/" in ua -> "Chrome"
        "Safari/" in ua -> "Safari"
        else -> "Web Browser"
    }

    val os = when {
        "iPhone" in ua -> "iPhone"
        "iPad" in ua -> "iPad"
        "Android" in ua -> "Android"
        "Mac OS X" in ua || "Macintosh" in ua -> "macOS"
        "Windows" in ua -> "Windows"
        "Linux" in ua -> "Linux"
        else -> null
    }

    return if (os != null) "$browser ($os)" else browser
}
