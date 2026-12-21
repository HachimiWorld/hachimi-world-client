package world.hachimi.app.api.module

import kotlinx.serialization.Serializable
import world.hachimi.app.api.ApiClient
import world.hachimi.app.api.WebResult
import kotlin.time.Instant

/**
 * Creator playback & source analytics endpoints under `/creator/analytics`.
 *
 * All extensible backend classifiers (`range`, `granularity`, `channel`, `sourceType`, `trigger`,
 * `kind`, `topSourceType`) are modeled as open `String` fields for forward compatibility.
 *
 * @since 261218
 */
class CreatorAnalyticsModule(
    private val client: ApiClient,
) {
    /** @since 261218 */
    @Serializable
    data class OverviewReq(
        /** `"7d"`, `"30d"`, or `"all"`. @since 261218 */
        val range: String? = null,
    )

    /** @since 261218 */
    @Serializable
    data class SongAnalyticsReq(
        val songId: Long,
        /** `"7d"`, `"30d"`, or `"all"`. @since 261218 */
        val range: String? = null,
    )

    /** @since 261218 */
    @Serializable
    data class OverviewResp(
        val range: String = RANGE_30D,
        val granularity: String = GRANULARITY_DAY,
        val timezone: String = "Asia/Shanghai",
        val generatedAt: Instant? = null,
        val hasSongs: Boolean = false,
        val totalSongs: Long = 0,
        val publicSongs: Long = 0,
        val summary: AnalyticsSummary = AnalyticsSummary(),
        val trend: List<TrendPoint> = emptyList(),
        val channels: List<ChannelStatItem> = emptyList(),
        val legacyPlays: Long = 0,
        val triggers: List<TriggerStatItem> = emptyList(),
        val scenes: List<SceneStatItem> = emptyList(),
        val webReferrers: List<ReferrerStatItem> = emptyList(),
        val topPlaylists: List<SourcePlaylistItem> = emptyList(),
        val privatePlaylistPlays: Long = 0,
        val songs: List<CreatorSongStatRow> = emptyList(),
    )

    /** @since 261218 */
    @Serializable
    data class SongAnalyticsResp(
        val range: String = RANGE_30D,
        val granularity: String = GRANULARITY_DAY,
        val timezone: String = "Asia/Shanghai",
        val generatedAt: Instant? = null,
        val song: CreatorSongBrief = CreatorSongBrief(),
        val summary: AnalyticsSummary = AnalyticsSummary(),
        val trend: List<TrendPoint> = emptyList(),
        val channels: List<ChannelStatItem> = emptyList(),
        val legacyPlays: Long = 0,
        val triggers: List<TriggerStatItem> = emptyList(),
        val scenes: List<SceneStatItem> = emptyList(),
        val webReferrers: List<ReferrerStatItem> = emptyList(),
        val topPlaylists: List<SourcePlaylistItem> = emptyList(),
        val privatePlaylistPlays: Long = 0,
    )

    /** @since 261218 */
    @Serializable
    data class CreatorSongBrief(
        val songId: Long = 0,
        val displayId: String = "",
        val title: String = "",
        val coverUrl: String = "",
        val isPrivate: Boolean = false,
        val isHidden: Boolean = false,
        val releaseTime: Instant? = null,
    )

    /** @since 261218 */
    @Serializable
    data class AnalyticsSummary(
        val plays: Long = 0,
        val lifetimePlays: Long = 0,
        val signedPlays: Long = 0,
        val anonymousPlays: Long = 0,
        val uniqueListeners: Long? = null,
        val uniqueSignedListeners: Long? = null,
        val uniqueAnonymousListeners: Long? = null,
        val likes: Long = 0,
        val lifetimeLikes: Long = 0,
        val comments: Long = 0,
        val lifetimeComments: Long = 0,
    )

    /** @since 261218 */
    @Serializable
    data class TrendPoint(
        val date: String = "",
        val plays: Long = 0,
        val likes: Long = 0,
    )

    /** @since 261218 */
    @Serializable
    data class ChannelStatItem(
        val channel: String = "",
        val label: String? = null,
        val plays: Long = 0,
    )

    /** @since 261218 */
    @Serializable
    data class SceneStatItem(
        val sourceType: String = "",
        val channel: String = "",
        val label: String? = null,
        val plays: Long = 0,
    )

    /** @since 261218 */
    @Serializable
    data class TriggerStatItem(
        val trigger: String = "",
        val label: String? = null,
        val plays: Long = 0,
    )

    /** @since 261218 */
    @Serializable
    data class ReferrerStatItem(
        val kind: String = "",
        val label: String? = null,
        val plays: Long = 0,
    )

    /** @since 261218 */
    @Serializable
    data class SourcePlaylistItem(
        val playlistId: Long = 0,
        val name: String = "",
        val coverUrl: String? = null,
        val plays: Long = 0,
    )

    /** @since 261218 */
    @Serializable
    data class CreatorSongStatRow(
        val songId: Long = 0,
        val displayId: String = "",
        val title: String = "",
        val coverUrl: String = "",
        val isPrivate: Boolean = false,
        val isHidden: Boolean = false,
        val releaseTime: Instant? = null,
        val plays: Long = 0,
        val lifetimePlays: Long = 0,
        val likes: Long = 0,
        val lifetimeLikes: Long = 0,
        val topSourceType: String? = null,
        val topSourceLabel: String? = null,
        val topSourcePlays: Long = 0,
    )

    /** @since 261218 */
    suspend fun overview(req: OverviewReq = OverviewReq()): WebResult<OverviewResp> =
        client.get("/creator/analytics/overview", req, auth = true)

    /** @since 261218 */
    suspend fun song(req: SongAnalyticsReq): WebResult<SongAnalyticsResp> =
        client.get("/creator/analytics/song", req, auth = true)

    companion object {
        const val RANGE_7D = "7d"
        const val RANGE_30D = "30d"
        const val RANGE_ALL = "all"

        const val GRANULARITY_DAY = "day"
        const val GRANULARITY_WEEK = "week"
        const val GRANULARITY_MONTH = "month"

        const val CHANNEL_APP = "app"
        const val CHANNEL_WEB_PREVIEW = "web_preview"
        const val CHANNEL_VRCHAT = "vrchat"
        const val CHANNEL_RADIO = "radio"

        const val TRIGGER_MANUAL = "manual"
        const val TRIGGER_AUTO = "auto"

        const val SOURCE_APP_UNKNOWN = "app.unknown"
    }
}
