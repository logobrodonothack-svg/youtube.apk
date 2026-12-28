package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.model.PlaylistVisibility
import com.example.data.model.PostMediaType
import com.example.ui.theme.YouTubeRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val MAX_POST_CAROUSEL_ITEMS = 100

data class SelectedVideoInfo(
    val uri: Uri,
    val fileName: String?,
    val sizeLabel: String?,
    val durationLabel: String,
    val thumbnail: Bitmap?,
)

data class SelectedPostMedia(
    val uriString: String,
    val type: PostMediaType,
)

private fun tryPersistReadPermission(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    } catch (_: Exception) {
        // Picker URIs on some Android builds grant temporary access without persistable flags.
    }
}

private suspend fun inspectVideoUri(context: Context, uri: Uri): SelectedVideoInfo =
    withContext(Dispatchers.IO) {
        var fileName: String? = null
        var sizeBytes: Long? = null
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) fileName = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        } catch (_: Exception) {
            // Safe fallback
        }

        val sizeLabel = sizeBytes?.let { bytes ->
            val mb = bytes / (1024.0 * 1024.0)
            if (mb >= 1.0) String.format("%.1f MB", mb) else String.format("%d KB", (bytes / 1024L).coerceAtLeast(1L))
        }

        var durationLabel = "0:00"
        var frame: Bitmap? = null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (durationMs > 0L) {
                durationLabel = VideoCatalog.formatSeconds((durationMs / 1000L).toInt())
            }
            frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) {
            // Graceful fallback when metadata unavailable
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        SelectedVideoInfo(
            uri = uri,
            fileName = fileName,
            sizeLabel = sizeLabel,
            durationLabel = durationLabel,
            thumbnail = frame,
        )
    }

@Composable
fun VideoFrameThumbnail(
    uriString: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember(uriString) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(uriString) {
        bitmap = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, Uri.parse(uriString))
                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (_: Exception) {
                null
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(Color(0xFF1F2937), Color(0xFF0F172A)))
        ),
        contentAlignment = Alignment.Center,
    ) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = "Video preview thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Movie,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(34.dp),
            )
        }
    }
}

/**
 * Create Hub bottom sheet opened from the bottom nav '+' button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateHubBottomSheet(
    channelCreated: Boolean,
    onOpenChannel: () -> Unit,
    onAddStory: () -> Unit,
    onUploadVideo: () -> Unit,
    onCreatePost: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Create",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )

            CreateHubOptionRow(
                icon = Icons.Filled.AccountCircle,
                title = if (channelCreated) "Your channel" else "Create a channel",
                subtitle = if (channelCreated) "Open Home, Videos, Playlists & Posts" else "Set name, handle, URL, photo & banner",
                iconTint = Color(0xFF7C3AED),
                onClick = onOpenChannel,
                testTag = "create_hub_channel",
            )
            CreateHubOptionRow(
                icon = Icons.Filled.AutoAwesome,
                title = "Add to your story",
                subtitle = "Gallery photo or video up to 60 seconds",
                iconTint = Color(0xFFEC4899),
                onClick = onAddStory,
                testTag = "create_hub_add_story",
            )
            CreateHubOptionRow(
                icon = Icons.Filled.Upload,
                title = "Upload a video",
                subtitle = "Choose video, add title & description",
                iconTint = YouTubeRed,
                onClick = onUploadVideo,
                testTag = "create_hub_upload_video",
            )
            CreateHubOptionRow(
                icon = Icons.Outlined.PostAdd,
                title = "Create a post",
                subtitle = "Add caption & select up to 100 photos/videos carousel",
                iconTint = Color(0xFF0284C7),
                onClick = onCreatePost,
                testTag = "create_hub_create_post",
            )
            CreateHubOptionRow(
                icon = Icons.Filled.PlaylistAdd,
                title = "New playlist",
                subtitle = "Organize your saved videos into a list",
                iconTint = Color(0xFF059669),
                onClick = onCreatePlaylist,
                testTag = "create_hub_new_playlist",
            )
        }
    }
}

@Composable
private fun CreateHubOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * 1. Create Page → Upload Video (Choose Video, Add Title, Add Description).
 */
