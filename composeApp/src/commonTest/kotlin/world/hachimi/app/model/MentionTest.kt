package world.hachimi.app.model

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import world.hachimi.app.api.WebResp
import world.hachimi.app.api.module.CommentModule
import world.hachimi.app.api.module.MentionInput
import world.hachimi.app.api.module.MentionLimits
import world.hachimi.app.api.module.MentionSource
import world.hachimi.app.api.module.MessageModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class MentionTest {
    private val bob = MentionCandidate(uid = 100003, username = "Hachimi 🔥 Bob", avatarUrl = null)
    private val alice = MentionCandidate(uid = 100002, username = "Alice", avatarUrl = null)

    @Test
    fun triggersAfterAtAndIgnoresEmailsAndImeComposition() {
        // Bare `@` after CJK text triggers
        val afterCjk = MentionDraftState(TextFieldValue("快看@", TextRange(3)))
        assertEquals(ActiveMentionQuery(triggerOffset = 2, query = ""), afterCjk.activeQuery())

        // Email address does not trigger
        val email = MentionDraftState(TextFieldValue("foo@bar", TextRange(7)))
        assertNull(email.activeQuery())

        // Whitespace right after `@` dismisses
        val spaced = MentionDraftState(TextFieldValue("@ ", TextRange(2)))
        assertNull(spaced.activeQuery())

        // Active IME composition suppresses picker
        val composing = MentionDraftState(TextFieldValue("@ni", TextRange(3), composition = TextRange(1, 3)))
        assertNull(composing.activeQuery())
    }

    @Test
    fun insertTracksUtf16OffsetsAndAdjustsOnTrim() {
        // Leading whitespace + emoji surrogate pair before `@`
        val text = "  🎵 @ha"
        val initial = MentionDraftState(TextFieldValue(text, TextRange(text.length)))
        val inserted = assertIs<InsertMentionResult.Inserted>(
            initial.insertMention(bob, CommentModule.CONTENT_MAX_CHARS, MentionLimits.COMMENT_MAX_USERS, MentionLimits.COMMENT_MAX_ENTITIES)
        ).state

        assertEquals("  🎵 @Hachimi 🔥 Bob ", inserted.text)
        assertEquals(1, inserted.mentions.size)
        // "  "(2) + "🎵"(2) + " "(1) = 5; "@Hachimi 🔥 Bob" = 1 + 14 = 15 UTF-16 code units
        assertEquals(5, inserted.mentions[0].offset)
        assertEquals(15, inserted.mentions[0].length)

        val (trimmed, payload) = inserted.toSubmitPayload()
        assertEquals("🎵 @Hachimi 🔥 Bob", trimmed)
        assertEquals(listOf(MentionInput(uid = bob.uid, offset = 3, length = 15)), payload)
    }

    @Test
    fun atomicBackspaceAndEditDegradation() {
        val initial = MentionDraftState(TextFieldValue("hi @a", TextRange(5)))
        val inserted = assertIs<InsertMentionResult.Inserted>(
            initial.insertMention(alice, CommentModule.CONTENT_MAX_CHARS, MentionLimits.COMMENT_MAX_USERS, MentionLimits.COMMENT_MAX_ENTITIES)
        ).state
        assertEquals("hi @Alice ", inserted.text)

        // First backspace deletes the trailing space; mention stays intact
        val afterSpaceDelete = inserted.applyEdit(TextFieldValue("hi @Alice", TextRange(9)), CommentModule.CONTENT_MAX_CHARS)
        assertEquals("hi @Alice", afterSpaceDelete.text)
        assertEquals(1, afterSpaceDelete.mentions.size)

        // Second backspace touches end of `@Alice` -> atomically removes the whole mention
        val afterAtomicDelete = afterSpaceDelete.applyEdit(TextFieldValue("hi @Alic", TextRange(8)), CommentModule.CONTENT_MAX_CHARS)
        assertEquals("hi ", afterAtomicDelete.text)
        assertTrue(afterAtomicDelete.mentions.isEmpty())
        assertEquals(TextRange(3), afterAtomicDelete.value.selection)

        // Inserting a character inside a mention degrades it to plain text instead of keeping stale offsets
        val corrupted = afterSpaceDelete.applyEdit(TextFieldValue("hi @AlXice", TextRange(7)), CommentModule.CONTENT_MAX_CHARS)
        assertEquals("hi @AlXice", corrupted.text)
        assertTrue(corrupted.mentions.isEmpty())
    }

    @Test
    fun enforcesUserAndEntityLimits() {
        var state = MentionDraftState.Empty
        for (i in 1..MentionLimits.COMMENT_MAX_USERS) {
            val candidate = MentionCandidate(uid = i.toLong(), username = "u$i", avatarUrl = null)
            val atText = state.text + "@"
            state = state.applyEdit(TextFieldValue(atText, TextRange(atText.length)), CommentModule.CONTENT_MAX_CHARS)
            state = assertIs<InsertMentionResult.Inserted>(
                state.insertMention(candidate, CommentModule.CONTENT_MAX_CHARS, MentionLimits.COMMENT_MAX_USERS, MentionLimits.COMMENT_MAX_ENTITIES)
            ).state
        }
        // 6th distinct user is rejected
        val atExtra = state.text + "@"
        state = state.applyEdit(TextFieldValue(atExtra, TextRange(atExtra.length)), CommentModule.CONTENT_MAX_CHARS)
        assertEquals(
            InsertMentionResult.TooManyUsers,
            state.insertMention(MentionCandidate(99L, "extra", null), CommentModule.CONTENT_MAX_CHARS, MentionLimits.COMMENT_MAX_USERS, MentionLimits.COMMENT_MAX_ENTITIES),
        )
        // Re-mentioning an existing user is still allowed up to COMMENT_MAX_ENTITIES
        assertIs<InsertMentionResult.Inserted>(
            state.insertMention(MentionCandidate(1L, "u1", null), CommentModule.CONTENT_MAX_CHARS, MentionLimits.COMMENT_MAX_USERS, MentionLimits.COMMENT_MAX_ENTITIES)
        )
    }

    @Test
    fun decodesReceivedMentionsIncludingUnknownFutureSource() {
        val json = """
            {
              "items": [
                {
                  "id": 3,
                  "create_time": "2026-12-16T08:45:55.177886Z",
                  "actor": { "uid": 100002, "username": "Alice", "avatar_url": null },
                  "source": {
                    "kind": "moment",
                    "data": {
                      "moment_id": 1,
                      "content": "分享给 @Bob",
                      "mentions": [{ "uid": 100003, "offset": 4, "length": 4, "username": "BobRenamed" }],
                      "image_thumb_url": "https://example.com/t.webp"
                    }
                  }
                },
                {
                  "id": 2,
                  "create_time": "2026-12-16T08:45:55.141245Z",
                  "actor": { "uid": 100002, "username": "Alice", "avatar_url": null },
                  "source": {
                    "kind": "comment",
                    "data": {
                      "comment": {
                        "id": 2,
                        "target_type": "post",
                        "target_id": 1,
                        "root_id": null,
                        "reply_to_id": null,
                        "reply_to_user": null,
                        "author": { "uid": 100002, "username": "Alice", "avatar_url": null },
                        "content": "@Bob 看公告",
                        "mentions": [{ "uid": 100003, "offset": 0, "length": 4, "username": "BobRenamed" }],
                        "removed": false,
                        "like_count": 0,
                        "liked": false,
                        "create_time": "2026-12-16T08:45:55.141245Z"
                      },
                      "target": {
                        "target_type": "post",
                        "target_id": 1,
                        "preview": { "type": "post", "id": 1, "title": "活动公告", "cover_url": null }
                      }
                    }
                  }
                },
                {
                  "id": 1,
                  "create_time": "2026-12-16T08:45:54.000000Z",
                  "actor": { "uid": 100002, "username": "Alice", "avatar_url": null },
                  "source": {
                    "kind": "post_body",
                    "data": { "post_id": 99 }
                  }
                }
              ],
              "next_cursor": "1797410754000000.1"
            }
        """.trimIndent()

        val resp = WebResp.json.decodeFromString<MessageModule.ReceivedMentionsResp>(json)
        assertEquals(3, resp.items.size)
        assertEquals("1797410754000000.1", resp.nextCursor)

        val moment = assertIs<MentionSource.Moment>(resp.items[0].source)
        assertEquals(1L, moment.data.momentId)
        assertEquals("https://example.com/t.webp", moment.data.imageThumbUrl)
        assertEquals("BobRenamed", moment.data.mentions.single().username)

        val comment = assertIs<MentionSource.Comment>(resp.items[1].source)
        assertEquals(CommentModule.TARGET_POST, comment.data.target.targetType)
        assertEquals("活动公告", comment.data.target.preview.headline)

        val unknown = assertIs<MentionSource.Unknown>(resp.items[2].source)
        assertEquals("post_body", unknown.kind)
    }

    @Test
    fun decodesSummaryWithMentions() {
        val json = """
            {
              "total_unread": 5,
              "system_unread": 0,
              "like_unread": 0,
              "follow_unread": 0,
              "reply_unread": 2,
              "mention_unread": 3,
              "like_read_time": "2026-10-01T00:00:00Z",
              "follow_read_time": "2026-10-01T00:00:00Z",
              "reply_read_time": "2026-10-20T00:00:00Z",
              "mention_read_time": "2026-12-16T00:00:00Z"
            }
        """.trimIndent()
        val resp = WebResp.json.decodeFromString<MessageModule.SummaryResp>(json)
        assertEquals(3L, resp.mentionUnread)
        assertEquals(Instant.parse("2026-12-16T00:00:00Z"), resp.mentionReadTime)
    }
}
