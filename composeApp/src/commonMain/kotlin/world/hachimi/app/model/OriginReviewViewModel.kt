package world.hachimi.app.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.origin_gov_already_merged
import hachimiworld.composeapp.generated.resources.origin_gov_failed
import hachimiworld.composeapp.generated.resources.origin_gov_link_choose_work
import hachimiworld.composeapp.generated.resources.origin_gov_link_conflict
import hachimiworld.composeapp.generated.resources.origin_gov_link_conflict_artist
import hachimiworld.composeapp.generated.resources.origin_gov_linked
import hachimiworld.composeapp.generated.resources.origin_gov_merged
import hachimiworld.composeapp.generated.resources.origin_gov_provider_unavailable
import hachimiworld.composeapp.generated.resources.origin_gov_saved
import hachimiworld.composeapp.generated.resources.origin_gov_verified
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.core.annotation.KoinViewModel
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.WebResult
import world.hachimi.app.api.err
import world.hachimi.app.api.module.OriginModule
import world.hachimi.app.api.ok
import world.hachimi.app.logging.Logger

/**
 * What the review page shows of one origin entry, the same for works and artists.
 *
 * @since 261204
 */
data class OriginReviewEntry(
    val kind: OriginReviewKind,
    val id: Long,
    val title: String,
    val canonicalTitle: String,
    val status: Int,
    val songCount: Long,
    val createdVia: String?,
    val defaultLocale: String?,
    val releaseYear: Int?,
    val referenceUrl: String?,
    val aliases: List<String>,
    val work: OriginModule.WorkBrief?,
    val artist: OriginModule.ArtistBrief?,
) {
    companion object {
        fun of(detail: OriginModule.WorkDetail) = OriginReviewEntry(
            kind = OriginReviewKind.WORK,
            id = detail.work.id,
            title = detail.work.displayTitle,
            canonicalTitle = detail.work.canonicalTitle,
            status = detail.work.status,
            songCount = detail.work.songCount,
            createdVia = detail.createdVia,
            defaultLocale = detail.defaultLocale,
            releaseYear = detail.work.releaseYear,
            referenceUrl = detail.work.referenceUrl,
            aliases = aliasesOf(detail.work.displayTitle, detail.names),
            work = detail.work,
            artist = null,
        )

        fun of(detail: OriginModule.ArtistDetail) = OriginReviewEntry(
            kind = OriginReviewKind.ARTIST,
            id = detail.artist.id,
            title = detail.artist.displayName,
            canonicalTitle = detail.artist.canonicalName,
            status = detail.artist.status,
            songCount = detail.artist.songCount,
            createdVia = detail.createdVia,
            defaultLocale = detail.defaultLocale,
            releaseYear = null,
            referenceUrl = null,
            aliases = aliasesOf(detail.artist.displayName, detail.names),
            work = null,
            artist = detail.artist,
        )

        private fun aliasesOf(shown: String, names: List<OriginModule.NameItem>) =
            names.map { it.name }.filter { it != shown }.distinct()
    }
}

/**
 * An external entry offered in the link dialog, a work or an artist.
 *
 * @since 261207
 */
data class OriginExternalOption(
    val provider: String,
    val externalId: String,
    val title: String,
    val subtitle: String?,
    /** The provider's note telling same-named entries apart. */
    val note: String?,
    val trailing: String?,
    /** The local entry that already has it. */
    val localId: Long?,
) {
    companion object {
        fun of(candidate: OriginModule.ExternalCandidate) = OriginExternalOption(
            provider = candidate.provider,
            externalId = candidate.externalId,
            title = candidate.title,
            subtitle = candidate.artistNames.joinToString(", ").ifEmpty { null },
            note = candidate.disambiguation,
            trailing = candidate.releaseYear?.toString(),
            localId = candidate.localWorkId,
        )

        fun of(choice: OriginModule.ExternalWorkChoice) = OriginExternalOption(
            provider = choice.provider,
            externalId = choice.externalId,
            title = choice.title,
            subtitle = choice.artistNames.joinToString(", ").ifEmpty { null },
            note = choice.disambiguation,
            trailing = null,
            localId = choice.localWorkId,
        )

        fun of(candidate: OriginModule.ExternalArtistCandidate) = OriginExternalOption(
            provider = candidate.provider,
            externalId = candidate.externalId,
            title = candidate.name,
            subtitle = listOfNotNull(candidate.artistType, candidate.country).joinToString(" · ").ifEmpty { null },
            note = candidate.disambiguation,
            trailing = null,
            localId = candidate.localArtistId,
        )
    }
}

