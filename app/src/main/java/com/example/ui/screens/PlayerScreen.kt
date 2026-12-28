package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.VideoCatalog
import com.example.data.model.ChannelInfo
import com.example.data.model.SavedVideo
import com.example.data.model.Subscription
import com.example.data.model.UserComment
import com.example.data.model.VideoItem
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.CompactVideoRow
import com.example.ui.components.UserAvatar
import com.example.ui.components.VideoThumbnailArtwork
import com.example.ui.theme.LiveRed
import com.example.ui.theme.YouTubeRed

@Composable
fun PlayerScreen(
    video: VideoItem,
    saved: SavedVideo?,
    subscription: Subscription?,
    userComments: List<UserComment>,
    displayName: String,
    photoUrl: String?,
    isPlaying: Boolean,
    playbackSeconds: Int,
    playbackSpeed: Float,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onSkipBy: (Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLike: (VideoItem) -> Unit,
    onToggleDislike: (VideoItem) -> Unit,
    onToggleWatchLater: (VideoItem) -> Unit,
    onOpenPlaylistPicker: (VideoItem) -> Unit,
    onShare: (VideoItem) -> Unit,
    onToggleSubscribe: (ChannelInfo) -> Unit,
    onToggleBell: (String) -> Unit,
    onAddComment: (String) -> Unit,
    onLikeUserComment: (UserComment) -> Unit,
    onDeleteUserComment: (String) -> Unit,
    onSelectRelatedVideo: (VideoItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onMinimize)

    val liked = saved?.liked ?: false
    val disliked = saved?.disliked ?: false
    val watchLater = saved?.watchLater ?: false
    val subscribed = subscription != null

    var descriptionExpanded by remember(video.id) { mutableStateOf(false) }
    var commentDraft by remember(video.id) { mutableStateOf("") }
    var controlsVisible by remember(video.id) { mutableStateOf(true) }

    val communityForVideo = remember(video.id) {
        VideoCatalog.communityComments.filter { it.videoId == video.id }
            .ifEmpty { VideoCatalog.communityComments.take(2) }
    }
    val userCommentsForVideo = remember(userComments, video.id) {
        userComments.filter { it.videoId == video.id }
    }
    val upNext = remember(video.id) {
        VideoCatalog.videos.filter { it.id != video.id }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Simulated interactive video player surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
                .clickable { controlsVisible = !controlsVisible },
        ) {
            VideoThumbnailArtwork(
                video = video,
                showDurationBadge = false,
                showTopBadge = false,
                modifier = Modifier.fillMaxSize(),
            )

            if (controlsVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.6f),
                                0.5f to Color.Black.copy(alpha = 0.25f),
                                1.0f to Color.Black.copy(alpha = 0.78f),
                            )
                        )
                )

                // Top player bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onMinimize,
                        modifier = Modifier.testTag("player_minimize_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Minimize player",
                            tint = Color.White,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Surface(
                        onClick = onCycleSpeed,
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.testTag("player_speed_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Speed,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${playbackSpeed}x",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = Color.White,
                        )
                    }
                }

                // Center playback transport controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    IconButton(
                        onClick = { onSkipBy(-10) },
                        modifier = Modifier.testTag("player_rewind_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable(onClick = onTogglePlayPause)
                            .testTag("player_play_pause_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = Color.White,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    IconButton(
                        onClick = { onSkipBy(10) },
                        modifier = Modifier.testTag("player_forward_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                // Bottom timestamp & scrubber
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (video.live) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(LiveRed)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "LIVE",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Text(
                                text = "${VideoCatalog.formatSeconds(playbackSeconds)} / ${VideoCatalog.formatSeconds(video.durationSeconds)}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    if (!video.live) {
                        Slider(
                            value = playbackSeconds.toFloat(),
                            onValueChange = { onSeekTo(it.toInt()) },
                            valueRange = 0f..video.durationSeconds.coerceAtLeast(1).toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = YouTubeRed,
                                activeTrackColor = YouTubeRed,
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier.height(26.dp),
                        )
                    } else {
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }

        // Video metadata, actions, comments, and Up Next list
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { descriptionExpanded = !descriptionExpanded }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${video.viewsLabel} · ${video.publishedAgo} · ${video.category}  ${if (descriptionExpanded) "▲ less" else "▼ more"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AnimatedVisibility(visible = descriptionExpanded) {
                        Text(
                            text = video.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                }
            }

            // Channel & Subscribe bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChannelAvatar(channel = video.channel, size = 38.dp, showLiveRing = video.live)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = video.channel.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (video.channel.verified) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                        Text(
                            text = video.channel.subscribersLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (subscribed) {
                        IconButton(onClick = { onToggleBell(video.channel.id) }) {
                            Icon(
                                imageVector = if (subscription?.bellEnabled == true) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsOff,
                                contentDescription = stringResource(R.string.cd_bell),
                                tint = if (subscription?.bellEnabled == true) YouTubeRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        onClick = { onToggleSubscribe(video.channel) },
                        shape = RoundedCornerShape(20.dp),
                        color = if (subscribed) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("player_subscribe_button"),
                    ) {
                        Text(
                            text = if (subscribed) "Subscribed" else "Subscribe",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (subscribed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.background,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            // Action chips row
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Combined Like / Dislike pill
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.height(38.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    modifier = Modifier
                                        .clickable { onToggleLike(video) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .testTag("player_like_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                        contentDescription = stringResource(R.string.cd_like),
                                        tint = if (liked) YouTubeRed else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = VideoCatalog.formatCompactCount(video.likesCount + if (liked) 1 else 0),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (liked) YouTubeRed else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(20.dp)
                                        .background(MaterialTheme.colorScheme.outline)
                                )
                                Box(
                                    modifier = Modifier
                                        .clickable { onToggleDislike(video) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("player_dislike_button"),
                                ) {
                                    Icon(
                                        imageVector = if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                        contentDescription = stringResource(R.string.cd_dislike),
                                        tint = if (disliked) YouTubeRed else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    item {
                        PlayerChip(
                            icon = Icons.Outlined.Share,
                            label = "Share",
                            onClick = { onShare(video) },
                            testTag = "player_share_button",
                        )
                    }
                    item {
                        PlayerChip(
                            icon = if (watchLater) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            label = if (watchLater) "Saved" else "Watch later",
                            active = watchLater,
                            onClick = { onToggleWatchLater(video) },
                            testTag = "player_watch_later_button",
                        )
                    }
                    item {
                        PlayerChip(
                            icon = Icons.Outlined.PlaylistAdd,
                            label = "Playlist",
                            onClick = { onOpenPlaylistPicker(video) },
                            testTag = "player_playlist_button",
                        )
                    }
                }
            }

            // Comments section card (community + user's Firestore comments)
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Comments · ${VideoCatalog.formatCompactCount(video.commentsCount + userCommentsForVideo.size)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(photoUrl = photoUrl, displayName = displayName, size = 32.dp)
                            Spacer(Modifier.width(10.dp))
                            OutlinedTextField(
                                value = commentDraft,
                                onValueChange = { commentDraft = it.take(500) },
                                placeholder = { Text(stringResource(R.string.add_comment_hint), style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("comment_input"),
                            )
                            IconButton(
                                onClick = {
                                    if (commentDraft.isNotBlank()) {
                                        onAddComment(commentDraft)
                                        commentDraft = ""
                                    }
                                },
                                enabled = commentDraft.isNotBlank(),
                                modifier = Modifier.testTag("send_comment_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Post comment",
                                    tint = if (commentDraft.isNotBlank()) YouTubeRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (userCommentsForVideo.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            userCommentsForVideo.forEach { uc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    UserAvatar(photoUrl = photoUrl, displayName = uc.authorName, size = 28.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${uc.authorName} · ${uc.authorHandle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(text = uc.text, style = MaterialTheme.typography.bodyMedium)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(top = 2.dp),
                                        ) {
                                            Text(
                                                text = "Like (${uc.likesCount})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier
                                                    .clickable { onLikeUserComment(uc) }
                                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteUserComment(uc.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Delete comment",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(8.dp))

                        communityForVideo.forEach { cc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(cc.accentHex)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = cc.authorName.first().toString(),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${cc.authorHandle} · ${cc.postedAgo}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = cc.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${cc.likesLabel} likes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Up next",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }

            items(upNext, key = { it.id }) { related ->
                CompactVideoRow(
                    video = related,
                    onClick = { onSelectRelatedVideo(related) },
                )
            }
        }
    }
}

@Composable
private fun PlayerChip(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .height(38.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
