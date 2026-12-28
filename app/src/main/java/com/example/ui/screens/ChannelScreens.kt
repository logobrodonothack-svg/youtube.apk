package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.catalog.VideoCatalog
import com.example.data.model.ChannelTab
import com.example.data.model.Playlist
import com.example.data.model.PlaylistTarget
import com.example.data.model.PlaylistVisibility
import com.example.data.model.UploadedVideo
import com.example.data.model.UserPost
import com.example.data.model.UserProfile
import com.example.ui.components.UserAvatar
import com.example.ui.components.VideoThumbnailArtwork
import com.example.ui.theme.YouTubeRed

private fun persistChannelImagePermission(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    } catch (_: Exception) {
        // Temporary picker grant is still valid for the current session.
    }
}

private fun sanitizeHandleSlug(raw: String): String =
    raw.trim()
        .removePrefix("@")
        .lowercase()
        .replace(Regex("[^a-z0-9._-]"), "")
        .take(39)

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
private fun ChannelBannerVisual(
    bannerImageUri: String?,
    channelName: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(Color(0xFF1F0A14), Color(0xFF7F1D1D), Color(0xFF111827))
            )
        ),
        contentAlignment = Alignment.Center,
    ) {
        if (!bannerImageUri.isNullOrBlank()) {
            AsyncImage(
                model = Uri.parse(bannerImageUri),
                contentDescription = "Channel banner image",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 24.dp),
            ) {
                Text(
                    text = channelName.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Full-screen Channel Page with banner, identity header, URL copy/share, Edit Channel button,
 * and 4 tabs: Home, Videos, Playlists, Posts.
 */
@Composable
fun ChannelPageScreen(
    profile: UserProfile?,
    fallbackName: String,
    googlePhotoUrl: String?,
    selectedTab: ChannelTab,
    uploadedVideos: List<UploadedVideo>,
    playlists: List<Playlist>,
    posts: List<UserPost>,
    storyCount: Int,
    onViewStory: () -> Unit,
    onAddStory: () -> Unit,
    onSelectTab: (ChannelTab) -> Unit,
    onBack: () -> Unit,
    onEditChannel: () -> Unit,
    onUploadVideo: () -> Unit,
    onCreatePost: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenPlaylist: (PlaylistTarget) -> Unit,
    onDeleteUploadedVideo: (String) -> Unit,
    onDeletePost: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val channelName = profile?.channelName?.takeIf { it.isNotBlank() }
        ?: profile?.displayName?.takeIf { it.isNotBlank() }
        ?: fallbackName
    val channelHandle = profile?.channelHandle?.takeIf { it.isNotBlank() }
        ?: profile?.handle?.takeIf { it.isNotBlank() }
        ?: "@creator"
    val channelUrl = profile?.channelUrl?.takeIf { it.isNotBlank() }
        ?: "https://youtube.com/$channelHandle"
    val channelDescription = profile?.channelDescription?.takeIf { it.isNotBlank() }
        ?: profile?.bio.orEmpty()
    val effectivePhoto = profile?.profileImageUri?.takeIf { it.isNotBlank() }
        ?: profile?.photoUrl
        ?: googlePhotoUrl
    val bannerUri = profile?.bannerImageUri?.takeIf { it.isNotBlank() }

    var descriptionExpanded by remember { mutableStateOf(false) }

    val shareChannel: () -> Unit = {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, channelName)
            putExtra(Intent.EXTRA_TEXT, "Check out $channelName ($channelHandle) on YouTube: $channelUrl")
        }
        context.startActivity(Intent.createChooser(intent, "Share channel"))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Top app bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("channel_page_back"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Text(
                text = channelName,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = shareChannel,
                modifier = Modifier.testTag("channel_page_share"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = "Share channel")
            }
            IconButton(
                onClick = onEditChannel,
                modifier = Modifier.testTag("channel_page_edit_icon"),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit channel")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            // Background banner image
            item {
                ChannelBannerVisual(
                    bannerImageUri = bannerUri,
                    channelName = channelName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clickable { onEditChannel() }
                        .testTag("channel_page_banner"),
                )
            }

            // Channel identity header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .let { base ->
                                    if (storyCount > 0) {
                                        base
                                            .size(84.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(YouTubeRed, Color(0xFFEC4899), Color(0xFFF59E0B))
                                                )
                                            )
                                            .padding(3.dp)
                                            .clickable { onViewStory() }
                                    } else {
                                        base
                                            .size(76.dp)
                                            .clickable { onAddStory() }
                                    }
                                }
                                .testTag("channel_avatar_story_ring"),
                            contentAlignment = Alignment.Center,
                        ) {
                            UserAvatar(
                                photoUrl = effectivePhoto,
                                displayName = channelName,
                                size = if (storyCount > 0) 78.dp else 76.dp,
                                borderColor = if (storyCount > 0) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channelName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$channelHandle · ${uploadedVideos.size} videos · ${posts.size} posts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(6.dp))
                            // Copyable Channel URL chip
                            Surface(
                                onClick = {
                                    copyToClipboard(context, "Channel URL", channelUrl)
                                    onShowMessage("Channel URL copied")
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("channel_url_chip"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Link,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = channelUrl.removePrefix("https://"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy channel URL",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Description
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (channelDescription.isNotBlank()) channelDescription else "Tap Edit channel to add a description about your content.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (channelDescription.isNotBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = if (descriptionExpanded) 20 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize()
                            .clickable {
                                if (channelDescription.isNotBlank()) {
                                    descriptionExpanded = !descriptionExpanded
                                } else {
                                    onEditChannel()
                                }
                            },
                    )

                    // Action buttons
                    Spacer(Modifier.height(14.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            Button(
                                onClick = { if (storyCount > 0) onViewStory() else onAddStory() },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (storyCount > 0) YouTubeRed else MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag(if (storyCount > 0) "channel_view_story_button" else "channel_add_story_button"),
                            ) {
                                Text(
                                    text = if (storyCount > 0) "View story ($storyCount)" else "Add story",
                                    maxLines = 1,
                                    color = Color.White,
                                )
                            }
                        }
                        item {
                            Button(
                                onClick = onEditChannel,
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onBackground,
                                    contentColor = MaterialTheme.colorScheme.background,
                                ),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("channel_edit_button"),
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit channel", maxLines = 1)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = onUploadVideo,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("channel_upload_button"),
                            ) {
                                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Upload")
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = onCreatePost,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("channel_post_button"),
                            ) {
                                Icon(Icons.Outlined.PostAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Post")
                            }
                        }
                    }
                }
            }

            // 4 Channel Tabs: Home, Videos, Playlists, Posts
            item {
                val selectedIndex = ChannelTab.entries.indexOf(selectedTab).coerceAtLeast(0)
                SecondaryTabRow(
                    selectedTabIndex = selectedIndex,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    indicator = {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(selectedIndex),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    },
                ) {
                    ChannelTab.entries.forEach { tab ->
                        Tab(
                            selected = tab == selectedTab,
                            onClick = { onSelectTab(tab) },
                            text = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (tab == selectedTab) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            },
                            modifier = Modifier.testTag("channel_tab_${tab.name.lowercase()}"),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // Tab body content
            when (selectedTab) {
                ChannelTab.HOME -> {
                    item {
                        // Latest video highlight or empty state
                        if (uploadedVideos.isEmpty() && playlists.isEmpty() && posts.isEmpty()) {
                            ChannelEmptyState(
                                icon = Icons.Outlined.VideoLibrary,
                                title = "Create content on your channel",
                                subtitle = "Upload your first video, build a playlist, or share a photo/video carousel post.",
                                primaryLabel = "Upload a video",
                                onPrimary = onUploadVideo,
                                secondaryLabel = "Create a post",
                                onSecondary = onCreatePost,
                            )
                        } else {
                            if (uploadedVideos.isNotEmpty()) {
                                val featured = uploadedVideos.first()
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "Latest video",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    ChannelVideoRowCard(
                                        video = featured,
                                        onDelete = { onDeleteUploadedVideo(featured.id) },
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                            }

                            if (playlists.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Playlists",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "See all",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable { onSelectTab(ChannelTab.PLAYLISTS) },
                                    )
                                }
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(playlists, key = { "home_pl_${it.id}" }) { pl ->
                                        ChannelPlaylistCompactCard(
                                            playlist = pl,
                                            onClick = { onOpenPlaylist(PlaylistTarget.Custom(pl.id)) },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                            }

                            if (posts.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Latest post",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "See all",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable { onSelectTab(ChannelTab.POSTS) },
                                    )
                                }
                                val latest = posts.first()
                                AccountPostCard(
                                    post = latest,
                                    displayName = channelName,
                                    handle = channelHandle,
                                    photoUrl = effectivePhoto,
                                    onDelete = { onDeletePost(latest.id) },
                                )
                            }
                        }
                    }
                }

                ChannelTab.VIDEOS -> {
                    if (uploadedVideos.isEmpty()) {
                        item {
                            ChannelEmptyState(
                                icon = Icons.Outlined.VideoLibrary,
                                title = "No videos yet",
                                subtitle = "Choose a video from your device, add a title and description, and publish it here.",
                                primaryLabel = "Upload video",
                                onPrimary = onUploadVideo,
                            )
                        }
                    } else {
                        items(uploadedVideos, key = { "ch_vid_${it.id}" }) { video ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                ChannelVideoRowCard(
                                    video = video,
                                    onDelete = { onDeleteUploadedVideo(video.id) },
                                )
                            }
                        }
                    }
                }

                ChannelTab.PLAYLISTS -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Created playlists (${playlists.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                onClick = onCreatePlaylist,
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.testTag("channel_new_playlist_button"),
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
                    }

                    if (playlists.isEmpty()) {
                        item {
                            ChannelEmptyState(
                                icon = Icons.Outlined.PlaylistPlay,
                                title = "No playlists yet",
                                subtitle = "Group your favorite videos into custom playlists shown on your channel.",
                                primaryLabel = "Create playlist",
                                onPrimary = onCreatePlaylist,
                            )
                        }
                    } else {
                        items(playlists, key = { "ch_pl_${it.id}" }) { pl ->
                            val coverVideo = pl.videoIds.firstOrNull()?.let { VideoCatalog.findById(it) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenPlaylist(PlaylistTarget.Custom(pl.id)) }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(136.dp)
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
                                            modifier = Modifier.size(30.dp),
                                        )
                                    }
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.72f),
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
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pl.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${PlaylistVisibility.fromRaw(pl.visibility).label} · ${pl.videoIds.size} videos",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (!pl.description.isNullOrBlank()) {
                                        Text(
                                            text = pl.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ChannelTab.POSTS -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Posts (${posts.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                onClick = onCreatePost,
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.testTag("channel_new_post_button"),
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
                    }

                    if (posts.isEmpty()) {
                        item {
                            ChannelEmptyState(
                                icon = Icons.Outlined.PostAdd,
                                title = "No posts yet",
                                subtitle = "Share a caption and up to 100 photos and videos in a swipeable carousel.",
                                primaryLabel = "Create post",
                                onPrimary = onCreatePost,
                            )
                        }
                    } else {
                        items(posts, key = { "ch_post_${it.id}" }) { post ->
                            AccountPostCard(
                                post = post,
                                displayName = channelName,
                                handle = channelHandle,
                                photoUrl = effectivePhoto,
                                onDelete = { onDeletePost(post.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelVideoRowCard(
    video: UploadedVideo,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp)),
            ) {
                VideoFrameThumbnail(
                    uriString = video.videoUri,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp),
                ) {
                    Text(
                        text = video.durationLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${PlaylistVisibility.fromRaw(video.visibility).label} · ${video.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (video.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = video.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onDelete) {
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

@Composable
private fun ChannelPlaylistCompactCard(
    playlist: Playlist,
    onClick: () -> Unit,
) {
    val coverVideo = playlist.videoIds.firstOrNull()?.let { VideoCatalog.findById(it) }
    Column(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick),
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
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${playlist.videoIds.size} videos",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChannelEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onPrimary,
                colors = ButtonDefaults.buttonColors(containerColor = YouTubeRed),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(primaryLabel, color = Color.White)
            }
            if (secondaryLabel != null && onSecondary != null) {
                OutlinedButton(
                    onClick = onSecondary,
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text(secondaryLabel)
                }
            }
        }
    }
}

/**
 * Shared full-screen editor for both **Create Channel** and **Edit Channel**.
 * Supports picking a Background Banner Image and Profile Picture Image via zero-permission
 * Android Photo Picker, plus Channel Name, Handle, Channel URL, and Description.
 */
@Composable
fun ChannelEditorScreen(
    isCreating: Boolean,
    profile: UserProfile?,
    fallbackName: String,
    googlePhotoUrl: String?,
    onBack: () -> Unit,
    onSave: (
        channelName: String,
        channelHandle: String,
        channelUrl: String,
        channelDescription: String,
        profileImageUri: String?,
        bannerImageUri: String?,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val initialName = profile?.channelName?.takeIf { it.isNotBlank() }
        ?: profile?.displayName?.takeIf { it.isNotBlank() }
        ?: fallbackName
    val initialHandle = profile?.channelHandle?.takeIf { it.isNotBlank() }
        ?: profile?.handle?.takeIf { it.isNotBlank() }
        ?: "@${sanitizeHandleSlug(initialName).ifEmpty { "creator" }}"
    val initialUrl = profile?.channelUrl?.takeIf { it.isNotBlank() }
        ?: "https://youtube.com/$initialHandle"
    val initialDesc = profile?.channelDescription?.takeIf { it.isNotBlank() }
        ?: profile?.bio.orEmpty()

    var channelName by remember(profile?.id) { mutableStateOf(initialName) }
    var channelHandle by remember(profile?.id) { mutableStateOf(initialHandle) }
    var channelUrl by remember(profile?.id) { mutableStateOf(initialUrl) }
    var urlManuallyEdited by remember(profile?.id) { mutableStateOf(!profile?.channelUrl.isNullOrBlank()) }
    var channelDescription by remember(profile?.id) { mutableStateOf(initialDesc) }
    var profileImageUri by remember(profile?.id) { mutableStateOf(profile?.profileImageUri?.takeIf { it.isNotBlank() }) }
    var bannerImageUri by remember(profile?.id) { mutableStateOf(profile?.bannerImageUri?.takeIf { it.isNotBlank() }) }
    var isSaving by remember { mutableStateOf(false) }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            persistChannelImagePermission(context, uri)
            bannerImageUri = uri.toString()
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            persistChannelImagePermission(context, uri)
            profileImageUri = uri.toString()
        }
    }

    val previewAvatar = profileImageUri ?: profile?.photoUrl ?: googlePhotoUrl
    val handleSlug = sanitizeHandleSlug(channelHandle)
    val canSave = channelName.trim().isNotEmpty() && handleSlug.isNotEmpty() && !isSaving

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("channel_editor_back"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Text(
                text = if (isCreating) "Create channel" else "Edit channel",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    isSaving = true
                    val normalizedHandle = "@$handleSlug"
                    val finalUrl = channelUrl.trim().ifEmpty { "https://youtube.com/$normalizedHandle" }
                    onSave(
                        channelName.trim(),
                        normalizedHandle,
                        finalUrl,
                        channelDescription.trim(),
                        profileImageUri,
                        bannerImageUri,
                    )
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = YouTubeRed),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .padding(end = 10.dp)
                    .testTag("channel_editor_save_button"),
            ) {
                Text(if (isCreating) "Create" else "Save", color = Color.White)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // Banner + overlapping profile picture picker
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp),
            ) {
                // Background Banner picker
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clickable {
                            bannerPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("pick_channel_banner_button"),
                ) {
                    ChannelBannerVisual(
                        bannerImageUri = bannerImageUri,
                        channelName = channelName.ifBlank { "Your Channel" },
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Scrim
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.28f)),
                    )
                    // Add / Change banner pill
                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = "Add background banner image",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (bannerImageUri == null) "Add banner" else "Change banner",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    if (bannerImageUri != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(4.dp)
                                .size(48.dp)
                                .clickable { bannerImageUri = null },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.68f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove banner image",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Overlapping Profile Picture picker
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp)
                        .clickable {
                            avatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("pick_channel_avatar_button"),
                ) {
                    UserAvatar(
                        photoUrl = previewAvatar,
                        displayName = channelName.ifBlank { fallbackName },
                        size = 86.dp,
                        borderColor = MaterialTheme.colorScheme.background,
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 2.dp, y = 2.dp)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onBackground)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Change profile picture",
                            tint = MaterialTheme.colorScheme.background,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }

                if (profileImageUri != null) {
                    Surface(
                        onClick = { profileImageUri = null },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 114.dp, bottom = 10.dp),
                    ) {
                        Text(
                            text = "Use Google photo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            // Form fields
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = channelName,
                    onValueChange = { channelName = it.take(80) },
                    label = { Text("Channel name *") },
                    placeholder = { Text("e.g. Studio Pixel") },
                    supportingText = { Text("${channelName.length} / 80") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("channel_name_input"),
                )

                OutlinedTextField(
                    value = channelHandle,
                    onValueChange = { raw ->
                        val next = if (raw.startsWith("@")) raw.take(40) else "@${raw.take(39)}"
                        channelHandle = next
                        if (!urlManuallyEdited) {
                            val slug = sanitizeHandleSlug(next)
                            channelUrl = if (slug.isNotEmpty()) "https://youtube.com/@$slug" else "https://youtube.com/"
                        }
                    },
                    label = { Text("Handle *") },
                    placeholder = { Text("@yourhandle") },
                    supportingText = { Text("Letters, numbers, dots, underscores, or hyphens") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("channel_handle_input"),
                )

                OutlinedTextField(
                    value = channelUrl,
                    onValueChange = {
                        channelUrl = it.take(160)
                        urlManuallyEdited = true
                    },
                    label = { Text("Channel URL") },
                    placeholder = { Text("https://youtube.com/@yourhandle") },
                    supportingText = { Text("Shareable link for your channel page") },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val slug = sanitizeHandleSlug(channelHandle).ifEmpty { "creator" }
                                channelUrl = "https://youtube.com/@$slug"
                                urlManuallyEdited = false
                            },
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = "Reset URL from handle")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("channel_url_input"),
                )

                OutlinedTextField(
                    value = channelDescription,
                    onValueChange = { channelDescription = it.take(1000) },
                    label = { Text("Add description") },
                    placeholder = { Text("Tell viewers what your channel is all about") },
                    supportingText = { Text("${channelDescription.length} / 1000") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("channel_description_input"),
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Channel name, handle, URL, and description sync to your Google account. Selected profile picture and banner images stay stored on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