/**
 * What linking an external entry would bring, shown before the link: a work's or an artist's preview.
 *
 * @since 261208
 */
data class OriginExternalPreview(
    val title: String,
    val names: List<String>,
    val releaseYear: Int?,
    /** The local entry that already has one of its external IDs. */
    val localId: Long?,
    val details: OriginModule.ExternalEntryPreview,
) {
    companion object {
        fun of(preview: OriginModule.ExternalWorkPreview) = OriginExternalPreview(
            title = preview.title,
            names = otherNames(preview.title, preview.names),
            releaseYear = preview.releaseYear,
            localId = preview.localWorkId,
            details = preview.details,
        )

        fun of(preview: OriginModule.ExternalArtistPreview) = OriginExternalPreview(
            title = preview.name,
            names = otherNames(preview.name, preview.names),
            releaseYear = null,
            localId = preview.localArtistId,
            details = preview.details,
        )

        private fun otherNames(title: String, names: List<OriginModule.ExternalNamePreview>) =
            names.map { it.name }.filter { it != title }.distinct()
    }
}

/**
 * A site entry offered as a merge target.
 *
 * @since 261204
 */
data class OriginMergeCandidate(
    val id: Long,
    val title: String,
    val subtitle: String?,
    val songCount: Long,
    val verified: Boolean,
)

/**
 * A contributor's page for one unverified origin work or artist: verify it, edit it, link an external
 * entry to it, or merge it into another entry.
 *
 * @since 261204
 */