@Composable
fun UploadVideoScreen(
    onBack: () -> Unit,
    onPublish: (
        title: String,
        description: String,
        videoUri: String,
        durationLabel: String,
        fileName: String?,
        sizeLabel: String?,
        category: String,
        visibility: PlaylistVisibility,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedVideo by remember { mutableStateOf<SelectedVideoInfo?>(null) }
    var isLoadingMeta by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tech") }
    var visibility by remember { mutableStateOf(PlaylistVisibility.PUBLIC) }
    var isPublishing by remember { mutableStateOf(false) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            tryPersistReadPermission(context, uri)
            isLoadingMeta = true
            scope.launch {
                val info = inspectVideoUri(context, uri)
                selectedVideo = info
                if (title.isBlank() && !info.fileName.isNullOrBlank()) {
                    title = info.fileName.substringBeforeLast(".").replace("_", " ").take(160)
                }
                isLoadingMeta = false
            }
        }
    }

    val canPublish = selectedVideo != null && title.isNotBlank() && !isPublishing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Top header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("upload_video_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Text(
                text = "Upload video",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    val info = selectedVideo ?: return@Button
                    isPublishing = true
                    onPublish(
                        title,
                        description,
                        info.uri.toString(),
                        info.durationLabel,
                        info.fileName,
                        info.sizeLabel,
                        selectedCategory,
                        visibility,
                    )
                },
                enabled = canPublish,
                colors = ButtonDefaults.buttonColors(containerColor = YouTubeRed),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .padding(end = 10.dp)
                    .testTag("publish_video_button"),
            ) {
                Text("Publish", color = Color.White)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Choose Video picker / preview card
            val current = selectedVideo
            if (current == null) {
                Surface(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .testTag("choose_video_button"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(YouTubeRed.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VideoFile,
                                contentDescription = "Choose video",
                                tint = YouTubeRed,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (isLoadingMeta) "Loading video..." else "Choose a video",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Pick any video from your gallery",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black),
                    ) {
                        if (current.thumbnail != null) {
                            Image(
                                bitmap = current.thumbnail.asImageBitmap(),
                                contentDescription = "Selected video preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(48.dp),
                                )
                            }
                        }
                        // Duration badge
                        Surface(
                            color = Color.Black.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = current.durationLabel,
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        // Change video pill
                        Surface(
                            onClick = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            color = Color.Black.copy(alpha = 0.68f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .testTag("change_video_button"),
                        ) {
                            Text(
                                text = "Change video",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = listOfNotNull(current.fileName, current.sizeLabel).joinToString(" · ").ifBlank { "Selected video" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { selectedVideo = null }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove video",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Title input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(160) },
                label = { Text("Add title *") },
                placeholder = { Text("Create a catchy title for your video") },
                supportingText = { Text("${title.length} / 160") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_video_title_input"),
            )

            // Description input
            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(2000) },
                label = { Text("Add description") },
                placeholder = { Text("Tell viewers about your video") },
                supportingText = { Text("${description.length} / 2000") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_video_description_input"),
            )

            // Category chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(VideoCatalog.categories.drop(1)) { _, cat ->
                        val active = cat == selectedCategory
                        Surface(
                            onClick = { selectedCategory = cat },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.height(36.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Visibility
            VisibilitySelector(
                selected = visibility,
                onSelect = { visibility = it },
            )

            // Storage transparency note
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
                        text = "Your video title, description, category, and visibility sync to your Google account. The selected video file stays on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/**
 * 2. Create Page → Create Post (Add Caption, Add Media Photo/Video, Select Multiple Carousel up to 100).
 */
@Composable
fun CreatePostScreen(
    onBack: () -> Unit,
    onPublish: (
        caption: String,
        mediaItems: List<Pair<String, PostMediaType>>,
        visibility: PlaylistVisibility,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var caption by remember { mutableStateOf("") }
    val mediaItems = remember { mutableStateListOf<SelectedPostMedia>() }
    var visibility by remember { mutableStateOf(PlaylistVisibility.PUBLIC) }
    var isPublishing by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(pageCount = { mediaItems.size })
    val thumbListState = rememberLazyListState()

    LaunchedEffect(pagerState.currentPage, mediaItems.size) {
        if (mediaItems.isNotEmpty() && pagerState.currentPage in mediaItems.indices) {
            thumbListState.animateScrollToItem(pagerState.currentPage)
        }
    }

    val multiMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = MAX_POST_CAROUSEL_ITEMS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val existing = mediaItems.map { it.uriString }.toSet()
            val remaining = (MAX_POST_CAROUSEL_ITEMS - mediaItems.size).coerceAtLeast(0)
            uris.take(remaining).forEach { uri ->
                val uriStr = uri.toString()
                if (uriStr !in existing) {
                    tryPersistReadPermission(context, uri)
                    val mime = try {
                        context.contentResolver.getType(uri).orEmpty()
                    } catch (_: Exception) {
                        ""
                    }
                    val type = if (mime.startsWith("video/")) PostMediaType.VIDEO else PostMediaType.IMAGE
                    mediaItems.add(SelectedPostMedia(uriStr, type))
                }
            }
        }
    }

    val canPublish = (caption.isNotBlank() || mediaItems.isNotEmpty()) && !isPublishing
    val remainingSlots = (MAX_POST_CAROUSEL_ITEMS - mediaItems.size).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("create_post_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Text(
                text = "Create post",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    isPublishing = true
                    onPublish(
                        caption,
                        mediaItems.map { it.uriString to it.type },
                        visibility,
                    )
                },
                enabled = canPublish,
                colors = ButtonDefaults.buttonColors(containerColor = YouTubeRed),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .padding(end = 10.dp)
                    .testTag("publish_post_button"),
            ) {
                Text("Post", color = Color.White)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Caption field
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(2200) },
                label = { Text("Add caption") },
                placeholder = { Text("Share an update, photo story, or carousel...") },
                supportingText = { Text("${caption.length} / 2200") },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_post_caption_input"),
            )

            // Media header + 100 counter badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Collections,
                    contentDescription = null,
                    tint = YouTubeRed,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Media Carousel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (mediaItems.size == MAX_POST_CAROUSEL_ITEMS) {
                        YouTubeRed.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.testTag("carousel_count_badge"),
                ) {
                    Text(
                        text = "${mediaItems.size} / $MAX_POST_CAROUSEL_ITEMS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (mediaItems.size == MAX_POST_CAROUSEL_ITEMS) YouTubeRed else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // Selected Media Carousel Pager
            if (mediaItems.isEmpty()) {
                Surface(
                    onClick = {
                        multiMediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .testTag("add_post_media_button"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0284C7).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = "Add photos or videos",
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Add Media (Photo / Video)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Select up to 100 photos and videos for your carousel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                // Swipeable carousel preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("post_carousel_pager"),
                    ) { page ->
                        val item = mediaItems[page]
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (item.type == PostMediaType.VIDEO) {
                                VideoFrameThumbnail(
                                    uriString = item.uriString,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Video slide",
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            } else {
                                AsyncImage(
                                    model = Uri.parse(item.uriString),
                                    contentDescription = "Photo slide ${page + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            // Slide type badge
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp),
                            ) {
                                Text(
                                    text = if (item.type == PostMediaType.VIDEO) "VIDEO" else "PHOTO",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    // Position counter badge (e.g. "1 / 12")
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${mediaItems.size}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }

                    // Remove current slide button
                    Surface(
                        onClick = {
                            val idx = pagerState.currentPage
                            if (idx in mediaItems.indices) {
                                mediaItems.removeAt(idx)
                            }
                        },
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(40.dp)
                            .testTag("remove_carousel_item_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove this item",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Scrollable thumbnail strip to quickly jump through up to 100 items
                LazyRow(
                    state = thumbListState,
                    contentPadding = PaddingValues(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(mediaItems) { index, item ->
                        val selected = index == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) YouTubeRed else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                },
                        ) {
                            if (item.type == PostMediaType.VIDEO) {
                                VideoFrameThumbnail(
                                    uriString = item.uriString,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(18.dp),
                                )
                            } else {
                                AsyncImage(
                                    model = Uri.parse(item.uriString),
                                    contentDescription = "Thumbnail ${index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(3.dp),
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 3.dp),
                                )
                            }
                        }
                    }
                }

                // Add more & Clear all controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            multiMediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        enabled = remainingSlots > 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_more_media_button"),
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (remainingSlots > 0) "Add more ($remainingSlots left)" else "Max 100 reached")
                    }
                    OutlinedButton(onClick = { mediaItems.clear() }) {
                        Text("Clear")
                    }
                }
            }

            VisibilitySelector(
                selected = visibility,
                onSelect = { visibility = it },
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
                        text = "Swipe left or right on the preview to inspect your carousel. Caption and post list sync to your Google account; selected media stays on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun VisibilitySelector(
    selected: PlaylistVisibility,
    onSelect: (PlaylistVisibility) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Visibility", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlaylistVisibility.entries.forEach { vis ->
                val active = vis == selected
                Surface(
                    onClick = { onSelect(vis) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = vis.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
