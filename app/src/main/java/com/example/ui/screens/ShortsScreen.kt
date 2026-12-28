package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.VideoCatalog
import com.example.data.model.ChannelInfo
import com.example.data.model.SavedVideo
import com.example.data.model.Subscription
import com.example.data.model.VideoItem
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.VideoThumbnailArtwork
import com.example.ui.theme.YouTubeRed

@Composable
fun ShortsScreen(
    savedVideos: Map<String, SavedVideo>,
    subscriptions: Map<String, Subscription>,
    onToggleLike: (VideoItem) -> Unit,
    onToggleDislike: (VideoItem) -> Unit,
    onToggleWatchLater: (VideoItem) -> Unit,
    onToggleSubscribe: (ChannelInfo) -> Unit,
    onOpenFullVideo: (VideoItem) -> Unit,
    onShare: (VideoItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shorts = VideoCatalog.shorts
    val pagerState = rememberPagerState(pageCount = { shorts.size })

    VerticalPager(
        state = pagerState,
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) { page ->
        val item = shorts[page]
        val saved = savedVideos[item.id]
        val liked = saved?.liked ?: false
        val disliked = saved?.disliked ?: false
        val watchLater = saved?.watchLater ?: false
        val subscribed = subscriptions.containsKey(item.channel.id)
        var paused by remember(item.id) { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable { paused = !paused }
                .testTag("short_page_${item.id}"),
        ) {
            VideoThumbnailArtwork(
                video = item,
                showDurationBadge = false,
                showTopBadge = false,
                modifier = Modifier.fillMaxSize(),
            )

            // Contrast gradient
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.35f),
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.85f),
                        )
                    )
            )

            // Top Shorts label
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Shorts",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
            }

            if (paused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Resume",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }

            // Bottom-left creator info & title
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 86.dp, bottom = 22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChannelAvatar(channel = item.channel, size = 34.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = item.channel.handle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        onClick = { onToggleSubscribe(item.channel) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (subscribed) Color.White.copy(alpha = 0.24f) else Color.White,
                        modifier = Modifier.testTag("short_subscribe_${item.id}"),
                    ) {
                        Text(
                            text = if (subscribed) "Subscribed" else "Subscribe",
                            color = if (subscribed) Color.White else Color.Black,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Original audio · ${item.channel.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Right-side action rail
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ShortRailAction(
                    icon = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                    label = VideoCatalog.formatCompactCount(item.likesCount + if (liked) 1 else 0),
                    tint = if (liked) YouTubeRed else Color.White,
                    onClick = { onToggleLike(item) },
                )
                ShortRailAction(
                    icon = if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                    label = "Dislike",
                    tint = if (disliked) YouTubeRed else Color.White,
                    onClick = { onToggleDislike(item) },
                )
                ShortRailAction(
                    icon = Icons.Outlined.Comment,
                    label = VideoCatalog.formatCompactCount(item.commentsCount),
                    onClick = { onOpenFullVideo(item) },
                )
                ShortRailAction(
                    icon = if (watchLater) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    label = if (watchLater) "Saved" else "Save",
                    tint = if (watchLater) Color(0xFFFBBF24) else Color.White,
                    onClick = { onToggleWatchLater(item) },
                )
                ShortRailAction(
                    icon = Icons.Filled.Share,
                    label = "Share",
                    onClick = { onShare(item) },
                )
            }
        }
    }
}

@Composable
private fun ShortRailAction(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.38f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Medium,
        )
    }
}
