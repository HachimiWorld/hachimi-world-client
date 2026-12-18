package world.hachimi.app.ui.auth

import kotlinx.serialization.ExperimentalSerializationApi
import world.hachimi.app.api.module.AuthModule.AppAuthSourceExtra
import world.hachimi.app.api.module.CommentModule
import world.hachimi.app.model.AuthSource
import world.hachimi.app.nav.BrowserPath
import world.hachimi.app.nav.Navigator
import world.hachimi.app.nav.Route
import world.hachimi.app.nav.encodeToBrowserPath
import world.hachimi.app.util.validateEmailPattern
import world.hachimi.app.util.validatePasswordPattern
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthInputHelpersTest {
    @Test
    fun emailDomainSuggestionsFilterAndAutoHideWhenComplete() {
        assertEquals(emptyList(), suggestEmailDomains(""))
        assertEquals(emptyList(), suggestEmailDomains("   "))
        assertEquals(emptyList(), suggestEmailDomains("@qq.com"))

        val all = suggestEmailDomains("mambo")
        assertEquals("@qq.com", all.first())
        assertTrue(all.contains("@163.com"))
        assertTrue(all.contains("@gmail.com"))

        assertEquals(listOf("@qq.com"), suggestEmailDomains("mambo@q"))
        assertEquals(listOf("@163.com", "@126.com"), suggestEmailDomains("mambo@1"))
        assertEquals(emptyList(), suggestEmailDomains("mambo@qq.com"))
        assertEquals(emptyList(), suggestEmailDomains("mambo@QQ.COM"))
    }

    @Test
    fun applyEmailDomainReplacesPartialSuffixCleanly() {
        assertEquals("mambo@qq.com", applyEmailDomainSuggestion("mambo", "@qq.com"))
        assertEquals("mambo@163.com", applyEmailDomainSuggestion("  mambo@1  ", "@163.com"))
        assertEquals("mambo@gmail.com", applyEmailDomainSuggestion("mambo@", "gmail.com"))
    }

    @Test
    fun extractVerificationCodeHandlesTypingAndPastedNotificationSentences() {
        assertEquals("4829", extractVerificationCodeInput("4829"))
        assertEquals("482910", extractVerificationCodeInput("482 910"))
        assertEquals("482910", extractVerificationCodeInput("482-910-999"))
        assertEquals(
            "482910",
            extractVerificationCodeInput("482910 是你的基米天堂验证码，5 分钟内有效。")
        )
        assertEquals(
            "004219",
            extractVerificationCodeInput("【基米天堂】验证码 004219，5 分钟内有效")
        )
    }

    @Test
    fun passwordAndEmailValidationAlignWithServerRules() {
        assertFalse(validatePasswordPattern(""))
        assertFalse(validatePasswordPattern("123456"))
        assertFalse(validatePasswordPattern("1234567"))
        assertTrue(validatePasswordPattern("12345678"))

        assertTrue(validateEmailPattern("  god_01+tag@qq.com  "))
        assertFalse(validateEmailPattern("god@qq"))
        assertFalse(validateEmailPattern("not-an-email"))
    }

    @Test
    fun finishAuthPreservesUnderlyingCallerBackStackOrFallsBackToHome() {
        // 1. Pushed from a secondary screen (e.g. SongComments on top of Square)
        val nav = Navigator(Route.Root.Home.Main)
        nav.switchPrimary(Route.Root.Square)
        nav.push(Route.Root.SongComments("JM-TEST-001"))
        nav.push(Route.Auth(initialLogin = false))
        nav.push(Route.ForgetPassword)

        nav.finishAuth()

        assertEquals(Route.Root.Square, nav.currentPrimary)
        assertEquals(Route.Root.SongComments("JM-TEST-001"), nav.currentRoot)

        // 2. Direct deep-link to /auth with no RootHostNavKey underneath
        val deepLinkNav = Navigator(Route.Auth(initialLogin = true))
        deepLinkNav.finishAuth()
        assertEquals(Route.Root.Default, deepLinkNav.currentPrimary)
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun authSourcePrunesExtraBySceneAndResolvesReferralRouteCleanly() {
        assertNull(AuthSource.TopBar.toSourceExtra())
        assertEquals(
            AppAuthSourceExtra(inviterUid = 42L),
            AuthSource.TopBar.withFallbackInviter(42L).toSourceExtra()
        )

        val leaked = AuthSource(
            scene = AuthSource.SCENE_SONG_LIKE,
            songId = 108L,
            momentId = 999L, // unrelated to song_like -> pruned
            inviterUid = 7L,
        )
        assertEquals(
            AppAuthSourceExtra(songId = 108L, inviterUid = 7L),
            leaked.toSourceExtra()
        )

        val commentOnMoment = AuthSource.comment(CommentModule.TARGET_MOMENT, 55L)
        assertEquals(
            AppAuthSourceExtra(momentId = 55L),
            commentOnMoment.toSourceExtra()
        )

        val resolvedFromUrl = AuthSource.resolve(
            route = Route.Auth(
                initialLogin = false,
                source = "website.song_page",
                songId = 108L,
                inviterUid = 7L,
            ),
            recorded = null,
        )
        assertEquals("website.song_page", resolvedFromUrl?.wireScene)
        assertEquals(
            AppAuthSourceExtra(songId = 108L, inviterUid = 7L),
            resolvedFromUrl?.toSourceExtra()
        )

        // Default in-app Route.Auth(false) omits null attribution params from browser path
        val inAppPath = encodeToBrowserPath(Route.Auth(initialLogin = false))
        assertEquals("/auth?initialLogin=false", inAppPath.encodeToString())

        // External referral link encodes and decodes flat query params cleanly
        val referralPath = encodeToBrowserPath(
            Route.Auth(
                initialLogin = false,
                source = "website.song_page",
                songId = 108L,
                inviterUid = 7L,
            )
        )
        assertEquals("/auth", referralPath.path)
        assertEquals(
            mapOf(
                "initialLogin" to "false",
                "source" to "website.song_page",
                "songId" to "108",
                "inviterUid" to "7",
            ),
            referralPath.parameters
        )
        val decodedFromRawShareUrl = BrowserPath.decodeFromString(
            "auth?initialLogin=false&source=website.song_page&songId=108&inviterUid=7"
        )
        assertEquals("website.song_page", decodedFromRawShareUrl.parameters["source"])
        assertEquals("108", decodedFromRawShareUrl.parameters["songId"])
        assertEquals("7", decodedFromRawShareUrl.parameters["inviterUid"])
    }
}
