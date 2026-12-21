package world.hachimi.app.api.module

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Instant

/**
 * A mention span submitted when creating a comment or moment.
 * [offset] and [length] are UTF-16 code units relative to the trimmed `content`.
 *
 * @since 261216
 */
@Serializable
data class MentionInput(
    val uid: Long,
    val offset: Int,
    val length: Int,
)

/**
 * A hydrated mention span returned alongside a comment or moment.
 * [offset] and [length] are UTF-16 code units relative to `content`.
 *
 * @since 261216
 */
@Serializable
data class MentionItem(
    val uid: Long,
    val offset: Int,
    val length: Int,
    /** Current username of [uid]; `content` retains the original `@username` snapshot. */
    val username: String = "",
)

/**
 * Who created the content that mentioned the user.
 *
 * @since 261216
 */
@Serializable
data class MentionActor(
    val uid: Long,
    val username: String,
    val avatarUrl: String? = null,
    /** @since 261218 */
    val isCreator: Boolean = false,
)

/**
 * One item in the "Mentions" channel of the message center.
 *
 * @since 261216
 */
@Serializable
data class ReceivedMentionItem(
    val id: Long,
    val createTime: Instant,
    val actor: MentionActor,
    val source: MentionSource,
)

/**
 * Polymorphic source of a received mention, tagged by `kind` with `data`.
 * Kinds this version doesn't know decode as [Unknown] so future sources never break old clients.
 *
 * @since 261216
 */
@Serializable(with = MentionSource.Serializer::class)
sealed interface MentionSource {
    val kind: String

    @Serializable
    data class CommentData(
        val comment: CommentModule.CommentItem,
        val target: MessageModule.ReplyTarget,
    )

    @Serializable
    data class MomentData(
        val momentId: Long,
        val content: String,
        val mentions: List<MentionItem> = emptyList(),
        val imageThumbUrl: String? = null,
    )

    data class Comment(val data: CommentData) : MentionSource {
        override val kind get() = KIND_COMMENT
    }

    data class Moment(val data: MomentData) : MentionSource {
        override val kind get() = KIND_MOMENT
    }

    data class Unknown(override val kind: String) : MentionSource

    companion object {
        const val KIND_COMMENT = "comment"
        const val KIND_MOMENT = "moment"
    }

    object Serializer : KSerializer<MentionSource> {
        override val descriptor: SerialDescriptor = JsonElement.serializer().descriptor

        override fun deserialize(decoder: Decoder): MentionSource {
            val input = decoder as? JsonDecoder ?: throw SerializationException("Only JSON is supported")
            val element = input.decodeJsonElement().jsonObject
            val kind = element["kind"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val data = element["data"] ?: return Unknown(kind)
            if (data is JsonNull) return Unknown(kind)
            return try {
                when (kind) {
                    KIND_COMMENT -> Comment(input.json.decodeFromJsonElement(CommentData.serializer(), data))
                    KIND_MOMENT -> Moment(input.json.decodeFromJsonElement(MomentData.serializer(), data))
                    else -> Unknown(kind)
                }
            } catch (_: SerializationException) {
                Unknown(kind)
            } catch (_: IllegalArgumentException) {
                Unknown(kind)
            }
        }

        override fun serialize(encoder: Encoder, value: MentionSource) {
            val output = encoder as? JsonEncoder ?: throw SerializationException("Only JSON is supported")
            val data: JsonElement = when (value) {
                is Comment -> output.json.encodeToJsonElement(CommentData.serializer(), value.data)
                is Moment -> output.json.encodeToJsonElement(MomentData.serializer(), value.data)
                is Unknown -> JsonNull
            }
            output.encodeJsonElement(JsonObject(mapOf("kind" to JsonPrimitive(value.kind), "data" to data)))
        }
    }
}

/** Shared mention limits matching the server. @since 261216 */
object MentionLimits {
    const val COMMENT_MAX_USERS = 5
    const val COMMENT_MAX_ENTITIES = 10
    const val MOMENT_MAX_USERS = 10
    const val MOMENT_MAX_ENTITIES = 20
}
