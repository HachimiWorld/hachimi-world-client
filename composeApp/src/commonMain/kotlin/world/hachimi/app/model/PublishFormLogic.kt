package world.hachimi.app.model

import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.publish_audio_file_required
import hachimiworld.composeapp.generated.resources.publish_audio_uploading_wait
import hachimiworld.composeapp.generated.resources.publish_cover_required
import hachimiworld.composeapp.generated.resources.publish_cover_uploading_wait
import hachimiworld.composeapp.generated.resources.publish_derive_info_required
import hachimiworld.composeapp.generated.resources.publish_description_too_long
import hachimiworld.composeapp.generated.resources.publish_draft_audio_expired
import hachimiworld.composeapp.generated.resources.publish_draft_cover_expired
import hachimiworld.composeapp.generated.resources.publish_explicit_required
import hachimiworld.composeapp.generated.resources.publish_https_format
import hachimiworld.composeapp.generated.resources.publish_https_required
import hachimiworld.composeapp.generated.resources.publish_jmid_required
import hachimiworld.composeapp.generated.resources.publish_origin_info_required
import hachimiworld.composeapp.generated.resources.publish_subtitle_too_long
import hachimiworld.composeapp.generated.resources.publish_title_required
import io.ktor.http.URLParserException
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.util.LrcParser

/**
 * Form fields in top-to-bottom visual order for inline validation and scroll-to-error.
 */
enum class PublishField {
    AUDIO,
    COVER,
    JMID,
    TITLE,
    SUBTITLE,
    DESCRIPTION,
    ORIGIN_TITLE,
    ORIGIN_LINK,
    DERIVE_WORK,
    DERIVE_LINK,
    EXPLICIT,
}

sealed interface PublishFieldError {
    data class Resource(val res: StringResource, val args: List<Any> = emptyList()) : PublishFieldError
    data class Message(val text: String) : PublishFieldError
}

enum class LyricsFormat {
    EMPTY,
    LRC,
    PLAIN_TEXT,
    MALFORMED_LRC,
}

data class LyricsAnalysis(
    val format: LyricsFormat,
    val lineCount: Int,
)

private val LrcLikeLineRegex = Regex("""\[\d+:\d+.*]""")

fun analyzeLyrics(raw: String): LyricsAnalysis {
    if (raw.isBlank()) return LyricsAnalysis(LyricsFormat.EMPTY, 0)

    val parsed = try {
        LrcParser.parse(raw)
    } catch (_: Throwable) {
        null
    }
    if (parsed != null && parsed.isNotEmpty()) {
        return LyricsAnalysis(LyricsFormat.LRC, parsed.size)
    }

    val nonBlankLines = raw.lines().filter { it.isNotBlank() }
    val looksLikeLrc = nonBlankLines.any { LrcLikeLineRegex.containsMatchIn(it) }
    val format = if (looksLikeLrc) LyricsFormat.MALFORMED_LRC else LyricsFormat.PLAIN_TEXT
    return LyricsAnalysis(format, nonBlankLines.size)
}

fun normalizeImportedLyrics(bytes: ByteArray): String {
    return bytes.decodeToString()
        .removePrefix("\uFEFF")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
}

/**
 * Conservative 55-minute safe window for server Redis tempId TTL (3600s).
 */
const val TEMP_MEDIA_SAFE_TTL_MS = 55L * 60L * 1000L

sealed interface TempMediaValidity {
    data object None : TempMediaValidity
    data class Valid(val remainingMinutes: Int) : TempMediaValidity
    data object Expired : TempMediaValidity
}

fun evaluateTempMediaState(
    tempId: String?,
    uploadedAtEpochMs: Long?,
    nowEpochMs: Long,
): TempMediaValidity {
    if (tempId.isNullOrBlank()) return TempMediaValidity.None
    if (uploadedAtEpochMs == null) return TempMediaValidity.Expired
    val elapsed = nowEpochMs - uploadedAtEpochMs
    if (elapsed < 0L) return TempMediaValidity.Valid(55)
    if (elapsed >= TEMP_MEDIA_SAFE_TTL_MS) return TempMediaValidity.Expired
    val remaining = ((TEMP_MEDIA_SAFE_TTL_MS - elapsed) / 60_000L).toInt().coerceAtLeast(1)
    return TempMediaValidity.Valid(remaining)
}

