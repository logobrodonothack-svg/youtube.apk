package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.PostMediaType
import com.example.data.model.Story
import com.example.data.model.StoryComment
import com.example.data.model.StoryUploadStatus
import com.example.ui.components.UserAvatar
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.YouTubeRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val MAX_STORY_VIDEO_SECONDS = 60

private data class SelectedStoryMedia(
    val uri: Uri,
    val type: PostMediaType,
    val durationSeconds: Int,
    val videoTooLong: Boolean,
    val previewFrame: Bitmap?,
)

private fun persistStoryMediaPermission(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    } catch (_: Exception) {
        // Temporary picker grant remains active for the session.
    }
}

private suspend fun inspectStoryMedia(context: Context, uri: Uri): SelectedStoryMedia =
    withContext(Dispatchers.IO) {
        val mime = try {
            context.contentResolver.getType(uri).orEmpty()
        } catch (_: Exception) {
            ""
        }
        val isVideo = mime.startsWith("video/")
        if (!isVideo) {
            return@withContext SelectedStoryMedia(
                uri = uri,
                type = PostMediaType.IMAGE,
                durationSeconds = 5,
                videoTooLong = false,
                previewFrame = null,
            )
        }
        var durationSec = 10
        var frame: Bitmap? = null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (ms > 0L) {
                durationSec = ((ms + 999L) / 1000L).toInt().coerceAtLeast(1)
            }
            frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) {
            // Safe fallback
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
        SelectedStoryMedia(
            uri = uri,
            type = PostMediaType.VIDEO,
            durationSeconds = durationSec,
            videoTooLong = durationSec > MAX_STORY_VIDEO_SECONDS,
            previewFrame = frame,
        )
    }

/**
 * 1 & 3. Create Page → Add to your story (Gallery Photo/Video up to 60 seconds).
 */
