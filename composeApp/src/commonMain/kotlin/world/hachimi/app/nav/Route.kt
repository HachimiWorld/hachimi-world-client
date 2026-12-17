package world.hachimi.app.nav

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import world.hachimi.app.model.SearchViewModel

@Serializable
sealed interface Route : NavKey {
    @Serializable
    sealed interface Root : Route {
        companion object {
            val Default = Home.Main
        }

        @Serializable
        sealed interface Events : Root {
            /** The square's announcements tab, for old links. */
            @Serializable
            @SerialName("/events/feed")
            data object Feed : Events

            @Serializable
            @SerialName("/events/detail")
            data class Detail(
                val postId: Long,
                /** Opens scrolled to the comments. @since 261031 */
                val atComments: Boolean = false,
            ) : Events
        }

        /** Everyone's moments, and the announcements. @since 261106 */
        @Serializable
        @SerialName("/square")
        data object Square : Root

        /** @since 261106 */
        @Serializable
        @SerialName("/moment")
        data class MomentDetail(
            val momentId: Long,
            /** Opens scrolled to the comments. */
            val atComments: Boolean = false,
        ) : Root

        @Serializable
        sealed interface Home : Root {
            @Serializable
            @SerialName("/home/main")
            data object Main : Home

            @Serializable
            @SerialName("/home/recent")
            data object Recent : Home

            @Serializable
            @SerialName("/home/recommend")
            data object Recommend : Home

            @Serializable
            @SerialName("/home/weekly_hot")
            data object WeeklyHot : Home

            @Serializable
            @SerialName("/home/hidden_gem")
            data object HiddenGem : Home

            @Serializable
            @SerialName("/home/category")
            data class Category(
                val category: String,
                /** Tag ID for play source attribution when opened from a recommended tag. @since 261216 */
                val tagId: Long? = null,
            ) : Home
        }

        @Serializable
        @SerialName("/recent_play")
        data object RecentPlay : Root

        @Serializable
        @SerialName("/recent_like")
        data object RecentLike : Root

        @Serializable
        @SerialName("/my_subscribe")
        data object MySubscribe : Root
        @Serializable
        sealed interface MyPlaylist : Root {
            companion object {
                val Default = List
            }

            @Serializable
            @SerialName("/my_playlist")
            data object List : MyPlaylist
            @Serializable
            @SerialName("/my_playlist/detail")
            data class Detail(val playlistId: Long) : MyPlaylist
        }

        @Serializable
        @SerialName("/playlist")
        data class PublicPlaylist(val playlistId: Long) : Root

        @Serializable
        sealed interface CreationCenter : Root {
            companion object Companion {
                val Default = MyArtwork
            }

            @Serializable
            @SerialName("/creator_center/my_artwork")
            data object MyArtwork : CreationCenter

            @Serializable
            @SerialName("/creator_center/publish")
            data object Publish : CreationCenter

            @Serializable
            @SerialName("/creator_center/review")
            data class ReviewDetail(val reviewId: Long) : CreationCenter

            @Serializable
            @SerialName("/creator_center/review/modify")
            data class ReviewModify(val reviewId: Long) : CreationCenter

            @Serializable
            @SerialName("/creator_center/review/history")
            data class ReviewHistory(val reviewId: Long) : CreationCenter


            @Serializable
            @SerialName("/creator_center/artwork_detail")
            data class ArtworkDetail(val songId: Long) : CreationCenter

            @Serializable
            @SerialName("/creator_center/artwork_modify")
            data class Modify(val songId: Long) : CreationCenter
        }

        @Serializable
        @SerialName("/committee_center")
        data object CommitteeCenter : Root

        /** One report case, by its target. @since 261008 */
        @Serializable
        @SerialName("/committee_center/case")
        data class ReportCase(val targetType: String, val targetId: Long) : Root

        /** @since 261008 */
        @Serializable
        @SerialName("/committee_center/members")
        data object CommitteeMembers : Root

        @Serializable
        sealed interface ContributorCenter : Root {
            companion object {
                val Default = Entry
            }

            @Serializable
            @SerialName("/contributor_center")
            data object Entry : ContributorCenter


            @Serializable
            @SerialName("/contributor_center/review_list")
            data object ReviewList : ContributorCenter

            @Serializable
            @SerialName("/contributor_center/review_detail")
            data class ReviewDetail(val reviewId: Long) : ContributorCenter

