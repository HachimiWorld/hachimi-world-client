package world.hachimi.app.model

import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.module.PlayHistoryModule.AppPlaySourceExtra
import world.hachimi.app.api.module.PlayHistoryModule.PlayTrigger
import world.hachimi.app.api.module.PlayHistoryModule.TouchReq
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

class PlaySourceTest {
    @Test
    fun encodesMinimalTouchReqWithoutOptionalFields() {
        val json = ApiClient.defaultJson.encodeToString(TouchReq(songId = 101L))
        assertEquals("""{"song_id":101}""", json)
    }

    @Test
    fun encodesTouchReqInSnakeCaseForAllContexts() {
        val playlistReq = PlaySource.playlist(42L).toTouchReq(songId = 10L, trigger = PlayTrigger.MANUAL)
        assertEquals(
            """{"song_id":10,"source":"playlist","source_extra":{"playlist_id":42,"trigger":"manual"}}""",
            ApiClient.defaultJson.encodeToString(playlistReq),
        )

        val autoPlaylistReq = PlaySource.playlist(42L).toTouchReq(songId = 11L, trigger = PlayTrigger.AUTO)
        assertEquals(
            """{"song_id":11,"source":"playlist","source_extra":{"playlist_id":42,"trigger":"auto"}}""",
            ApiClient.defaultJson.encodeToString(autoPlaylistReq),
        )

        val categoryReq = PlaySource.category(7L).toTouchReq(songId = 12L, trigger = PlayTrigger.MANUAL)
        assertEquals(
            """{"song_id":12,"source":"category","source_extra":{"tag_id":7,"trigger":"manual"}}""",
            ApiClient.defaultJson.encodeToString(categoryReq),
        )

        val userSpaceReq = PlaySource.userSpace(88L).toTouchReq(songId = 13L, trigger = PlayTrigger.MANUAL)
        assertEquals(
            """{"song_id":13,"source":"user_space","source_extra":{"profile_uid":88,"trigger":"manual"}}""",
            ApiClient.defaultJson.encodeToString(userSpaceReq),
        )

        val momentReq = PlaySource.moment(99L).toTouchReq(songId = 14L, trigger = PlayTrigger.MANUAL)
        assertEquals(
            """{"song_id":14,"source":"moment","source_extra":{"moment_id":99,"trigger":"manual"}}""",
            ApiClient.defaultJson.encodeToString(momentReq),
        )

        val originReq = PlaySource.origin(12L).toTouchReq(songId = 15L, trigger = PlayTrigger.AUTO)
        assertEquals(
            """{"song_id":15,"source":"origin","source_extra":{"origin_work_id":12,"trigger":"auto"}}""",
            ApiClient.defaultJson.encodeToString(originReq),
        )

        val originArtistReq = PlaySource.origin(null).toTouchReq(songId = 16L, trigger = PlayTrigger.MANUAL)
        assertEquals(
            """{"song_id":16,"source":"origin","source_extra":{"trigger":"manual"}}""",
            ApiClient.defaultJson.encodeToString(originArtistReq),
        )
    }

    @Test
    fun mapsAllStaticScenesToWhitelistedServerValues() {
        val cases = listOf(
            PlaySource.HomeRecommend to "home.recommend",
            PlaySource.HomeHotWeekly to "home.hot_weekly",
            PlaySource.HomeRecent to "home.recent",
            PlaySource.Search to "search",
            PlaySource.Queue to "queue",
            PlaySource.Share to "share",
            PlaySource.RecentPlay to "recent_play",
            PlaySource.Likes to "likes",
            PlaySource.Comment to "comment",
        )

        for ((source, expectedScene) in cases) {
            val req = source.toTouchReq(songId = 1L, trigger = PlayTrigger.MANUAL)
            assertEquals(expectedScene, req.source)
            assertEquals(AppPlaySourceExtra(trigger = PlayTrigger.MANUAL), req.sourceExtra)
        }
    }

    @Test
    fun prunesUnrelatedAndNonPositiveEntityIdsPerScene() {
        val noisy = PlaySource(
            scene = PlaySource.SCENE_PLAYLIST,
            playlistId = 42L,
            tagId = 7L,
            profileUid = 88L,
            momentId = 99L,
            originWorkId = 12L,
        )
        assertEquals(
            TouchReq(
                songId = 5L,
                source = "playlist",
                sourceExtra = AppPlaySourceExtra(playlistId = 42L, trigger = PlayTrigger.MANUAL),
            ),
            noisy.toTouchReq(songId = 5L, trigger = PlayTrigger.MANUAL),
        )

        val searchNoisy = noisy.copy(scene = PlaySource.SCENE_SEARCH)
        assertEquals(
            TouchReq(
                songId = 5L,
                source = "search",
                sourceExtra = AppPlaySourceExtra(trigger = PlayTrigger.AUTO),
            ),
            searchNoisy.toTouchReq(songId = 5L, trigger = PlayTrigger.AUTO),
        )

        val nonPositive = PlaySource.playlist(0L)
        assertNull(nonPositive.playlistId)
        assertEquals(
            TouchReq(
                songId = 5L,
                source = "playlist",
                sourceExtra = AppPlaySourceExtra(trigger = PlayTrigger.MANUAL),
            ),
            nonPositive.toTouchReq(songId = 5L, trigger = PlayTrigger.MANUAL),
        )

        val negative = PlaySource.origin(-3L)
        assertNull(negative.originWorkId)
        assertEquals(
            TouchReq(
                songId = 5L,
                source = "origin",
                sourceExtra = AppPlaySourceExtra(trigger = PlayTrigger.MANUAL),
            ),
            negative.toTouchReq(songId = 5L, trigger = PlayTrigger.MANUAL),
        )
    }