@KoinViewModel
class OriginReviewViewModel(
    private val api: ApiClient,
    private val global: GlobalStore,
) : ViewModel(CoroutineScope(Dispatchers.Default)) {
    private var kind: OriginReviewKind? = null
    private var id: Long? = null

    var entry by mutableStateOf<OriginReviewEntry?>(null)
        private set
    var initializeStatus by mutableStateOf(InitializeStatus.INIT)
        private set
    /** An action is running; the page disables the others. */
    var working by mutableStateOf(false)
        private set
    /** The entry was merged away; the page goes back. */
    var finished by mutableStateOf(false)
        private set
    /**
     * Why the last action or search failed. Shown inside the open dialog, since a toast would sit
     * under the dialog's scrim.
     */
    var actionError by mutableStateOf<String?>(null)
        private set

    var externalProviders by mutableStateOf<List<String>>(emptyList())
        private set
    var externalProvider by mutableStateOf<String?>(null)
        private set
    var externalQuery by mutableStateOf("")
        private set
    var externalCandidates by mutableStateOf<List<OriginExternalOption>>(emptyList())
        private set
    var externalSearching by mutableStateOf(false)
        private set
    var externalSearched by mutableStateOf(false)
        private set
    private var externalJob: Job? = null

    /** A work's artists as the edit dialog has them, in order. Saved only when they differ from the work's. */
    var editArtists by mutableStateOf<List<OriginModule.ArtistBrief>>(emptyList())
        private set
    var artistQuery by mutableStateOf("")
        private set
    var artistCandidates by mutableStateOf<List<OriginModule.ArtistBrief>>(emptyList())
        private set
    var artistSearching by mutableStateOf(false)
        private set
    var artistSearched by mutableStateOf(false)
        private set
    private var artistJob: Job? = null

    /** The external entry the link dialog shows the details of before linking it. */
    var previewing by mutableStateOf<OriginExternalOption?>(null)
        private set
    var preview by mutableStateOf<OriginExternalPreview?>(null)
        private set
    var previewLoading by mutableStateOf(false)
        private set
    private var previewJob: Job? = null

    var mergeQuery by mutableStateOf("")
        private set
    var mergeCandidates by mutableStateOf<List<OriginMergeCandidate>>(emptyList())
        private set
    var mergeSearching by mutableStateOf(false)
        private set
    var mergeSearched by mutableStateOf(false)
        private set
    private var mergeJob: Job? = null

    fun mounted(kind: OriginReviewKind, id: Long) {
        if (this.kind == kind && this.id == id) return
        this.kind = kind
        this.id = id
        load()
    }

    fun retry() = load()

    /** Called when a dialog opens or closes, so an old error does not show in the next one. */
    fun clearActionError() {
        actionError = null
    }

    private fun load() {
        val kind = kind ?: return
        val id = id ?: return
        viewModelScope.launch {
            if (entry == null) initializeStatus = InitializeStatus.INIT
            try {
                entry = when (kind) {
                    OriginReviewKind.WORK -> api.originModule.workDetail(id).orThrow().let(OriginReviewEntry::of)
                    OriginReviewKind.ARTIST -> api.originModule.artistDetail(id).orThrow().let(OriginReviewEntry::of)
                }
                initializeStatus = InitializeStatus.LOADED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e(TAG, "Failed to load origin entry", e)
                initializeStatus = InitializeStatus.FAILED
            }
        }
    }

    fun verify(onDone: () -> Unit) = act(onDone) { current ->
        val updated = when (current.kind) {
            OriginReviewKind.WORK -> api.originModule.verifyWork(current.id).handle()?.let(OriginReviewEntry::of)
            OriginReviewKind.ARTIST -> api.originModule.verifyArtist(current.id).handle()?.let(OriginReviewEntry::of)
        } ?: return@act
        entry = updated
        global.alert(Res.string.origin_gov_verified)
        onDone()
    }

    /**
     * For an artist only [title] is used. A blank [referenceUrl] clears it. A work's artists are
     * [editArtists], sent only when they changed.
     */
    fun save(title: String, releaseYear: Int?, referenceUrl: String?, onDone: () -> Unit) = act(onDone) { current ->
        val updated = when (current.kind) {
            OriginReviewKind.WORK -> {
                val artistIds = editArtists.map { it.id }
                api.originModule.updateWork(
                    OriginModule.WorkUpdateReq(
                        id = current.id,
                        canonicalTitle = title.trim(),
                        defaultLocale = current.defaultLocale,
                        releaseYear = releaseYear,
                        referenceUrl = referenceUrl?.trim()?.ifEmpty { null },
                        artistIds = artistIds.takeIf { it != current.work?.artists.orEmpty().map { a -> a.id } },
                    )
                ).handle()?.let(OriginReviewEntry::of)
            }
            OriginReviewKind.ARTIST -> api.originModule.updateArtist(
                OriginModule.ArtistUpdateReq(
                    id = current.id,
                    canonicalName = title.trim(),
                    defaultLocale = current.defaultLocale,
                )
            ).handle()?.let(OriginReviewEntry::of)
        } ?: return@act
        entry = updated
        global.alert(Res.string.origin_gov_saved)
        onDone()
    }

    // region Work artists

    /** Starts the edit dialog's artist list from the work's. */
    fun startEdit() {
        editArtists = entry?.work?.artists.orEmpty()
        artistJob?.cancel()
        artistQuery = ""
        artistCandidates = emptyList()
        artistSearching = false
        artistSearched = false
    }

    fun addEditArtist(artist: OriginModule.ArtistBrief) {
        if (editArtists.none { it.id == artist.id }) editArtists = editArtists + artist
    }

    fun removeEditArtist(id: Long) {
        editArtists = editArtists.filter { it.id != id }
    }

    /** Moves the artist one place up; the first is the one shown with the work. */
    fun moveEditArtistUp(id: Long) {
        val index = editArtists.indexOfFirst { it.id == id }
        if (index <= 0) return
        editArtists = editArtists.toMutableList().apply { add(index - 1, removeAt(index)) }
    }

    fun updateArtistQuery(value: String) {
        artistQuery = value
        artistJob?.cancel()
        val query = value.trim()
        if (query.isEmpty()) {
            artistSearching = false
            artistCandidates = emptyList()
            artistSearched = false
            return
        }
        artistSearching = true
        artistJob = viewModelScope.launch {
            try {
                delay(SEARCH_DEBOUNCE_MS)
                actionError = null
                artistCandidates = api.originModule.searchArtists(query, limit = 20).handle()?.items.orEmpty()
                artistSearched = true
                artistSearching = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e(TAG, "Failed to search artists", e)
                artistSearching = false
            }
        }
    }

    // endregion

    // region External entries

    /** Opens the external search with the entry's name, and a work's artists where the provider uses them. */
    fun startExternalSearch() {
        val current = entry ?: return
        if (externalProviders.isEmpty()) loadProviders()
        closePreview()
        externalCandidates = emptyList()
        externalSearched = false
        updateExternalQuery(externalPrefill(current, externalProvider))
    }

    fun selectExternalProvider(provider: String) {
        if (provider == externalProvider) return
        switchExternalProvider(provider)
        // Drop the other provider's results so they cannot be picked while the new ones load.
        externalCandidates = emptyList()
        externalSearched = false
        searchExternal()
    }

    /** Sets the provider, and swaps in its prefill if the query is still the previous provider's. */
    private fun switchExternalProvider(provider: String?) {
        val current = entry
        if (current != null && externalQuery == externalPrefill(current, externalProvider)) {
            externalQuery = externalPrefill(current, provider)
        }
        externalProvider = provider
    }

    /**
     * MusicBrainz matches each word against the title or the artist credit, so the artists
     * narrow a common title down. VocaDB searches song names only, where they would match nothing.
     */
    private fun externalPrefill(current: OriginReviewEntry, provider: String?): String {
        val title = current.canonicalTitle.ifBlank { current.title }
        if (current.kind == OriginReviewKind.ARTIST || provider != PROVIDER_MUSICBRAINZ) return title
        val artists = current.work?.artists.orEmpty().joinToString(" ") { it.canonicalName.ifBlank { it.displayName } }
        return listOf(title, artists).filter { it.isNotBlank() }.joinToString(" ")
    }

    fun updateExternalQuery(value: String) {
        externalQuery = value
        searchExternal()
    }

    private fun loadProviders() {
        viewModelScope.launch {
            try {
                val providers = api.originModule.externalProviders().handle()?.providers ?: return@launch
                externalProviders = providers
                if (externalProvider == null) {
                    switchExternalProvider(providers.firstOrNull())
                    searchExternal()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e(TAG, "Failed to load external providers", e)
            }
        }
    }

    private fun searchExternal() {
        externalJob?.cancel()
        val provider = externalProvider
        val query = externalQuery.trim()
        if (provider == null || query.isEmpty()) {
            externalSearching = false
            return
        }
        val kind = entry?.kind ?: return
        externalSearching = true
        externalJob = viewModelScope.launch {
            try {
                delay(SEARCH_DEBOUNCE_MS)
                actionError = null
                externalCandidates = when (kind) {
                    OriginReviewKind.WORK -> api.originModule.searchExternal(provider, query, 10)
                        .handle()?.items.orEmpty().map(OriginExternalOption::of)
                    OriginReviewKind.ARTIST -> api.originModule.searchExternalArtists(provider, query, 10)
                        .handle()?.items.orEmpty().map(OriginExternalOption::of)
                }
                externalSearched = true
                externalSearching = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e(TAG, "Failed to search external entries", e)
                externalSearching = false
            }
        }
    }

    /** Shows what linking [option] would bring. A recording of several works lists them instead. */
    fun openPreview(option: OriginExternalOption) {
        val kind = entry?.kind ?: return
        previewJob?.cancel()
        previewing = option
        preview = null
        previewLoading = true
        actionError = null
        previewJob = viewModelScope.launch {
            try {
                when (kind) {
                    OriginReviewKind.WORK -> when (
                        val result = api.originModule.previewExternal(option.provider, option.externalId).handle()
                    ) {
                        null -> Unit
                        is OriginModule.ExternalWorkPreviewResult.Preview -> preview = OriginExternalPreview.of(result.preview)
                        is OriginModule.ExternalWorkPreviewResult.ChooseWorks -> {
                            // A recording of several works: list them in place of the results, and preview the one picked.
                            externalCandidates = result.choices.map(OriginExternalOption::of)
                            previewing = null
                            actionError = getString(Res.string.origin_gov_link_choose_work)
                        }
                    }
                    OriginReviewKind.ARTIST -> api.originModule.previewExternalArtist(option.provider, option.externalId)
                        .handle()?.let { preview = OriginExternalPreview.of(it) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e(TAG, "Failed to preview external entry", e)
                actionError = getString(Res.string.origin_gov_failed, e.message.orEmpty())
            } finally {
                previewLoading = false
            }
        }
    }

    /** Back from the details to the results. */
    fun closePreview() {
        previewJob?.cancel()
        previewing = null
        preview = null
        previewLoading = false
        actionError = null
    }

    fun link(option: OriginExternalOption, onDone: () -> Unit) = act(onDone) { current ->
        val updated = when (current.kind) {
            OriginReviewKind.WORK -> {
                val result = api.originModule.linkExternal(current.id, option.provider, option.externalId)
                    .handle() ?: return@act
                when (result) {
                    is OriginModule.WorkImportResult.Imported -> OriginReviewEntry.of(result.work)
                    is OriginModule.WorkImportResult.ChooseWorks -> {
                        // A recording of several works: list them in place of the results, and link the one picked.
                        externalCandidates = result.choices.map(OriginExternalOption::of)
                        previewing = null
                        preview = null
                        actionError = getString(Res.string.origin_gov_link_choose_work)
                        return@act
                    }
                }
            }
            OriginReviewKind.ARTIST -> api.originModule.linkExternalArtist(current.id, option.provider, option.externalId)
                .handle()?.let(OriginReviewEntry::of) ?: return@act
        }
        entry = updated
        global.alert(Res.string.origin_gov_linked)
        onDone()
    }

    // endregion

    // region Merge

    /** Opens the merge search with the entry's name. */
    fun startMergeSearch() {
        val current = entry ?: return
        mergeCandidates = emptyList()
        mergeSearched = false
        updateMergeQuery(current.title)
    }

    fun updateMergeQuery(value: String) {
        mergeQuery = value
        mergeJob?.cancel()
        val current = entry ?: return
        val query = value.trim()
        if (query.isEmpty()) {
            mergeSearching = false
            return
        }
        mergeSearching = true
        mergeJob = viewModelScope.launch {
            try {
                delay(SEARCH_DEBOUNCE_MS)
                actionError = null
                mergeCandidates = when (current.kind) {
                    OriginReviewKind.WORK -> api.originModule.searchWorks(query, limit = 20).handle()?.items.orEmpty().map {
                        OriginMergeCandidate(
                            id = it.id,
                            title = it.displayTitle,
                            subtitle = it.artists.joinToString(" / ") { a -> a.displayName }.ifEmpty { null },
                            songCount = it.songCount,
                            verified = it.status == OriginModule.STATUS_VERIFIED,
                        )
                    }
                    OriginReviewKind.ARTIST -> api.originModule.searchArtists(query, limit = 20).handle()?.items.orEmpty().map {
                        OriginMergeCandidate(
                            id = it.id,
                            title = it.displayName,
                            subtitle = it.canonicalName.takeIf { name -> name != it.displayName },
                            songCount = it.songCount,
                            verified = it.status == OriginModule.STATUS_VERIFIED,
                        )
                    }
                }.filter { it.id != current.id }
                mergeSearched = true
                mergeSearching = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e(TAG, "Failed to search merge targets", e)
                mergeSearching = false
            }
        }
    }

    fun merge(target: OriginMergeCandidate, onDone: () -> Unit) = act(onDone) { current ->
        val merged: Any? = when (current.kind) {
            OriginReviewKind.WORK -> api.originModule.mergeWorks(current.id, target.id).handle()
            OriginReviewKind.ARTIST -> api.originModule.mergeArtists(current.id, target.id).handle()
        }
        if (merged == null) return@act
        global.alert(Res.string.origin_gov_merged)
        onDone()
        finished = true
    }

    // endregion

    /** Runs one action at a time; [onDone] is for the caller's dialog and runs only on success. */
    private fun act(onDone: () -> Unit, block: suspend (OriginReviewEntry) -> Unit) {
        val current = entry ?: return
        if (working) return
        working = true
        actionError = null
        viewModelScope.launch {
            try {
                block(current)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.e(TAG, "Origin action failed", e)
                actionError = getString(Res.string.origin_gov_failed, e.message.orEmpty())
            } finally {
                working = false
            }
        }
    }

    /** The data, or null after putting what went wrong in [actionError]. */
    private suspend inline fun <reified T> WebResult<T>.handle(): T? {
        if (ok) return ok()
        val error = err()
        actionError = when (error.code) {
            OriginModule.ERROR_EXTERNAL_ID_CONFLICT -> getString(
                if (entry?.kind == OriginReviewKind.ARTIST) Res.string.origin_gov_link_conflict_artist
                else Res.string.origin_gov_link_conflict
            )
            OriginModule.ERROR_ALREADY_MERGED -> getString(Res.string.origin_gov_already_merged)
            OriginModule.ERROR_PROVIDER_UNAVAILABLE -> getString(Res.string.origin_gov_provider_unavailable)
            else -> getString(Res.string.origin_gov_failed, error.msg)
        }
        return null
    }

    private inline fun <reified T> WebResult<T>.orThrow(): T {
        if (ok) return ok()
        error(err().msg)
    }

    private companion object {
        const val TAG = "origin_review"
        const val SEARCH_DEBOUNCE_MS = 400L
        const val PROVIDER_MUSICBRAINZ = "musicbrainz"
    }
}