@Composable
fun AddStoryScreen(
    onBack: () -> Unit,
    onShareStory: (
        mediaUri: String,
        mediaType: PostMediaType,
        caption: String,
        durationSeconds: Int,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedMedia by remember { mutableStateOf<SelectedStoryMedia?>(null) }
    var isInspecting by remember { mutableStateOf(false) }
    var caption by remember { mutableStateOf("") }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            persistStoryMediaPermission(context, uri)
            isInspecting = true
            scope.launch {
                selectedMedia = inspectStoryMedia(context, uri)
                isInspecting = false
            }
        }
    }

    val canShare = selectedMedia != null && selectedMedia?.videoTooLong == false && !isInspecting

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
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("add_story_back"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Add to your story",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "Photo or video · Max 60 seconds",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = {
                    val media = selectedMedia ?: return@Button
                    onShareStory(
                        media.uri.toString(),
                        media.type,
                        caption.trim(),
                        media.durationSeconds.coerceIn(1, MAX_STORY_VIDEO_SECONDS),
                    )
                },
                enabled = canShare,
                colors = ButtonDefaults.buttonColors(containerColor = YouTubeRed),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .padding(end = 10.dp)
                    .testTag("share_story_button"),
            ) {
                Text("Share", color = Color.White)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val current = selectedMedia
            if (current == null) {
                // Gallery Photo / Video picker card
                Surface(
                    onClick = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .aspectRatio(9f / 14f)
                        .testTag("story_pick_gallery_button"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(YouTubeRed, Color(0xFFEC4899))
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = "Pick photo or video from gallery",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = if (isInspecting) "Loading media..." else "Choose from Gallery",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Select a photo or a video up to 60 seconds",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "60s max video limit",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            } else {
                // Vertical 9:16 story preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .aspectRatio(9f / 14f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black),
                ) {
                    if (current.type == PostMediaType.VIDEO) {
                        if (current.previewFrame != null) {
                            Image(
                                bitmap = current.previewFrame.asImageBitmap(),
                                contentDescription = "Selected story video preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            VideoFrameThumbnail(
                                uriString = current.uri.toString(),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Video story",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    } else {
                        AsyncImage(
                            model = current.uri,
                            contentDescription = "Selected story photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Duration / media badge
                    Surface(
                        color = if (current.videoTooLong) YouTubeRed else Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = if (current.type == PostMediaType.VIDEO) {
                                "${VideoCatalog.formatSeconds(current.durationSeconds)} / 1:00"
                            } else {
                                "PHOTO"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }

                    // Change media button
                    Surface(
                        onClick = {
                            galleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        color = Color.Black.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .testTag("story_change_media_button"),
                    ) {
                        Text(
                            text = "Change",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }

                    if (caption.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 14.dp, vertical = 18.dp),
                        ) {
                            Text(
                                text = caption,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                if (current.videoTooLong) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = YouTubeRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, YouTubeRed.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_duration_error"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "This video is ${VideoCatalog.formatSeconds(current.durationSeconds)}. Stories support videos up to 60 seconds.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium,
                            )
                            OutlinedButton(
                                onClick = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Text("Choose another video or photo")
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(200) },
                label = { Text("Add caption (optional)") },
                placeholder = { Text("Say something on your story...") },
                supportingText = { Text("${caption.length} / 200") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("story_caption_input"),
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
                        text = "Your story caption, likes, and comments sync to your Google account. The selected photo or video stays stored on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * 4. Floating "Uploading to your story..." / "Uploaded to your story — VIEW" banner.
 */
@Composable
fun StoryUploadBanner(
    status: StoryUploadStatus,
    onViewStory: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1F1F23),
        tonalElevation = 8.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("story_upload_banner"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Media thumbnail preview
                val uriStr = when (status) {
                    is StoryUploadStatus.Uploading -> status.mediaUri
                    is StoryUploadStatus.Uploaded -> status.mediaUri
                }
                val type = when (status) {
                    is StoryUploadStatus.Uploading -> status.mediaType
                    is StoryUploadStatus.Uploaded -> status.mediaType
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black),
                ) {
                    if (type == PostMediaType.VIDEO) {
                        VideoFrameThumbnail(uriString = uriStr, modifier = Modifier.fillMaxSize())
                    } else {
                        AsyncImage(
                            model = Uri.parse(uriStr),
                            contentDescription = "Uploading story thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (status is StoryUploadStatus.Uploaded) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = when (status) {
                                is StoryUploadStatus.Uploading -> "Uploading to your story..."
                                is StoryUploadStatus.Uploaded -> "Uploaded to your story"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = when (status) {
                            is StoryUploadStatus.Uploading -> "Saving story to your channel"
                            is StoryUploadStatus.Uploaded -> "Tap VIEW to open your story"
                        },
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }

                if (status is StoryUploadStatus.Uploaded) {
                    TextButton(
                        onClick = { onViewStory(status.storyId) },
                        modifier = Modifier.testTag("story_upload_view_button"),
                    ) {
                        Text(
                            text = "VIEW",
                            color = Color(0xFF3EA6FF),
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss upload status",
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (status is StoryUploadStatus.Uploading) {
                val animatedProgress by animateFloatAsState(
                    targetValue = status.progress.coerceIn(0f, 1f),
                    label = "storyUploadProgress",
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = YouTubeRed,
                    trackColor = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                )
            }
        }
    }
}

/**
 * 2. Channel Page → View Story (with segmented progress bar, Like, Comments, More).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerScreen(
    stories: List<Story>,
    startStoryId: String?,
    channelName: String,
    channelHandle: String,
    channelPhotoUrl: String?,
    comments: List<StoryComment>,
    onActiveStoryChanged: (String?) -> Unit,
    onToggleLike: (Story) -> Unit,
    onAddComment: (String, String) -> Unit,
    onDeleteComment: (String, String) -> Unit,
    onDeleteStory: (String) -> Unit,
    onAddStory: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    if (stories.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val sortedStories = remember(stories) {
        stories.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
    }
    var currentIndex by remember(sortedStories.size, startStoryId) {
        val found = startStoryId?.let { target -> sortedStories.indexOfFirst { it.id == target } } ?: -1
        mutableIntStateOf(if (found >= 0) found else sortedStories.lastIndex.coerceAtLeast(0))
    }
    val safeIndex = currentIndex.coerceIn(0, sortedStories.lastIndex)
    val currentStory = sortedStories[safeIndex]

    var paused by remember { mutableStateOf(false) }
    var progress by remember(currentStory.id) { mutableFloatStateOf(0f) }
    var showCommentsSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }

    LaunchedEffect(currentStory.id) {
        onActiveStoryChanged(currentStory.id)
    }

    // Auto-advance timer
    LaunchedEffect(currentStory.id, paused, showCommentsSheet, showMoreSheet) {
        val totalMs = (currentStory.durationSeconds.coerceIn(5L, 60L) * 1000L)
        val stepMs = 80L
        while (progress < 1f && !paused && !showCommentsSheet && !showMoreSheet) {
            delay(stepMs)
            progress = (progress + (stepMs.toFloat() / totalMs.toFloat())).coerceAtMost(1f)
        }
        if (progress >= 1f && !paused && !showCommentsSheet && !showMoreSheet) {
            if (safeIndex < sortedStories.lastIndex) {
                currentIndex = safeIndex + 1
            } else {
                onClose()
            }
        }
    }

    val relativeTime = remember(currentStory.createdAt) {
        val ms = currentStory.createdAt?.toDate()?.time
        if (ms == null) "Just now"
        else DateUtils.getRelativeTimeSpanString(ms, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
    }

    val shareStory: () -> Unit = {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$channelName Story")
            putExtra(
                Intent.EXTRA_TEXT,
                buildString {
                    append("Check out $channelName's story ($channelHandle)")
                    if (currentStory.caption.isNotBlank()) append(": \"${currentStory.caption}\"")
                }
            )
        }
        context.startActivity(Intent.createChooser(intent, "Share story"))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("story_viewer_screen"),
    ) {
        // Story Media Background
        val mediaType = PostMediaType.fromRaw(currentStory.mediaType)
        if (mediaType == PostMediaType.VIDEO) {
            VideoFrameThumbnail(
                uriString = currentStory.mediaUri,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AsyncImage(
                model = Uri.parse(currentStory.mediaUri),
                contentDescription = "Story photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Top & bottom readability scrims
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent))),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))),
        )

        // Left / Right tap zones to jump between stories
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 86.dp, bottom = 104.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxHeight()
                    .clickable {
                        if (safeIndex > 0) currentIndex = safeIndex - 1
                        else progress = 0f
                    },
            )
            Box(
                modifier = Modifier
                    .weight(0.30f)
                    .fillMaxHeight()
                    .clickable { paused = !paused },
            )
            Box(
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxHeight()
                    .clickable {
                        if (safeIndex < sortedStories.lastIndex) currentIndex = safeIndex + 1
                        else onClose()
                    },
            )
        }

        // Top segmented progress bars + header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                sortedStories.forEachIndexed { idx, _ ->
                    val segProgress = when {
                        idx < safeIndex -> 1f
                        idx == safeIndex -> progress
                        else -> 0f
                    }
                    LinearProgressIndicator(
                        progress = { segProgress },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.34f),
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UserAvatar(
                    photoUrl = channelPhotoUrl,
                    displayName = channelName,
                    size = 38.dp,
                    borderColor = Color.White.copy(alpha = 0.7f),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = channelName,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (mediaType == PostMediaType.VIDEO) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = VideoCatalog.formatSeconds(currentStory.durationSeconds.toInt()),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "$channelHandle · $relativeTime",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                IconButton(onClick = { paused = !paused }) {
                    Icon(
                        imageVector = if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = if (paused) "Play story" else "Pause story",
                        tint = Color.White,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("story_viewer_close"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close story",
                        tint = Color.White,
                    )
                }
            }
        }

        // Caption + bottom bar (Like, Comments, More)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (currentStory.caption.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = currentStory.caption,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 1. Like
                StoryActionPill(
                    icon = if (currentStory.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    iconTint = if (currentStory.liked) YouTubeRed else Color.White,
                    label = if (currentStory.likesCount > 0L) "Like (${currentStory.likesCount})" else "Like",
                    onClick = { onToggleLike(currentStory) },
                    testTag = "story_like_button",
                )

                // 2. Comments
                StoryActionPill(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    iconTint = Color.White,
                    label = if (comments.isNotEmpty()) "Comments (${comments.size})" else "Comments",
                    onClick = { showCommentsSheet = true },
                    testTag = "story_comments_button",
                )

                // 3. More
                StoryActionPill(
                    icon = Icons.Filled.MoreVert,
                    iconTint = Color.White,
                    label = "More",
                    onClick = { showMoreSheet = true },
                    testTag = "story_more_button",
                )
            }
        }
    }

    // Story Comments Bottom Sheet
    if (showCommentsSheet) {
        var commentInput by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showCommentsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
            ) {
                Text(
                    text = "Comments (${comments.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))

                if (comments.isEmpty()) {
                    Text(
                        text = "No comments yet. Add the first comment on this story!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 18.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentPadding = PaddingValues(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(comments, key = { it.id }) { cmt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                UserAvatar(
                                    photoUrl = channelPhotoUrl,
                                    displayName = cmt.authorName,
                                    size = 32.dp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${cmt.authorName} · ${cmt.authorHandle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = cmt.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteComment(currentStory.id, cmt.id) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete comment",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it.take(500) },
                        placeholder = { Text("Add a comment...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_comment_input"),
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentInput.isNotBlank()) {
                                onAddComment(currentStory.id, commentInput)
                                commentInput = ""
                            }
                        },
                        enabled = commentInput.isNotBlank(),
                        modifier = Modifier.testTag("story_comment_send"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send comment",
                            tint = if (commentInput.isNotBlank()) YouTubeRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    // Story More Options Bottom Sheet
    if (showMoreSheet) {
        ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Story options",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                StoryMoreRow(
                    icon = Icons.Filled.AddCircleOutline,
                    label = "Add to your story",
                    subtitle = "Share another photo or 60s video",
                    onClick = {
                        showMoreSheet = false
                        onAddStory()
                    },
                )
                StoryMoreRow(
                    icon = Icons.Filled.Share,
                    label = "Share story",
                    subtitle = "Send story details to another app",
                    onClick = {
                        showMoreSheet = false
                        shareStory()
                    },
                )
                StoryMoreRow(
                    icon = Icons.Outlined.Info,
                    label = "Story details",
                    subtitle = "${if (PostMediaType.fromRaw(currentStory.mediaType) == PostMediaType.VIDEO) "Video (${currentStory.durationSeconds}s)" else "Photo"} · $relativeTime",
                    onClick = { showMoreSheet = false },
                )
                StoryMoreRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = "Delete story",
                    subtitle = "Remove this story from your channel",
                    tint = YouTubeRed,
                    onClick = {
                        showMoreSheet = false
                        val idToDelete = currentStory.id
                        if (sortedStories.size <= 1) {
                            onClose()
                        } else if (safeIndex >= sortedStories.lastIndex) {
                            currentIndex = (safeIndex - 1).coerceAtLeast(0)
                        }
                        onDeleteStory(idToDelete)
                    },
                )
            }
        }
    }
}

@Composable
private fun StoryActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.18f),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StoryMoreRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color? = null,
) {
    val effectiveTint = tint ?: MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = effectiveTint,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = effectiveTint,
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