@Serializable
data class DraftCrewItem(
    val role: String,
    val uid: Long?,
    val name: String?,
    val avatarUrl: String? = null,
)

@Serializable
data class PublishDraft(
    val version: Int = 1,
    val ownerUid: Long?,
    val savedAtEpochMs: Long,
    val jmidNumber: String? = null,
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val lyrics: String = "",
    val tags: List<SongModule.TagItem> = emptyList(),
    val creationType: Int = 1,
    val originTitle: String = "",
    val originArtist: String = "",
    val originLink: String = "",
    /**
     * The origin work selected from the database, if any.
     *
     * @since 261130
     */
    val originWorkId: Long? = null,
    /**
     * The origins after the first one: works added from the database, or origins of an edited song.
     *
     * @since 261206
     */
    val extraOrigins: List<SongModule.CreationTypeInfo> = emptyList(),
    val deriveId: String = "",
    val deriveTitle: String = "",
    val deriveArtist: String = "",
    val deriveLink: String = "",
    val staffs: List<DraftCrewItem> = emptyList(),
    val externalLinks: List<SongModule.ExternalLink> = emptyList(),
    val explicit: Boolean? = null,
    val audioTempId: String? = null,
    val audioFileName: String = "",
    val audioDurationSecs: Int = 0,
    val audioUploadedAtEpochMs: Long? = null,
    val coverTempId: String? = null,
    val coverFileName: String? = null,
    val coverUploadedAtEpochMs: Long? = null,
)

fun PublishDraft.hasMeaningfulContent(): Boolean {
    return title.isNotBlank() ||
        subtitle.isNotBlank() ||
        description.isNotBlank() ||
        lyrics.isNotBlank() ||
        tags.isNotEmpty() ||
        creationType != 1 ||
        originTitle.isNotBlank() ||
        originArtist.isNotBlank() ||
        originLink.isNotBlank() ||
        originWorkId != null ||
        extraOrigins.isNotEmpty() ||
        deriveId.isNotBlank() ||
        deriveTitle.isNotBlank() ||
        deriveArtist.isNotBlank() ||
        deriveLink.isNotBlank() ||
        staffs.isNotEmpty() ||
        externalLinks.isNotEmpty() ||
        explicit != null ||
        !audioTempId.isNullOrBlank() ||
        !coverTempId.isNullOrBlank() ||
        audioFileName.isNotBlank() ||
        !coverFileName.isNullOrBlank()
}

data class PublishValidationInput(
    val isCreate: Boolean,
    val audioUploading: Boolean,
    val audioTempId: String?,
    val audioDraftExpired: Boolean,
    val coverUploading: Boolean,
    val coverTempId: String?,
    val coverDraftExpired: Boolean,
    val jmidPrefix: String?,
    val jmidNumber: String?,
    val jmidValid: Boolean?,
    val jmidSupportText: String?,
    val title: String,
    val subtitle: String,
    val description: String,
    val creationType: Int,
    val originId: String,
    val originTitle: String,
    val originLink: String,
    /**
     * A selected origin work can stand in for [originId]/[originTitle].
     *
     * @since 261130
     */
    val originWorkId: Long? = null,
    val deriveId: String,
    val deriveTitle: String,
    val deriveLink: String,
    val explicit: Boolean?,
)