            @Serializable
            @SerialName("/contributor_center/review_modify")
            data class ReviewModify(val reviewId: Long) : ContributorCenter

            @Serializable
            @SerialName("/contributor_center/review_history")
            data class ReviewHistory(val reviewId: Long) : ContributorCenter

            @Serializable
            @SerialName("/contributor_center/post")
            data object PostCenter : ContributorCenter

            @Serializable
            @SerialName("/contributor_center/post/create")
            data object CreatePost : ContributorCenter

            @Serializable
            @SerialName("/contributor_center/post/edit")
            data class EditPost(val postId: Long) : ContributorCenter

            /** Unverified origin works and artists, entries with more songs first. @since 261204 */
            @Serializable
            @SerialName("/contributor_center/origin")
            data object OriginQueue : ContributorCenter

            /** Verify, edit, link or merge one origin work. @since 261204 */
            @Serializable
            @SerialName("/contributor_center/origin/work")
            data class OriginWorkReview(val id: Long) : ContributorCenter

            /** Verify, edit or merge one origin artist. @since 261204 */
            @Serializable
            @SerialName("/contributor_center/origin/artist")
            data class OriginArtistReview(val id: Long) : ContributorCenter
        }

        @Serializable
        @SerialName("/search")
        data class Search(
            val query: String,
            val type: SearchViewModel.SearchType = SearchViewModel.SearchType.SONG
        ) : Root

        /** An artist from the origin database, with their works and the songs derived from them. @since 261201 */
        @Serializable
        @SerialName("/origin/artist")
        data class OriginArtist(val id: Long) : Root

        /** One work from the origin database and the songs derived from it. @since 261201 */
        @Serializable
        @SerialName("/origin/work")
        data class OriginWork(val id: Long) : Root

        /**
         * The phone's third tab: who's signed in, their library, and the ways into everything
         * that isn't the home page or the square.
         *
         * @since 261110
         */
        @Serializable
        @SerialName("/me")
        data object Me : Root

        @Serializable
        @SerialName("/space")
        data object UserSpace : Root

        @Serializable
        @SerialName("/user_space")
        data class PublicUserSpace(val userId: Long) : Root

        @Serializable
        @SerialName("/edit_profile")
        data object EditProfile : Root

        @Serializable
        @SerialName("/settings")
        data object Settings : Root

        @Serializable
        @SerialName("/changelog")
        data object Changelog : Root

        @Serializable
        @SerialName("/following")
        data object FollowingList : Root

        @Serializable
        @SerialName("/followers")
        data object FollowersList : Root

        @Serializable
        @SerialName("/settings/devices")
        data object DeviceManagement : Root

        /** @since 261105 */
        @Serializable
        @SerialName("/settings/change_email")
        data object ChangeEmail : Root

        /** @since 261005 */
        @Serializable
        @SerialName("/notifications")
        data object Notifications : Root

        /** @since 261005 */
        @Serializable
        @SerialName("/notifications/detail")
        data class NotificationDetail(val notificationId: String) : Root

        /** @since 261006 */
        @Serializable
        @SerialName("/messages")
        data object Messages : Root

        /** @since 261006 */
        @Serializable
        @SerialName("/messages/likes")
        data object ReceivedLikes : Root

        /** @since 261006 */
        @Serializable
        @SerialName("/messages/followers")
        data object NewFollowers : Root

        /** @since 261021 */
        @Serializable
        @SerialName("/messages/replies")
        data object ReceivedReplies : Root

        /** @since 261216 */
        @Serializable
        @SerialName("/messages/mentions")
        data object ReceivedMentions : Root

        /** @since 261031 */
        @Serializable
        @SerialName("/song/comments")
        data class SongComments(val songDisplayId: String) : Root
    }

    @Serializable
    @SerialName("/auth")
    data class Auth(
        val initialLogin: Boolean = true,
        /** Optional referral/entry scene from external links (e.g. `website.song_page`). @since 261217 */
        val source: String? = null,
        /** Optional referred song ID when opened from a song preview / share URL. @since 261217 */
        val songId: Long? = null,
        /** Optional inviter user ID for referral attribution. @since 261217 */
        val inviterUid: Long? = null,
    ) : Route

    @Serializable
    @SerialName("/forget_password")
    data object ForgetPassword : Route
}