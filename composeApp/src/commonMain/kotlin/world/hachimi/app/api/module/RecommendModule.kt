package world.hachimi.app.api.module

import kotlinx.serialization.Serializable
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.WebResult

/**
 * Recommendation discovery endpoints under `/recommend`.
 *
 * @since 261216
 */
class RecommendModule(
    private val client: ApiClient,
) {
    /** @since 261216 */
    @Serializable
    data class CreatorsReq(
        /** Number of creators to return (1..=30, server default 8). @since 261216 */
        val limit: Int? = null,
        /** Optional client refresh seed for in-place rotation. @since 261216 */
        val seed: String? = null,
    )

    /** @since 261216 */
    @Serializable
    data class RecommendedCreatorItem(
        /** Public creator profile (`isFollowing` populated when signed in). @since 261216 */
        val user: UserModule.PublicUserProfile,
        /** Total number of public, non-hidden songs uploaded by this creator. @since 261216 */
        val publicSongCount: Long,
        /** Up to 3 representative tracks. @since 261216 */
        val songs: List<SongModule.PublicSongDetail>,
        /** Optional low-cardinality badge (currently `"newcomer"`); ignore unknown future values. @since 261216 */
        val reason: String? = null,
    )

    /** @since 261216 */
    @Serializable
    data class CreatorsResp(
        /** Recommended creators for the Home strip. @since 261216 */
        val items: List<RecommendedCreatorItem>,
    )

    /** @since 261216 */
    suspend fun creators(
        req: CreatorsReq = CreatorsReq(),
        auth: Boolean = true,
    ): WebResult<CreatorsResp> = client.get("/recommend/creators", req, auth)

    companion object {
        /** @since 261216 */
        const val REASON_NEWCOMER = "newcomer"
    }
}
