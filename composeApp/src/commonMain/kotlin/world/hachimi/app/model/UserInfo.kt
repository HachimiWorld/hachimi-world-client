package world.hachimi.app.model

data class UserInfo(
    val uid: Long,
    val name: String,
    val avatarUrl: String?,
    /** @since 261218 */
    val isCreator: Boolean = false,
)