package world.hachimi.app.api

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import world.hachimi.app.api.module.RecommendModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalSerializationApi::class)
class RecommendModuleSerializationTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        namingStrategy = JsonNamingStrategy.SnakeCase
    }

    @Test
    fun decodesCreatorsRespWithUnknownFutureReasonAndExtraFields() {
        val raw = """
            {
              "items": [
                {
                  "user": {
                    "uid": 42,
                    "username": "南北绿豆",
                    "avatar_url": null,
                    "bio": "test",
                    "gender": null,
                    "is_banned": false,
                    "connected_accounts": [],
                    "follower_count": 12,
                    "following_count": 3,
                    "is_following": true,
                    "is_followed_by": null
                  },
                  "public_song_count": 5,
                  "songs": [],
                  "reason": "future_algorithm_badge",
                  "extra_future_field": 123
                },
                {
                  "user": {
                    "uid": 43,
                    "username": "老作者",
                    "avatar_url": null,
                    "bio": null,
                    "gender": null,
                    "is_banned": false,
                    "connected_accounts": [],
                    "follower_count": 0,
                    "following_count": 0,
                    "is_following": null,
                    "is_followed_by": null
                  },
                  "public_song_count": 2,
                  "songs": []
                }
              ],
              "next_cursor": "ignored_future_cursor"
            }
        """.trimIndent()

        val resp = json.decodeFromString<RecommendModule.CreatorsResp>(raw)
        assertEquals(2, resp.items.size)

        val first = resp.items[0]
        assertEquals(42L, first.user.uid)
        assertEquals(5L, first.publicSongCount)
        assertEquals(true, first.user.isFollowing)
        assertEquals("future_algorithm_badge", first.reason)

        val second = resp.items[1]
        assertEquals(43L, second.user.uid)
        assertNull(second.reason)
        assertNull(second.user.isFollowing)
    }
}