fun validatePublishForm(input: PublishValidationInput): Map<PublishField, PublishFieldError> {
    val errors = linkedMapOf<PublishField, PublishFieldError>()

    if (input.audioUploading) {
        errors[PublishField.AUDIO] = PublishFieldError.Resource(Res.string.publish_audio_uploading_wait)
    } else if (input.isCreate && input.audioTempId.isNullOrBlank()) {
        val res = if (input.audioDraftExpired) Res.string.publish_draft_audio_expired else Res.string.publish_audio_file_required
        errors[PublishField.AUDIO] = PublishFieldError.Resource(res)
    }

    if (input.coverUploading) {
        errors[PublishField.COVER] = PublishFieldError.Resource(Res.string.publish_cover_uploading_wait)
    } else if (input.isCreate && input.coverTempId.isNullOrBlank()) {
        val res = if (input.coverDraftExpired) Res.string.publish_draft_cover_expired else Res.string.publish_cover_required
        errors[PublishField.COVER] = PublishFieldError.Resource(res)
    }

    if (input.isCreate) {
        if (input.jmidPrefix.isNullOrBlank() || input.jmidNumber.isNullOrBlank()) {
            errors[PublishField.JMID] = PublishFieldError.Resource(Res.string.publish_jmid_required)
        } else if (input.jmidValid == false) {
            val msg = input.jmidSupportText
            errors[PublishField.JMID] = if (!msg.isNullOrBlank()) {
                PublishFieldError.Message(msg)
            } else {
                PublishFieldError.Resource(Res.string.publish_jmid_required)
            }
        }
    }

    if (input.title.isBlank()) {
        errors[PublishField.TITLE] = PublishFieldError.Resource(Res.string.publish_title_required)
    }

    if (input.subtitle.length > 32) {
        errors[PublishField.SUBTITLE] = PublishFieldError.Resource(Res.string.publish_subtitle_too_long)
    }

    if (input.description.length > 500) {
        errors[PublishField.DESCRIPTION] = PublishFieldError.Resource(Res.string.publish_description_too_long)
    }

    if (input.creationType > 0) {
        if (input.originId.isBlank() && input.originWorkId == null && input.originTitle.isBlank()) {
            errors[PublishField.ORIGIN_TITLE] = PublishFieldError.Resource(Res.string.publish_origin_info_required)
        }
        validateHttpsUrl(input.originLink)?.let { errors[PublishField.ORIGIN_LINK] = it }
    }

    if (input.creationType > 1) {
        if (input.deriveId.isBlank() && input.deriveTitle.isBlank()) {
            errors[PublishField.DERIVE_WORK] = PublishFieldError.Resource(Res.string.publish_derive_info_required)
        }
        validateHttpsUrl(input.deriveLink)?.let { errors[PublishField.DERIVE_LINK] = it }
    }

    if (input.explicit == null) {
        errors[PublishField.EXPLICIT] = PublishFieldError.Resource(Res.string.publish_explicit_required)
    }

    return errors
}

/**
 * The origin entries to send in `origin_infos`: the edited first one, followed by the other origins on the
 * form. An extra entry citing the same work as one before it is dropped.
 *
 * @since 261130
 */
fun mergeOriginInfosForRequest(
    edited: SongModule.CreationTypeInfo?,
    extras: List<SongModule.CreationTypeInfo>,
): List<SongModule.CreationTypeInfo> {
    if (edited == null) return emptyList()
    val seenWorks = mutableSetOf<Long>()
    edited.originWorkId?.let(seenWorks::add)
    val rest = extras
        .filter { it.originType == 0 }
        .filter { extra -> extra.originWorkId?.let(seenWorks::add) ?: true }
        .map { it.copy(originWork = null) }
    return listOf(edited) + rest
}

private fun validateHttpsUrl(raw: String): PublishFieldError? {
    if (raw.isEmpty()) return null
    return try {
        val url = Url(raw)
        val hasScheme = raw.contains("://")
        when {
            !hasScheme -> PublishFieldError.Resource(Res.string.publish_https_format)
            url.protocolOrNull == URLProtocol.HTTP -> PublishFieldError.Resource(Res.string.publish_https_required)
            url.protocolOrNull != URLProtocol.HTTPS || url.host.isBlank() ->
                PublishFieldError.Resource(Res.string.publish_https_format)
            else -> null
        }
    } catch (_: URLParserException) {
        PublishFieldError.Resource(Res.string.publish_https_format)
    }
}