    @Test
    fun nullPlaySourceFallsBackToUnknownWhileKeepingTrigger() {
        val source: PlaySource? = null
        val req = source.toTouchReq(songId = 77L, trigger = PlayTrigger.AUTO)
        assertEquals(
            TouchReq(
                songId = 77L,
                source = null,
                sourceExtra = AppPlaySourceExtra(trigger = PlayTrigger.AUTO),
            ),
            req,
        )
        assertEquals(
            """{"song_id":77,"source_extra":{"trigger":"auto"}}""",
            ApiClient.defaultJson.encodeToString(req),
        )
    }

    @Test
    fun decodesLegacyPersistedQueueWithoutPlaySource() {
        // Legacy format persisted before 261216 had no `playSource` field on MusicQueueItem.
        val legacyJson = """
            {
              "playingSongId": 1001,
              "queue": [
                {
                  "id": 1001,
                  "displayId": "JM-TEST-001",
                  "name": "Legacy Song",
                  "artist": "Uploader",
                  "duration": "PT3M15S",
                  "coverUrl": "https://example.com/cover.webp",
                  "explicit": false
                },
                {
                  "id": 1002,
                  "displayId": "JM-TEST-002",
                  "name": "Legacy Nullable Explicit",
                  "artist": "Uploader 2",
                  "duration": "PT2M",
                  "coverUrl": "https://example.com/cover2.webp",
                  "explicit": null
                }
              ]
            }
        """.trimIndent()

        val restored = PlayerService.PersistenceJson.decodeFromString<PlayerService.PlayerStatePersistence>(legacyJson)
        assertEquals(1001L, restored.playingSongId)
        assertEquals(2, restored.queue.size)
        assertNull(restored.queue[0].playSource)
        assertNull(restored.queue[1].playSource)
        assertEquals("JM-TEST-001", restored.queue[0].displayId)
        assertEquals(195.seconds, restored.queue[0].duration)
        assertEquals(null, restored.queue[1].explicit)
    }

    @Test
    fun roundTripsPersistedQueueWithPlaySourceAndIgnoresFutureFields() {
        val state = PlayerService.PlayerStatePersistence(
            playingSongId = 2001L,
            queue = listOf(
                GlobalStore.MusicQueueItem(
                    id = 2001L,
                    displayId = "JM-PLAY-001",
                    name = "Playlist Song",
                    artist = "Author A",
                    duration = 180.seconds,
                    coverUrl = "https://example.com/1.webp",
                    explicit = false,
                    playSource = PlaySource.playlist(55L),
                ),
                GlobalStore.MusicQueueItem(
                    id = 2002L,
                    displayId = "JM-ORIG-002",
                    name = "Origin Song",
                    artist = "Author B",
                    duration = 210.seconds,
                    coverUrl = "https://example.com/2.webp",
                    explicit = true,
                    playSource = PlaySource.origin(9L),
                ),
                GlobalStore.MusicQueueItem(
                    id = 2003L,
                    displayId = "JM-UNKN-003",
                    name = "Legacy Song",
                    artist = "Author C",
                    duration = 120.seconds,
                    coverUrl = "https://example.com/3.webp",
                    explicit = null,
                    playSource = null,
                ),
            ),
        )

        val encoded = PlayerService.PersistenceJson.encodeToString(state)
        val decoded = PlayerService.PersistenceJson.decodeFromString<PlayerService.PlayerStatePersistence>(encoded)
        assertEquals(state, decoded)

        // Forward compatibility: unknown fields in future schemas must not fail restoration.
        val futureJson = """
            {
              "playingSongId": 2001,
              "futureTopLevelFlag": true,
              "queue": [
                {
                  "id": 2001,
                  "displayId": "JM-PLAY-001",
                  "name": "Playlist Song",
                  "artist": "Author A",
                  "duration": "PT3M",
                  "coverUrl": "https://example.com/1.webp",
                  "explicit": false,
                  "playSource": {
                    "scene": "playlist",
                    "playlistId": 55,
                    "futureContextField": "ignored"
                  },
                  "futureItemField": 123
                }
              ]
            }
        """.trimIndent()
        val futureDecoded = PlayerService.PersistenceJson.decodeFromString<PlayerService.PlayerStatePersistence>(futureJson)
        assertEquals(1, futureDecoded.queue.size)
        assertEquals(PlaySource.playlist(55L), futureDecoded.queue.single().playSource)
    }

    @Test
    fun homeCreatorsPlaySourceCarriesPositiveProfileUid() {
        val req = PlaySource.homeCreators(42L).toTouchReq(songId = 99L, trigger = PlayTrigger.MANUAL)
        assertEquals("home.creators", req.source)
        assertEquals(42L, req.sourceExtra?.profileUid)
        assertEquals(PlayTrigger.MANUAL, req.sourceExtra?.trigger)

        val nonPositive = PlaySource.homeCreators(0L).toTouchReq(songId = 99L, trigger = PlayTrigger.AUTO)
        assertEquals("home.creators", nonPositive.source)
        assertEquals(null, nonPositive.sourceExtra?.profileUid)
    }
}
