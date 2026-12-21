package world.hachimi.app.api.module

import io.ktor.client.content.ProgressListener
import io.ktor.client.plugins.onUpload
import io.ktor.client.plugins.timeout
import io.ktor.client.request.forms.InputProvider
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.setBody
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.io.Source
import kotlinx.serialization.Serializable
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.WebResult


class UserModule(
    private val client: ApiClient
) {

    @Serializable
    data class ProfileReq(
        val uid: Long
    )

    @Serializable
    data class PublicUserProfile(
        val uid: Long,
        val username: String,
        val avatarUrl: String?,
        val bio: String?,
        val gender: Int?,
        val isBanned: Boolean,
        /** @since 260401 */
        val connectedAccounts: List<ConnectedAccountItem>,
        /** @since 260619 */
        val followerCount: Long = 0,
        /** @since 260619 */
        val followingCount: Long = 0,
        /** @since 260619 */
        val isFollowing: Boolean? = null,
        /** @since 260619 */
        val isFollowedBy: Boolean? = null,
        /** @since 261218 */
        val isCreator: Boolean = false,
    )

    @Serializable
    data class ConnectedAccountItem(
        val type: String,
        val id: String,
        val name: String
    )

    suspend fun profile(uid: Long): WebResult<PublicUserProfile> =
        client.get("/user/profile", ProfileReq(uid))

    @Serializable
    data class UpdateProfileReq(
        val username: String,
        val bio: String?,
        val gender: Int?,
    )

    suspend fun updateProfile(req: UpdateProfileReq): WebResult<Unit> =
        client.post("/user/update_profile", req)

    suspend fun setAvatar(filename: String, source: Source, listener: ProgressListener? = null): WebResult<Unit> {
        return client.postWith("/user/set_avatar") {
            timeout {
                connectTimeoutMillis = 30_000
                requestTimeoutMillis = 30_000
            }
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append(
                            "image",
                            InputProvider { source },
                            headersOf(HttpHeaders.ContentDisposition, "filename=\"${filename}\"")
                        )
                    }
                )
            )
            onUpload(listener)
        }
    }

    @Serializable
    data class SearchReq(
        val q: String,
        val page: Int,
        val size: Int,
    )

    @Serializable
    data class SearchResp(
        val hits: List<PublicUserProfile>,
        val query: String,
        val processingTimeMs: Long,
        val totalHits: Long?,
        val limit: Long,
        val offset: Long,
    )

    suspend fun search(req: SearchReq): WebResult<SearchResp> =
        client.get("/user/search", req, false)

    @Serializable
    data class ConnectionResp(
        val items: List<ConnectionItem>,
    )

    @Serializable
    data class ConnectionItem(
        val type: String,
        val id: String,
        val name: String,
        val public: Boolean,
    )

    companion object {
        const val CONNECTION_TYPE_BILIBILI = "bilibili"
    }

    suspend fun connectionList(): WebResult<ConnectionResp> =
        client.get("/user/connection/list")

    @Serializable
    data class ConnectionUnlinkReq(
        val type: String
    )

    suspend fun connectionUnlink(req: ConnectionUnlinkReq): WebResult<Unit> =
        client.post("/user/connection/unlink", req)

    @Serializable
    data class ConnectionSetVisibilityReq(
        val type: String,
        val visibility: String,
    )

    suspend fun connectionSetVisibility(req: ConnectionSetVisibilityReq): WebResult<Unit> =
        client.post("/user/connection/set_visibility", req)

    @Serializable
    data class ConnectionSyncReq(
        val type: String,
    )

    suspend fun connectionSync(req: ConnectionSyncReq): WebResult<Unit> =
        client.post("/user/connection/sync", req)

    @Serializable
    data class ConnectionGenerateChallengeReq(
        val type: String,
        val providerAccountId: String,
    )

    @Serializable
    data class ConnectionGenerateChallengeResp(
        val challengeId: String,
        val challenge: String,
        val providerAccountName: String
    )

    suspend fun connectionGenerateChallenge(req: ConnectionGenerateChallengeReq): WebResult<ConnectionGenerateChallengeResp> =
        client.post("/user/connection/generate_challenge", req)

    @Serializable
    data class ConnectionVerifyChallengeReq(
        val challengeId: String,
    )

    suspend fun connectionVerifyChallenge(req: ConnectionVerifyChallengeReq): WebResult<Unit> =
        client.post("/user/connection/verify_challenge", req)

    // ================================================================
    // Follow Feature
    // ================================================================

    /** @since 260626 */
    @Serializable
    data class FollowingItem(
        val user: PublicUserProfile,
        /** @since 260626 */
        val isMutual: Boolean = false,
        /** @since 260626 */
        val followedAt: String = "",
    )

    /** @since 260626 */
    @Serializable
    data class FollowerItem(
        val user: PublicUserProfile,
        /** @since 260626 */
        val isMutual: Boolean = false,
        /** @since 260626 */
        val followedAt: String = "",
    )

    /** @since 260626 */
    @Serializable
    data class FollowingReq(
        val after: String? = null,
        val limit: Int? = null,
    )

    /** @since 260626 */
    @Serializable
    data class FollowersReq(
        val after: String? = null,
        val limit: Int? = null,
    )

    /** @since 260626 */
    @Serializable
    data class FollowListResp<T>(
        val items: List<T>,
        val nextCursor: String? = null,
    )

    /** @since 260626 */
    @Serializable
    data class FollowReq(
        val targetUid: Long,
    )

    /** @since 260626 */
    @Serializable
    data class FollowResp(
        val followerCount: Long,
    )

    /** @since 260626 */
    suspend fun following(req: FollowingReq): WebResult<FollowListResp<FollowingItem>> =
        client.get("/user/following", req)

    /** @since 260626 */
    suspend fun followers(req: FollowersReq): WebResult<FollowListResp<FollowerItem>> =
        client.get("/user/followers", req)

    /** @since 260626 */
    suspend fun follow(req: FollowReq): WebResult<FollowResp> =
        client.post("/user/follow", req)

    /** @since 260626 */
    suspend fun unfollow(req: FollowReq): WebResult<FollowResp> =
        client.post("/user/unfollow", req)
}