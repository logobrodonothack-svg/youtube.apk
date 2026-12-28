package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.VideoCatalog
import com.example.data.firebase.YouTubeRepository
import com.example.data.model.AppTab
import com.example.data.model.ChannelDestination
import com.example.data.model.ChannelInfo
import com.example.data.model.ChannelTab
import com.example.data.model.CreateDestination
import com.example.data.model.Playlist
import com.example.data.model.PlaylistTarget
import com.example.data.model.PlaylistVisibility
import com.example.data.model.PostMediaType
import com.example.data.model.SavedVideo
import com.example.data.model.Story
import com.example.data.model.StoryComment
import com.example.data.model.StoryUploadStatus
import com.example.data.model.Subscription
import com.example.data.model.ThemePreference
import com.example.data.model.UiState
import com.example.data.model.UploadedVideo
import com.example.data.model.UserComment
import com.example.data.model.UserPost
import com.example.data.model.UserProfile
import com.example.data.model.VideoItem
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class YouTubeViewModel(
    private val repository: YouTubeRepository,
    val currentUserId: String,
    initialUser: FirebaseUser,
) : ViewModel() {

    private companion object {
        const val TAG = "YouTubeVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    val userEmail: String? = initialUser.email
    val userPhotoUrl: String? = initialUser.photoUrl?.toString()
    val fallbackDisplayName: String = initialUser.displayName?.takeIf { it.isNotBlank() }
        ?: initialUser.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "Creator"

    // Two-tier Flow unwrapping helper matching Firestore lifecycle contract
    private fun <T> observeAsUiState(
        flow: kotlinx.coroutines.flow.Flow<T>,
        label: String,
        initial: UiState<T> = UiState.Loading,
    ): StateFlow<UiState<T>> = flow
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing $label", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to sync $label"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = initial,
        )

    val profileState: StateFlow<UiState<UserProfile?>> =
        observeAsUiState(repository.observeProfile(currentUserId), "profile")

    val savedVideosState: StateFlow<UiState<List<SavedVideo>>> =
        observeAsUiState(repository.observeSavedVideos(currentUserId), "saved videos")

    val subscriptionsState: StateFlow<UiState<List<Subscription>>> =
        observeAsUiState(repository.observeSubscriptions(currentUserId), "subscriptions")

    val playlistsState: StateFlow<UiState<List<Playlist>>> =
        observeAsUiState(repository.observePlaylists(currentUserId), "playlists")

    val commentsState: StateFlow<UiState<List<UserComment>>> =
        observeAsUiState(repository.observeComments(currentUserId), "comments")

    val uploadedVideosState: StateFlow<UiState<List<UploadedVideo>>> =
        observeAsUiState(repository.observeUploadedVideos(currentUserId), "uploaded videos")

    val postsState: StateFlow<UiState<List<UserPost>>> =
        observeAsUiState(repository.observePosts(currentUserId), "posts")

    val storiesState: StateFlow<UiState<List<Story>>> =
        observeAsUiState(repository.observeStories(currentUserId), "stories")

    private val _storyViewerOpen = MutableStateFlow(false)
    val storyViewerOpen: StateFlow<Boolean> = _storyViewerOpen.asStateFlow()

    private val _storyViewerStartId = MutableStateFlow<String?>(null)
    val storyViewerStartId: StateFlow<String?> = _storyViewerStartId.asStateFlow()

    private val _activeStoryIdForComments = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeStoryCommentsState: StateFlow<List<StoryComment>> =
        _activeStoryIdForComments
            .flatMapLatest { storyId ->
                if (storyId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeStoryComments(currentUserId, storyId)
                    .catch { emit(emptyList()) }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    private val _storyUploadStatus = MutableStateFlow<StoryUploadStatus?>(null)
    val storyUploadStatus: StateFlow<StoryUploadStatus?> = _storyUploadStatus.asStateFlow()

    private var uploadBannerJob: Job? = null

    private val _createDestination = MutableStateFlow<CreateDestination?>(null)
    val createDestination: StateFlow<CreateDestination?> = _createDestination.asStateFlow()

    private val _newPlaylistSheetOpen = MutableStateFlow(false)
    val newPlaylistSheetOpen: StateFlow<Boolean> = _newPlaylistSheetOpen.asStateFlow()

    private val _channelDestination = MutableStateFlow<ChannelDestination?>(null)
    val channelDestination: StateFlow<ChannelDestination?> = _channelDestination.asStateFlow()

    private val _selectedChannelTab = MutableStateFlow(ChannelTab.HOME)
    val selectedChannelTab: StateFlow<ChannelTab> = _selectedChannelTab.asStateFlow()

    // Navigation & UI state
    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchOpen = MutableStateFlow(false)
    val searchOpen: StateFlow<Boolean> = _searchOpen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedPlaylist = MutableStateFlow<PlaylistTarget?>(null)
    val selectedPlaylist: StateFlow<PlaylistTarget?> = _selectedPlaylist.asStateFlow()

    private val _activeVideo = MutableStateFlow<VideoItem?>(null)
    val activeVideo: StateFlow<VideoItem?> = _activeVideo.asStateFlow()

    private val _playerExpanded = MutableStateFlow(false)
    val playerExpanded: StateFlow<Boolean> = _playerExpanded.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playbackSeconds = MutableStateFlow(0)
    val playbackSeconds: StateFlow<Int> = _playbackSeconds.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _playlistPickerVideo = MutableStateFlow<VideoItem?>(null)
    val playlistPickerVideo: StateFlow<VideoItem?> = _playlistPickerVideo.asStateFlow()

    private val _createSheetOpen = MutableStateFlow(false)
    val createSheetOpen: StateFlow<Boolean> = _createSheetOpen.asStateFlow()

    private val _notificationsSheetOpen = MutableStateFlow(false)
    val notificationsSheetOpen: StateFlow<Boolean> = _notificationsSheetOpen.asStateFlow()

    private val _selectedSubscriptionChannelId = MutableStateFlow<String?>(null)
    val selectedSubscriptionChannelId: StateFlow<String?> = _selectedSubscriptionChannelId.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            val result = repository.ensureUserProfile(initialUser)
            if (result.isFailure) {
                Log.w(TAG, "Profile sync warning: ${result.exceptionOrNull()?.message}")
            }
        }

        // Simulated playback timer that advances while playing and persists progress periodically
        viewModelScope.launch {
            var tickCount = 0
            while (true) {
                delay(1000L)
                val video = _activeVideo.value
                if (video != null && _isPlaying.value) {
                    val step = (_playbackSpeed.value).toInt().coerceAtLeast(1)
                    val next = (_playbackSeconds.value + step).coerceAtMost(video.durationSeconds)
                    _playbackSeconds.value = next
                    tickCount++
                    if (tickCount % 15 == 0 && video.durationSeconds > 0) {
                        val pct = ((next.toFloat() / video.durationSeconds) * 100f).toInt().coerceIn(0, 100)
                        persistHistoryProgress(video, pct)
                    }
                    if (next >= video.durationSeconds) {
                        _isPlaying.value = false
                    }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _searchOpen.value = false
        _selectedPlaylist.value = null
        _channelDestination.value = null
        _playerExpanded.value = false
        _selectedTab.value = tab
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun openSearch() {
        _searchOpen.value = true
    }

    fun closeSearch() {
        _searchOpen.value = false
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openPlaylist(target: PlaylistTarget) {
        _playerExpanded.value = false
        _selectedPlaylist.value = target
    }

    fun closePlaylist() {
        _selectedPlaylist.value = null
    }

    fun setCreateSheetOpen(open: Boolean) {
        _createSheetOpen.value = open
    }

    fun openUploadVideoPage() {
        _createSheetOpen.value = false
        _playerExpanded.value = false
        _searchOpen.value = false
        _selectedPlaylist.value = null
        _createDestination.value = CreateDestination.UploadVideo
    }

    fun openCreatePostPage() {
        _createSheetOpen.value = false
        _playerExpanded.value = false
        _searchOpen.value = false
        _selectedPlaylist.value = null
        _createDestination.value = CreateDestination.CreatePost
    }

    fun closeCreatePage() {
        _createDestination.value = null
    }

    fun setNewPlaylistSheetOpen(open: Boolean) {
        _createSheetOpen.value = false
        _newPlaylistSheetOpen.value = open
    }

    fun openCreateChannel() {
        _createSheetOpen.value = false
        _playerExpanded.value = false
        _searchOpen.value = false
        _selectedPlaylist.value = null
        _channelDestination.value = ChannelDestination.CreateChannel
    }

    fun openChannelPage(initialTab: ChannelTab = ChannelTab.HOME) {
        _createSheetOpen.value = false
        _playerExpanded.value = false
        _searchOpen.value = false
        _selectedPlaylist.value = null
        _selectedChannelTab.value = initialTab
        _channelDestination.value = ChannelDestination.ChannelPage
    }

    fun openEditChannel() {
        _createSheetOpen.value = false
        _playerExpanded.value = false
        _channelDestination.value = ChannelDestination.EditChannel
    }

    fun selectChannelTab(tab: ChannelTab) {
        _selectedChannelTab.value = tab
    }

    fun closeChannelDestination() {
        _channelDestination.value = when (_channelDestination.value) {
            ChannelDestination.EditChannel -> ChannelDestination.ChannelPage
            else -> null
        }
    }

    fun createChannel(
        channelName: String,
        channelHandle: String,
        channelUrl: String,
        channelDescription: String,
        profileImageUri: String?,
        bannerImageUri: String?,
    ) {
        viewModelScope.launch {
            val result = repository.saveChannel(
                channelName = channelName,
                channelHandle = channelHandle,
                channelUrl = channelUrl,
                channelDescription = channelDescription,
                profileImageUri = profileImageUri,
                bannerImageUri = bannerImageUri,
            )
            if (result.isSuccess) {
                _selectedChannelTab.value = ChannelTab.HOME
                _channelDestination.value = ChannelDestination.ChannelPage
                emitMessage("Channel \"$channelName\" created!")
            } else {
                emitMessage("Could not create channel. Check name and handle.")
            }
        }
    }

    fun saveChannelEdits(
        channelName: String,
        channelHandle: String,
        channelUrl: String,
        channelDescription: String,
        profileImageUri: String?,
        bannerImageUri: String?,
    ) {
        viewModelScope.launch {
            val result = repository.saveChannel(
                channelName = channelName,
                channelHandle = channelHandle,
                channelUrl = channelUrl,
                channelDescription = channelDescription,
                profileImageUri = profileImageUri,
                bannerImageUri = bannerImageUri,
            )
            if (result.isSuccess) {
                _channelDestination.value = ChannelDestination.ChannelPage
                emitMessage("Channel updated")
            } else {
                emitMessage("Could not save channel changes")
            }
        }
    }

    fun setNotificationsSheetOpen(open: Boolean) {
        _notificationsSheetOpen.value = open
    }

    fun openPlaylistPicker(video: VideoItem) {
        _playlistPickerVideo.value = video
    }

    fun closePlaylistPicker() {
        _playlistPickerVideo.value = null
    }

    fun selectSubscriptionChannel(channelId: String?) {
        _selectedSubscriptionChannelId.value = channelId
    }

    fun openVideo(video: VideoItem, expand: Boolean = true) {
        val currentSaved = savedVideoMap().get(video.id)
        val initialSeconds = if (currentSaved != null && currentSaved.progressPercent in 1..95 && !video.live) {
            ((currentSaved.progressPercent / 100f) * video.durationSeconds).toInt()
        } else {
            0
        }
        _activeVideo.value = video
        _playbackSeconds.value = initialSeconds
        _isPlaying.value = true
        _playerExpanded.value = expand
        val pct = if (video.durationSeconds > 0) {
            ((initialSeconds.toFloat() / video.durationSeconds) * 100f).toInt().coerceIn(5, 100)
        } else 5
        persistHistoryProgress(video, pct)
    }

    fun minimizePlayer() {
        _playerExpanded.value = false
    }

    fun expandPlayer() {
        if (_activeVideo.value != null) {
            _playerExpanded.value = true
        }
    }

    fun closeMiniPlayer() {
        val video = _activeVideo.value
        if (video != null && video.durationSeconds > 0) {
            val pct = ((_playbackSeconds.value.toFloat() / video.durationSeconds) * 100f).toInt().coerceIn(0, 100)
            persistHistoryProgress(video, pct)
        }
        _isPlaying.value = false
        _playerExpanded.value = false
        _activeVideo.value = null
    }

    fun togglePlayPause() {
        val video = _activeVideo.value ?: return
        if (!_isPlaying.value && _playbackSeconds.value >= video.durationSeconds) {
            _playbackSeconds.value = 0
        }
        _isPlaying.value = !_isPlaying.value
    }

    fun seekToSeconds(seconds: Int) {
        val video = _activeVideo.value ?: return
        val clamped = seconds.coerceIn(0, video.durationSeconds)
        _playbackSeconds.value = clamped
        val pct = if (video.durationSeconds > 0) {
            ((clamped.toFloat() / video.durationSeconds) * 100f).toInt().coerceIn(0, 100)
        } else 0
        persistHistoryProgress(video, pct)
    }

    fun skipBy(deltaSeconds: Int) {
        seekToSeconds(_playbackSeconds.value + deltaSeconds)
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f)
        val idx = speeds.indexOf(_playbackSpeed.value)
        _playbackSpeed.value = speeds[(idx + 1) % speeds.size]
    }

    private fun savedVideoMap(): Map<String, SavedVideo> {
        val current = savedVideosState.value
        return if (current is UiState.Success) {
            current.data.associateBy { it.videoId }
        } else emptyMap()
    }

    private fun currentSubscriptionMap(): Map<String, Subscription> {
        val current = subscriptionsState.value
        return if (current is UiState.Success) {
            current.data.associateBy { it.channelId }
        } else emptyMap()
    }

    private fun persistHistoryProgress(video: VideoItem, progressPercent: Int) {
        viewModelScope.launch {
            repository.upsertSavedVideo(
                video = video,
                watched = true,
                progressPercent = progressPercent.coerceIn(0, 100),
            )
        }
    }

    fun toggleLike(video: VideoItem) {
        val existing = savedVideoMap()[video.id]
        val nextLiked = !(existing?.liked ?: false)
        viewModelScope.launch {
            val result = repository.upsertSavedVideo(
                video = video,
                liked = nextLiked,
                disliked = if (nextLiked) false else existing?.disliked ?: false,
            )
            if (result.isSuccess) {
                emitMessage(if (nextLiked) "Added to Liked videos" else "Removed from Liked videos")
            } else {
                emitMessage("Could not update like status")
            }
        }
    }

    fun toggleDislike(video: VideoItem) {
        val existing = savedVideoMap()[video.id]
        val nextDisliked = !(existing?.disliked ?: false)
        viewModelScope.launch {
            val result = repository.upsertSavedVideo(
                video = video,
                disliked = nextDisliked,
                liked = if (nextDisliked) false else existing?.liked ?: false,
            )
            if (result.isFailure) {
                emitMessage("Could not update feedback")
            }
        }
    }

    fun toggleWatchLater(video: VideoItem) {
        val existing = savedVideoMap()[video.id]
        val next = !(existing?.watchLater ?: false)
        viewModelScope.launch {
            val result = repository.upsertSavedVideo(
                video = video,
                watchLater = next,
            )
            if (result.isSuccess) {
                emitMessage(if (next) "Saved to Watch later" else "Removed from Watch later")
            } else {
                emitMessage("Could not update Watch later")
            }
        }
    }

    fun removeFromHistory(videoId: String) {
        viewModelScope.launch {
            val result = repository.removeFromHistory(videoId)
            if (result.isSuccess) {
                emitMessage("Removed from watch history")
            } else {
                emitMessage("Could not remove from history")
            }
        }
    }

    fun toggleSubscribe(channel: ChannelInfo) {
        val isSub = currentSubscriptionMap().containsKey(channel.id)
        viewModelScope.launch {
            val result = if (isSub) {
                repository.unsubscribe(channel.id)
            } else {
                repository.subscribe(channel)
            }
            if (result.isSuccess) {
                emitMessage(
                    if (isSub) "Unsubscribed from ${channel.name}"
                    else "Subscribed to ${channel.name}"
                )
            } else {
                emitMessage("Could not update subscription")
            }
        }
    }

    fun toggleSubscriptionBell(channelId: String) {
        val sub = currentSubscriptionMap()[channelId] ?: return
        val next = !sub.bellEnabled
        viewModelScope.launch {
            val result = repository.toggleSubscriptionBell(channelId, next)
            if (result.isSuccess) {
                emitMessage(if (next) "All notifications turned on" else "Notifications paused")
            } else {
                emitMessage("Could not update notifications")
            }
        }
    }

    fun createPlaylist(
        name: String,
        description: String,
        visibility: PlaylistVisibility,
        initialVideoId: String? = null,
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            emitMessage("Please enter a playlist name")
            return
        }
        viewModelScope.launch {
            val result = repository.createPlaylist(cleanName, description, visibility, initialVideoId)
            if (result.isSuccess) {
                emitMessage("Playlist \"$cleanName\" created")
            } else {
                emitMessage("Could not create playlist")
            }
        }
    }

    fun toggleVideoInPlaylist(playlist: Playlist, videoId: String) {
        val updated = if (playlist.videoIds.contains(videoId)) {
            playlist.videoIds - videoId
        } else {
            if (playlist.videoIds.size >= 50) {
                emitMessage("Playlist limit of 50 videos reached")
                return
            }
            playlist.videoIds + videoId
        }
        val added = !playlist.videoIds.contains(videoId)
        viewModelScope.launch {
            val result = repository.updatePlaylistVideos(playlist.id, updated)
            if (result.isSuccess) {
                emitMessage(if (added) "Saved to ${playlist.name}" else "Removed from ${playlist.name}")
            } else {
                emitMessage("Could not update playlist")
            }
        }
    }

    fun updatePlaylistMeta(
        playlistId: String,
        name: String,
        description: String,
        visibility: PlaylistVisibility,
    ) {
        viewModelScope.launch {
            val result = repository.updatePlaylistMeta(playlistId, name, description, visibility)
            if (result.isSuccess) {
                emitMessage("Playlist updated")
            } else {
                emitMessage("Could not update playlist")
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            val result = repository.deletePlaylist(playlistId)
            if (result.isSuccess) {
                _selectedPlaylist.value = null
                emitMessage("Playlist deleted")
            } else {
                emitMessage("Could not delete playlist")
            }
        }
    }

    fun addComment(videoId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val profile = (profileState.value as? UiState.Success)?.data
        val authorName = profile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName
        val authorHandle = profile?.handle?.ifBlank { "@creator" } ?: "@creator"
        viewModelScope.launch {
            val result = repository.addComment(videoId, authorName, authorHandle, clean)
            if (result.isSuccess) {
                emitMessage("Comment posted")
            } else {
                emitMessage("Could not post comment")
            }
        }
    }

    fun likeComment(comment: UserComment) {
        viewModelScope.launch {
            repository.likeUserComment(comment.id, comment.likesCount + 1L)
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            val result = repository.deleteComment(commentId)
            if (result.isSuccess) {
                emitMessage("Comment deleted")
            } else {
                emitMessage("Could not delete comment")
            }
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String) {
        viewModelScope.launch {
            val result = repository.updateProfile(displayName, handle, bio)
            if (result.isSuccess) {
                emitMessage("Account profile updated")
            } else {
                emitMessage("Could not update profile")
            }
        }
    }

    fun updateThemePreference(pref: ThemePreference) {
        viewModelScope.launch {
            repository.updatePreferences(themePreference = pref)
        }
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences(notificationsEnabled = enabled)
        }
    }

    fun updateAutoplayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences(autoplayEnabled = enabled)
        }
    }

    fun publishUploadedVideo(
        title: String,
        description: String,
        videoUri: String,
        durationLabel: String,
        fileName: String?,
        sizeLabel: String?,
        category: String,
        visibility: PlaylistVisibility,
    ) {
        viewModelScope.launch {
            val result = repository.publishUploadedVideo(
                title = title,
                description = description,
                videoUri = videoUri,
                durationLabel = durationLabel,
                fileName = fileName,
                sizeLabel = sizeLabel,
                category = category,
                visibility = visibility,
            )
            if (result.isSuccess) {
                _createDestination.value = null
                _selectedTab.value = AppTab.YOU
                emitMessage("Video published to your channel")
            } else {
                emitMessage("Could not publish video")
            }
        }
    }

    fun deleteUploadedVideo(videoId: String) {
        viewModelScope.launch {
            val result = repository.deleteUploadedVideo(videoId)
            if (result.isSuccess) {
                emitMessage("Uploaded video removed")
            } else {
                emitMessage("Could not remove video")
            }
        }
    }

    fun publishPost(
        caption: String,
        mediaItems: List<Pair<String, PostMediaType>>,
        visibility: PlaylistVisibility,
    ) {
        viewModelScope.launch {
            val result = repository.publishPost(caption, mediaItems, visibility)
            if (result.isSuccess) {
                _createDestination.value = null
                _selectedTab.value = AppTab.YOU
                emitMessage("Post published with ${mediaItems.size} media item(s)")
            } else {
                emitMessage("Could not publish post")
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val result = repository.deletePost(postId)
            if (result.isSuccess) {
                emitMessage("Post deleted")
            } else {
                emitMessage("Could not delete post")
            }
        }
    }

    // --- STORIES (Add to your story, Uploading banner with VIEW, View Story, Like, Comments, More) ---

    fun openAddStoryPage() {
        _createSheetOpen.value = false
        _playerExpanded.value = false
        _searchOpen.value = false
        _selectedPlaylist.value = null
        _storyViewerOpen.value = false
        _createDestination.value = CreateDestination.AddStory
    }

    fun publishStory(
        mediaUri: String,
        mediaType: PostMediaType,
        caption: String,
        durationSeconds: Int,
    ) {
        _createDestination.value = null
        uploadBannerJob?.cancel()
        uploadBannerJob = viewModelScope.launch {
            _storyUploadStatus.value = StoryUploadStatus.Uploading(
                mediaUri = mediaUri,
                mediaType = mediaType,
                progress = 0.2f,
            )
            delay(250L)
            _storyUploadStatus.value = StoryUploadStatus.Uploading(
                mediaUri = mediaUri,
                mediaType = mediaType,
                progress = 0.62f,
            )
            val result = repository.publishStory(
                mediaUri = mediaUri,
                mediaType = mediaType,
                caption = caption,
                durationSeconds = durationSeconds,
            )
            if (result.isSuccess) {
                val newStoryId = result.getOrThrow()
                _storyUploadStatus.value = StoryUploadStatus.Uploaded(
                    storyId = newStoryId,
                    mediaUri = mediaUri,
                    mediaType = mediaType,
                )
                // Auto-dismiss banner after 8s if user doesn't tap VIEW
                delay(8000L)
                if (_storyUploadStatus.value is StoryUploadStatus.Uploaded) {
                    _storyUploadStatus.value = null
                }
            } else {
                _storyUploadStatus.value = null
                emitMessage("Could not upload story")
            }
        }
    }

    fun dismissStoryUploadBanner() {
        uploadBannerJob?.cancel()
        _storyUploadStatus.value = null
    }

    fun openStoryViewer(startStoryId: String? = null) {
        _storyUploadStatus.value = null
        _playerExpanded.value = false
        _storyViewerStartId.value = startStoryId
        _activeStoryIdForComments.value = startStoryId
        _storyViewerOpen.value = true
    }

    fun closeStoryViewer() {
        _storyViewerOpen.value = false
        _storyViewerStartId.value = null
        _activeStoryIdForComments.value = null
    }

    fun setActiveStoryForComments(storyId: String?) {
        _activeStoryIdForComments.value = storyId
    }

    fun toggleStoryLike(story: Story) {
        val nextLiked = !story.liked
        val nextCount = if (nextLiked) story.likesCount + 1L else (story.likesCount - 1L).coerceAtLeast(0L)
        viewModelScope.launch {
            val result = repository.toggleStoryLike(story.id, nextLiked, nextCount)
            if (result.isFailure) {
                emitMessage("Could not update story like")
            }
        }
    }

    fun addStoryComment(storyId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val profile = (profileState.value as? UiState.Success)?.data
        val authorName = profile?.channelName?.takeIf { it.isNotBlank() }
            ?: profile?.displayName?.ifBlank { fallbackDisplayName }
            ?: fallbackDisplayName
        val authorHandle = profile?.channelHandle?.takeIf { it.isNotBlank() }
            ?: profile?.handle?.ifBlank { "@creator" }
            ?: "@creator"
        viewModelScope.launch {
            val result = repository.addStoryComment(storyId, authorName, authorHandle, clean)
            if (result.isSuccess) {
                emitMessage("Comment added to story")
            } else {
                emitMessage("Could not add comment")
            }
        }
    }

    fun deleteStoryComment(storyId: String, commentId: String) {
        viewModelScope.launch {
            val result = repository.deleteStoryComment(storyId, commentId)
            if (result.isFailure) {
                emitMessage("Could not delete comment")
            }
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            val result = repository.deleteStory(storyId)
            if (result.isSuccess) {
                emitMessage("Story deleted")
            } else {
                emitMessage("Could not delete story")
            }
        }
    }

    fun emitMessage(msg: String) {
        viewModelScope.launch {
            _messages.emit(msg)
        }
    }

    fun historyVideosSorted(savedList: List<SavedVideo>): List<Pair<VideoItem, SavedVideo>> =
        savedList
            .filter { it.watched }
            .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            .mapNotNull { saved ->
                VideoCatalog.findById(saved.videoId)?.let { it to saved }
            }
}
