package world.hachimi.app.api.module

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.WebResult

/**
 * The original works and artists database, and the external sources it imports from.
 *
 * @since 261128
 */
class OriginModule(
    private val client: ApiClient
) {
    /** @since 261128 */
    @Serializable
    data class ArtistBrief(
        val id: Long,
        val displayName: String,
        val canonicalName: String,
        val avatarUrl: String?,
        val status: Int,
        val songCount: Long,
    )

    /** @since 261128 */
    @Serializable
    data class WorkBrief(
        val id: Long,
        val displayTitle: String,
        val canonicalTitle: String,
        val releaseYear: Int?,
        val referenceUrl: String?,
        val artists: List<ArtistBrief>,
        val status: Int,
        val songCount: Long,
    )

    /** @since 261128 */
    @Serializable
    data class NameItem(
        val locale: String?,
        val name: String,
        val isPrimary: Boolean,
        val source: String,
    )

    /** @since 261128 */
    @Serializable
    data class WorkDetail(
        val work: WorkBrief,
        val names: List<NameItem>,
        /** Send it back unchanged in [WorkUpdateReq]. @since 261204 */
        val defaultLocale: String? = null,
        /** One of the `CREATED_VIA_*` values; null for entries older than the field. @since 261204 */
        val createdVia: String? = null,
    )

    /** @since 261128 */
    @Serializable
    data class ArtistDetail(
        val artist: ArtistBrief,
        val avatarLicense: String?,
        val avatarAttribution: String?,
        val names: List<NameItem>,
        /** Send it back unchanged in [ArtistUpdateReq]. @since 261204 */
        val defaultLocale: String? = null,
        /** One of the `CREATED_VIA_*` values; null for entries older than the field. @since 261204 */
        val createdVia: String? = null,
    )

    /** One result from an external provider. [localWorkId] is set when this work is already known. @since 261128 */
    @Serializable
    data class ExternalCandidate(
        val provider: String,
        val externalId: String,
        val title: String,
        val artistNames: List<String>,
        val releaseYear: Int?,
        val referenceUrl: String?,
        val localWorkId: Long?,
        /** The provider's note telling same-named entries apart, such as "live". @since 261204 */
        val disambiguation: String? = null,
    )

    /**
     * An artist found on an external provider. [localArtistId] is set when an artist here already has it.
     *
     * @since 261207
     */
    @Serializable
    data class ExternalArtistCandidate(
        val provider: String,
        /** Sent back to [linkExternalArtist]. */
        val externalId: String,
        val name: String,
        /** The provider's note telling namesakes apart, such as "BEMANI", or VocaDB's other names. */
        val disambiguation: String? = null,
        /** The provider's own kind of artist, such as "Person", "Group" or "Producer". */
        val artistType: String? = null,
        /** ISO 3166-1 code, such as "JP". MusicBrainz only. */
        val country: String? = null,
        val localArtistId: Long? = null,
    )

    /** @since 261207 */
    @Serializable
    data class ExternalArtistSearchResp(
        val items: List<ExternalArtistCandidate>,
    )

    /**
     * One of several works an external entry points at, as a medley recording does. Import it by [externalId].
     *
     * @since 261206
     */
    @Serializable
    data class ExternalWorkChoice(
        val provider: String,
        val externalId: String,
        val title: String,
        /** Composers and lyricists. */
        val artistNames: List<String> = emptyList(),
        val disambiguation: String? = null,
        /** Set when the work is already imported. */
        val localWorkId: Long? = null,
    )

    /** Result of [importWork] and [linkExternal]. @since 261206 */
    @Serializable
    sealed interface WorkImportResult {
        @Serializable
        @SerialName("imported")
        data class Imported(val work: WorkDetail) : WorkImportResult

        /** The entry points at several works; nothing was written. Import (or link) the chosen ones. */
        @Serializable
        @SerialName("choose_works")
        data class ChooseWorks(val choices: List<ExternalWorkChoice>) : WorkImportResult
    }

    /** @since 261128 */
    @Serializable
    data class SearchReq(
        val q: String,
        val limit: Int? = null,
        val offset: Int? = null,
    )

    /** @since 261128 */
    @Serializable
    data class WorkSearchResp(
        val items: List<WorkBrief>,
        val totalHits: Int? = null,
        val processingTimeMs: Long,
    )

    /** @since 261201 */
    @Serializable
    data class ArtistSearchResp(
        val items: List<ArtistBrief>,
        val totalHits: Int? = null,
        val processingTimeMs: Long,
    )

    /** @since 261128 */
    @Serializable
    data class ExternalProvidersResp(
        val providers: List<String>,
    )

    /** @since 261128 */
    @Serializable
    data class ExternalSearchReq(
        val provider: String,
        val q: String,
        val limit: Int? = null,
    )

    /** @since 261128 */
    @Serializable
    data class ExternalSearchResp(
        val items: List<ExternalCandidate>,
    )

    /** @since 261128 */
    @Serializable
    data class WorkImportReq(
        val provider: String,
        val externalId: String,
    )

    /** @since 261128 */
    @Serializable
    data class IdReq(
        val id: Long,
    )

    /** @since 261128 */
    @Serializable
    data class CursorListReq(
        val id: Long,
        val cursor: String? = null,
        val limit: Long? = null,
    )

    /** @since 261128 */
    @Serializable
    data class WorkCursorListResp(
        val items: List<WorkBrief>,
        val nextCursor: String? = null,
    )

    /** @since 261128 */
    @Serializable
    data class SongCursorListResp(
        val items: List<SongModule.PublicSongDetail>,
        val nextCursor: String? = null,
    )

    /** Contributor lists of works or artists in one status, entries with more songs first. @since 261204 */
    @Serializable
    data class ContributorListReq(
        val status: Int? = null,
        val cursor: String? = null,
        val limit: Long? = null,
    )

    /** @since 261204 */
    @Serializable
    data class ArtistCursorListResp(
        val items: List<ArtistBrief>,
        val nextCursor: String? = null,
    )

    /**
     * Replaces the work's metadata. [releaseYear] and [referenceUrl] are cleared when null; [names] and
     * [artistIds] are kept when null.
     *
     * @since 261204
     */
    @Serializable
    data class WorkUpdateReq(
        val id: Long,
        val canonicalTitle: String,
        val defaultLocale: String?,
        val releaseYear: Int?,
        val referenceUrl: String?,
        val names: List<NameInput>? = null,
        val artistIds: List<Long>? = null,
    )

    /** Replaces the artist's name; [names] are kept when null. @since 261204 */
    @Serializable
    data class ArtistUpdateReq(
        val id: Long,
        val canonicalName: String,
        val defaultLocale: String?,
        val names: List<NameInput>? = null,
        val clearAvatar: Boolean = false,
    )

    /** @since 261204 */
    @Serializable
    data class NameInput(
        val locale: String?,
        val name: String,
        val isPrimary: Boolean = false,
    )

    /** Moves [sourceId]'s songs, names and external IDs into [targetId]; the source stops showing. @since 261204 */
    @Serializable
    data class MergeReq(
        val sourceId: Long,
        val targetId: Long,
    )

    /** @since 261204 */
    @Serializable
    data class WorkLinkExternalReq(
        val workId: Long,
        val provider: String,
        val externalId: String,
    )

    /** @since 261207 */
    @Serializable
    data class ArtistLinkExternalReq(
        val artistId: Long,
        val provider: String,
        val externalId: String,
    )

    /** @since 261208 */
    @Serializable
    data class ExternalPreviewReq(
        val provider: String,
        val externalId: String,
    )

    /** A name an external entry gives. @since 261208 */
    @Serializable
    data class ExternalNamePreview(
        val locale: String?,
        val name: String,
    )

    /** An external ID an import would add, such as `mb_work` or `vocadb_song`. @since 261208 */
    @Serializable
    data class ExternalIdPreview(
        val provider: String,
        val externalId: String,
    )

    /**
     * A page about an external entry. [kind] is `entry` (the entry itself), `work` or `recording`
     * (MusicBrainz), `original` (the original of a VocaDB derivative) or `web`.
     *
     * @since 261208
     */
    @Serializable
    data class ExternalLink(
        val kind: String,
        val label: String,
        val url: String,
    )

    /**
     * A fact about an external entry. Keys: `recording`, `cover_recording`, `language`, `iswc`, `isrc`,
     * `country`, `area`, `gender`, `end_date`.
     *
     * @since 261208
     */
    @Serializable
    data class ExternalFact(
        val key: String,
        val value: String,
    )

    /** An artist an external entry credits. @since 261208 */
    @Serializable
    data class ExternalCreditPreview(
        val name: String,
        /** The provider's roles as it names them, such as "composer" or "Producer". */
        val roles: List<String>,
        /** Whether linking brings this artist to the work. */
        val imported: Boolean,
        /** The artist's page on the provider. */
        val url: String?,
        val localArtistId: Long?,
    )

    /** What a provider says about an entry beyond what is imported. @since 261208 */
    @Serializable
    data class ExternalEntryPreview(
        /** The entry's own page first. */
        val links: List<ExternalLink>,
        val disambiguation: String?,
        /** The provider's kind of entry, such as "Song", "Original", "Cover" or "Person". */
        val entryType: String?,
        val lengthSeconds: Int?,
        /** As the provider gives it, possibly partial. */
        val date: String?,
        val facts: List<ExternalFact>,
        /** Everyone the entry credits, including those not imported. */
        val credits: List<ExternalCreditPreview>,
        /** VocaDB artists only. */
        val pictureUrl: String?,
    )

    /** What linking or importing an external entry would bring. @since 261208 */
    @Serializable
    data class ExternalWorkPreview(
        val provider: String,
        val externalId: String,
        val title: String,
        val names: List<ExternalNamePreview>,
        val releaseYear: Int?,
        val referenceUrl: String?,
        val externalIds: List<ExternalIdPreview>,
        /** The work that already has one of these external IDs. */
        val localWorkId: Long?,
        val details: ExternalEntryPreview,
    )

    /** Result of [previewExternal]. @since 261208 */
    @Serializable
    sealed interface ExternalWorkPreviewResult {
        @Serializable
        @SerialName("preview")
        data class Preview(val preview: ExternalWorkPreview) : ExternalWorkPreviewResult

        /** The entry points at several works; preview the chosen one. */
        @Serializable
        @SerialName("choose_works")
        data class ChooseWorks(val choices: List<ExternalWorkChoice>) : ExternalWorkPreviewResult
    }

    /** What linking an external artist would bring. @since 261208 */
    @Serializable
    data class ExternalArtistPreview(
        val provider: String,
        val externalId: String,
        val name: String,
        val names: List<ExternalNamePreview>,
        val externalIds: List<ExternalIdPreview>,
        /** The artist that already has one of these external IDs. */
        val localArtistId: Long?,
        val details: ExternalEntryPreview,
    )

    /** Search the works already in the origin database. @since 261128 */
    suspend fun searchWorks(q: String, limit: Int = 20, offset: Int = 0): WebResult<WorkSearchResp> =
        client.get("/origin/work/search", SearchReq(q, limit, offset))

    /** Search the artists already in the origin database. @since 261201 */
    suspend fun searchArtists(q: String, limit: Int = 10, offset: Int = 0): WebResult<ArtistSearchResp> =
        client.get("/origin/artist/search", SearchReq(q, limit, offset))

    /** @since 261128 */
    suspend fun workDetail(id: Long): WebResult<WorkDetail> =
        client.get("/origin/work/detail", IdReq(id))

    /** @since 261201 */
    suspend fun artistDetail(id: Long): WebResult<ArtistDetail> =
        client.get("/origin/artist/detail", IdReq(id))

    /** @since 261128 */
    suspend fun listSongsByWork(id: Long, cursor: String? = null, limit: Long = 20): WebResult<SongCursorListResp> =
        client.get("/origin/work/list_songs", CursorListReq(id, cursor, limit))

    /** @since 261128 */
    suspend fun listWorksByArtist(id: Long, cursor: String? = null, limit: Long = 20): WebResult<WorkCursorListResp> =
        client.get("/origin/artist/list_works", CursorListReq(id, cursor, limit))

    /** The songs on this site that derive from any of [id]'s works. @since 261201 */
    suspend fun listSongsByArtist(id: Long, cursor: String? = null, limit: Long = 20): WebResult<SongCursorListResp> =
        client.get("/origin/artist/list_songs", CursorListReq(id, cursor, limit))

    /** Enabled external providers, in a stable order. @since 261128 */
    suspend fun externalProviders(): WebResult<ExternalProvidersResp> =
        client.get("/origin/external/providers")

    /** @since 261128 */
    suspend fun searchExternal(provider: String, q: String, limit: Int = 10): WebResult<ExternalSearchResp> =
        client.get("/origin/external/search", ExternalSearchReq(provider, q, limit))

    /**
     * Fetch an external work into the origin database, or return the existing one. A recording linked to
     * several works returns [WorkImportResult.ChooseWorks] instead.
     *
     * @since 261128
     */
    suspend fun importWork(provider: String, externalId: String): WebResult<WorkImportResult> =
        client.post("/origin/work/import", WorkImportReq(provider, externalId))

    /** Contributor only. @since 261204 */
    suspend fun listWorksForContributor(status: Int?, cursor: String? = null, limit: Long = 20): WebResult<WorkCursorListResp> =
        client.get("/origin/work/list", ContributorListReq(status, cursor, limit))

    /** Contributor only. @since 261204 */
    suspend fun listArtistsForContributor(status: Int?, cursor: String? = null, limit: Long = 20): WebResult<ArtistCursorListResp> =
        client.get("/origin/artist/list", ContributorListReq(status, cursor, limit))

    /** Contributor only. @since 261204 */
    suspend fun verifyWork(id: Long): WebResult<WorkDetail> =
        client.post("/origin/work/verify", IdReq(id))

    /** Contributor only. @since 261204 */
    suspend fun verifyArtist(id: Long): WebResult<ArtistDetail> =
        client.post("/origin/artist/verify", IdReq(id))

    /** Contributor only. @since 261204 */
    suspend fun updateWork(req: WorkUpdateReq): WebResult<WorkDetail> =
        client.post("/origin/work/update", req)

    /** Contributor only. @since 261204 */
    suspend fun updateArtist(req: ArtistUpdateReq): WebResult<ArtistDetail> =
        client.post("/origin/artist/update", req)

    /** Contributor only. Returns the target. @since 261204 */
    suspend fun mergeWorks(sourceId: Long, targetId: Long): WebResult<WorkDetail> =
        client.post("/origin/work/merge", MergeReq(sourceId, targetId))

    /** Contributor only. Returns the target. @since 261204 */
    suspend fun mergeArtists(sourceId: Long, targetId: Long): WebResult<ArtistDetail> =
        client.post("/origin/artist/merge", MergeReq(sourceId, targetId))

    /**
     * Contributor only. Adds an external entry's IDs, names, year and artists to [workId]; an unverified work
     * becomes verified. Fails with [ERROR_EXTERNAL_ID_CONFLICT] when the external entry belongs to another work,
     * and returns [WorkImportResult.ChooseWorks] (writing nothing) when it points at several works.
     *
     * @since 261204
     */
    suspend fun linkExternal(workId: Long, provider: String, externalId: String): WebResult<WorkImportResult> =
        client.post("/origin/work/link_external", WorkLinkExternalReq(workId, provider, externalId))

    /** Search artists on an external provider. @since 261207 */
    suspend fun searchExternalArtists(provider: String, q: String, limit: Int = 10): WebResult<ExternalArtistSearchResp> =
        client.get("/origin/external/search_artists", ExternalSearchReq(provider, q, limit))

    /**
     * Contributor only. Adds an external artist's IDs and names to [artistId]; an unverified artist takes the
     * external name and becomes verified. Fails with [ERROR_EXTERNAL_ID_CONFLICT] when the external artist
     * belongs to another artist.
     *
     * @since 261207
     */
    suspend fun linkExternalArtist(artistId: Long, provider: String, externalId: String): WebResult<ArtistDetail> =
        client.post("/origin/artist/link_external", ArtistLinkExternalReq(artistId, provider, externalId))

    /**
     * What importing or linking an external entry would bring, without writing anything. Linking it in the
     * next few minutes reuses what this fetched.
     *
     * @since 261208
     */
    suspend fun previewExternal(provider: String, externalId: String): WebResult<ExternalWorkPreviewResult> =
        client.get("/origin/external/preview", ExternalPreviewReq(provider, externalId))

    /** [previewExternal] for an artist. @since 261208 */
    suspend fun previewExternalArtist(provider: String, externalId: String): WebResult<ExternalArtistPreview> =
        client.get("/origin/external/preview_artist", ExternalPreviewReq(provider, externalId))

    companion object {
        /** @since 261204 */
        const val STATUS_UNVERIFIED = 0
        /** @since 261204 */
        const val STATUS_VERIFIED = 1
        /** @since 261204 */
        const val STATUS_MERGED = 2

        /** @since 261204 */
        const val CREATED_VIA_IMPORT = "import"
        /** @since 261204 */
        const val CREATED_VIA_MANUAL = "manual"
        /** @since 261204 */
        const val CREATED_VIA_FREE_TEXT = "free_text"
        /** @since 261204 */
        const val CREATED_VIA_BACKFILL = "backfill"

        /** @since 261204 */
        const val ERROR_EXTERNAL_ID_CONFLICT = "external_id_conflict"
        /** @since 261204 */
        const val ERROR_ALREADY_MERGED = "already_merged"
        /** @since 261204 */
        const val ERROR_INVALID_MERGE = "invalid_merge"

        /** MusicBrainz or VocaDB failed or is rate limiting; retrying later may work. @since 261204 */
        const val ERROR_PROVIDER_UNAVAILABLE = "provider_unavailable"
    }
}
