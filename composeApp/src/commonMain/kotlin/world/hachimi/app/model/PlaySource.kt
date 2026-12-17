package world.hachimi.app.model

import kotlinx.serialization.Serializable
import world.hachimi.app.api.module.PlayHistoryModule
import world.hachimi.app.api.module.PlayHistoryModule.AppPlaySourceExtra
import world.hachimi.app.api.module.PlayHistoryModule.PlayTrigger

/**
 * Strongly typed playback origin attached to a queued song and reported on `/play_history/touch*`.
 *
 * Uses a flat, schema-evolvable shape so persisted queues remain forward/backward compatible when
 * new scenes or optional context fields are added in later versions.
 *
 * @since 261216
 */
@Serializable
data class PlaySource(
    val scene: String,
    val playlistId: Long? = null,
    val tagId: Long? = null,
    val profileUid: Long? = null,
    val momentId: Long? = null,
    val originWorkId: Long? = null,
) {
    /**
     * Converts this source and [trigger] into a pruned [PlayHistoryModule.TouchReq] carrying only
     * the positive entity ID permitted for [scene].
     */
    fun toTouchReq(songId: Long, trigger: PlayTrigger): PlayHistoryModule.TouchReq {
        val extra = when (scene) {
            SCENE_PLAYLIST -> AppPlaySourceExtra(
                playlistId = playlistId?.takeIf { it > 0 },
                trigger = trigger,
            )
            SCENE_CATEGORY -> AppPlaySourceExtra(
                tagId = tagId?.takeIf { it > 0 },
                trigger = trigger,
            )
            SCENE_USER_SPACE, SCENE_HOME_CREATORS -> AppPlaySourceExtra(
                profileUid = profileUid?.takeIf { it > 0 },
                trigger = trigger,
            )
            SCENE_MOMENT -> AppPlaySourceExtra(
                momentId = momentId?.takeIf { it > 0 },
                trigger = trigger,
            )
            SCENE_ORIGIN -> AppPlaySourceExtra(
                originWorkId = originWorkId?.takeIf { it > 0 },
                trigger = trigger,
            )
            else -> AppPlaySourceExtra(trigger = trigger)
        }
        return PlayHistoryModule.TouchReq(
            songId = songId,
            source = scene.takeIf { it.isNotBlank() },
            sourceExtra = extra,
        )
    }

    companion object {
        const val SCENE_HOME_RECOMMEND = "home.recommend"
        const val SCENE_HOME_HOT_WEEKLY = "home.hot_weekly"
        const val SCENE_HOME_RECENT = "home.recent"
        /** @since 261216 */
        const val SCENE_HOME_CREATORS = "home.creators"
        const val SCENE_CATEGORY = "category"
        const val SCENE_SEARCH = "search"
        const val SCENE_PLAYLIST = "playlist"
        const val SCENE_QUEUE = "queue"
        const val SCENE_SHARE = "share"
        const val SCENE_RECENT_PLAY = "recent_play"
        const val SCENE_LIKES = "likes"
        const val SCENE_USER_SPACE = "user_space"
        const val SCENE_MOMENT = "moment"
        const val SCENE_COMMENT = "comment"
        const val SCENE_ORIGIN = "origin"

        val HomeRecommend = PlaySource(SCENE_HOME_RECOMMEND)
        val HomeHotWeekly = PlaySource(SCENE_HOME_HOT_WEEKLY)
        val HomeRecent = PlaySource(SCENE_HOME_RECENT)
        val Search = PlaySource(SCENE_SEARCH)
        val Queue = PlaySource(SCENE_QUEUE)
        val Share = PlaySource(SCENE_SHARE)
        val RecentPlay = PlaySource(SCENE_RECENT_PLAY)
        val Likes = PlaySource(SCENE_LIKES)
        val Comment = PlaySource(SCENE_COMMENT)

        fun category(tagId: Long? = null) = PlaySource(
            scene = SCENE_CATEGORY,
            tagId = tagId?.takeIf { it > 0 },
        )

        fun playlist(playlistId: Long) = PlaySource(
            scene = SCENE_PLAYLIST,
            playlistId = playlistId.takeIf { it > 0 },
        )

        fun userSpace(profileUid: Long?) = PlaySource(
            scene = SCENE_USER_SPACE,
            profileUid = profileUid?.takeIf { it > 0 },
        )

        /** @since 261216 */
        fun homeCreators(profileUid: Long? = null) = PlaySource(
            scene = SCENE_HOME_CREATORS,
            profileUid = profileUid?.takeIf { it > 0 },
        )

        fun moment(momentId: Long) = PlaySource(
            scene = SCENE_MOMENT,
            momentId = momentId.takeIf { it > 0 },
        )

        fun origin(originWorkId: Long? = null) = PlaySource(
            scene = SCENE_ORIGIN,
            originWorkId = originWorkId?.takeIf { it > 0 },
        )
    }
}

/**
 * Builds a [PlayHistoryModule.TouchReq] from an optional [PlaySource] (for example, legacy
 * persisted queue items or unmapped entry points fall back to `source = null` -> `app.unknown`
 * while still recording [trigger]).
 *
 * @since 261216
 */
fun PlaySource?.toTouchReq(songId: Long, trigger: PlayTrigger): PlayHistoryModule.TouchReq =
    this?.toTouchReq(songId, trigger) ?: PlayHistoryModule.TouchReq(
        songId = songId,
        source = null,
        sourceExtra = AppPlaySourceExtra(trigger = trigger),
    )
