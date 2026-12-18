package world.hachimi.app.ui.auth

import world.hachimi.app.formatAndroidDeviceLabel
import world.hachimi.app.formatAppleDeviceLabel
import world.hachimi.app.getPlatform
import world.hachimi.app.parseWebBrowserDeviceLabel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeviceLabelTest {
    @Test
    fun androidDeviceLabelsPreferMarketingNameAndDeduplicateBrand() {
        assertEquals(
            "Xiaomi 14",
            formatAndroidDeviceLabel(marketName = "Xiaomi 14", manufacturer = "Xiaomi", model = "23127PN0CC"),
        )
        assertEquals(
            "Redmi K70 Pro",
            formatAndroidDeviceLabel(marketName = "Redmi K70 Pro", manufacturer = "Xiaomi", model = "23117RK66C"),
        )
        assertEquals(
            "HUAWEI Mate 60 Pro",
            formatAndroidDeviceLabel(marketName = "Mate 60 Pro", manufacturer = "HUAWEI", model = "ALN-AL00"),
        )
        assertEquals(
            "Samsung SM-S9280",
            formatAndroidDeviceLabel(marketName = null, manufacturer = "samsung", model = "SM-S9280"),
        )
        assertEquals(
            "Pixel 9",
            formatAndroidDeviceLabel(marketName = null, manufacturer = "Google", model = "Pixel 9"),
        )
    }

    @Test
    fun appleDeviceLabelsMapKnownModelsAndDegradeGracefullyForFutureHardware() {
        assertEquals("iPhone 15 Pro", formatAppleDeviceLabel("iPhone16,1", "iPhone"))
        assertEquals("iPhone 16 Pro Max", formatAppleDeviceLabel("iPhone17,2", "iPhone"))
        assertEquals("iPhone (iPhone99,1)", formatAppleDeviceLabel("iPhone99,1", "iPhone"))
        assertEquals("iPad (iPad16,3)", formatAppleDeviceLabel("iPad16,3", "iPad"))
        assertEquals("iPhone", formatAppleDeviceLabel("arm64", "iPhone"))
    }

    @Test
    fun webBrowserDeviceLabelsOmitVolatileMinorVersions() {
        assertEquals(
            "Chrome (macOS)",
            parseWebBrowserDeviceLabel("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36"),
        )
        assertEquals(
            "Safari (iPhone)",
            parseWebBrowserDeviceLabel("Mozilla/5.0 (iPhone; CPU iPhone OS 18_2 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.2 Mobile/15E148 Safari/604.1"),
        )
        assertEquals(
            "Edge (Windows)",
            parseWebBrowserDeviceLabel("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36 Edg/135.0.0.0"),
        )
    }

    @Test
    fun currentPlatformDeviceLabelIsHumanReadableAndWithinServerLimit() {
        val label = getPlatform().deviceLabel
        assertTrue(label.isNotBlank(), "deviceLabel must not be blank")
        assertTrue(label.length <= 128, "deviceLabel must fit server 128-char limit: $label")
        assertTrue(label != "Desktop Client", "deviceLabel should use real platform label instead of legacy placeholder")
    }
}
