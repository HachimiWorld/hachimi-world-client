package world.hachimi.app.model

import kotlinx.serialization.Serializable
import world.hachimi.app.api.module.AuthModule.AppAuthSourceExtra
import world.hachimi.app.api.module.CommentModule
import world.hachimi.app.api.module.ReportModule
import world.hachimi.app.nav.Route

/**
 * Strongly typed authentication & registration origin attached to [Route.Auth] transitions and
 * piggybacked onto `/auth/captcha/generate`, `/auth/send_email_code`, `/auth/login/email`, and
 * `/auth/register/email`.
 *
 * Modeled after [PlaySource]: uses a flat, schema-evolvable shape so future scenes or referral
 * context fields remain forward/backward compatible across client/server rollouts without scattering
 * raw strings across UI call sites.
 *
 * @since 261217
 */
@Serializable
data class AuthSource(
    val scene: String,
    val songId: Long? = null,
    val playlistId: Long? = null,
    val momentId: Long? = null,
    val postId: Long? = null,
    val profileUid: Long? = null,
    val inviterUid: Long? = null,
) {
    /** Wire `source` token sent to `/auth/` endpoints (`null` when blank so server defaults cleanly). */
    val wireScene: String?
        get() = scene.trim().takeIf { it.isNotEmpty() }

    /** Attaches [fallbackInviterUid] when this source does not already carry an explicit inviter. */
    fun withFallbackInviter(fallbackInviterUid: Long?): AuthSource {
        val validFallback = fallbackInviterUid?.takeIf { it > 0 } ?: return this
        if ((inviterUid ?: 0L) > 0L) return this
        return copy(inviterUid = validFallback)
    }

    /**
     * Converts this source into a pruned [AppAuthSourceExtra] carrying only positive entity IDs
     * permitted for [scene] (plus positive [inviterUid]), or `null` when no extra context exists.
     */
    fun toSourceExtra(): AppAuthSourceExtra? {
        val normalizedScene = scene.trim().lowercase().removePrefix("app.")
        val validInviter = inviterUid?.takeIf { it > 0 }
        val extra = when (normalizedScene) {
            SCENE_SONG_LIKE, SCENE_WEBSITE_SONG_PAGE -> AppAuthSourceExtra(
                songId = songId?.takeIf { it > 0 },
                inviterUid = validInviter,
            )
            SCENE_COMMENT -> AppAuthSourceExtra(
                songId = songId?.takeIf { it > 0 },
                momentId = momentId?.takeIf { it > 0 },
                postId = postId?.takeIf { it > 0 },
                inviterUid = validInviter,
            )
            SCENE_MOMENT_LIKE -> AppAuthSourceExtra(
                momentId = momentId?.takeIf { it > 0 },
                inviterUid = validInviter,
            )
            SCENE_USER_SPACE -> AppAuthSourceExtra(
                profileUid = profileUid?.takeIf { it > 0 },
                inviterUid = validInviter,
            )
            SCENE_PLAYLIST -> AppAuthSourceExtra(
                playlistId = playlistId?.takeIf { it > 0 },
                inviterUid = validInviter,
            )
            SCENE_REPORT, SCENE_SHARE, SCENE_WEBSITE_SHARE -> AppAuthSourceExtra(
                songId = songId?.takeIf { it > 0 },
                playlistId = playlistId?.takeIf { it > 0 },
                momentId = momentId?.takeIf { it > 0 },
                postId = postId?.takeIf { it > 0 },
                profileUid = profileUid?.takeIf { it > 0 },
                inviterUid = validInviter,
            )
            else -> AppAuthSourceExtra(inviterUid = validInviter)
        }
        return extra.takeUnless {
            it.songId == null &&
                it.playlistId == null &&
                it.momentId == null &&
                it.postId == null &&
                it.profileUid == null &&
                it.inviterUid == null
        }
    }

    companion object {
        const val SCENE_TOPBAR = "topbar"
        const val SCENE_SIDENAV = "sidenav"
        const val SCENE_ME_GUEST = "me_guest"
        const val SCENE_NEED_LOGIN = "need_login"
        const val SCENE_SONG_LIKE = "song_like"
        const val SCENE_COMMENT = "comment"
        const val SCENE_MOMENT_LIKE = "moment_like"
        const val SCENE_MOMENT_COMPOSE = "moment_compose"
        const val SCENE_USER_SPACE = "user_space"
        const val SCENE_PLAYLIST = "playlist"
        const val SCENE_REPORT = "report"
        const val SCENE_SHARE = "share"
        const val SCENE_TOKEN_EXPIRED = "token_expired"
        const val SCENE_WEBSITE_SONG_PAGE = "website.song_page"
        const val SCENE_WEBSITE_SHARE = "website.share"

        const val FLOW_LOGIN = "login"
        const val FLOW_REGISTER = "register"
        const val FLOW_RESET_PASSWORD = "reset_password"

        val TopBar = AuthSource(SCENE_TOPBAR)
        val SideNav = AuthSource(SCENE_SIDENAV)
        val MeGuest = AuthSource(SCENE_ME_GUEST)
        val NeedLogin = AuthSource(SCENE_NEED_LOGIN)
        val MomentCompose = AuthSource(SCENE_MOMENT_COMPOSE)
        val TokenExpired = AuthSource(SCENE_TOKEN_EXPIRED)

        fun songLike(songId: Long?) = AuthSource(
            scene = SCENE_SONG_LIKE,
            songId = songId?.takeIf { it > 0 },
        )

        fun momentLike(momentId: Long?) = AuthSource(
            scene = SCENE_MOMENT_LIKE,
            momentId = momentId?.takeIf { it > 0 },
        )

        fun userSpace(profileUid: Long?) = AuthSource(
            scene = SCENE_USER_SPACE,
            profileUid = profileUid?.takeIf { it > 0 },
        )

        fun playlist(playlistId: Long?) = AuthSource(
            scene = SCENE_PLAYLIST,
            playlistId = playlistId?.takeIf { it > 0 },
        )

        fun comment(targetType: String?, targetId: Long?): AuthSource {
            val positiveId = targetId?.takeIf { it > 0 }
            return when (targetType) {
                CommentModule.TARGET_SONG -> AuthSource(SCENE_COMMENT, songId = positiveId)
                CommentModule.TARGET_MOMENT -> AuthSource(SCENE_COMMENT, momentId = positiveId)
                CommentModule.TARGET_POST -> AuthSource(SCENE_COMMENT, postId = positiveId)
                else -> AuthSource(SCENE_COMMENT)
            }
        }

        fun report(targetType: String?, targetId: Long?): AuthSource {
            val positiveId = targetId?.takeIf { it > 0 }
            return when (targetType) {
                ReportModule.TARGET_SONG -> AuthSource(SCENE_REPORT, songId = positiveId)
                ReportModule.TARGET_MOMENT -> AuthSource(SCENE_REPORT, momentId = positiveId)
                ReportModule.TARGET_USER -> AuthSource(SCENE_REPORT, profileUid = positiveId)
                ReportModule.TARGET_PLAYLIST -> AuthSource(SCENE_REPORT, playlistId = positiveId)
                else -> AuthSource(SCENE_REPORT)
            }
        }

        /**
         * Resolves an [AuthSource] from explicit URL query params on [route] (for deep links /
         * website referrals) or falls back to the in-app [recorded] touchpoint.
         */
        fun resolve(
            route: Route.Auth,
            recorded: AuthSource?,
            sessionInviterUid: Long? = null,
        ): AuthSource? {
            val urlScene = route.source?.trim()?.takeIf { it.isNotEmpty() }
            val urlSongId = route.songId?.takeIf { it > 0 }
            val urlInviterUid = route.inviterUid?.takeIf { it > 0 }

            val base = if (urlScene != null || urlSongId != null || urlInviterUid != null) {
                AuthSource(
                    scene = urlScene ?: recorded?.scene ?: SCENE_SHARE,
                    songId = urlSongId ?: recorded?.songId,
                    playlistId = recorded?.playlistId,
                    momentId = recorded?.momentId,
                    postId = recorded?.postId,
                    profileUid = recorded?.profileUid,
                    inviterUid = urlInviterUid ?: recorded?.inviterUid,
                )
            } else {
                recorded
            }
            return base?.withFallbackInviter(sessionInviterUid)
        }
    }
}
