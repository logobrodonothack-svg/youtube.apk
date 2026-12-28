package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromRaw(raw: String?): ThemePreference =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class PlaylistVisibility(val label: String) {
    PRIVATE("Private"),
    UNLISTED("Unlisted"),
    PUBLIC("Public");

    companion object {
        fun fromRaw(raw: String?): PlaylistVisibility =
            entries.firstOrNull { it.name == raw } ?: PRIVATE
    }
}

enum class AppTab(val label: String) {
    HOME("Home"),
    SHORTS("Shorts"),
    SUBSCRIPTIONS("Subscriptions"),
    YOU("You"),
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val bio: String? = null,
    val channelCreated: Boolean = false,
    val channelName: String? = null,
    val channelHandle: String? = null,
    val channelUrl: String? = null,
    val channelDescription: String? = null,
    val profileImageUri: String? = null,
    val bannerImageUri: String? = null,
    val themePreference: String = ThemePreference.SYSTEM.name,
    val notificationsEnabled: Boolean = true,
    val autoplayEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedVideo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val title: String = "",
    val channelName: String = "",
    val channelHandle: String = "",
    val duration: String = "",
    val viewsLabel: String = "",
    val category: String = "",
    val liked: Boolean = false,
    val disliked: Boolean = false,
    val watchLater: Boolean = false,
    val watched: Boolean = false,
    val progressPercent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Subscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "",
    val channelName: String = "",
    val channelHandle: String = "",
    val subscribersLabel: String = "",
    val bellEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String? = null,
    val visibility: String = PlaylistVisibility.PRIVATE.name,
    val videoIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class ThumbnailStyle {
    SYNTH_WAVE,
    CODE_STUDIO,
    MOUNTAIN_HORIZON,
    CITY_NIGHT,
    CULINARY_GLOW,
    GAMING_ARENA,
    PODCAST_MIC,
    MUSIC_VINYL,
    LIVE_STAGE,
    TRAVEL_COAST,
    SPORTS_COURT,
    MINIMAL_TECH,
}

data class ChannelInfo(
    val id: String,
    val name: String,
    val handle: String,
    val subscribersLabel: String,
    val initials: String,
    val accentHex: Long,
    val verified: Boolean = true,
)

data class VideoItem(
    val id: String,
    val title: String,
    val description: String,
    val channel: ChannelInfo,
    val duration: String,
    val durationSeconds: Int,
    val viewsLabel: String,
    val publishedAgo: String,
    val category: String,
    val likesCount: Int,
    val commentsCount: Int,
    val live: Boolean = false,
    val shortVideo: Boolean = false,
    val thumbnailStyle: ThumbnailStyle,
    val badgeText: String = "",
    val tags: List<String> = emptyList(),
)

data class CommunityComment(
    val id: String,
    val videoId: String,
    val authorName: String,
    val authorHandle: String,
    val text: String,
    val likesLabel: String,
    val postedAgo: String,
    val accentHex: Long,
)

data class NotificationItem(
    val id: String,
    val channel: ChannelInfo,
    val title: String,
    val videoId: String,
    val timeAgo: String,
    val unread: Boolean,
)

sealed interface PlaylistTarget {
    data object LikedVideos : PlaylistTarget
    data object WatchLater : PlaylistTarget
    data class Custom(val playlistId: String) : PlaylistTarget
}

enum class PostMediaType {
    IMAGE,
    VIDEO;

    companion object {
        fun fromRaw(raw: String?): PostMediaType =
            entries.firstOrNull { it.name == raw } ?: IMAGE
    }
}

sealed interface CreateDestination {
    data object Hub : CreateDestination
    data object UploadVideo : CreateDestination
    data object CreatePost : CreateDestination
    data object AddStory : CreateDestination
}

enum class ChannelTab(val label: String) {
    HOME("Home"),
    VIDEOS("Videos"),
    PLAYLISTS("Playlists"),
    POSTS("Posts"),
}

sealed interface ChannelDestination {
    data object CreateChannel : ChannelDestination
    data object ChannelPage : ChannelDestination
    data object EditChannel : ChannelDestination
}

@Keep
@IgnoreExtraProperties
data class UploadedVideo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val videoUri: String = "",
    val durationLabel: String = "0:00",
    val fileName: String? = null,
    val sizeLabel: String? = null,
    val category: String = "Tech",
    val visibility: String = PlaylistVisibility.PUBLIC.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val caption: String = "",
    val mediaUris: List<String> = emptyList(),
    val mediaTypes: List<String> = emptyList(),
    val visibility: String = PlaylistVisibility.PUBLIC.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaUri: String = "",
    val mediaType: String = PostMediaType.IMAGE.name,
    val caption: String = "",
    val durationSeconds: Long = 5L,
    val likesCount: Long = 0L,
    val liked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StoryComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storyId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface StoryUploadStatus {
    data class Uploading(
        val mediaUri: String,
        val mediaType: PostMediaType,
        val progress: Float,
    ) : StoryUploadStatus

    data class Uploaded(
        val storyId: String,
        val mediaUri: String,
        val mediaType: PostMediaType,
    ) : StoryUploadStatus
}
