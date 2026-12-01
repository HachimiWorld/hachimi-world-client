package world.hachimi.app.api.module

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
    )

    /** @since 261128 */
    @Serializable
    data class ArtistDetail(
        val artist: ArtistBrief,
        val avatarLicense: String?,
        val avatarAttribution: String?,
        val names: List<NameItem>,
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
    )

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

    /** Fetch an external work into the origin database, or return the existing one. @since 261128 */
    suspend fun importWork(provider: String, externalId: String): WebResult<WorkDetail> =
        client.post("/origin/work/import", WorkImportReq(provider, externalId))
}
