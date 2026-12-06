package world.hachimi.app.model

import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.publish_audio_file_required
import hachimiworld.composeapp.generated.resources.publish_cover_required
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
import kotlinx.serialization.json.Json
import world.hachimi.app.api.module.SongModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PublishFormLogicTest {
    private fun baseValidCreateInput() = PublishValidationInput(
        isCreate = true,
        audioUploading = false,
        audioTempId = "audio-temp",
        audioDraftExpired = false,
        coverUploading = false,
        coverTempId = "cover-temp",
        coverDraftExpired = false,
        jmidPrefix = "ABCD",
        jmidNumber = "001",
        jmidValid = true,
        jmidSupportText = null,
        title = "哈基米小曲",
        subtitle = "",
        description = "",
        creationType = 0,
        originId = "",
        originTitle = "",
        originLink = "",
        deriveId = "",
        deriveTitle = "",
        deriveLink = "",
        explicit = false,
    )

    @Test
    fun analyzeLyricsDetectsEmptyLrcPlainAndMalformed() {
        assertEquals(LyricsAnalysis(LyricsFormat.EMPTY, 0), analyzeLyrics("   \n  "))

        val lrc = """
            [ti:Test]
            [00:12.34] 第一行
            [00:18.500] 第二行
        """.trimIndent()
        assertEquals(LyricsAnalysis(LyricsFormat.LRC, 2), analyzeLyrics(lrc))

        val plain = "第一行\n\n第二行\n第三行"
        assertEquals(LyricsAnalysis(LyricsFormat.PLAIN_TEXT, 3), analyzeLyrics(plain))

        val malformed = "[00:12.34] 有时间轴\n没有时间轴"
        assertEquals(LyricsAnalysis(LyricsFormat.MALFORMED_LRC, 2), analyzeLyrics(malformed))
    }

    @Test
    fun normalizeImportedLyricsStripsBomAndCrLf() {
        val raw = "\uFEFF[00:01.00] Hello\r\n[00:02.00] World\r".encodeToByteArray()
        assertEquals("[00:01.00] Hello\n[00:02.00] World\n", normalizeImportedLyrics(raw))
    }

    @Test
    fun evaluateTempMediaStateRespects55MinSafeWindow() {
        val uploadedAt = 1_000_000L
        assertEquals(TempMediaValidity.None, evaluateTempMediaState(null, uploadedAt, uploadedAt + 10_000L))
        assertEquals(TempMediaValidity.Expired, evaluateTempMediaState("t1", null, uploadedAt + 10_000L))

        val valid = evaluateTempMediaState("t1", uploadedAt, uploadedAt + 10 * 60_000L)
        assertIs<TempMediaValidity.Valid>(valid)
        assertEquals(45, valid.remainingMinutes)

        assertEquals(
            TempMediaValidity.Expired,
            evaluateTempMediaState("t1", uploadedAt, uploadedAt + TEMP_MEDIA_SAFE_TTL_MS),
        )
        assertEquals(
            TempMediaValidity.Valid(55),
            evaluateTempMediaState("t1", uploadedAt + 5_000L, uploadedAt),
        )
    }

    @Test
    fun validatePublishFormCollectsAllErrorsInVisualOrder() {
        val errors = validatePublishForm(
            baseValidCreateInput().copy(
                audioTempId = null,
                coverTempId = null,
                jmidNumber = null,
                title = "  ",
                subtitle = "a".repeat(33),
                description = "b".repeat(501),
                creationType = 2,
                originTitle = "",
                originLink = "http://example.com",
                deriveId = "",
                deriveTitle = "",
                deriveLink = "not-a-url",
                explicit = null,
            )
        )

        assertEquals(
            listOf(
                PublishField.AUDIO,
                PublishField.COVER,
                PublishField.JMID,
                PublishField.TITLE,
                PublishField.SUBTITLE,
                PublishField.DESCRIPTION,
                PublishField.ORIGIN_TITLE,
                PublishField.ORIGIN_LINK,
                PublishField.DERIVE_WORK,
                PublishField.DERIVE_LINK,
                PublishField.EXPLICIT,
            ),
            errors.keys.toList(),
        )

        assertEquals(PublishFieldError.Resource(Res.string.publish_audio_file_required), errors[PublishField.AUDIO])
        assertEquals(PublishFieldError.Resource(Res.string.publish_cover_required), errors[PublishField.COVER])
        assertEquals(PublishFieldError.Resource(Res.string.publish_jmid_required), errors[PublishField.JMID])
        assertEquals(PublishFieldError.Resource(Res.string.publish_title_required), errors[PublishField.TITLE])
        assertEquals(PublishFieldError.Resource(Res.string.publish_subtitle_too_long), errors[PublishField.SUBTITLE])
        assertEquals(PublishFieldError.Resource(Res.string.publish_description_too_long), errors[PublishField.DESCRIPTION])
        assertEquals(PublishFieldError.Resource(Res.string.publish_origin_info_required), errors[PublishField.ORIGIN_TITLE])
        assertEquals(PublishFieldError.Resource(Res.string.publish_https_required), errors[PublishField.ORIGIN_LINK])
        assertEquals(PublishFieldError.Resource(Res.string.publish_derive_info_required), errors[PublishField.DERIVE_WORK])
        assertEquals(PublishFieldError.Resource(Res.string.publish_https_format), errors[PublishField.DERIVE_LINK])
        assertEquals(PublishFieldError.Resource(Res.string.publish_explicit_required), errors[PublishField.EXPLICIT])
    }

    @Test
    fun validatePublishFormDistinguishesExpiredDraftMediaAndAllowsDeriveIdAlone() {
        val expiredErrors = validatePublishForm(
            baseValidCreateInput().copy(
                audioTempId = null,
                audioDraftExpired = true,
                coverTempId = null,
                coverDraftExpired = true,
            )
        )
        assertEquals(PublishFieldError.Resource(Res.string.publish_draft_audio_expired), expiredErrors[PublishField.AUDIO])
        assertEquals(PublishFieldError.Resource(Res.string.publish_draft_cover_expired), expiredErrors[PublishField.COVER])

        val validTertiary = validatePublishForm(
            baseValidCreateInput().copy(
                creationType = 2,
                originTitle = "Canon in D",
                originLink = "https://example.com/canon",
                deriveId = "JM-TEST-002",
                deriveTitle = "",
            )
        )
        assertTrue(validTertiary.isEmpty())
    }

    @Test
    fun validatePublishFormEditModeSkipsMediaAndJmidRequiredChecks() {
        val errors = validatePublishForm(
            baseValidCreateInput().copy(
                isCreate = false,
                audioTempId = null,
                coverTempId = null,
                jmidPrefix = null,
                jmidNumber = null,
            )
        )
        assertTrue(errors.isEmpty())
    }

    @Test
    fun linkedOriginWorkSatisfiesTheOriginRequirement() {
        val errors = validatePublishForm(
            baseValidCreateInput().copy(
                creationType = 1,
                originTitle = "",
                originWorkId = 7L,
            )
        )
        assertTrue(errors.isEmpty())
    }

    @Test
    fun mergeOriginInfosAppendsExtrasAndDropsRepeatedWorks() {
        val edited = SongModule.CreationTypeInfo(
            songDisplayId = null,
            title = "Edited",
            artist = null,
            url = null,
            originType = 0,
            originWorkId = 2L,
        )
        val extras = listOf(
            SongModule.CreationTypeInfo(null, "Same as first", null, null, 0, 2L),
            SongModule.CreationTypeInfo(null, "Second", null, null, 0, 3L),
            SongModule.CreationTypeInfo(null, "Typed", null, null, 0, null),
            SongModule.CreationTypeInfo(null, "Second again", null, null, 0, 3L),
        )
        val merged = mergeOriginInfosForRequest(edited, extras)
        assertEquals(listOf(2L, 3L, null), merged.map { it.originWorkId })
        assertEquals("Typed", merged[2].title)
    }

    @Test
    fun publishDraftRoundTripAndMeaningfulContent() {
        val emptyDraft = PublishDraft(ownerUid = 42L, savedAtEpochMs = 100L)
        assertFalse(emptyDraft.hasMeaningfulContent())

        val richDraft = emptyDraft.copy(
            title = "测试曲目",
            tags = listOf(SongModule.TagItem(1L, "ACG", null)),
            staffs = listOf(DraftCrewItem("调音", 42L, "Tester", "https://example.com/a.png")),
            externalLinks = listOf(SongModule.ExternalLink("bilibili", "https://www.bilibili.com/video/BV1xx411c7mD")),
            explicit = false,
            audioTempId = "temp-a",
            audioFileName = "demo.flac",
            audioDurationSecs = 123,
            audioUploadedAtEpochMs = 90L,
        )
        assertTrue(richDraft.hasMeaningfulContent())

        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString<PublishDraft>(json.encodeToString(richDraft))
        assertEquals(richDraft, decoded)
    }
}
