package world.hachimi.app.model

import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.analytics_channel_app
import hachimiworld.composeapp.generated.resources.analytics_channel_other
import hachimiworld.composeapp.generated.resources.analytics_scene_app_other
import hachimiworld.composeapp.generated.resources.analytics_scene_app_unattributed
import hachimiworld.composeapp.generated.resources.analytics_scene_home_recommend
import hachimiworld.composeapp.generated.resources.analytics_scene_other
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.module.CreatorAnalyticsModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CreatorAnalyticsPresentationTest {
    @Test
    fun foldChannelsConservesTotalsAndDegradesUnknownGracefully() {
        val folded = foldChannels(
            listOf(
                CreatorAnalyticsModule.ChannelStatItem("app", "App", 500),
                CreatorAnalyticsModule.ChannelStatItem("web_preview", null, 120),
                CreatorAnalyticsModule.ChannelStatItem("future_widget", "桌面小组件", 40),
                CreatorAnalyticsModule.ChannelStatItem("mystery_a", null, 15),
                CreatorAnalyticsModule.ChannelStatItem("mystery_b", "   ", 10),
            )
        )

        assertEquals(685L, folded.sumOf { it.plays })
        assertEquals(4, folded.size)
        assertEquals(AnalyticsLabel.Resource(Res.string.analytics_channel_app), folded[0].label)
        assertEquals(AnalyticsLabel.Raw("桌面小组件"), folded[2].label)
        assertEquals(AnalyticsLabel.Resource(Res.string.analytics_channel_other), folded[3].label)
        assertEquals(25L, folded[3].plays)
    }

    @Test
    fun foldScenesSeparatesUnattributedAndFoldsUnknownAppScenesWithoutDataLoss() {
        val folded = foldScenes(
            listOf(
                CreatorAnalyticsModule.SceneStatItem("app.home.recommend", "app", null, 300),
                CreatorAnalyticsModule.SceneStatItem("app.unknown", "app", null, 9000),
                CreatorAnalyticsModule.SceneStatItem("app.future_card_1", "app", null, 45),
                CreatorAnalyticsModule.SceneStatItem("app.future_card_2", "app", "", 15),
                CreatorAnalyticsModule.SceneStatItem("app.future_named", "app", "活动专题", 80),
                CreatorAnalyticsModule.SceneStatItem("brand_new.entry", "brand_new", null, 20),
            )
        )

        assertEquals(9460L, folded.totalPlays)
        assertEquals(300L, folded.maxConcretePlays)
        assertNotNull(folded.unattributed)
        assertEquals(9000L, folded.unattributed.plays)
        assertEquals(
            AnalyticsLabel.Resource(Res.string.analytics_scene_app_unattributed),
            folded.unattributed.label,
        )
        assertEquals(AnalyticsTone.PRIMARY_SOFT, folded.unattributed.tone)

        // Concrete list: home.recommend (300), future_named (80), folded app_other (45+15=60), other_scene (20)
        assertEquals(4, folded.concrete.size)
        assertEquals(
            AnalyticsLabel.Resource(Res.string.analytics_scene_home_recommend),
            folded.concrete[0].label,
        )
        assertEquals(AnalyticsLabel.Raw("活动专题"), folded.concrete[1].label)
        assertEquals(
            AnalyticsLabel.Resource(Res.string.analytics_scene_app_other),
            folded.concrete[2].label,
        )
        assertEquals(60L, folded.concrete[2].plays)
        assertEquals(
            AnalyticsLabel.Resource(Res.string.analytics_scene_other),
            folded.concrete[3].label,
        )
        assertEquals(
            folded.totalPlays,
            folded.concrete.sumOf { it.plays } + folded.unattributed.plays,
        )
    }

    @Test
    fun deserializesFuturePayloadWithUnknownFieldsAndValuesWithoutThrowing() {
        val json = """
            {
              "range": "90d_future",
              "granularity": "quarter",
              "timezone": "Asia/Shanghai",
              "has_songs": true,
              "total_songs": 3,
              "public_songs": 2,
              "summary": {
                "plays": 1200,
                "lifetime_plays": 5000,
                "signed_plays": 400,
                "anonymous_plays": 800,
                "unique_listeners": null,
                "likes": 30,
                "lifetime_likes": 90,
                "comments": 5,
                "lifetime_comments": 12,
                "future_metric": 999
              },
              "channels": [
                { "channel": "app", "plays": 1000 },
                { "channel": "smart_speaker", "plays": 200, "extra_nested": { "a": 1 } }
              ],
              "triggers": [
                { "trigger": "manual", "plays": 50 },
                { "trigger": "voice_command", "plays": 10 }
              ],
              "scenes": [
                { "source_type": "app.future_scene", "channel": "app", "plays": 1000 }
              ],
              "unknown_top_level_field": [1, 2, 3]
            }
        """.trimIndent()

        val resp = ApiClient.defaultJson.decodeFromString<CreatorAnalyticsModule.OverviewResp>(json)
        assertTrue(resp.hasSongs)
        assertEquals(1200L, resp.summary.plays)
        assertEquals(null, resp.summary.uniqueListeners)

        val triggers = extractTriggers(resp.triggers)
        assertEquals(50L, triggers.manualPlays)
        assertEquals(0L, triggers.autoPlays)
        assertEquals(10L, triggers.otherPlays)
        assertEquals(60L, triggers.totalPlays)
    }

    @Test
    fun formattingHelpersProduceStableStrings() {
        assertEquals("0", formatCount(0))
        assertEquals("999", formatCount(999))
        assertEquals("1,234", formatCount(1234))
        assertEquals("105,874", formatCount(105874))
        assertEquals("42.5%", formatPercent(425, 1000))
        assertEquals("50%", formatPercent(50, 100))
        assertEquals("25.0‰", formatPerMille(25, 1000))
        assertEquals("12-18", formatAxisDate("2026-12-18", "day"))
        assertEquals("26-12", formatAxisDate("2026-12-01", "month"))
    }
}
