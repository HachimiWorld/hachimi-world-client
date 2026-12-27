package world.hachimi.app.model

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.artwork_jmid_already_used
import hachimiworld.composeapp.generated.resources.artwork_jmid_prefix_not_set
import hachimiworld.composeapp.generated.resources.origin_gov_provider_unavailable
import hachimiworld.composeapp.generated.resources.publish_audio_too_large
import hachimiworld.composeapp.generated.resources.publish_draft_audio_expired
import hachimiworld.composeapp.generated.resources.publish_draft_cover_expired
import hachimiworld.composeapp.generated.resources.publish_draft_restored
import hachimiworld.composeapp.generated.resources.publish_fetch_jmid_failed
import hachimiworld.composeapp.generated.resources.publish_fetch_user_failed
import hachimiworld.composeapp.generated.resources.publish_image_too_large
import hachimiworld.composeapp.generated.resources.publish_init_jmid_invalid_format
import hachimiworld.composeapp.generated.resources.publish_init_jmid_prefix_used
import hachimiworld.composeapp.generated.resources.publish_invalid_uid
import hachimiworld.composeapp.generated.resources.publish_jmid_number_format
import hachimiworld.composeapp.generated.resources.publish_lyrics_import_failed
import hachimiworld.composeapp.generated.resources.publish_lyrics_import_too_large
import hachimiworld.composeapp.generated.resources.publish_lyrics_imported
import hachimiworld.composeapp.generated.resources.publish_staff_select_user_required
import hachimiworld.composeapp.generated.resources.publish_subtitle_too_long
import hachimiworld.composeapp.generated.resources.publish_description_too_long
import hachimiworld.composeapp.generated.resources.publish_tag_already_exists
import hachimiworld.composeapp.generated.resources.publish_tag_name_empty
import hachimiworld.composeapp.generated.resources.publish_validation_summary
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.Buffer
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.getString
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.err
import world.hachimi.app.api.module.PublishModule
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.api.module.UserModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger
import world.hachimi.app.nav.NavigationRequest
import world.hachimi.app.player.SongItem
import world.hachimi.app.storage.MyDataStore
import world.hachimi.app.storage.PreferencesKeys
import world.hachimi.app.util.parseJmid
import world.hachimi.app.util.singleLined
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

