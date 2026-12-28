package com.example.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.catalog.VideoCatalog
import com.example.data.firebase.YouTubeRepository
import com.example.data.model.AppTab
import com.example.data.model.ChannelDestination
import com.example.data.model.CreateDestination
import com.example.data.model.PlaylistTarget
import com.example.data.model.ThemePreference
import com.example.data.model.UiState
import com.example.data.model.VideoItem
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.UserAvatar
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AddStoryScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChannelEditorScreen
import com.example.ui.screens.ChannelPageScreen
import com.example.ui.screens.CreateHubBottomSheet
import com.example.ui.screens.CreatePlaylistBottomSheet
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsBottomSheet
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistPickerBottomSheet
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.ShortsScreen
import com.example.ui.screens.StoryUploadBanner
import com.example.ui.screens.StoryViewerScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.UploadVideoScreen
import com.example.ui.theme.YouTubeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun YouTubeAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        YouTubeTheme {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        key(user.uid) {
            AuthenticatedYouTubeShell(
                user = user,
                onSignedOut = { currentUser = Firebase.auth.currentUser },
            )
        }
    }
}

@Composable
private fun AuthenticatedYouTubeShell(
    user: FirebaseUser,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: YouTubeViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                YouTubeViewModel(
                    repository = YouTubeRepository(db),
                    currentUserId = user.uid,
                    initialUser = user,
                )
            }
        },
    )

    val profileUi by vm.profileState.collectAsStateWithLifecycle()
    val savedVideosUi by vm.savedVideosState.collectAsStateWithLifecycle()
    val subscriptionsUi by vm.subscriptionsState.collectAsStateWithLifecycle()
    val playlistsUi by vm.playlistsState.collectAsStateWithLifecycle()
    val commentsUi by vm.commentsState.collectAsStateWithLifecycle()
    val uploadedVideosUi by vm.uploadedVideosState.collectAsStateWithLifecycle()
    val postsUi by vm.postsState.collectAsStateWithLifecycle()
    val storiesUi by vm.storiesState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
    val savedVideosList = (savedVideosUi as? UiState.Success)?.data.orEmpty()
    val savedVideosMap = remember(savedVideosList) { savedVideosList.associateBy { it.videoId } }
    val subscriptionsList = (subscriptionsUi as? UiState.Success)?.data.orEmpty()
    val subscriptionsMap = remember(subscriptionsList) { subscriptionsList.associateBy { it.channelId } }
    val playlistsList = (playlistsUi as? UiState.Success)?.data.orEmpty()
    val commentsList = (commentsUi as? UiState.Success)?.data.orEmpty()
    val uploadedVideosList = (uploadedVideosUi as? UiState.Success)?.data.orEmpty()
    val postsList = (postsUi as? UiState.Success)?.data.orEmpty()
    val storiesList = (storiesUi as? UiState.Success)?.data.orEmpty()
    val activeStoryComments by vm.activeStoryCommentsState.collectAsStateWithLifecycle()
    val storyViewerOpen by vm.storyViewerOpen.collectAsStateWithLifecycle()
    val storyViewerStartId by vm.storyViewerStartId.collectAsStateWithLifecycle()
    val storyUploadStatus by vm.storyUploadStatus.collectAsStateWithLifecycle()

    val themePref = ThemePreference.fromRaw(profile?.themePreference)
    val isDark = when (themePref) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val searchOpen by vm.searchOpen.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedPlaylist by vm.selectedPlaylist.collectAsStateWithLifecycle()
    val activeVideo by vm.activeVideo.collectAsStateWithLifecycle()
    val playerExpanded by vm.playerExpanded.collectAsStateWithLifecycle()
    val isPlaying by vm.isPlaying.collectAsStateWithLifecycle()
    val playbackSeconds by vm.playbackSeconds.collectAsStateWithLifecycle()
    val playbackSpeed by vm.playbackSpeed.collectAsStateWithLifecycle()
    val playlistPickerVideo by vm.playlistPickerVideo.collectAsStateWithLifecycle()
    val createSheetOpen by vm.createSheetOpen.collectAsStateWithLifecycle()
    val newPlaylistSheetOpen by vm.newPlaylistSheetOpen.collectAsStateWithLifecycle()
    val createDestination by vm.createDestination.collectAsStateWithLifecycle()
    val channelDestination by vm.channelDestination.collectAsStateWithLifecycle()
    val selectedChannelTab by vm.selectedChannelTab.collectAsStateWithLifecycle()
    val notificationsSheetOpen by vm.notificationsSheetOpen.collectAsStateWithLifecycle()
    val selectedSubChannelId by vm.selectedSubscriptionChannelId.collectAsStateWithLifecycle()

    val displayName = profile?.channelName?.takeIf { it.isNotBlank() }
        ?: profile?.displayName?.ifBlank { vm.fallbackDisplayName }
        ?: vm.fallbackDisplayName
    val photoUrl = profile?.profileImageUri?.takeIf { it.isNotBlank() }
        ?: profile?.photoUrl
        ?: vm.userPhotoUrl

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val shareVideo: (VideoItem) -> Unit = { video ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, video.title)
            putExtra(Intent.EXTRA_TEXT, "Watch \"${video.title}\" by ${video.channel.name} on YouTube")
        }
        context.startActivity(Intent.createChooser(intent, "Share video"))
    }

    val handleSignOut: () -> Unit = {
        vm.closeMiniPlayer()
        signOut(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = onSignedOut,
        )
    }

    val handleSwitchAccount: () -> Unit = {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { vm.emitMessage("Switched Google account") },
            onAuthError = { msg -> vm.emitMessage(msg) },
            scope = scope,
        )
    }

    YouTubeTheme(darkTheme = isDark) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.statusBars,
                    bottomBar = {
                        if (!useRail && !playerExpanded) {
                            Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                                activeVideo?.let { video ->
                                    val progress = if (video.durationSeconds > 0) {
                                        playbackSeconds.toFloat() / video.durationSeconds.toFloat()
                                    } else 0f
                                    MiniPlayerBar(
                                        video = video,
                                        isPlaying = isPlaying,
                                        progress = progress,
                                        onExpand = vm::expandPlayer,
                                        onTogglePlayPause = vm::togglePlayPause,
                                        onClose = vm::closeMiniPlayer,
                                    )
                                }
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    tonalElevation = 0.dp,
                                ) {
                                    NavigationBarItem(
                                        selected = selectedTab == AppTab.HOME && !searchOpen && selectedPlaylist == null,
                                        onClick = { vm.selectTab(AppTab.HOME) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selectedTab == AppTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                                                contentDescription = "Home",
                                            )
                                        },
                                        label = { Text("Home") },
                                        colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent),
                                        modifier = Modifier.testTag("nav_home"),
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == AppTab.SHORTS && !searchOpen && selectedPlaylist == null,
                                        onClick = { vm.selectTab(AppTab.SHORTS) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selectedTab == AppTab.SHORTS) Icons.Filled.ElectricBolt else Icons.Outlined.ElectricBolt,
                                                contentDescription = "Shorts",
                                            )
                                        },
                                        label = { Text("Shorts") },
                                        colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent),
                                        modifier = Modifier.testTag("nav_shorts"),
                                    )
                                    NavigationBarItem(
                                        selected = false,
                                        onClick = { vm.setCreateSheetOpen(true) },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Filled.AddCircleOutline,
                                                contentDescription = "Create playlist",
                                                modifier = Modifier.size(30.dp),
                                            )
                                        },
                                        label = { Text("Create") },
                                        colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent),
                                        modifier = Modifier.testTag("nav_create"),
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == AppTab.SUBSCRIPTIONS && !searchOpen && selectedPlaylist == null,
                                        onClick = { vm.selectTab(AppTab.SUBSCRIPTIONS) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selectedTab == AppTab.SUBSCRIPTIONS) Icons.Filled.Subscriptions else Icons.Outlined.Subscriptions,
                                                contentDescription = "Subscriptions",
                                            )
                                        },
                                        label = { Text("Subs") },
                                        colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent),
                                        modifier = Modifier.testTag("nav_subscriptions"),
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == AppTab.YOU && !searchOpen && selectedPlaylist == null,
                                        onClick = { vm.selectTab(AppTab.YOU) },
                                        icon = {
                                            UserAvatar(
                                                photoUrl = photoUrl,
                                                displayName = displayName,
                                                size = 24.dp,
                                                borderColor = if (selectedTab == AppTab.YOU) MaterialTheme.colorScheme.onBackground else null,
                                            )
                                        },
                                        label = { Text("You") },
                                        colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent),
                                        modifier = Modifier.testTag("nav_you"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (useRail && !playerExpanded) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.background,
                            ) {
                                NavigationRailItem(
                                    selected = selectedTab == AppTab.HOME,
                                    onClick = { vm.selectTab(AppTab.HOME) },
                                    icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                                    label = { Text("Home") },
                                )
                                NavigationRailItem(
                                    selected = selectedTab == AppTab.SHORTS,
                                    onClick = { vm.selectTab(AppTab.SHORTS) },
                                    icon = { Icon(Icons.Filled.ElectricBolt, contentDescription = "Shorts") },
                                    label = { Text("Shorts") },
                                )
                                NavigationRailItem(
                                    selected = false,
                                    onClick = { vm.setCreateSheetOpen(true) },
                                    icon = { Icon(Icons.Filled.AddCircleOutline, contentDescription = "Create") },
                                    label = { Text("Create") },
                                )
                                NavigationRailItem(
                                    selected = selectedTab == AppTab.SUBSCRIPTIONS,
                                    onClick = { vm.selectTab(AppTab.SUBSCRIPTIONS) },
                                    icon = { Icon(Icons.Filled.Subscriptions, contentDescription = "Subscriptions") },
                                    label = { Text("Subs") },
                                )
                                NavigationRailItem(
                                    selected = selectedTab == AppTab.YOU,
                                    onClick = { vm.selectTab(AppTab.YOU) },
                                    icon = { UserAvatar(photoUrl = photoUrl, displayName = displayName, size = 24.dp) },
                                    label = { Text("You") },
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when {
                                searchOpen -> SearchScreen(
                                    query = searchQuery,
                                    onQueryChange = vm::updateSearchQuery,
                                    onBack = vm::closeSearch,
                                    onVideoClick = { vm.openVideo(it) },
                                )

                                selectedPlaylist != null -> {
                                    val target = selectedPlaylist!!
                                    PlaylistDetailScreen(
                                        target = target,
                                        savedVideos = savedVideosMap,
                                        playlists = playlistsList,
                                        onBack = vm::closePlaylist,
                                        onVideoClick = { vm.openVideo(it) },
                                        onRemoveVideo = { video ->
                                            when (target) {
                                                PlaylistTarget.LikedVideos -> vm.toggleLike(video)
                                                PlaylistTarget.WatchLater -> vm.toggleWatchLater(video)
                                                is PlaylistTarget.Custom -> playlistsList
                                                    .firstOrNull { it.id == target.playlistId }
                                                    ?.let { vm.toggleVideoInPlaylist(it, video.id) }
                                            }
                                        },
                                        onDeletePlaylist = vm::deletePlaylist,
                                    )
                                }

                                channelDestination == ChannelDestination.ChannelPage -> ChannelPageScreen(
                                    profile = profile,
                                    fallbackName = vm.fallbackDisplayName,
                                    googlePhotoUrl = vm.userPhotoUrl,
                                    selectedTab = selectedChannelTab,
                                    uploadedVideos = uploadedVideosList,
                                    playlists = playlistsList,
                                    posts = postsList,
                                    storyCount = storiesList.size,
                                    onViewStory = { vm.openStoryViewer() },
                                    onAddStory = vm::openAddStoryPage,
                                    onSelectTab = vm::selectChannelTab,
                                    onBack = vm::closeChannelDestination,
                                    onEditChannel = vm::openEditChannel,
                                    onUploadVideo = vm::openUploadVideoPage,
                                    onCreatePost = vm::openCreatePostPage,
                                    onCreatePlaylist = { vm.setNewPlaylistSheetOpen(true) },
                                    onOpenPlaylist = vm::openPlaylist,
                                    onDeleteUploadedVideo = vm::deleteUploadedVideo,
                                    onDeletePost = vm::deletePost,
                                    onShowMessage = vm::emitMessage,
                                )

                                else -> when (selectedTab) {
                                    AppTab.HOME -> HomeScreen(
                                        isDark = isDark,
                                        displayName = displayName,
                                        photoUrl = photoUrl,
                                        selectedCategory = selectedCategory,
                                        savedVideos = savedVideosMap,
                                        unreadNotificationCount = VideoCatalog.notifications.count { it.unread },
                                        onSelectCategory = vm::selectCategory,
                                        onOpenSearch = vm::openSearch,
                                        onOpenNotifications = { vm.setNotificationsSheetOpen(true) },
                                        onOpenAccount = { vm.selectTab(AppTab.YOU) },
                                        onVideoClick = { vm.openVideo(it) },
                                        onShortClick = { vm.selectTab(AppTab.SHORTS) },
                                        onToggleWatchLater = vm::toggleWatchLater,
                                        onAddToPlaylist = vm::openPlaylistPicker,
                                        onShareVideo = shareVideo,
                                    )

                                    AppTab.SHORTS -> ShortsScreen(
                                        savedVideos = savedVideosMap,
                                        subscriptions = subscriptionsMap,
                                        onToggleLike = vm::toggleLike,
                                        onToggleDislike = vm::toggleDislike,
                                        onToggleWatchLater = vm::toggleWatchLater,
                                        onToggleSubscribe = vm::toggleSubscribe,
                                        onOpenFullVideo = { vm.openVideo(it) },
                                        onShare = shareVideo,
                                    )

                                    AppTab.SUBSCRIPTIONS -> SubscriptionsScreen(
                                        isDark = isDark,
                                        displayName = displayName,
                                        photoUrl = photoUrl,
                                        subscriptions = subscriptionsList,
                                        savedVideos = savedVideosMap,
                                        selectedChannelId = selectedSubChannelId,
                                        onSelectChannel = vm::selectSubscriptionChannel,
                                        onToggleSubscribe = vm::toggleSubscribe,
                                        onToggleBell = vm::toggleSubscriptionBell,
                                        onOpenSearch = vm::openSearch,
                                        onOpenAccount = { vm.selectTab(AppTab.YOU) },
                                        onVideoClick = { vm.openVideo(it) },
                                        onToggleWatchLater = vm::toggleWatchLater,
                                        onAddToPlaylist = vm::openPlaylistPicker,
                                        onShareVideo = shareVideo,
                                    )

                                    AppTab.YOU -> AccountScreen(
                                        profile = profile,
                                        fallbackName = vm.fallbackDisplayName,
                                        userEmail = vm.userEmail,
                                        photoUrl = photoUrl,
                                        historyVideos = vm.historyVideosSorted(savedVideosList),
                                        likedCount = savedVideosList.count { it.liked },
                                        watchLaterCount = savedVideosList.count { it.watchLater },
                                        subscriptionsCount = subscriptionsList.size,
                                        playlists = playlistsList,
                                        uploadedVideos = uploadedVideosList,
                                        posts = postsList,
                                        onVideoClick = { vm.openVideo(it) },
                                        onOpenPlaylist = vm::openPlaylist,
                                        onOpenCreatePlaylist = { vm.setNewPlaylistSheetOpen(true) },
                                        onOpenUploadVideo = vm::openUploadVideoPage,
                                        onOpenCreatePost = vm::openCreatePostPage,
                                        onOpenCreateChannel = vm::openCreateChannel,
                                        onOpenChannelPage = { vm.openChannelPage() },
                                        onOpenEditChannel = vm::openEditChannel,
                                        onDeleteUploadedVideo = vm::deleteUploadedVideo,
                                        onDeletePost = vm::deletePost,
                                        onUpdateProfile = vm::updateProfile,
                                        onUpdateTheme = vm::updateThemePreference,
                                        onToggleNotifications = vm::updateNotificationsEnabled,
                                        onToggleAutoplay = vm::updateAutoplayEnabled,
                                        onSwitchAccount = handleSwitchAccount,
                                        onSignOut = handleSignOut,
                                    )
                                }
                            }
                        }
                    }
                }

                // Expanded full-screen Video Player overlay
                AnimatedVisibility(
                    visible = playerExpanded && activeVideo != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    activeVideo?.let { video ->
                        PlayerScreen(
                            video = video,
                            saved = savedVideosMap[video.id],
                            subscription = subscriptionsMap[video.channel.id],
                            userComments = commentsList,
                            displayName = displayName,
                            photoUrl = photoUrl,
                            isPlaying = isPlaying,
                            playbackSeconds = playbackSeconds,
                            playbackSpeed = playbackSpeed,
                            onMinimize = vm::minimizePlayer,
                            onClose = vm::closeMiniPlayer,
                            onTogglePlayPause = vm::togglePlayPause,
                            onSeekTo = vm::seekToSeconds,
                            onSkipBy = vm::skipBy,
                            onCycleSpeed = vm::cyclePlaybackSpeed,
                            onToggleLike = vm::toggleLike,
                            onToggleDislike = vm::toggleDislike,
                            onToggleWatchLater = vm::toggleWatchLater,
                            onOpenPlaylistPicker = vm::openPlaylistPicker,
                            onShare = shareVideo,
                            onToggleSubscribe = vm::toggleSubscribe,
                            onToggleBell = vm::toggleSubscriptionBell,
                            onAddComment = { text -> vm.addComment(video.id, text) },
                            onLikeUserComment = vm::likeComment,
                            onDeleteUserComment = vm::deleteComment,
                            onSelectRelatedVideo = { vm.openVideo(it) },
                        )
                    }
                }
                // Full-screen Create Page overlays (1: Upload Video, 2: Create Post)
                AnimatedVisibility(
                    visible = createDestination == CreateDestination.UploadVideo,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    UploadVideoScreen(
                        onBack = vm::closeCreatePage,
                        onPublish = vm::publishUploadedVideo,
                    )
                }

                AnimatedVisibility(
                    visible = createDestination == CreateDestination.CreatePost,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    CreatePostScreen(
                        onBack = vm::closeCreatePage,
                        onPublish = vm::publishPost,
                    )
                }

                AnimatedVisibility(
                    visible = createDestination == CreateDestination.AddStory,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    AddStoryScreen(
                        onBack = vm::closeCreatePage,
                        onShareStory = vm::publishStory,
                    )
                }

                // Full-screen Create Channel / Edit Channel overlays
                AnimatedVisibility(
                    visible = channelDestination == ChannelDestination.CreateChannel,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    ChannelEditorScreen(
                        isCreating = true,
                        profile = profile,
                        fallbackName = vm.fallbackDisplayName,
                        googlePhotoUrl = vm.userPhotoUrl,
                        onBack = vm::closeChannelDestination,
                        onSave = vm::createChannel,
                    )
                }

                AnimatedVisibility(
                    visible = channelDestination == ChannelDestination.EditChannel,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    ChannelEditorScreen(
                        isCreating = false,
                        profile = profile,
                        fallbackName = vm.fallbackDisplayName,
                        googlePhotoUrl = vm.userPhotoUrl,
                        onBack = vm::closeChannelDestination,
                        onSave = vm::saveChannelEdits,
                    )
                }

                // Full-screen Story Viewer overlay (Like, Comments, More)
                AnimatedVisibility(
                    visible = storyViewerOpen && storiesList.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    val effectiveHandle = profile?.channelHandle?.takeIf { it.isNotBlank() }
                        ?: profile?.handle?.ifBlank { "@creator" }
                        ?: "@creator"
                    StoryViewerScreen(
                        stories = storiesList,
                        startStoryId = storyViewerStartId,
                        channelName = displayName,
                        channelHandle = effectiveHandle,
                        channelPhotoUrl = photoUrl,
                        comments = activeStoryComments,
                        onActiveStoryChanged = vm::setActiveStoryForComments,
                        onToggleLike = vm::toggleStoryLike,
                        onAddComment = vm::addStoryComment,
                        onDeleteComment = vm::deleteStoryComment,
                        onDeleteStory = vm::deleteStory,
                        onAddStory = vm::openAddStoryPage,
                        onClose = vm::closeStoryViewer,
                    )
                }

                // Floating "Uploading to your story..." / "VIEW" banner
                val uploadStatus = storyUploadStatus
                AnimatedVisibility(
                    visible = uploadStatus != null && !storyViewerOpen,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (useRail || playerExpanded) 18.dp else 92.dp),
                ) {
                    if (uploadStatus != null) {
                        StoryUploadBanner(
                            status = uploadStatus,
                            onViewStory = { storyId -> vm.openStoryViewer(storyId) },
                            onDismiss = vm::dismissStoryUploadBanner,
                        )
                    }
                }
            }
        }

        if (createSheetOpen) {
            CreateHubBottomSheet(
                channelCreated = profile?.channelCreated == true,
                onOpenChannel = {
                    if (profile?.channelCreated == true) vm.openChannelPage()
                    else vm.openCreateChannel()
                },
                onAddStory = vm::openAddStoryPage,
                onUploadVideo = vm::openUploadVideoPage,
                onCreatePost = vm::openCreatePostPage,
                onCreatePlaylist = { vm.setNewPlaylistSheetOpen(true) },
                onDismiss = { vm.setCreateSheetOpen(false) },
            )
        }

        if (newPlaylistSheetOpen) {
            CreatePlaylistBottomSheet(
                initialVideoId = null,
                onDismiss = { vm.setNewPlaylistSheetOpen(false) },
                onCreate = vm::createPlaylist,
            )
        }

        playlistPickerVideo?.let { video ->
            PlaylistPickerBottomSheet(
                video = video,
                playlists = playlistsList,
                watchLater = savedVideosMap[video.id]?.watchLater ?: false,
                onToggleWatchLater = { vm.toggleWatchLater(video) },
                onTogglePlaylist = { pl -> vm.toggleVideoInPlaylist(pl, video.id) },
                onCreateNew = {
                    vm.closePlaylistPicker()
                    vm.setNewPlaylistSheetOpen(true)
                },
                onDismiss = vm::closePlaylistPicker,
            )
        }

        if (notificationsSheetOpen) {
            NotificationsBottomSheet(
                onOpenVideo = { vm.openVideo(it) },
                onDismiss = { vm.setNotificationsSheetOpen(false) },
            )
        }
    }
}
