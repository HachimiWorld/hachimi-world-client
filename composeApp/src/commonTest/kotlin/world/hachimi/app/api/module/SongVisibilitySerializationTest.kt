package world.hachimi.app.api.module

import world.hachimi.app.api.ApiClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SongVisibilitySerializationTest {
    private fun baseSongJson(extraFields: String = ""): String = """
        {
            "id": 42,
            "display_id": "JM-KIMI-002",
            "title": "Test Song",
            "subtitle": "Sub",
            "description": "",
            "duration_seconds": 180,
            "tags": [],
            "lyrics": "",
            "audio_url": "https://storage.hachimi.world/songs/1.mp3",
            "cover_url": "https://storage.hachimi.world/covers/1.webp",
            "production_crew": [],
            "creation_type": 1,
            "origin_infos": [],
            "uploader_uid": 1001,
            "uploader_name": "Creator",
            "play_count": 12,
            "like_count": 3,
            "external_links": [],
            "create_time": "2026-12-22T00:00:00Z",
            "release_time": "2026-12-22T00:00:00Z",
            "explicit": false,
            "gain": -6.5$extraFields
        }
    """.trimIndent()

    @Test
    fun `omitted visibility flags default to public for older payloads`() {
        val parsed = ApiClient.defaultJson.decodeFromString<SongModule.PublicSongDetail>(baseSongJson())
        assertFalse(parsed.isPrivate)
        assertFalse(parsed.isHidden)
    }

    @Test
    fun `parses orthogonal is_private and is_hidden with unknown future fields`() {
        val parsed = ApiClient.defaultJson.decodeFromString<SongModule.PublicSongDetail>(
            baseSongJson(""", "is_private": true, "is_hidden": true, "future_visibility_tier": "unlisted"""")
        )
        assertTrue(parsed.isPrivate)
        assertTrue(parsed.isHidden)

        val reqJson = ApiClient.defaultJson.encodeToString(
            SongModule.SetPrivateReq.serializer(),
            SongModule.SetPrivateReq(songId = 42L, isPrivate = true),
        )
        assertEquals("""{"song_id":42,"is_private":true}""", reqJson)
    }
}
