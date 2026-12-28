package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.catalog.VideoCatalog
import com.example.data.model.Playlist
import com.example.data.model.PlaylistTarget
import com.example.data.model.PlaylistVisibility
import com.example.data.model.PostMediaType
import com.example.data.model.SavedVideo
import com.example.data.model.ThemePreference
import com.example.data.model.UploadedVideo
import com.example.data.model.UserPost
import com.example.data.model.UserProfile
import com.example.data.model.VideoItem
import com.example.ui.components.UserAvatar
import com.example.ui.components.VideoThumbnailArtwork
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.YouTubeRed

@Composable
fun AccountScreen(
    profile: UserProfile?,
    fallbackName: String,
    userEmail: String?,
    photoUrl: String?,
    historyVideos: List<Pair<VideoItem, SavedVideo>>,
    likedCount: Int,
    watchLaterCount: Int,
    subscriptionsCount: Int,
    playlists: List<Playlist>,
    uploadedVideos: List<UploadedVideo>,
    posts: List<UserPost>,
    onVideoClick: (VideoItem) -> Unit,
    onOpenPlaylist: (PlaylistTarget) -> Unit,
    onOpenCreatePlaylist: () -> Unit,
    onOpenUploadVideo: () -> Unit,
    onOpenCreatePost: () -> Unit,
    onOpenCreateChannel: () -> Unit,
    onOpenChannelPage: () -> Unit,
    onOpenEditChannel: () -> Unit,
    onDeleteUploadedVideo: (String) -> Unit,
    onDeletePost: (String) -> Unit,
    onUpdateProfile: (String, String, String) -> Unit,
    onUpdateTheme: (ThemePreference) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onSwitchAccount: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasChannel = profile?.channelCreated == true
    val displayName = profile?.channelName?.takeIf { it.isNotBlank() }
        ?: profile?.displayName?.ifBlank { fallbackName }
        ?: fallbackName
    val handle = profile?.channelHandle?.takeIf { it.isNotBlank() }
        ?: profile?.handle?.ifBlank { "@creator" }
        ?: "@creator"
    val effectivePhoto = profile?.profileImageUri?.takeIf { it.isNotBlank() }
        ?: profile?.photoUrl
        ?: photoUrl
    val email = profile?.email ?: userEmail ?: "Signed in with Google"
    val bio = profile?.channelDescription?.takeIf { it.isNotBlank() }
        ?: profile?.bio.orEmpty()
    val themePref = ThemePreference.fromRaw(profile?.themePreference)
    val notificationsEnabled = profile?.notificationsEnabled ?: true
    val autoplayEnabled = profile?.autoplayEnabled ?: true

    var showEditDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        // Account profile header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    UserAvatar(
                        photoUrl = effectivePhoto,
                        displayName = displayName,
                        size = 72.dp,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = handle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (bio.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Quick Channel & Google Account action pills
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        if (hasChannel) {
                            Surface(
                                onClick = onOpenChannelPage,
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("account_view_channel_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.background,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "View channel",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.background,
                                    )
                                }
                            }
                        } else {
                            Surface(
                                onClick = onOpenCreateChannel,
                                shape = RoundedCornerShape(20.dp),
                                color = YouTubeRed,
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("account_create_channel_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Create channel",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        AccountActionPill(
                            icon = Icons.Outlined.Edit,
                            label = if (hasChannel) "Edit channel" else "Edit profile",
                            onClick = { if (hasChannel) onOpenEditChannel() else showEditDialog = true },
                            testTag = "account_edit_profile_button",
                        )
                    }
                    item {
                        AccountActionPill(
                            icon = Icons.Outlined.SwitchAccount,
                            label = "Switch account",
                            onClick = onSwitchAccount,
                            testTag = "account_switch_button",
                        )
                    }
                    item {
                        AccountActionPill(
                            icon = Icons.AutoMirrored.Outlined.Logout,
                            label = "Sign out",
                            onClick = { showSignOutDialog = true },
                            testTag = "account_sign_out_button",
                        )
                    }
                }
            }
        }

        // Synced account stats strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatChip(count = subscriptionsCount, label = "Subscriptions", modifier = Modifier.weight(1f))
                StatChip(count = likedCount, label = "Liked", modifier = Modifier.weight(1f))
                StatChip(count = uploadedVideos.size, label = "Videos", modifier = Modifier.weight(1f))
                StatChip(count = posts.size, label = "Posts", modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
        }

        // Your Uploaded Videos shelf
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Your videos",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = onOpenUploadVideo,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.testTag("account_upload_video_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Upload", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (uploadedVideos.isEmpty()) {
                Text(
                    text = "Tap Upload to choose a video, add a title and description, and publish it to your channel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(uploadedVideos, key = { it.id }) { up ->
                        Column(modifier = Modifier.width(196.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp)),
                            ) {
                                VideoFrameThumbnail(
                                    uriString = up.videoUri,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.78f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp),
                                ) {
                                    Text(
                                        text = up.durationLabel,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = up.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${PlaylistVisibility.fromRaw(up.visibility).label} · ${up.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteUploadedVideo(up.id) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Delete video",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Your Posts (with interactive swipeable carousel)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Your posts",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = onOpenCreatePost,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.testTag("account_create_post_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.PostAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create post", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (posts.isEmpty()) {
                Text(
                    text = "Share captions and photo/video carousels with up to 100 items.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        }

        if (posts.isNotEmpty()) {
            items(posts, key = { "post_${it.id}" }) { post ->
                AccountPostCard(
                    post = post,
                    displayName = displayName,
                    handle = handle,
                    photoUrl = effectivePhoto,
                    onDelete = { onDeletePost(post.id) },
                )
            }
        }

        item { Spacer(Modifier.height(10.dp)) }

        // History shelf
        item {
            SectionHeader(title = "History", trailingLabel = if (historyVideos.isNotEmpty()) "${historyVideos.size} watched" else null)
            if (historyVideos.isEmpty()) {
                Text(
                    text = "Videos you watch will automatically sync to your account history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(historyVideos, key = { it.first.id }) { (video, saved) ->
                        Column(
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onVideoClick(video) },
                        ) {
                            VideoThumbnailArtwork(
                                video = video,
                                showTopBadge = false,
                                progressPercent = saved.progressPercent.toInt(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = video.channel.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Playlists shelf
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Playlists",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = onOpenCreatePlaylist,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.testTag("account_new_playlist_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    PlaylistShelfCard(
                        title = "Liked videos",
                        subtitle = "$likedCount videos",
                        icon = Icons.Filled.ThumbUp,
                        accentStart = Color(0xFF1D4ED8),
                        accentEnd = Color(0xFF7C3AED),
                        onClick = { onOpenPlaylist(PlaylistTarget.LikedVideos) },
                        testTag = "playlist_card_liked",
                    )
                }
                item {
                    PlaylistShelfCard(
                        title = "Watch later",
                        subtitle = "$watchLaterCount videos",
                        icon = Icons.Filled.WatchLater,
                        accentStart = Color(0xFF0F766E),
                        accentEnd = Color(0xFF0284C7),
                        onClick = { onOpenPlaylist(PlaylistTarget.WatchLater) },
                        testTag = "playlist_card_watch_later",
                    )
                }
                items(playlists, key = { it.id }) { pl ->
                    val coverVideo = pl.videoIds.firstOrNull()?.let { VideoCatalog.findById(it) }
                    Column(
                        modifier = Modifier
                            .width(156.dp)
                            .clickable { onOpenPlaylist(PlaylistTarget.Custom(pl.id)) }
                            .testTag("playlist_card_${pl.id}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (coverVideo != null) {
                                VideoThumbnailArtwork(
                                    video = coverVideo,
                                    showDurationBadge = false,
                                    showTopBadge = false,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.PlaylistPlay,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp),
                            ) {
                                Text(
                                    text = "${pl.videoIds.size}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = pl.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${pl.visibility.lowercase().replaceFirstChar { it.uppercase() }} · ${pl.videoIds.size} videos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Settings & preferences
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            SectionHeader(title = "Account settings")

            // Theme selector row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("Appearance", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemePreference.entries.forEach { pref ->
                        val active = pref == themePref
                        Surface(
                            onClick = { onUpdateTheme(pref) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("theme_option_${pref.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = pref.name.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            SettingsSwitchRow(
                icon = Icons.Outlined.Notifications,
                title = "Subscription notifications",
                subtitle = "Alerts for new uploads and live streams",
                checked = notificationsEnabled,
                onCheckedChange = onToggleNotifications,
            )

            SettingsSwitchRow(
                icon = Icons.Outlined.PlayCircle,
                title = "Autoplay next video",
                subtitle = "Continuously play related videos",
                checked = autoplayEnabled,
                onCheckedChange = onToggleAutoplay,
            )
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(displayName) }
        var handleInput by remember { mutableStateOf(handle) }
        var bioInput by remember { mutableStateOf(bio) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit account profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(80) },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it.take(40) },
                        label = { Text("Channel handle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it.take(240) },
                        label = { Text("Bio") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nameInput, handleInput, bioInput)
                        showEditDialog = false
                    },
                    enabled = nameInput.isNotBlank() && handleInput.trim().removePrefix("@").isNotEmpty(),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign out of YouTube?") },
            text = { Text("You can sign back in anytime with Google to access your synced library, history, and playlists.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = YouTubeRed),
                ) {
                    Text("Sign out", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AccountActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .height(38.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun StatChip(
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, trailingLabel: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        if (trailingLabel != null) {
            Text(
                text = trailingLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlaylistShelfCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentStart: Color,
    accentEnd: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(accentStart, accentEnd))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(text = title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun AccountPostCard(
    post: UserPost,
    displayName: String,
    handle: String,
    photoUrl: String?,
    onDelete: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { post.mediaUris.size })

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("user_post_card_${post.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(photoUrl = photoUrl, displayName = displayName, size = 34.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "$handle · ${PlaylistVisibility.fromRaw(post.visibility).label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (post.caption.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (post.mediaUris.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val uriStr = post.mediaUris[page]
                        val mediaType = PostMediaType.fromRaw(post.mediaTypes.getOrNull(page))
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (mediaType == PostMediaType.VIDEO) {
                                VideoFrameThumbnail(uriString = uriStr, modifier = Modifier.fillMaxSize())
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Video",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            } else {
                                AsyncImage(
                                    model = Uri.parse(uriStr),
                                    contentDescription = "Post photo ${page + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }

                    if (post.mediaUris.size > 1) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${post.mediaUris.size}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