@KoinViewModel
class PublishViewModel(
    private val global: GlobalStore,
    private val api: ApiClient,
    private val dataStore: MyDataStore,
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    private val draftJson = Json { ignoreUnknownKeys = true }

    private val _navigationRequests = MutableSharedFlow<NavigationRequest>(
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navigationRequests = _navigationRequests.asSharedFlow()

    private val _scrollToField = MutableSharedFlow<PublishField>(
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val scrollToField = _scrollToField.asSharedFlow()

    enum class Type {
        CREATE, EDIT, REVIEW_EDIT
    }

    data class CrewItem(
        val role: String,
        val uid: Long?,
        val name: String?,
        val avatarUrl: String? = null,
    )

    data class DeriveSongPreview(
        val displayId: String,
        val title: String,
        val uploaderName: String,
        val coverUrl: String,
        val durationSeconds: Int,
    )

    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set

    var type by mutableStateOf(Type.CREATE)
        private set
    var songId by mutableStateOf<Long?>(null)
        private set
    var reviewId by mutableStateOf<Long?>(null)
        private set

    var title by mutableStateOf("")
        private set
    var subtitle by mutableStateOf("")
        private set
    var jmidPrefix by mutableStateOf<String?>(null)
        private set
    var jmidNumber by mutableStateOf<String?>(null)
        private set
    var jmidValid by mutableStateOf<Boolean?>(null)
        private set
    var jmidSupportText by mutableStateOf<String?>(null)
        private set
    var tags by mutableStateOf<List<SongModule.TagItem>>(emptyList())
        private set
    var description by mutableStateOf("")
        private set
    var comment by mutableStateOf("")
        private set
    var lyrics by mutableStateOf("")
        private set
    val lyricsAnalysis by derivedStateOf { analyzeLyrics(lyrics) }

    var creationType by mutableStateOf(1)
        private set
    var originId by mutableStateOf("")
        private set
    var originTitle by mutableStateOf("")
        private set
    var originArtist by mutableStateOf("")
        private set
    var originLink by mutableStateOf("")
        private set
    /**
     * The origin work selected from the origin database.
     *
     * @since 261130
     */
    var originWorkId by mutableStateOf<Long?>(null)
        private set
    /** @since 261130 */
    var originWork by mutableStateOf<OriginModule.WorkBrief?>(null)
        private set
    /** Search the origin database, or enter the origin by hand. @since 261130 */
    var originManualMode by mutableStateOf(false)
        private set
    /** @since 261130 */
    var originSearchQuery by mutableStateOf("")
        private set
    /** @since 261130 */
    var originSearching by mutableStateOf(false)
        private set
    /** @since 261130 */
    var originCandidates by mutableStateOf<List<OriginModule.WorkBrief>>(emptyList())
        private set
    /** @since 261130 */
    var originSearchAttempted by mutableStateOf(false)
        private set
    /** @since 261130 */
    var originExternalDialogVisible by mutableStateOf(false)
        private set
    /** @since 261130 */
    var originExternalProviders by mutableStateOf<List<String>>(emptyList())
        private set
    /** @since 261130 */
    var originExternalProvider by mutableStateOf<String?>(null)
        private set
    /** @since 261130 */
    var originExternalQuery by mutableStateOf("")
        private set
    /** @since 261130 */
    var originExternalSearching by mutableStateOf(false)
        private set
    /** @since 261130 */
    var originExternalCandidates by mutableStateOf<List<OriginModule.ExternalCandidate>>(emptyList())
        private set
    /** @since 261130 */
    var originExternalSearchAttempted by mutableStateOf(false)
        private set
    /** @since 261130 */
    var originExternalImporting by mutableStateOf(false)
        private set
    /** @since 261130 */
    var originExternalError by mutableStateOf<PublishFieldError?>(null)
        private set
    /**
     * The origins after the first one: works added from the database, or origins of an edited song that the
     * form shows as they are.
     *
     * @since 261206
     */
    var extraOrigins by mutableStateOf<List<SongModule.CreationTypeInfo>>(emptyList())
        private set
    /** The search is open below the selected works to add another one. @since 261206 */
    var originAddingMore by mutableStateOf(false)
        private set
    /** The works an external entry points at, while the user picks; null otherwise. @since 261206 */
    var originExternalChoices by mutableStateOf<List<OriginModule.ExternalWorkChoice>?>(null)
        private set
    /** The `external_id`s of the picked [originExternalChoices]. @since 261206 */
    var originExternalChosen by mutableStateOf<Set<String>>(emptySet())
        private set
    /** Manual origin fields set aside while the search tab is open, restored when switching back. @since 261130 */
    private var manualOriginBackup: SongModule.CreationTypeInfo? = null
    private var originSearchJob: Job? = null
    private var originExternalSearchJob: Job? = null
    /** @since 261130 */
    var showResetConfirm by mutableStateOf(false)
        private set
    var deriveId by mutableStateOf("")
        private set
    var deriveTitle by mutableStateOf("")
        private set
    var deriveArtist by mutableStateOf("")
        private set
    var deriveLink by mutableStateOf("")
        private set

    // Derive work in-site search state
    var deriveManualMode by mutableStateOf(false)
        private set
    var deriveSearchQuery by mutableStateOf("")
        private set
    var deriveSearching by mutableStateOf(false)
        private set
    var deriveCandidates by mutableStateOf<List<SongModule.SearchSongItem>>(emptyList())
        private set
    var deriveSearchAttempted by mutableStateOf(false)
        private set
    var selectedDeriveSong by mutableStateOf<DeriveSongPreview?>(null)
        private set
    var originAutoFilledHint by mutableStateOf<String?>(null)
        private set

    var coverImageUploadProgress by mutableStateOf(0f)
        private set
    var coverImageUploading by mutableStateOf(false)
        private set
    var coverImage by mutableStateOf<PlatformFile?>(null)
        private set
    var coverImageUrl by mutableStateOf<String?>(null)
        private set
    private var coverTempId by mutableStateOf<String?>(null)
    var coverFileName by mutableStateOf<String?>(null)
        private set
    var coverUploadedAtEpochMs by mutableStateOf<Long?>(null)
        private set
    var coverDraftExpired by mutableStateOf(false)
        private set
    var coverRestoredFromDraft by mutableStateOf(false)
        private set
    val coverUploaded: Boolean
        get() = coverTempId != null

    var audioUploadProgress by mutableStateOf(0f)
        private set
    var audioUploading by mutableStateOf(false)
        private set
    var audioFileName by mutableStateOf("")
        private set
    var audioDurationSecs by mutableStateOf(0)
        private set
    var audioUploaded by mutableStateOf(false)
        private set
    private var audioTempId by mutableStateOf<String?>(null)
    var audioUrl by mutableStateOf<String?>(null)
        private set
    private var audioBytes by mutableStateOf<ByteArray?>(null)
    private var audioFormat by mutableStateOf("mp3")
    var audioUploadedAtEpochMs by mutableStateOf<Long?>(null)
        private set
    var audioDraftExpired by mutableStateOf(false)
        private set
    var audioRestoredFromDraft by mutableStateOf(false)
        private set
    private var audioPreviewVersion by mutableStateOf(0)

    val hasLocalAudioForPreview: Boolean
        get() = audioBytes != null
    val canPreviewAudio: Boolean
        get() = audioBytes != null || (type != Type.CREATE && !audioUrl.isNullOrBlank())

    private val currentPreviewId: String
        get() = "publish_preview_${songId ?: reviewId ?: 0L}_$audioPreviewVersion"

    val isAudioPreviewActive: Boolean
        get() = global.player.isPreviewActive && global.player.previewId == currentPreviewId
    val isAudioPreviewPlaying: Boolean
        get() = isAudioPreviewActive && global.player.previewIsPlaying
    val audioPreviewPositionMs: Long
        get() = if (isAudioPreviewActive) global.player.previewCurrentMillis else 0L
    val audioPreviewDurationMs: Long
        get() = if (isAudioPreviewActive && global.player.previewDurationMillis > 0L) {
            global.player.previewDurationMillis
        } else {
            audioDurationSecs * 1000L
        }

    var isOperating by mutableStateOf(false)
        private set

    var staffs by mutableStateOf<List<CrewItem>>(emptyList())
        private set
    var externalLinks by mutableStateOf<List<SongModule.ExternalLink>>(emptyList())
        private set
    var explicit by mutableStateOf<Boolean?>(null)
        private set
    var publishedSongId by mutableStateOf<String?>(null)
        private set
    var showSuccessDialog by mutableStateOf(false)
        private set

    // Staff dialog state
    var showAddStaffDialog by mutableStateOf(false)
        private set
    var addStaffInternal by mutableStateOf(true)
        private set
    var addStaffSearchQuery by mutableStateOf("")
        private set
    var addStaffSearching by mutableStateOf(false)
        private set
    var addStaffCandidates by mutableStateOf<List<UserModule.PublicUserProfile>>(emptyList())
        private set
    var addStaffSearchAttempted by mutableStateOf(false)
        private set
    var selectedStaffUser by mutableStateOf<UserModule.PublicUserProfile?>(null)
        private set
    var addStaffName by mutableStateOf("")
    var addStaffRole by mutableStateOf("")
    var addStaffOperating by mutableStateOf(false)
        private set
    var addStaffDialogError by mutableStateOf<PublishFieldError?>(null)
        private set

    val currentUserInfo: UserInfo?
        get() = global.userInfo

    var showAddExternalLinkDialog by mutableStateOf(false)
        private set

    var showInitJmidDialog by mutableStateOf(false)
        private set
    var initJmidInput by mutableStateOf("")
        private set
    var initJmidValid by mutableStateOf<Boolean?>(null)
        private set
    var initJmidSupportText by mutableStateOf<String?>(null)
        private set
    var showPrefixInactiveDialog by mutableStateOf(false)

    var loading by mutableStateOf(false)
        private set

    // Validation & draft state
    var fieldErrors by mutableStateOf<Map<PublishField, PublishFieldError>>(emptyMap())
        private set
    var pendingDraft by mutableStateOf<PublishDraft?>(null)
        private set
    var lastDraftSavedAtEpochMs by mutableStateOf<Long?>(null)
        private set
    private var draftSaveJob: Job? = null
    private var draftLoaded = false

    val hasAnyFormContent: Boolean
        get() = buildCurrentDraft(0L).hasMeaningfulContent()

    private var originData: SongModule.PublicSongDetail? = null

    private fun clearInput() {
        title = ""
        subtitle = ""

        jmidPrefix = null
        jmidValid = null
        jmidNumber = null
        jmidSupportText = null

        tags = emptyList()
        description = ""
        comment = ""
        lyrics = ""

        creationType = 1
        originId = ""
        originTitle = ""
        originArtist = ""
        originLink = ""
        originWorkId = null
        originWork = null
        originManualMode = false
        originSearchQuery = ""
        originSearching = false
        originCandidates = emptyList()
        originSearchAttempted = false
        originSearchJob?.cancel()
        originExternalDialogVisible = false
        originExternalProvider = null
        originExternalQuery = ""
        originExternalSearching = false
        originExternalCandidates = emptyList()
        originExternalSearchAttempted = false
        originExternalImporting = false
        originExternalError = null
        originExternalSearchJob?.cancel()
        extraOrigins = emptyList()
        originAddingMore = false
        originExternalChoices = null
        originExternalChosen = emptySet()
        manualOriginBackup = null
        showResetConfirm = false
        deriveId = ""
        deriveTitle = ""
        deriveArtist = ""
        deriveLink = ""
        deriveManualMode = false
        deriveSearchQuery = ""
        deriveCandidates = emptyList()
        deriveSearchAttempted = false
        selectedDeriveSong = null
        originAutoFilledHint = null

        coverImage = null
        coverTempId = null
        coverImageUrl = null
        coverFileName = null
        coverUploadedAtEpochMs = null
        coverDraftExpired = false
        coverRestoredFromDraft = false

        audioFileName = ""
        audioDurationSecs = 0
        audioUploaded = false
        audioTempId = null
        audioUrl = null
        audioBytes = null
        audioFormat = "mp3"
        audioUploadedAtEpochMs = null
        audioDraftExpired = false
        audioRestoredFromDraft = false
        audioPreviewVersion++

        staffs = emptyList()
        externalLinks = emptyList()
        explicit = null
        fieldErrors = emptyMap()
    }

    fun mounted(songId: Long?, reviewId: Long? = null) {
        this.songId = songId
        this.reviewId = reviewId
        init()
    }

    fun dispose() {
        stopAudioPreview()
        flushPendingDraftSave()
    }

    override fun onCleared() {
        stopAudioPreview()
        super.onCleared()
    }

    fun retry() {
        if (initializeStatus == InitializeStatus.FAILED) {
            init()
        }
    }

    private fun init() {
        initializeStatus = InitializeStatus.INIT
        draftSaveJob?.cancel()
        draftLoaded = false
        pendingDraft = null
        lastDraftSavedAtEpochMs = null
        clearInput()
        showPrefixInactiveDialog = false

        if (reviewId != null) {
            type = Type.REVIEW_EDIT
            loadReviewOriginData()
        } else if (songId != null) {
            type = Type.EDIT
            loadOriginData()
        } else {
            type = Type.CREATE
            loadPendingDraft()
            loadNextJmid()
        }
    }

    private fun loadOriginData() {
        loading = true
        viewModelScope.launch {
            val data = try {
                val resp = api.songModule.detailById(songId!!, auth = true)
                if (resp.ok) {
                    resp.ok()
                } else {
                    global.alert(resp.err().msg)
                    if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.FAILED
                    return@launch
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("publish", "Failed to get origin data", e)
                global.alert(e.message)
                if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.FAILED
                return@launch
            } finally {
                loading = false
            }

            originData = data
            applyLoadedSongData(
                coverUrl = data.coverUrl,
                audioUrl = data.audioUrl,
                durationSeconds = data.durationSeconds,
                title = data.title,
                subtitle = data.subtitle,
                tags = data.tags,
                description = data.description,
                lyrics = data.lyrics,
                creationType = data.creationType,
                originInfos = data.originInfos,
                productionCrew = data.productionCrew,
                externalLinks = data.externalLinks,
                explicit = data.explicit,
            )

            if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.LOADED
        }
    }

    private fun loadReviewOriginData() {
        loading = true
        viewModelScope.launch {
            val data = try {
                val resp = api.publishModule.reviewDetail(PublishModule.DetailReq(reviewId!!))
                if (resp.ok) {
                    resp.ok()
                } else {
                    global.alert(resp.err().msg)
                    if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.FAILED
                    return@launch
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("publish", "Failed to get review draft data", e)
                global.alert(e.message)
                if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.FAILED
                return@launch
            } finally {
                loading = false
            }

            applyLoadedSongData(
                coverUrl = data.coverUrl,
                audioUrl = data.audioUrl,
                durationSeconds = data.durationSeconds,
                title = data.title,
                subtitle = data.subtitle,
                tags = data.tags,
                description = data.description,
                lyrics = data.lyrics,
                creationType = data.creationType,
                originInfos = data.originInfos,
                productionCrew = data.productionCrew,
                externalLinks = data.externalLink,
                explicit = data.explicit,
            )

            if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.LOADED
        }
    }

    private fun applyLoadedSongData(
        coverUrl: String,
        audioUrl: String,
        durationSeconds: Int,
        title: String,
        subtitle: String,
        tags: List<SongModule.TagItem>,
        description: String,
        lyrics: String,
        creationType: Int,
        originInfos: List<SongModule.CreationTypeInfo>,
        productionCrew: List<SongModule.SongProductionCrew>,
        externalLinks: List<SongModule.ExternalLink>,
        explicit: Boolean?,
    ) {
        this.coverImageUrl = coverUrl
        this.audioUrl = audioUrl
        this.audioDurationSecs = durationSeconds
        this.audioPreviewVersion++

        this.title = title
        this.subtitle = subtitle
        this.tags = tags
        this.description = description
        this.lyrics = lyrics

        this.creationType = creationType
        extraOrigins = originInfos.filter { it.originType == 0 }.drop(1)
        originAddingMore = false
        manualOriginBackup = null
        val origin1 = originInfos.find { it.originType == 0 }
        this.originId = origin1?.songDisplayId ?: ""
        this.originWorkId = origin1?.originWorkId
        this.originWork = origin1?.originWork
        this.originTitle = origin1?.title?.takeIf { it.isNotBlank() }
            ?: origin1?.originWork?.displayTitle
            ?: ""
        this.originArtist = origin1?.artist?.takeIf { it.isNotBlank() }
            ?: origin1?.originWork?.artists?.joinToString(", ") { it.displayName }
            ?: ""
        this.originLink = origin1?.url?.takeIf { it.isNotBlank() }
            ?: origin1?.originWork?.referenceUrl
            ?: ""
        this.originManualMode = origin1 != null &&
            origin1.originWork == null &&
            (origin1.originWorkId == null ||
                this.originTitle.isNotBlank() || this.originArtist.isNotBlank() || this.originLink.isNotBlank())
        this.originSearchQuery = ""
        this.originCandidates = emptyList()
        this.originSearchAttempted = false
        this.originExternalDialogVisible = false
        this.originAutoFilledHint = null
        if (this.originWorkId != null && this.originWork == null) {
            hydrateOriginWork(this.originWorkId!!)
        }

        val origin2 = originInfos.find { it.originType == 1 }
        this.deriveId = origin2?.songDisplayId ?: ""
        this.deriveTitle = origin2?.title ?: ""
        this.deriveArtist = origin2?.artist ?: ""
        this.deriveLink = origin2?.url ?: ""
        if (this.deriveId.isNotBlank()) {
            this.deriveManualMode = false
            hydrateDeriveSong(this.deriveId)
        } else if (this.deriveTitle.isNotBlank() || this.deriveArtist.isNotBlank() || this.deriveLink.isNotBlank()) {
            this.deriveManualMode = true
        }

        this.staffs = productionCrew.map {
            CrewItem(it.role, it.uid, it.personName)
        }
        this.externalLinks = externalLinks
        this.explicit = explicit
    }

    private fun loadNextJmid() {
        viewModelScope.launch {
            try {
                val data = api.publishModule.jmidGetNext()
                if (data.ok) {
                    val jmid = data.ok().jmid
                    val (prefix, number) = parseJmid(jmid) ?: return@launch global.alert(Res.string.publish_fetch_jmid_failed)
                    jmidPrefix = prefix
                    updateJmidNumber(number, triggerSave = false)
                } else {
                    val err = data.err()
                    when (err.code) {
                        "jmid_prefix_not_specified" -> {
                            // User will tap Set prefix
                        }
                        "jmid_prefix_inactive" -> {
                            showPrefixInactiveDialog = true
                            return@launch
                        }
                        else -> {
                            global.alert(data.err().msg)
                            if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.FAILED
                            return@launch
                        }
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("publish", "Failed to get jmid prefix", e)
                global.alert(e.message)
                return@launch
            }

            if (initializeStatus == InitializeStatus.INIT) initializeStatus = InitializeStatus.LOADED
        }
    }

    // region Form field updaters & validation

    fun clearFieldError(field: PublishField) {
        if (field in fieldErrors) {
            fieldErrors = fieldErrors - field
        }
    }

    fun updateTitle(value: String) {
        title = value.singleLined()
        clearFieldError(PublishField.TITLE)
        scheduleDraftSave()
    }

    fun updateSubtitle(value: String) {
        subtitle = value.singleLined()
        if (subtitle.length <= 32) {
            clearFieldError(PublishField.SUBTITLE)
        } else {
            fieldErrors = fieldErrors + (PublishField.SUBTITLE to PublishFieldError.Resource(Res.string.publish_subtitle_too_long))
        }
        scheduleDraftSave()
    }

    fun updateDescription(value: String) {
        description = value
        if (description.length <= 500) {
            clearFieldError(PublishField.DESCRIPTION)
        } else {
            fieldErrors = fieldErrors + (PublishField.DESCRIPTION to PublishFieldError.Resource(Res.string.publish_description_too_long))
        }
        scheduleDraftSave()
    }

    fun updateComment(value: String) {
        comment = value
    }

    fun updateLyrics(value: String) {
        lyrics = value
        scheduleDraftSave()
    }

    fun updateCreationType(value: Int) {
        creationType = value
        if (value <= 0) {
            clearFieldError(PublishField.ORIGIN_TITLE)
            clearFieldError(PublishField.ORIGIN_LINK)
        }
        if (value <= 1) {
            clearFieldError(PublishField.DERIVE_WORK)
            clearFieldError(PublishField.DERIVE_LINK)
        }
        scheduleDraftSave()
    }

    fun updateOriginTitle(value: String) {
        originTitle = value.singleLined()
        originAutoFilledHint = null
        clearFieldError(PublishField.ORIGIN_TITLE)
        scheduleDraftSave()
    }

    fun updateOriginArtist(value: String) {
        originArtist = value.singleLined()
        originAutoFilledHint = null
        scheduleDraftSave()
    }

    fun updateOriginLink(value: String) {
        originLink = value.singleLined()
        originAutoFilledHint = null
        clearFieldError(PublishField.ORIGIN_LINK)
        scheduleDraftSave()
    }

    // region Origin work search

    /** @since 261130 */
    fun updateOriginManualMode(manual: Boolean) {
        if (manual == originManualMode) return
        originManualMode = manual
        originSearchJob?.cancel()
        originSearching = false
        if (manual) {
            val backup = manualOriginBackup
            manualOriginBackup = null
            originWorkId = null
            originWork = null
            if (backup != null) {
                originId = backup.songDisplayId.orEmpty()
                originTitle = backup.title.orEmpty()
                originArtist = backup.artist.orEmpty()
                originLink = backup.url.orEmpty()
            } else if (originTitle.isBlank() && originSearchQuery.isNotBlank()) {
                originTitle = originSearchQuery
            }
            originSearchQuery = ""
            originCandidates = emptyList()
            originSearchAttempted = false
            clearFieldError(PublishField.ORIGIN_TITLE)
            clearFieldError(PublishField.ORIGIN_LINK)
        } else {
            manualOriginBackup = SongModule.CreationTypeInfo(
                songDisplayId = originId.takeIf { it.isNotBlank() },
                title = originTitle.takeIf { it.isNotBlank() },
                artist = originArtist.takeIf { it.isNotBlank() },
                url = originLink.takeIf { it.isNotBlank() },
                originType = 0,
            )
            if (originSearchQuery.isBlank() && originTitle.isNotBlank()) {
                originSearchQuery = originTitle
            }
            originId = ""
            originTitle = ""
            originArtist = ""
            originLink = ""
            if (originSearchQuery.isNotBlank()) {
                updateOriginSearchQuery(originSearchQuery)
            }
        }
        scheduleDraftSave()
    }

    /** @since 261130 */
    fun updateOriginSearchQuery(query: String) {
        val single = query.singleLined()
        originSearchQuery = single
        originSearchJob?.cancel()
        val trimmed = single.trim()
        if (trimmed.isBlank()) {
            originCandidates = emptyList()
            originSearching = false
            originSearchAttempted = false
            return
        }

        originSearching = true
        originSearchJob = viewModelScope.launch {
            try {
                delay(400)
                val resp = api.originModule.searchWorks(trimmed, 10)
                if (originSearchQuery.trim() == trimmed) {
                    originSearchAttempted = true
                    if (resp.ok) {
                        originCandidates = resp.ok().items
                    } else {
                        originCandidates = emptyList()
                        global.alert(resp.err().msg)
                    }
                }
            } catch (_: CancellationException) {
            } catch (e: Throwable) {
                if (originSearchQuery.trim() == trimmed) {
                    originCandidates = emptyList()
                    originSearchAttempted = true
                    Logger.e("publish", "Failed to search origin works", e)
                    global.alert(e.message)
                }
            } finally {
                if (originSearchQuery.trim() == trimmed) {
                    originSearching = false
                }
            }
        }
    }

    /** @since 261130 */
    fun selectOriginWork(work: OriginModule.WorkBrief) {
        addOriginWork(work)
        originAutoFilledHint = null
        scheduleDraftSave()
    }

    /** Opens the search below the selected works. @since 261206 */
    fun startAddingOrigin() {
        originAddingMore = true
        originSearchQuery = ""
        originCandidates = emptyList()
        originSearchAttempted = false
    }

    /** @since 261206 */
    fun cancelAddingOrigin() {
        originAddingMore = false
        originSearchJob?.cancel()
        originSearching = false
        originSearchQuery = ""
        originCandidates = emptyList()
        originSearchAttempted = false
    }

    /** @since 261206 */
    fun removeExtraOrigin(index: Int) {
        if (index !in extraOrigins.indices) return
        extraOrigins = extraOrigins.filterIndexed { i, _ -> i != index }
        scheduleDraftSave()
    }

    /** The first work fills the main slot; later ones are appended, skipping a work already on the form. */
    private fun addOriginWork(work: OriginModule.WorkBrief) {
        if (originWork == null && originWorkId == null) {
            applyOriginWork(work)
        } else if (work.id != originWorkId && extraOrigins.none { it.originWorkId == work.id }) {
            extraOrigins = extraOrigins + SongModule.CreationTypeInfo(
                songDisplayId = null,
                title = null,
                artist = null,
                url = null,
                originType = 0,
                originWorkId = work.id,
                originWork = work,
            )
        }
        cancelAddingOrigin()
    }

    /** @since 261130 */
    fun clearSelectedOriginWork() {
        val next = extraOrigins.firstOrNull()?.originWork
        if (next != null) {
            extraOrigins = extraOrigins.drop(1)
            applyOriginWork(next)
            originAutoFilledHint = null
            scheduleDraftSave()
            return
        }
        val query = originTitle
        manualOriginBackup = SongModule.CreationTypeInfo(
            songDisplayId = originId.takeIf { it.isNotBlank() },
            title = originTitle.takeIf { it.isNotBlank() },
            artist = originArtist.takeIf { it.isNotBlank() },
            url = originLink.takeIf { it.isNotBlank() },
            originType = 0,
        )
        originWorkId = null
        originWork = null
        originManualMode = false
        originAutoFilledHint = null
        originId = ""
        originTitle = ""
        originArtist = ""
        originLink = ""
        originSearchQuery = query
        originCandidates = emptyList()
        originSearchAttempted = false
        if (query.isNotBlank()) {
            updateOriginSearchQuery(query)
        }
        scheduleDraftSave()
    }

    /** @since 261130 */
    fun openOriginExternalDialog() {
        originExternalDialogVisible = true
        originExternalError = null
        if (originExternalProviders.isEmpty()) {
            loadOriginExternalProviders()
        }
    }

    /** @since 261130 */
    fun closeOriginExternalDialog() {
        originExternalDialogVisible = false
        originExternalChoices = null
        originExternalChosen = emptySet()
        originExternalSearchJob?.cancel()
        originExternalSearching = false
        originExternalImporting = false
    }

    /** @since 261130 */
    fun updateOriginExternalProvider(provider: String) {
        originExternalProvider = provider
        originExternalCandidates = emptyList()
        originExternalSearchAttempted = false
        if (originExternalQuery.isNotBlank()) {
            updateOriginExternalQuery(originExternalQuery)
        }
    }

    /** @since 261130 */
    fun updateOriginExternalQuery(query: String) {
        val single = query.singleLined()
        originExternalQuery = single
        originExternalSearchJob?.cancel()
        val provider = originExternalProvider
        val trimmed = single.trim()
        if (provider == null || trimmed.isBlank()) {
            originExternalCandidates = emptyList()
            originExternalSearching = false
            originExternalSearchAttempted = false
            return
        }

        originExternalSearching = true
        originExternalError = null
        originExternalSearchJob = viewModelScope.launch {
            try {
                delay(400)
                val resp = api.originModule.searchExternal(provider, trimmed, 10)
                if (originExternalProvider == provider && originExternalQuery.trim() == trimmed) {
                    originExternalSearchAttempted = true
                    if (resp.ok) {
                        originExternalCandidates = resp.ok().items
                        originExternalError = null
                    } else {
                        originExternalCandidates = emptyList()
                        originExternalError = originExternalErrorOf(resp.err().code, resp.err().msg)
                    }
                }
            } catch (_: CancellationException) {
            } catch (e: Throwable) {
                if (originExternalProvider == provider && originExternalQuery.trim() == trimmed) {
                    originExternalCandidates = emptyList()
                    originExternalSearchAttempted = true
                    originExternalError = PublishFieldError.Message(e.message ?: "")
                    Logger.e("publish", "Failed to search external origin works", e)
                }
            } finally {
                if (originExternalProvider == provider && originExternalQuery.trim() == trimmed) {
                    originExternalSearching = false
                }
            }
        }
    }

    /** @since 261130 */
    fun importOriginExternal(candidate: OriginModule.ExternalCandidate) {
        runOriginExternalImport {
            if (candidate.localWorkId != null) {
                val resp = api.originModule.workDetail(candidate.localWorkId)
                if (!resp.ok) return@runOriginExternalImport originExternalErrorOf(resp.err().code, resp.err().msg)
                addOriginWork(resp.ok().work)
            } else {
                val resp = api.originModule.importWork(candidate.provider, candidate.externalId)
                if (!resp.ok) return@runOriginExternalImport originExternalErrorOf(resp.err().code, resp.err().msg)
                when (val result = resp.ok()) {
                    is OriginModule.WorkImportResult.Imported -> addOriginWork(result.work.work)
                    is OriginModule.WorkImportResult.ChooseWorks -> {
                        // Every work is picked at first: a medley usually draws on all of them.
                        originExternalChoices = result.choices
                        originExternalChosen = result.choices.map { it.externalId }.toSet()
                        return@runOriginExternalImport null
                    }
                }
            }
            finishOriginExternal()
            null
        }
    }

    /** @since 261206 */
    fun toggleOriginExternalChoice(externalId: String) {
        originExternalChosen =
            if (externalId in originExternalChosen) originExternalChosen - externalId else originExternalChosen + externalId
    }

    /** Back to the search results without importing. @since 261206 */
    fun dismissOriginExternalChoices() {
        originExternalChoices = null
        originExternalChosen = emptySet()
    }

    /** Imports the picked works one by one, in the order the provider lists them. @since 261206 */
    fun confirmOriginExternalChoices() {
        val chosen = originExternalChoices.orEmpty().filter { it.externalId in originExternalChosen }
        if (chosen.isEmpty()) return
        runOriginExternalImport {
            for (choice in chosen) {
                val work = if (choice.localWorkId != null) {
                    val resp = api.originModule.workDetail(choice.localWorkId)
                    if (!resp.ok) return@runOriginExternalImport originExternalErrorOf(resp.err().code, resp.err().msg)
                    resp.ok().work
                } else {
                    val resp = api.originModule.importWork(choice.provider, choice.externalId)
                    if (!resp.ok) return@runOriginExternalImport originExternalErrorOf(resp.err().code, resp.err().msg)
                    // A work ID names one work, so this is always `Imported`.
                    (resp.ok() as? OriginModule.WorkImportResult.Imported)?.work?.work ?: continue
                }
                addOriginWork(work)
                // Imported works stay on the form even if a later one fails.
                originExternalChosen = originExternalChosen - choice.externalId
                scheduleDraftSave()
            }
            finishOriginExternal()
            null
        }
    }

    /** Runs [block] with the importing flag set; [block] returns an error, or null. */
    private fun runOriginExternalImport(block: suspend () -> PublishFieldError?) {
        if (originExternalImporting) return
        originExternalImporting = true
        originExternalError = null
        viewModelScope.launch {
            try {
                block()?.let { originExternalError = it }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("publish", "Failed to import origin work", e)
                originExternalError = PublishFieldError.Message(e.message ?: "")
            } finally {
                originExternalImporting = false
            }
        }
    }

    /** A busy or unreachable source gets a localized message; other errors show the server's text. */
    private fun originExternalErrorOf(code: String, msg: String): PublishFieldError =
        if (code == OriginModule.ERROR_PROVIDER_UNAVAILABLE) {
            PublishFieldError.Resource(Res.string.origin_gov_provider_unavailable)
        } else {
            PublishFieldError.Message(msg)
        }

    private fun finishOriginExternal() {
        Snapshot.withMutableSnapshot {
            originExternalDialogVisible = false
            originExternalChoices = null
            originExternalChosen = emptySet()
            originExternalQuery = ""
            originExternalCandidates = emptyList()
            originExternalSearchAttempted = false
            originAutoFilledHint = null
        }
        scheduleDraftSave()
    }

    private fun loadOriginExternalProviders() {
        viewModelScope.launch {
            try {
                val resp = api.originModule.externalProviders()
                if (resp.ok) {
                    val providers = resp.ok().providers
                    originExternalProviders = providers
                    if (originExternalProvider == null) {
                        originExternalProvider = providers.firstOrNull()
                    }
                } else {
                    originExternalError = PublishFieldError.Message(resp.err().msg)
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("publish", "Failed to load origin external providers", e)
                originExternalError = PublishFieldError.Message(e.message ?: "")
            }
        }
    }

    private fun applyOriginWork(work: OriginModule.WorkBrief, hint: String? = null) {
        manualOriginBackup = null
        originId = ""
        originWorkId = work.id
        originWork = work
        originTitle = work.displayTitle
        originArtist = work.artists.joinToString(", ") { it.displayName }
        originLink = work.referenceUrl ?: ""
        originManualMode = false
        originSearchQuery = ""
        originCandidates = emptyList()
        originSearchAttempted = false
        originAutoFilledHint = hint
        clearFieldError(PublishField.ORIGIN_TITLE)
        clearFieldError(PublishField.ORIGIN_LINK)
    }

    private fun hydrateOriginWork(workId: Long) {
        viewModelScope.launch {
            try {
                val resp = api.originModule.workDetail(workId)
                if (resp.ok && originWorkId == workId) {
                    val work = resp.ok().work
                    Snapshot.withMutableSnapshot {
                        originWork = work
                        if (originWorkId != work.id) originWorkId = work.id
                        if (originTitle.isBlank()) originTitle = work.displayTitle
                        if (originArtist.isBlank()) {
                            originArtist = work.artists.joinToString(", ") { it.displayName }
                        }
                        if (originLink.isBlank()) originLink = work.referenceUrl ?: ""
                        originManualMode = false
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.w("publish", "Failed to load origin work $workId", e)
            }
        }
    }

    private fun clearAutoFilledOrigin() {
        manualOriginBackup = null
        originId = ""
        originWorkId = null
        originWork = null
        originTitle = ""
        originArtist = ""
        originLink = ""
        originManualMode = false
        originSearchQuery = ""
        originCandidates = emptyList()
        originSearchAttempted = false
        originAutoFilledHint = null
    }

    // endregion

    fun updateDeriveId(value: String) {
        deriveId = value.singleLined()
        clearFieldError(PublishField.DERIVE_WORK)
        scheduleDraftSave()
    }

    fun updateDeriveTitle(value: String) {
        deriveTitle = value.singleLined()
        clearFieldError(PublishField.DERIVE_WORK)
        scheduleDraftSave()
    }

    fun updateDeriveArtist(value: String) {
        deriveArtist = value.singleLined()
        scheduleDraftSave()
    }

    fun updateDeriveLink(value: String) {
        deriveLink = value.singleLined()
        clearFieldError(PublishField.DERIVE_LINK)
        scheduleDraftSave()
    }

    fun updateExplicit(value: Boolean) {
        explicit = value
        clearFieldError(PublishField.EXPLICIT)
        scheduleDraftSave()
    }

    // endregion

    // region Media upload, TTL & preview

    fun getAudioRemainingMinutes(nowEpochMs: Long = Clock.System.now().toEpochMilliseconds()): Int? {
        if (type != Type.CREATE) return null
        return when (val state = evaluateTempMediaState(audioTempId, audioUploadedAtEpochMs, nowEpochMs)) {
            is TempMediaValidity.Valid -> state.remainingMinutes
            else -> null
        }
    }

    fun getCoverRemainingMinutes(nowEpochMs: Long = Clock.System.now().toEpochMilliseconds()): Int? {
        if (type != Type.CREATE) return null
        return when (val state = evaluateTempMediaState(coverTempId, coverUploadedAtEpochMs, nowEpochMs)) {
            is TempMediaValidity.Valid -> state.remainingMinutes
            else -> null
        }
    }

    fun setAudioFile() {
        viewModelScope.launch(Dispatchers.Default) {
            val audio = FileKit.openFilePicker(
                type = FileKitType.File("mp3", "flac")
            ) ?: return@launch
            Logger.d("publish", "Picked audio file: ${audio.name}, ${audio.size()} bytes")

            val size = audio.size()
            if (size > 20 * 1024 * 1024) {
                global.alert(Res.string.publish_audio_too_large)
                return@launch
            }
            val bytes = audio.readBytes()
            val buffer = Buffer().apply { write(bytes) }

            stopAudioPreview()

            val data = try {
                audioUploading = true
                audioUploadProgress = 0f

                val resp = api.publishModule.uploadAudioFile(
                    filename = audio.name,
                    source = buffer,
                    listener = { sent, _ ->
                        audioUploadProgress = (sent.toDouble() / size).toFloat().coerceIn(0f, 1f)
                    }
                )
                if (!resp.ok) {
                    global.alert(resp.err().msg)
                    return@launch
                }

                resp.ok()
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("creation", "Failed to upload audio file", e)
                global.alert(e.message)
                return@launch
            } finally {
                audioUploading = false
            }

            val ext = audio.name.substringAfterLast('.', "mp3").lowercase().let {
                if (it == "flac" || it == "mp3") it else "mp3"
            }
            val nowMs = Clock.System.now().toEpochMilliseconds()

            Snapshot.withMutableSnapshot {
                if (title.isBlank() && !data.title.isNullOrBlank()) {
                    title = data.title.singleLined()
                    clearFieldError(PublishField.TITLE)
                }
                audioTempId = data.tempId
                audioFileName = audio.name
                audioDurationSecs = data.durationSecs.toInt()
                audioUploaded = true
                audioBytes = bytes
                audioFormat = ext
                audioUploadedAtEpochMs = nowMs
                audioDraftExpired = false
                audioRestoredFromDraft = false
                audioPreviewVersion++
                clearFieldError(PublishField.AUDIO)
            }
            scheduleDraftSave()
        }
    }

    fun setCoverImage() {
        viewModelScope.launch(Dispatchers.Default) {
            val image = FileKit.openFilePicker(
                type = FileKitType.Image
            ) ?: return@launch

            val size = image.size()
            if (size > 8 * 1024 * 1024) {
                global.alert(Res.string.publish_image_too_large)
                return@launch
            }
            val buffer = Buffer().apply { write(image.readBytes()) }
            val previousCover = coverImage
            coverImage = image

            val data = try {
                coverImageUploading = true
                coverImageUploadProgress = 0f

                val resp = api.publishModule.uploadCoverImage(
                    filename = image.name,
                    source = buffer,
                    listener = { sent, _ ->
                        coverImageUploadProgress = (sent.toDouble() / size).toFloat().coerceIn(0f, 1f)
                    }
                )
                if (!resp.ok) {
                    coverImage = previousCover
                    global.alert(resp.err().msg)
                    return@launch
                }

                resp.ok()
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                coverImage = previousCover
                Logger.e("creation", "Failed to upload cover image", e)
                global.alert(e.message)
                return@launch
            } finally {
                coverImageUploading = false
            }

            val nowMs = Clock.System.now().toEpochMilliseconds()
            Snapshot.withMutableSnapshot {
                coverTempId = data.tempId
                coverFileName = image.name
                coverUploadedAtEpochMs = nowMs
                coverDraftExpired = false
                coverRestoredFromDraft = false
                clearFieldError(PublishField.COVER)
            }
            scheduleDraftSave()
        }
    }

    fun toggleAudioPreview() {
        if (isAudioPreviewActive) {
            global.player.togglePreviewPlayPause()
            return
        }
        val localBytes = audioBytes
        if (localBytes != null) {
            global.player.startPreview(
                SongItem.Local(
                    id = currentPreviewId,
                    title = title.ifBlank { audioFileName },
                    artist = global.userInfo?.name ?: "",
                    durationSeconds = audioDurationSecs,
                    audioBytes = localBytes,
                    format = audioFormat,
                    replayGainDB = 0f,
                )
            )
        } else if (type != Type.CREATE && !audioUrl.isNullOrBlank()) {
            val url = audioUrl!!
            val ext = url.substringAfterLast('/').substringAfterLast('.', "mp3").substringBefore('?')
            global.player.startPreview(
                SongItem.Remote(
                    id = currentPreviewId,
                    title = title,
                    artist = global.userInfo?.name ?: "",
                    durationSeconds = audioDurationSecs,
                    audioUrl = url,
                    coverUrl = coverImageUrl,
                    format = ext,
                    replayGainDB = 0f,
                )
            )
        }
    }

    fun seekAudioPreview(progress: Float) {
        if (isAudioPreviewActive) {
            global.player.seekPreview(progress)
        }
    }

    fun stopAudioPreview() {
        if (isAudioPreviewActive) {
            global.player.stopPreview()
        }
    }

    // endregion

    // region Lyrics import

    fun importLyricsFile() {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val file = FileKit.openFilePicker(
                    type = FileKitType.File("lrc", "txt")
                ) ?: return@launch
                if (file.size() > 2 * 1024 * 1024) {
                    global.alert(Res.string.publish_lyrics_import_too_large)
                    return@launch
                }
                val content = normalizeImportedLyrics(file.readBytes())
                Snapshot.withMutableSnapshot {
                    lyrics = content
                }
                scheduleDraftSave()
                global.alert(Res.string.publish_lyrics_imported)
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("publish", "Failed to import lyrics file", e)
                global.alert(Res.string.publish_lyrics_import_failed)
            }
        }
    }

    fun clearLyrics() {
        lyrics = ""
        scheduleDraftSave()
    }

    // endregion

    // region Tags

    var tagInput by mutableStateOf("")
        private set

    private var tagSearchJob: Job? = null
    private val tagSearchMutex = Mutex()
    private var tagSearchSign = 0L
    var tagSearching by mutableStateOf(false)
        private set
    var tagCandidates by mutableStateOf<List<SongModule.TagItem>>(emptyList())
        private set
    var tagCreating by mutableStateOf(false)
        private set

    fun updateTagInput(content: String) {
        tagInput = content

        viewModelScope.launch {
            val sign = Random.nextLong()
            val tagJob = launch {
                tagSearchMutex.withLock {
                    tagSearchSign = sign
                }
                tagSearching = true
                try {
                    delay(400)
                    val resp = api.songModule.tagSearch(SongModule.TagSearchReq(content))
                    if (resp.ok) {
                        val data = resp.ok()
                        tagSearchMutex.withLock {
                            if (tagSearchSign == sign) {
                                tagCandidates = data.result
                            }
                        }
                    } else {
                        global.alert(resp.err().msg)
                        return@launch
                    }
                } catch (_: CancellationException) {
                } catch (e: Throwable) {
                    Logger.e("publish", "Failed to search tag", e)
                    global.alert(e.message)
                } finally {
                    tagSearchMutex.withLock {
                        if (tagSearchSign == sign) {
                            tagSearching = false
                        }
                    }
                }
            }

            tagSearchMutex.withLock {
                tagSearchJob?.cancel()
                tagSearchJob = tagJob
            }
        }
    }

    fun clearTagInput() {
        tagInput = ""
        viewModelScope.launch {
            tagSearchMutex.withLock {
                tagSearchJob?.cancel()
                tagSearchJob = null
            }
            tagCandidates = emptyList()
            tagSearching = false
        }
    }

    fun addTag() {
        val label = tagInput.trim()
        if (label.isBlank()) {
            global.alert(Res.string.publish_tag_name_empty)
            return
        }
        if (tags.any { item -> item.name == label }) {
            global.alert(Res.string.publish_tag_already_exists)
            return
        }
        viewModelScope.launch {
            val candidate = tagCandidates.find { item -> item.name == label }
            if (candidate != null) {
                tags += candidate
                clearTagInput()
                scheduleDraftSave()
            } else {
                tagCreating = true
                try {
                    val resp = api.songModule.tagCreate(
                        SongModule.TagCreateReq(
                            name = label,
                            description = null
                        )
                    )
                    if (resp.ok) {
                        val item = SongModule.TagItem(resp.ok().id, label, null)
                        tags += item
                        clearTagInput()
                        scheduleDraftSave()
                    } else {
                        global.alert(resp.err().msg)
                    }
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    Logger.e("publish", "Failed to create tag", e)
                    global.alert(e.message)
                } finally {
                    tagCreating = false
                }
            }
        }
    }

    fun selectTag(item: SongModule.TagItem) {
        if (tags.any { it.name == item.name }) {
            global.alert(Res.string.publish_tag_already_exists)
            return
        }
        tags += item
        clearTagInput()
        scheduleDraftSave()
    }

    fun removeTag(index: Int) {
        tags = tags.toMutableList().also {
            it.removeAt(index)
        }.toList()
        scheduleDraftSave()
    }

    // endregion

    // region Derive work search (creationType == 2)

    private var deriveSearchJob: Job? = null
    private val deriveSearchMutex = Mutex()
    private var deriveSearchSign = 0L

    fun updateDeriveManualMode(manual: Boolean) {
        if (manual == deriveManualMode) return
        deriveManualMode = manual
        deriveSearchJob?.cancel()
        deriveSearching = false
        if (manual) {
            deriveId = ""
            selectedDeriveSong = null
            deriveCandidates = emptyList()
            deriveSearchAttempted = false
            deriveSearchQuery = ""
        } else {
            deriveTitle = ""
            deriveArtist = ""
            deriveLink = ""
            clearFieldError(PublishField.DERIVE_WORK)
            clearFieldError(PublishField.DERIVE_LINK)
        }
        scheduleDraftSave()
    }

    fun updateDeriveSearchQuery(query: String) {
        val single = query.singleLined()
        deriveSearchQuery = single
        val trimmed = single.trim()

        viewModelScope.launch {
            if (trimmed.isBlank()) {
                deriveSearchMutex.withLock {
                    deriveSearchJob?.cancel()
                    deriveSearchJob = null
                    deriveSearchSign = Random.nextLong()
                }
                deriveCandidates = emptyList()
                deriveSearching = false
                deriveSearchAttempted = false
                return@launch
            }

            val sign = Random.nextLong()
            val job = launch {
                deriveSearchMutex.withLock {
                    deriveSearchSign = sign
                }
                deriveSearching = true
                try {
                    delay(400)
                    val results = mutableListOf<SongModule.SearchSongItem>()
                    val seenIds = mutableSetOf<String>()

                    parseJmid(trimmed.uppercase())?.let { (prefix, number) ->
                        val displayId = "JM-$prefix-$number"
                        val detailResp = api.songModule.detail(displayId)
                        if (detailResp.ok) {
                            val d = detailResp.ok()
                            if (seenIds.add(d.displayId)) {
                                results += SongModule.SearchSongItem(
                                    id = d.id,
                                    displayId = d.displayId,
                                    title = d.title,
                                    subtitle = d.subtitle,
                                    description = d.description,
                                    artist = d.uploaderName,
                                    durationSeconds = d.durationSeconds,
                                    playCount = d.playCount,
                                    likeCount = d.likeCount,
                                    coverArtUrl = d.coverUrl,
                                    audioUrl = d.audioUrl,
                                    uploaderUid = d.uploaderUid,
                                    uploaderName = d.uploaderName,
                                    explicit = d.explicit,
                                    originalArtists = d.originInfos.mapNotNull { it.artist },
                                    originalTitles = d.originInfos.mapNotNull { it.title },
                                )
                            }
                        }
                    }

                    val resp = api.songModule.search(
                        SongModule.SearchReq(
                            q = trimmed,
                            limit = 8,
                            offset = 0,
                            filter = null,
                        )
                    )
                    if (resp.ok) {
                        resp.ok().hits.forEach { hit ->
                            if (seenIds.add(hit.displayId)) {
                                results += hit
                            }
                        }
                    } else if (results.isEmpty()) {
                        global.alert(resp.err().msg)
                    }

                    deriveSearchMutex.withLock {
                        if (deriveSearchSign == sign) {
                            deriveCandidates = results
                            deriveSearchAttempted = true
                        }
                    }
                } catch (_: CancellationException) {
                } catch (e: Throwable) {
                    Logger.e("publish", "Failed to search derive song", e)
                    global.alert(e.message)
                } finally {
                    deriveSearchMutex.withLock {
                        if (deriveSearchSign == sign) {
                            deriveSearching = false
                        }
                    }
                }
            }

            deriveSearchMutex.withLock {
                deriveSearchJob?.cancel()
                deriveSearchJob = job
            }
        }
    }

    fun selectDeriveSong(item: SongModule.SearchSongItem) {
        deriveId = item.displayId
        selectedDeriveSong = DeriveSongPreview(
            displayId = item.displayId,
            title = item.title,
            uploaderName = item.uploaderName,
            coverUrl = item.coverArtUrl,
            durationSeconds = item.durationSeconds,
        )
        deriveTitle = ""
        deriveArtist = ""
        deriveLink = ""
        deriveManualMode = false
        deriveSearchQuery = ""
        deriveCandidates = emptyList()
        deriveSearchAttempted = false
        clearFieldError(PublishField.DERIVE_WORK)
        clearFieldError(PublishField.DERIVE_LINK)
        if (originAutoFilledHint != null) {
            clearAutoFilledOrigin()
        }
        scheduleDraftSave()

        if (originWorkId == null && originWork == null &&
            originTitle.isBlank() && originArtist.isBlank() && originLink.isBlank()
        ) {
            prefillOriginFromDeriveSong(item.displayId, item.title)
        }
    }

    fun clearSelectedDeriveSong() {
        selectedDeriveSong = null
        deriveId = ""
        if (originAutoFilledHint != null) {
            clearAutoFilledOrigin()
        }
        originAutoFilledHint = null
        scheduleDraftSave()
    }

    private fun prefillOriginFromDeriveSong(displayId: String, deriveSongTitle: String) {
        viewModelScope.launch {
            try {
                val resp = api.songModule.detail(displayId)
                if (!resp.ok) return@launch
                val detail = resp.ok()
                val origin = detail.originInfos.find { it.originType == 0 } ?: return@launch
                val work = origin.originWork
                val fetchedTitle = origin.title?.trim().takeUnless { it.isNullOrEmpty() }
                    ?: work?.displayTitle
                if (fetchedTitle.isNullOrEmpty()) return@launch
                if (deriveId == displayId &&
                    originWorkId == null && originWork == null &&
                    originTitle.isBlank() && originArtist.isBlank() && originLink.isBlank()
                ) {
                    Snapshot.withMutableSnapshot {
                        manualOriginBackup = null
                        originId = origin.songDisplayId ?: ""
                        originWorkId = origin.originWorkId
                        originWork = work
                        originTitle = fetchedTitle
                        originArtist = origin.artist?.trim().takeUnless { it.isNullOrEmpty() }
                            ?: work?.artists?.joinToString(", ") { it.displayName }
                            ?: ""
                        originLink = origin.url?.trim().takeUnless { it.isNullOrEmpty() }
                            ?: work?.referenceUrl
                            ?: ""
                        originManualMode = work == null && origin.originWorkId == null
                        originAutoFilledHint = deriveSongTitle
                        clearFieldError(PublishField.ORIGIN_TITLE)
                        clearFieldError(PublishField.ORIGIN_LINK)
                    }
                    if (origin.originWorkId != null && work == null) {
                        hydrateOriginWork(origin.originWorkId)
                    }
                    scheduleDraftSave()
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.w("publish", "Failed to prefill origin from derive song $displayId", e)
            }
        }
    }

    private fun hydrateDeriveSong(displayId: String) {
        if (displayId.isBlank()) return
        viewModelScope.launch {
            try {
                val resp = api.songModule.detail(displayId)
                if (resp.ok && deriveId == displayId) {
                    val d = resp.ok()
                    selectedDeriveSong = DeriveSongPreview(
                        displayId = d.displayId,
                        title = d.title,
                        uploaderName = d.uploaderName,
                        coverUrl = d.coverUrl,
                        durationSeconds = d.durationSeconds,
                    )
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.w("publish", "Failed to hydrate derive song $displayId", e)
            }
        }
    }

    // endregion

    // region Staff search & management

    private var staffSearchJob: Job? = null
    private val staffSearchMutex = Mutex()
    private var staffSearchSign = 0L

    fun addStaff(prefillCurrentUser: Boolean = false) {
        staffSearchJob?.cancel()
        addStaffInternal = true
        addStaffSearchQuery = ""
        addStaffSearching = false
        addStaffCandidates = emptyList()
        addStaffSearchAttempted = false
        selectedStaffUser = null
        addStaffName = ""
        addStaffRole = ""
        addStaffDialogError = null
        if (prefillCurrentUser) {
            selectCurrentUserForStaff()
        }
        showAddStaffDialog = true
    }

    fun selectCurrentUserForStaff() {
        val me = global.userInfo ?: return
        addStaffInternal = true
        selectedStaffUser = UserModule.PublicUserProfile(
            uid = me.uid,
            username = me.name,
            avatarUrl = me.avatarUrl,
            bio = null,
            gender = null,
            isBanned = false,
            connectedAccounts = emptyList(),
        )
        addStaffSearchQuery = ""
        addStaffCandidates = emptyList()
        addStaffSearchAttempted = false
        addStaffDialogError = null
    }

    fun setAddStaffType(internal: Boolean) {
        addStaffInternal = internal
        addStaffDialogError = null
        if (!internal) {
            selectedStaffUser = null
            addStaffSearchQuery = ""
            addStaffCandidates = emptyList()
            addStaffSearchAttempted = false
        } else {
            addStaffName = ""
        }
    }

    fun updateAddStaffSearchQuery(query: String) {
        val single = query.singleLined()
        addStaffSearchQuery = single
        addStaffDialogError = null
        val trimmed = single.trim()

        viewModelScope.launch {
            if (trimmed.isBlank()) {
                staffSearchMutex.withLock {
                    staffSearchJob?.cancel()
                    staffSearchJob = null
                    staffSearchSign = Random.nextLong()
                }
                addStaffCandidates = emptyList()
                addStaffSearching = false
                addStaffSearchAttempted = false
                return@launch
            }

            val sign = Random.nextLong()
            val job = launch {
                staffSearchMutex.withLock {
                    staffSearchSign = sign
                }
                addStaffSearching = true
                try {
                    delay(350)
                    val results = mutableListOf<UserModule.PublicUserProfile>()
                    val seenUids = mutableSetOf<Long>()

                    trimmed.toLongOrNull()?.let { uid ->
                        val profileResp = api.userModule.profile(uid)
                        if (profileResp.ok) {
                            val profile = profileResp.ok()
                            if (seenUids.add(profile.uid)) {
                                results += profile
                            }
                        }
                    }

                    val resp = api.userModule.search(
                        UserModule.SearchReq(
                            q = trimmed,
                            page = 0,
                            size = 12,
                        )
                    )
                    if (resp.ok) {
                        resp.ok().hits.forEach { user ->
                            if (seenUids.add(user.uid)) {
                                results += user
                            }
                        }
                    }

                    staffSearchMutex.withLock {
                        if (staffSearchSign == sign) {
                            addStaffCandidates = results
                            addStaffSearchAttempted = true
                        }
                    }
                } catch (_: CancellationException) {
                } catch (e: Throwable) {
                    Logger.e("publish", "Failed to search user for staff", e)
                } finally {
                    staffSearchMutex.withLock {
                        if (staffSearchSign == sign) {
                            addStaffSearching = false
                        }
                    }
                }
            }

            staffSearchMutex.withLock {
                staffSearchJob?.cancel()
                staffSearchJob = job
            }
        }
    }

    fun selectStaffCandidate(user: UserModule.PublicUserProfile) {
        selectedStaffUser = user
        addStaffSearchQuery = ""
        addStaffCandidates = emptyList()
        addStaffSearchAttempted = false
        addStaffDialogError = null
    }

    fun clearSelectedStaffUser() {
        selectedStaffUser = null
        addStaffDialogError = null
    }

    fun cancelAddStaff() {
        staffSearchJob?.cancel()
        showAddStaffDialog = false
    }

    fun confirmAddStaff() {
        val role = addStaffRole.trim()
        if (role.isBlank()) return

        if (!addStaffInternal) {
            val externalName = addStaffName.trim()
            if (externalName.isBlank()) return
            staffs += CrewItem(role = role, uid = null, name = externalName, avatarUrl = null)
            showAddStaffDialog = false
            scheduleDraftSave()
            return
        }

        val picked = selectedStaffUser
        if (picked != null) {
            staffs += CrewItem(role = role, uid = picked.uid, name = picked.username, avatarUrl = picked.avatarUrl)
            showAddStaffDialog = false
            scheduleDraftSave()
            return
        }

        val rawUid = addStaffSearchQuery.trim()
        val uid = rawUid.toLongOrNull()
        if (uid == null) {
            addStaffDialogError = if (rawUid.isBlank()) {
                PublishFieldError.Resource(Res.string.publish_staff_select_user_required)
            } else {
                PublishFieldError.Resource(Res.string.publish_invalid_uid)
            }
            return
        }

        viewModelScope.launch {
            addStaffOperating = true
            addStaffDialogError = null
            try {
                val resp = api.userModule.profile(uid)
                if (resp.ok) {
                    val data = resp.ok()
                    staffs += CrewItem(role = role, uid = data.uid, name = data.username, avatarUrl = data.avatarUrl)
                    showAddStaffDialog = false
                    scheduleDraftSave()
                } else {
                    addStaffDialogError = PublishFieldError.Message(resp.err().msg)
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.e("publish", "Failed to get user info", e)
                addStaffDialogError = PublishFieldError.Resource(Res.string.publish_fetch_user_failed)
            } finally {
                addStaffOperating = false
            }
        }
    }

    fun removeStaff(index: Int) {
        staffs = staffs.toMutableList().also {
            it.removeAt(index)
        }
        scheduleDraftSave()
    }

    // endregion

    // region External links

    fun addLink(platform: String, link: String) {
        externalLinks += SongModule.ExternalLink(platform, link)
        scheduleDraftSave()
    }

    fun removeLink(index: Int) {
        externalLinks = externalLinks.toMutableList().also {
            it.removeAt(index)
        }
        scheduleDraftSave()
    }

    fun showAddExternalLinkDialog() {
        showAddExternalLinkDialog = true
    }

    fun closeAddExternalLinkDialog() {
        showAddExternalLinkDialog = false
    }

    // endregion

    // region Draft persistence

    private fun buildCurrentDraft(nowEpochMs: Long): PublishDraft {
        return PublishDraft(
            ownerUid = global.userInfo?.uid,
            savedAtEpochMs = nowEpochMs,
            jmidNumber = jmidNumber,
            title = title,
            subtitle = subtitle,
            description = description,
            lyrics = lyrics,
            tags = tags,
            creationType = creationType,
            originTitle = originTitle,
            originArtist = originArtist,
            originLink = originLink,
            originWorkId = originWorkId,
            extraOrigins = extraOrigins,
            deriveId = deriveId,
            deriveTitle = deriveTitle,
            deriveArtist = deriveArtist,
            deriveLink = deriveLink,
            staffs = staffs.map { DraftCrewItem(it.role, it.uid, it.name, it.avatarUrl) },
            externalLinks = externalLinks,
            explicit = explicit,
            audioTempId = audioTempId,
            audioFileName = audioFileName,
            audioDurationSecs = audioDurationSecs,
            audioUploadedAtEpochMs = audioUploadedAtEpochMs,
            coverTempId = coverTempId,
            coverFileName = coverFileName,
            coverUploadedAtEpochMs = coverUploadedAtEpochMs,
        )
    }

    private fun loadPendingDraft() {
        viewModelScope.launch {
            try {
                val raw = dataStore.get(PreferencesKeys.PUBLISH_DRAFT)
                if (!raw.isNullOrBlank()) {
                    val decoded = draftJson.decodeFromString<PublishDraft>(raw)
                    var currentUid = global.userInfo?.uid
                    // The profile can still be loading when the create page opens on a cold start.
                    // Waiting keeps a draft from being overwritten before its owner is known.
                    while (currentUid == null) {
                        delay(200)
                        currentUid = global.userInfo?.uid
                    }
                    if (decoded.ownerUid == currentUid && decoded.hasMeaningfulContent()) {
                        pendingDraft = decoded
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                Logger.w("publish", "Failed to read publish draft", e)
            } finally {
                draftLoaded = true
            }
        }
    }

    fun restorePendingDraft() {
        val draft = pendingDraft ?: return
        val nowMs = Clock.System.now().toEpochMilliseconds()

        val audioValidity = evaluateTempMediaState(draft.audioTempId, draft.audioUploadedAtEpochMs, nowMs)
        val coverValidity = evaluateTempMediaState(draft.coverTempId, draft.coverUploadedAtEpochMs, nowMs)

        Snapshot.withMutableSnapshot {
            pendingDraft = null
            lastDraftSavedAtEpochMs = draft.savedAtEpochMs
            title = draft.title
            subtitle = draft.subtitle
            description = draft.description
            lyrics = draft.lyrics
            tags = draft.tags
            creationType = draft.creationType
            originTitle = draft.originTitle
            originArtist = draft.originArtist
            originLink = draft.originLink
            originWorkId = draft.originWorkId
            originWork = null
            extraOrigins = draft.extraOrigins
            originAddingMore = false
            manualOriginBackup = null
            originManualMode = draft.originWorkId == null &&
                (draft.originTitle.isNotBlank() || draft.originArtist.isNotBlank() || draft.originLink.isNotBlank())
            originSearchQuery = ""
            originCandidates = emptyList()
            originSearchAttempted = false
            originExternalDialogVisible = false
            deriveId = draft.deriveId
            deriveTitle = draft.deriveTitle
            deriveArtist = draft.deriveArtist
            deriveLink = draft.deriveLink
            staffs = draft.staffs.map { CrewItem(it.role, it.uid, it.name, it.avatarUrl) }
            externalLinks = draft.externalLinks
            explicit = draft.explicit
            fieldErrors = emptyMap()

            when (audioValidity) {
                is TempMediaValidity.Valid -> {
                    audioTempId = draft.audioTempId
                    audioFileName = draft.audioFileName
                    audioDurationSecs = draft.audioDurationSecs
                    audioUploaded = true
                    audioUploadedAtEpochMs = draft.audioUploadedAtEpochMs
                    audioRestoredFromDraft = true
                    audioDraftExpired = false
                }
                TempMediaValidity.Expired -> {
                    audioTempId = null
                    audioFileName = draft.audioFileName
                    audioDurationSecs = 0
                    audioUploaded = false
                    audioUploadedAtEpochMs = null
                    audioRestoredFromDraft = false
                    audioDraftExpired = true
                }
                TempMediaValidity.None -> {
                    audioTempId = null
                    audioFileName = ""
                    audioDurationSecs = 0
                    audioUploaded = false
                    audioUploadedAtEpochMs = null
                    audioRestoredFromDraft = false
                    audioDraftExpired = false
                }
            }

            when (coverValidity) {
                is TempMediaValidity.Valid -> {
                    coverTempId = draft.coverTempId
                    coverFileName = draft.coverFileName
                    coverUploadedAtEpochMs = draft.coverUploadedAtEpochMs
                    coverRestoredFromDraft = true
                    coverDraftExpired = false
                }
                TempMediaValidity.Expired -> {
                    coverTempId = null
                    coverFileName = draft.coverFileName
                    coverUploadedAtEpochMs = null
                    coverRestoredFromDraft = false
                    coverDraftExpired = true
                }
                TempMediaValidity.None -> {
                    coverTempId = null
                    coverFileName = null
                    coverUploadedAtEpochMs = null
                    coverRestoredFromDraft = false
                    coverDraftExpired = false
                }
            }
        }

        if (!draft.jmidNumber.isNullOrBlank() && jmidPrefix != null) {
            updateJmidNumber(draft.jmidNumber, triggerSave = false)
        }
        if (draft.originWorkId != null) {
            hydrateOriginWork(draft.originWorkId)
        }
        if (draft.deriveId.isNotBlank()) {
            deriveManualMode = false
            hydrateDeriveSong(draft.deriveId)
        } else if (draft.deriveTitle.isNotBlank() || draft.deriveArtist.isNotBlank() || draft.deriveLink.isNotBlank()) {
            deriveManualMode = true
        }

        global.alert(Res.string.publish_draft_restored)
    }

    fun discardPendingDraft() {
        pendingDraft = null
        lastDraftSavedAtEpochMs = null
        viewModelScope.launch {
            withContext(NonCancellable) {
                dataStore.delete(PreferencesKeys.PUBLISH_DRAFT)
            }
        }
    }

    fun resetCreateForm() {
        stopAudioPreview()
        draftSaveJob?.cancel()
        pendingDraft = null
        lastDraftSavedAtEpochMs = null
        clearInput()
        viewModelScope.launch {
            withContext(NonCancellable) {
                dataStore.delete(PreferencesKeys.PUBLISH_DRAFT)
            }
        }
        loadNextJmid()
    }

    /** @since 261130 */
    fun requestResetForm() {
        if (type != Type.CREATE) return
        showResetConfirm = true
    }

    /** @since 261130 */
    fun confirmResetForm() {
        showResetConfirm = false
        resetCreateForm()
    }

    /** @since 261130 */
    fun cancelResetForm() {
        showResetConfirm = false
    }

    private fun scheduleDraftSave() {
        if (type != Type.CREATE || initializeStatus != InitializeStatus.LOADED || !draftLoaded) return
        // Keep asking until the user chooses Restore or Discard; never overwrite a draft they have not seen yet.
        if (pendingDraft != null) return
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(800)
            persistDraftNow()
        }
    }

    private fun flushPendingDraftSave() {
        if (type != Type.CREATE || initializeStatus != InitializeStatus.LOADED || !draftLoaded) return
        if (pendingDraft != null) return
        if (draftSaveJob?.isActive != true) return
        draftSaveJob?.cancel()
        viewModelScope.launch {
            withContext(NonCancellable) {
                persistDraftNow()
            }
        }
    }

    private suspend fun persistDraftNow() {
        if (pendingDraft != null) return
        val now = Clock.System.now().toEpochMilliseconds()
        val draft = buildCurrentDraft(now)
        if (draft.hasMeaningfulContent()) {
            val encoded = draftJson.encodeToString(draft)
            dataStore.set(PreferencesKeys.PUBLISH_DRAFT, encoded)
            lastDraftSavedAtEpochMs = now
        } else {
            dataStore.delete(PreferencesKeys.PUBLISH_DRAFT)
            lastDraftSavedAtEpochMs = null
        }
    }

    // endregion

    // region Submit & server error mapping

    fun publish() = viewModelScope.launch {
        if (type == Type.CREATE) {
            val nowMs = Clock.System.now().toEpochMilliseconds()
            if (audioTempId != null && evaluateTempMediaState(audioTempId, audioUploadedAtEpochMs, nowMs) is TempMediaValidity.Expired) {
                audioTempId = null
                audioUploaded = false
                audioRestoredFromDraft = false
                audioDraftExpired = true
            }
            if (coverTempId != null && evaluateTempMediaState(coverTempId, coverUploadedAtEpochMs, nowMs) is TempMediaValidity.Expired) {
                coverTempId = null
                coverRestoredFromDraft = false
                coverDraftExpired = true
            }
        }

        val validationErrors = validatePublishForm(
            PublishValidationInput(
                isCreate = type == Type.CREATE,
                audioUploading = audioUploading,
                audioTempId = audioTempId,
                audioDraftExpired = audioDraftExpired,
                coverUploading = coverImageUploading,
                coverTempId = coverTempId,
                coverDraftExpired = coverDraftExpired,
                jmidPrefix = jmidPrefix,
                jmidNumber = jmidNumber,
                jmidValid = jmidValid,
                jmidSupportText = jmidSupportText,
                title = title,
                subtitle = subtitle,
                description = description,
                creationType = creationType,
                originId = originId,
                originTitle = originTitle,
                originLink = originLink,
                originWorkId = originWorkId,
                deriveId = deriveId,
                deriveTitle = deriveTitle,
                deriveLink = deriveLink,
                explicit = explicit,
            )
        )

        if (validationErrors.isNotEmpty()) {
            fieldErrors = validationErrors
            PublishField.entries.firstOrNull { it in validationErrors }?.let { firstError ->
                _scrollToField.tryEmit(firstError)
            }
            global.alert(Res.string.publish_validation_summary, validationErrors.size)
            return@launch
        }

        fieldErrors = emptyMap()

        try {
            isOperating = true

            val originInfo = if (creationType > 0) SongModule.CreationTypeInfo(
                songDisplayId = originId.takeIf { it.isNotBlank() },
                title = originTitle.takeIf { it.isNotBlank() },
                url = originLink.takeIf { it.isNotBlank() },
                artist = originArtist.takeIf { it.isNotBlank() },
                originType = 0,
                originWorkId = originWorkId,
            ) else null
            val originInfos = if (creationType > 0) {
                mergeOriginInfosForRequest(originInfo, extraOrigins).takeIf { it.isNotEmpty() }
            } else {
                null
            }

            val creationInfo = PublishModule.PublishReq.CreationInfo(
                creationType = creationType,
                originInfo = originInfo,
                originInfos = originInfos,
                derivativeInfo = if (creationType > 1) SongModule.CreationTypeInfo(
                    songDisplayId = deriveId.takeIf { it.isNotBlank() },
                    title = deriveTitle.takeIf { it.isNotBlank() },
                    url = deriveLink.takeIf { it.isNotBlank() },
                    artist = deriveArtist.takeIf { it.isNotBlank() },
                    originType = 1
                ) else null
            )

            val crew = staffs.map {
                PublishModule.PublishReq.ProductionItem(
                    role = it.role,
                    uid = it.uid,
                    name = it.name
                )
            }

            val submittedLyrics = lyrics.trim()
            val tagIds = tags.map { it.id }

            if (type == Type.CREATE) {
                val resp = api.publishModule.publish(
                    PublishModule.PublishReq(
                        songTempId = audioTempId!!,
                        coverTempId = coverTempId!!,
                        title = title,
                        subtitle = subtitle,
                        description = description,
                        lyrics = submittedLyrics,
                        tagIds = tagIds,
                        creationInfo = creationInfo,
                        productionCrew = crew,
                        externalLinks = externalLinks,
                        explicit = explicit,
                        jmid = "JM-${jmidPrefix!!}-${jmidNumber!!}",
                        comment = null,
                    )
                )
                if (resp.ok) {
                    val data = resp.ok()
                    draftSaveJob?.cancel()
                    dataStore.delete(PreferencesKeys.PUBLISH_DRAFT)
                    lastDraftSavedAtEpochMs = null
                    stopAudioPreview()
                    publishedSongId = data.songDisplayId
                    showSuccessDialog = true
                    clearInput()
                } else {
                    handleServerSubmitError(resp.err().code, resp.err().msg)
                }
            } else if (type == Type.EDIT) {
                val resp = api.publishModule.modify(
                    PublishModule.ModifyReq(
                        songId = songId!!,
                        songTempId = audioTempId,
                        coverTempId = coverTempId,
                        title = title,
                        subtitle = subtitle,
                        description = description,
                        lyrics = submittedLyrics,
                        tagIds = tagIds,
                        creationInfo = creationInfo,
                        productionCrew = crew,
                        externalLinks = externalLinks,
                        explicit = explicit!!,
                        comment = comment.takeIf { it.isNotBlank() }
                    )
                )
                if (resp.ok) {
                    stopAudioPreview()
                    showSuccessDialog = true
                    clearInput()
                } else {
                    handleServerSubmitError(resp.err().code, resp.err().msg)
                }
            } else {
                val resp = api.publishModule.reviewModify(
                    PublishModule.ReviewModifyReq(
                        reviewId = reviewId!!,
                        songTempId = audioTempId,
                        coverTempId = coverTempId,
                        title = title,
                        subtitle = subtitle,
                        description = description,
                        lyrics = submittedLyrics,
                        tagIds = tagIds,
                        creationInfo = creationInfo,
                        productionCrew = crew,
                        externalLinks = externalLinks,
                        explicit = explicit!!,
                        comment = comment.takeIf { it.isNotBlank() },
                    )
                )
                if (resp.ok) {
                    stopAudioPreview()
                    showSuccessDialog = true
                    clearInput()
                } else {
                    handleServerSubmitError(resp.err().code, resp.err().msg)
                }
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Logger.e("creation", "Failed to publish song", e)
            global.alert(e.message)
        } finally {
            isOperating = false
        }
    }

    private fun handleServerSubmitError(code: String, message: String) {
        when (code) {
            "invalid_song_temp_id" -> {
                audioTempId = null
                audioUploaded = false
                audioRestoredFromDraft = false
                audioDraftExpired = true
                fieldErrors = fieldErrors + (PublishField.AUDIO to PublishFieldError.Resource(Res.string.publish_draft_audio_expired))
                _scrollToField.tryEmit(PublishField.AUDIO)
            }
            "invalid_cover_temp_id" -> {
                coverTempId = null
                coverRestoredFromDraft = false
                coverDraftExpired = true
                fieldErrors = fieldErrors + (PublishField.COVER to PublishFieldError.Resource(Res.string.publish_draft_cover_expired))
                _scrollToField.tryEmit(PublishField.COVER)
            }
            "jmid_already_used", "invalid_jmid", "jmid_prefix_mismatch" -> {
                fieldErrors = fieldErrors + (PublishField.JMID to PublishFieldError.Message(message))
                _scrollToField.tryEmit(PublishField.JMID)
            }
            "song_not_found" -> {
                fieldErrors = fieldErrors + (PublishField.DERIVE_WORK to PublishFieldError.Message(message))
                _scrollToField.tryEmit(PublishField.DERIVE_WORK)
            }
        }
        global.alert(message)
    }

    fun closeDialog() {
        showSuccessDialog = false
        _navigationRequests.tryEmit(NavigationRequest.Back)
    }

    // endregion

    // region JMID management (unchanged core flow)

    fun showJmidDialog() {
        showInitJmidDialog = true
    }

    private var checkJmidPrefixJob: Job? = null
    private val checkJmidPrefixMutex = Mutex()

    fun updateInitJmidInput(input: String) {
        initJmidValid = null
        initJmidSupportText = null
        val mappedInput = input.singleLined().uppercase()
        initJmidInput = mappedInput

        if (Regex("[A-Z]{3,4}").matches(mappedInput)) {
            viewModelScope.launch {
                checkJmidPrefixMutex.withLock {
                    try {
                        checkJmidPrefixJob?.cancelAndJoin()
                    } catch (_: CancellationException) {}
                    checkJmidPrefixJob = launch {
                        try {
                            delay(500.milliseconds)
                            try {
                                val resp = api.publishModule.jmidCheckPrefix(PublishModule.JmidCheckPReq(mappedInput))
                                if (mappedInput == initJmidInput) {
                                    if (resp.ok) {
                                        if (resp.ok().result) {
                                            initJmidValid = true
                                            initJmidSupportText = null
                                        } else {
                                            initJmidValid = false
                                            initJmidSupportText = getString(Res.string.publish_init_jmid_prefix_used)
                                        }
                                    } else {
                                        initJmidValid = false
                                        initJmidSupportText = resp.err().msg
                                    }
                                }
                            } catch (e: Throwable) {
                                if (e is CancellationException) throw e
                                Logger.e("publish", "Failed to check jmid", e)
                                initJmidValid = false
                                initJmidSupportText = e.message
                            }
                        } catch (_: CancellationException) {
                            Logger.i("publish", "Jmid prefix check canceled")
                        }
                    }
                }
            }
        } else {
            viewModelScope.launch {
                initJmidSupportText = getString(Res.string.publish_init_jmid_invalid_format)
            }
            initJmidValid = false
        }
    }

    fun confirmInitJmid() {
        jmidPrefix = initJmidInput
        showInitJmidDialog = false
        clearFieldError(PublishField.JMID)

        initJmidInput = ""
        initJmidValid = null
        initJmidSupportText = null
        scheduleDraftSave()
    }

    fun cancelInitJmid() {
        showInitJmidDialog = false
    }

    private var checkJmidJob: Job? = null
    private val checkJmidMutex = Mutex()

    fun updateJmidNumber(number: String, triggerSave: Boolean = true) {
        jmidValid = null
        jmidSupportText = null
        val mappedInput = number.singleLined()
        jmidNumber = mappedInput
        clearFieldError(PublishField.JMID)
        if (triggerSave) {
            scheduleDraftSave()
        }
        val prefix = jmidPrefix ?: run {
            jmidValid = false
            viewModelScope.launch {
                jmidSupportText = getString(Res.string.artwork_jmid_prefix_not_set)
            }
            return
        }

        val jmidFull = "JM-$prefix-$mappedInput"

        if (Regex("\\d{3}").matches(mappedInput)) {
            viewModelScope.launch {
                checkJmidMutex.withLock {
                    try {
                        checkJmidJob?.cancelAndJoin()
                    } catch (_: CancellationException) {}

                    checkJmidJob = launch {
                        try {
                            delay(500.milliseconds)
                            try {
                                val resp = api.publishModule.jmidCheck(PublishModule.JmidCheckReq(jmidFull))
                                if (jmidNumber == mappedInput) {
                                    if (resp.ok) {
                                        if (resp.ok().result) {
                                            jmidValid = true
                                            jmidSupportText = null
                                        } else {
                                            jmidValid = false
                                            jmidSupportText = getString(Res.string.artwork_jmid_already_used)
                                        }
                                    } else {
                                        jmidValid = false
                                        jmidSupportText = resp.err().msg
                                    }
                                }
                            } catch (e: Throwable) {
                                if (e is CancellationException) throw e
                                Logger.e("publish", "Failed to check jmid", e)
                                jmidValid = false
                                jmidSupportText = e.message
                            }
                        } catch (_: CancellationException) {
                            Logger.i("publish", "Jmid check canceled")
                        }
                    }
                }
            }
        } else {
            jmidValid = false
            viewModelScope.launch {
                jmidSupportText = getString(Res.string.publish_jmid_number_format)
            }
        }
    }

    // endregion
}
