package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.VideoCatalog
import com.example.data.model.ChannelInfo
import com.example.data.model.SavedVideo
import com.example.data.model.Subscription
import com.example.data.model.VideoItem
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.UserAvatar
import com.example.ui.components.VideoFeedCard
import com.example.ui.components.YouTubeBrandLogo
import com.example.ui.theme.YouTubeRed

@Composable
fun SubscriptionsScreen(
    isDark: Boolean,
    displayName: String,
    photoUrl: String?,
    subscriptions: List<Subscription>,
    savedVideos: Map<String, SavedVideo>,
    selectedChannelId: String?,
    onSelectChannel: (String?) -> Unit,
    onToggleSubscribe: (ChannelInfo) -> Unit,
    onToggleBell: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAccount: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onToggleWatchLater: (VideoItem) -> Unit,
    onAddToPlaylist: (VideoItem) -> Unit,
    onShareVideo: (VideoItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val subIds = remember(subscriptions) { subscriptions.map { it.channelId }.toSet() }
    val subChannels = remember(subIds) { VideoCatalog.channels.filter { it.id in subIds } }
    val discoverChannels = remember(subIds) { VideoCatalog.channels.filter { it.id !in subIds } }

    val feedVideos = remember(subIds, selectedChannelId) {
        val base = VideoCatalog.videos.filter { it.channel.id in subIds }
        if (selectedChannelId != null) base.filter { it.channel.id == selectedChannelId } else base
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YouTubeBrandLogo(isDark = isDark)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.cd_search))
                }
                IconButton(onClick = onOpenAccount) {
                    UserAvatar(photoUrl = photoUrl, displayName = displayName, size = 28.dp)
                }
            }
        }

        if (subChannels.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(60.dp)
                                .clickable { onSelectChannel(null) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selectedChannelId == null) MaterialTheme.colorScheme.onBackground
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "All",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedChannelId == null) MaterialTheme.colorScheme.background
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "All",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    items(subChannels, key = { it.id }) { channel ->
                        val active = selectedChannelId == channel.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(64.dp)
                                .clickable { onSelectChannel(if (active) null else channel.id) },
                        ) {
                            ChannelAvatar(
                                channel = channel,
                                size = 54.dp,
                                modifier = if (active) {
                                    Modifier.border(2.dp, YouTubeRed, CircleShape).padding(2.dp)
                                } else Modifier,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = channel.name.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onBackground
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(6.dp))
            }

            // Bell controls for selected channel
            val activeSub = selectedChannelId?.let { id -> subscriptions.firstOrNull { it.channelId == id } }
            val activeChannel = selectedChannelId?.let { id -> subChannels.firstOrNull { it.id == id } }
            if (activeSub != null && activeChannel != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeChannel.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${activeChannel.handle} · ${activeChannel.subscribersLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onToggleBell(activeChannel.id) }) {
                            Icon(
                                imageVector = if (activeSub.bellEnabled) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsOff,
                                contentDescription = stringResource(R.string.cd_bell),
                                tint = if (activeSub.bellEnabled) YouTubeRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            onClick = { onToggleSubscribe(activeChannel) },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "Subscribed",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            items(feedVideos, key = { it.id }) { video ->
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
        } else {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Subscriptions,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Your subscriptions live here",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Subscribe to creators below and their newest uploads will appear in this feed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        if (discoverChannels.isNotEmpty()) {
            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = if (subChannels.isEmpty()) "Recommended channels" else "Discover more creators",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
            items(discoverChannels, key = { it.id }) { channel ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChannelAvatar(channel = channel, size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${channel.handle} · ${channel.subscribersLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        onClick = { onToggleSubscribe(channel) },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("discover_subscribe_${channel.id}"),
                    ) {
                        Text(
                            text = "Subscribe",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }
    }
}
