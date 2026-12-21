package world.hachimi.app.api

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import world.hachimi.app.api.module.CommentModule
import world.hachimi.app.api.module.MentionActor
import world.hachimi.app.api.module.MessageModule
import world.hachimi.app.api.module.MomentModule
import world.hachimi.app.api.module.UserModule
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalSerializationApi::class)
class CreatorFlagSerializationTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        namingStrategy = JsonNamingStrategy.SnakeCase
    }

    @Test
    fun decodesPublicUserProfileWithAndWithoutIsCreator() {
        val legacy = json.decodeFromString<UserModule.PublicUserProfile>(
            """
            {
              "uid": 1,
              "username": "老接口用户",
              "avatar_url": null,
              "bio": null,
              "gender": null,
              "is_banned": false,
              "connected_accounts": [],
              "follower_count": 0,
              "following_count": 0
            }
            """.trimIndent(),
        )
        assertFalse(legacy.isCreator)

        val creator = json.decodeFromString<UserModule.PublicUserProfile>(
            """
            {
              "uid": 2,
              "username": "创作者",
              "avatar_url": null,
              "bio": null,
              "gender": null,
              "is_banned": false,
              "connected_accounts": [],
              "follower_count": 10,
              "following_count": 2,
              "is_creator": true,
              "future_badge_field": "ignored"
            }
            """.trimIndent(),
        )
        assertTrue(creator.isCreator)
    }

    @Test
    fun decodesFeedUserDtosWithAndWithoutIsCreator() {
        assertFalse(
            json.decodeFromString<CommentModule.CommentUser>("""{"uid":1,"username":"a","avatar_url":null}""").isCreator,
        )
        assertTrue(
            json.decodeFromString<CommentModule.CommentUser>("""{"uid":2,"username":"b","avatar_url":null,"is_creator":true}""").isCreator,
        )

        assertFalse(
            json.decodeFromString<MomentModule.MomentUser>("""{"uid":1,"username":"a"}""").isCreator,
        )
        assertTrue(
            json.decodeFromString<MomentModule.MomentUser>("""{"uid":2,"username":"b","is_creator":true}""").isCreator,
        )

        assertFalse(
            json.decodeFromString<MentionActor>("""{"uid":1,"username":"a"}""").isCreator,
        )
        assertTrue(
            json.decodeFromString<MentionActor>("""{"uid":2,"username":"b","is_creator":true}""").isCreator,
        )

        assertFalse(
            json.decodeFromString<MessageModule.Liker>("""{"uid":1,"username":"a","avatar_url":null}""").isCreator,
        )
        assertTrue(
            json.decodeFromString<MessageModule.Liker>("""{"uid":2,"username":"b","avatar_url":null,"is_creator":true}""").isCreator,
        )
    }
}
