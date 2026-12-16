package world.hachimi.app.api.module

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.WebResult
import kotlin.time.Instant

class PlayHistoryModule(
    private val client: ApiClient
) {
    @Serializable
    data class CursorReq(
        val cursor: Instant?,
        val size: Int
    )

    @Serializable
    data class CursorResp(
        val list: List<PlayHistoryItem>
    )

    @Serializable
    data class PlayHistoryItem(
        @Deprecated("Meaningless, deprecated since 260331")
        val id: Long,
        val songInfo: SongModule.PublicSongDetail,
        val playTime: Instant
    )

    suspend fun cursor(req: CursorReq): WebResult<CursorResp> = client.get("/play_history/cursor", req)

    /**
     * How playback was triggered in the client.
     * @since 261216
     */
    @Serializable
    enum class PlayTrigger {
        @SerialName("manual")
        MANUAL,
        @SerialName("auto")
        AUTO,
    }

    /**
     * Bounded, low-cardinality context sent with `/play_history/touch` and `/play_history/touch_anonymous`.
     * @since 261216
     */
    @Serializable
    data class AppPlaySourceExtra(
        val playlistId: Long? = null,
        val tagId: Long? = null,
        val profileUid: Long? = null,
        val momentId: Long? = null,
        val originWorkId: Long? = null,
        val trigger: PlayTrigger? = null,
    )

    @Serializable
    data class TouchReq(
        val songId: Long,
        /**
         * Playback scene inside the `app` namespace (e.g. `home.hot_weekly`, `playlist`, `queue`, `share`).
         * @since 261216
         */
        val source: String? = null,
        /**
         * Bounded structured context for [source] (e.g. `playlist_id`, `trigger`).
         * @since 261216
         */
        val sourceExtra: AppPlaySourceExtra? = null,
    )

    suspend fun touch(songId: Long): WebResult<Unit> = touch(TouchReq(songId))

    /** @since 261216 */
    suspend fun touch(req: TouchReq): WebResult<Unit> = client.post("/play_history/touch", req)

    suspend fun touchAnonymous(songId: Long): WebResult<Unit> = touchAnonymous(TouchReq(songId))

    /** @since 261216 */
    suspend fun touchAnonymous(req: TouchReq): WebResult<Unit> =
        client.post("/play_history/touch_anonymous", req, auth = false)

    @Serializable
    data class DeleteReq(
        val historyId: Long
    )

    suspend fun delete(historyId: Long): WebResult<Unit> = client.post("/play_history/delete", DeleteReq(historyId))
}