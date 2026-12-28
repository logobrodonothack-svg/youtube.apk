package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.VideoCatalog
import com.example.data.model.SavedVideo
import com.example.data.model.VideoItem
import com.example.ui.components.UserAvatar
import com.example.ui.components.VideoFeedCard
import com.example.ui.components.VideoThumbnailArtwork
import com.example.ui.components.YouTubeBrandLogo
import com.example.ui.theme.YouTubeRed

@Composable
fun HomeScreen(
    isDark: Boolean,
    displayName: String,
    photoUrl: String?,
    selectedCategory: String,
    savedVideos: Map<String, SavedVideo>,
    unreadNotificationCount: Int,
    onSelectCategory: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAccount: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onShortClick: (VideoItem) -> Unit,
    onToggleWatchLater: (VideoItem) -> Unit,
    onAddToPlaylist: (VideoItem) -> Unit,
    onShareVideo: (VideoItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filteredVideos = remember(selectedCategory) {
        if (selectedCategory == "All") {
            VideoCatalog.videos
        } else if (selectedCategory == "Live") {
            VideoCatalog.videos.filter { it.live || it.category == "Live" }
        } else {
            VideoCatalog.videos.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        // Sticky-feel YouTube Top App Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YouTubeBrandLogo(isDark = isDark)
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("home_notifications_button"),
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotificationCount > 0) {
                                Badge(containerColor = YouTubeRed) {
                                    Text(unreadNotificationCount.toString(), color = Color.White)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (unreadNotificationCount > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                            contentDescription = stringResource(R.string.cd_notifications),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("home_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(
                    onClick = onOpenAccount,
                    modifier = Modifier.testTag("home_account_button"),
                ) {
                    UserAvatar(
                        photoUrl = photoUrl,
                        displayName = displayName,
                        size = 28.dp,
                    )
                }
            }
        }

        // Category pill filter strip
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(VideoCatalog.categories, key = { it }) { category ->
                    val selected = category == selectedCategory
                    Surface(
                        onClick = { onSelectCategory(category) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("category_chip_${category.lowercase()}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.background
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        // First two videos
        val firstBatch = filteredVideos.take(2)
        items(firstBatch, key = { it.id }) { video ->
            val saved = savedVideos[video.id]
            VideoFeedCard(
                video = video,
                progressPercent = (saved?.progressPercent ?: 0L).toInt(),
                isWatchLater = saved?.watchLater ?: false,
                onClick = { onVideoClick(video) },
                onToggleWatchLater = { onToggleWatchLater(video) },
                onAddToPlaylist = { onAddToPlaylist(video) },
                onShare = { onShareVideo(video) },
            )
        }

        // Embedded Shorts Shelf when viewing All
        if (selectedCategory == "All") {
            item {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(YouTubeRed),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ElectricBolt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Shorts",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(VideoCatalog.shorts, key = { it.id }) { shortItem ->
                            Box(
                                modifier = Modifier
                                    .width(152.dp)
                                    .aspectRatio(9f / 16f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onShortClick(shortItem) }
                                    .testTag("home_short_${shortItem.id}"),
                            ) {
                                VideoThumbnailArtwork(
                                    video = shortItem,
                                    showDurationBadge = false,
                                    showTopBadge = false,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.45f to Color.Transparent,
                                                1.0f to Color.Black.copy(alpha = 0.85f),
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        text = shortItem.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = shortItem.viewsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.82f),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }
        }

        // Remaining videos
        val remaining = filteredVideos.drop(2)
        items(remaining, key = { it.id }) { video ->
            val saved = savedVideos[video.id]
            VideoFeedCard(
                video = video,
                progressPercent = (saved?.progressPercent ?: 0L).toInt(),
                isWatchLater = saved?.watchLater ?: false,
                onClick = { onVideoClick(video) },
                onToggleWatchLater = { onToggleWatchLater(video) },
                onAddToPlaylist = { onAddToPlaylist(video) },
                onShare = { onShareVideo(video) },
            )
        }
    }
}
