package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ChannelInfo
import com.example.data.model.ThumbnailStyle
import com.example.data.model.VideoItem
import com.example.ui.theme.GoogleGBlue
import com.example.ui.theme.GoogleGGreen
import com.example.ui.theme.GoogleGRed
import com.example.ui.theme.GoogleGYellow
import com.example.ui.theme.LiveRed
import com.example.ui.theme.PlusJakartaSansFamily

/**
 * YouTube logo lockup: renders the user-supplied wordmark image in light theme
 * and the red play mark paired with crisp light wordmark text in dark theme.
 */
@Composable
fun YouTubeBrandLogo(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    if (!isDark && !compact) {
        val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_youtube_wordmark) else null
        AsyncImage(
            model = R.drawable.img_youtube_wordmark,
            contentDescription = stringResource(R.string.cd_youtube_logo),
            placeholder = preview,
            error = preview,
            contentScale = ContentScale.Fit,
            modifier = modifier.height(30.dp),
        )
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_youtube_mark) else null
            AsyncImage(
                model = R.drawable.img_youtube_mark,
                contentDescription = stringResource(R.string.cd_youtube_logo),
                placeholder = preview,
                error = preview,
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(if (compact) 20.dp else 24.dp),
            )
            Text(
                text = "YouTube",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 18.sp else 21.sp,
                letterSpacing = (-0.8).sp,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

/**
 * Four-color Google "G" emblem drawn with vector paths for the Continue with Google button.
 */
@Composable
fun GoogleGIcon(modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.21f, cap = StrokeCap.Butt)
        val inset = w * 0.11f
        val arcSize = Size(w - inset * 2f, h - inset * 2f)
        val topLeft = Offset(inset, inset)

        // Blue arc (right)
        drawArc(
            color = GoogleGBlue,
            startAngle = -38f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        // Green arc (bottom)
        drawArc(
            color = GoogleGGreen,
            startAngle = 44f,
            sweepAngle = 92f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        // Yellow arc (left)
        drawArc(
            color = GoogleGYellow,
            startAngle = 136f,
            sweepAngle = 88f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        // Red arc (top)
        drawArc(
            color = GoogleGRed,
            startAngle = 224f,
            sweepAngle = 98f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        // Horizontal blue bar
        drawRect(
            color = GoogleGBlue,
            topLeft = Offset(w * 0.50f, h * 0.40f),
            size = Size(w * 0.44f, h * 0.20f),
        )
    }
}

@Composable
fun UserAvatar(
    photoUrl: String?,
    displayName: String,
    size: Dp,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
) {
    val initials = displayName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "Y" }

    val baseMod = modifier
        .size(size)
        .clip(CircleShape)
        .let { if (borderColor != null) it.border(1.5.dp, borderColor, CircleShape) else it }

    Box(
        modifier = baseMod.background(
            Brush.linearGradient(listOf(Color(0xFFFF0033), Color(0xFFCC0029)))
        ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.38f).sp,
        )
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = stringResource(R.string.cd_account_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun ChannelAvatar(
    channel: ChannelInfo,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
    showLiveRing: Boolean = false,
) {
    val accent = Color(channel.accentHex)
    Box(
        modifier = modifier
            .size(size)
            .let {
                if (showLiveRing) it.border(2.dp, LiveRed, CircleShape).padding(2.dp) else it
            }
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(accent, accent.copy(alpha = 0.72f))
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = channel.initials,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.34f).sp,
        )
    }
}

/**
 * Rich procedural Canvas thumbnail artwork so every video and Short has sharp, distinctive,
 * instant-loading visual identity with zero broken remote image links.
 */
@Composable
fun VideoThumbnailArtwork(
    video: VideoItem,
    modifier: Modifier = Modifier,
    showDurationBadge: Boolean = true,
    showTopBadge: Boolean = true,
    progressPercent: Int = 0,
) {
    Box(modifier = modifier.clip(RoundedCornerShape(0.dp))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (video.thumbnailStyle) {
                ThumbnailStyle.CODE_STUDIO -> {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF0E1324), Color(0xFF1F294A), Color(0xFF3E183A))))
                    // Floating UI card silhouettes
                    drawRoundRect(
                        color = Color(0x33FFFFFF),
                        topLeft = Offset(w * 0.08f, h * 0.16f),
                        size = Size(w * 0.56f, h * 0.68f),
                        cornerRadius = CornerRadius(20f, 20f),
                    )
                    drawRoundRect(
                        color = Color(0xFFFF0033),
                        topLeft = Offset(w * 0.12f, h * 0.25f),
                        size = Size(w * 0.20f, h * 0.08f),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                    drawRoundRect(
                        color = Color(0xFF3EA6FF).copy(alpha = 0.85f),
                        topLeft = Offset(w * 0.12f, h * 0.40f),
                        size = Size(w * 0.42f, h * 0.06f),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawRoundRect(
                        color = Color(0x99FFFFFF),
                        topLeft = Offset(w * 0.12f, h * 0.52f),
                        size = Size(w * 0.34f, h * 0.06f),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xAAFF004C), Color.Transparent),
                            center = Offset(w * 0.82f, h * 0.35f),
                            radius = w * 0.32f,
                        ),
                        radius = w * 0.32f,
                        center = Offset(w * 0.82f, h * 0.35f),
                    )
                    // Play glyph device card
                    drawRoundRect(
                        color = Color(0xFF151C32),
                        topLeft = Offset(w * 0.68f, h * 0.18f),
                        size = Size(w * 0.24f, h * 0.66f),
                        cornerRadius = CornerRadius(26f, 26f),
                    )
                    drawRoundRect(
                        color = Color(0xFF4F46E5),
                        topLeft = Offset(w * 0.71f, h * 0.25f),
                        size = Size(w * 0.18f, h * 0.22f),
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                }

                ThumbnailStyle.CITY_NIGHT -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF0A0F28), Color(0xFF1B1040), Color(0xFF53184F))))
                    // Neon moon glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xCCFF4D79), Color(0x00FF4D79)),
                            center = Offset(w * 0.72f, h * 0.30f),
                            radius = h * 0.45f,
                        ),
                        radius = h * 0.45f,
                        center = Offset(w * 0.72f, h * 0.30f),
                    )
                    // Skyline towers
                    val heights = listOf(0.45f, 0.68f, 0.52f, 0.80f, 0.60f, 0.74f, 0.48f, 0.66f)
                    val bw = w / heights.size
                    heights.forEachIndexed { idx, hf ->
                        val left = idx * bw
                        val top = h * (1f - hf)
                        drawRect(
                            color = Color(0xFF0A0A1A),
                            topLeft = Offset(left + 2f, top),
                            size = Size(bw - 4f, h - top),
                        )
                        // Lit windows
                        var row = 0
                        while (top + 16f + row * 22f < h - 10f) {
                            val litColor = if ((idx + row) % 3 == 0) Color(0xFF38BDF8) else Color(0xFFF43F5E)
                            drawRect(
                                color = litColor.copy(alpha = 0.55f),
                                topLeft = Offset(left + bw * 0.22f, top + 16f + row * 22f),
                                size = Size(bw * 0.18f, 6f),
                            )
                            drawRect(
                                color = Color(0xFFFBBF24).copy(alpha = 0.40f),
                                topLeft = Offset(left + bw * 0.55f, top + 16f + row * 22f),
                                size = Size(bw * 0.18f, 6f),
                            )
                            row++
                        }
                    }
                    // Rain streak accents
                    for (i in 0..8) {
                        val sx = w * (0.08f + i * 0.10f)
                        drawLine(
                            color = Color(0x33FFFFFF),
                            start = Offset(sx, 0f),
                            end = Offset(sx - 24f, h * 0.45f),
                            strokeWidth = 2f,
                        )
                    }
                }

                ThumbnailStyle.MOUNTAIN_HORIZON -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF1E3A5F), Color(0xFFE07A5F), Color(0xFFF4D58D))))
                    drawCircle(
                        color = Color(0xFFFFF1C1),
                        radius = h * 0.19f,
                        center = Offset(w * 0.58f, h * 0.36f),
                    )
                    val far = Path().apply {
                        moveTo(0f, h * 0.72f)
                        lineTo(w * 0.22f, h * 0.40f)
                        lineTo(w * 0.42f, h * 0.62f)
                        lineTo(w * 0.68f, h * 0.28f)
                        lineTo(w * 0.88f, h * 0.55f)
                        lineTo(w, h * 0.44f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(far, Color(0xFF2B4162))
                    val near = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, h * 0.68f)
                        lineTo(w * 0.28f, h * 0.48f)
                        lineTo(w * 0.54f, h * 0.74f)
                        lineTo(w * 0.82f, h * 0.50f)
                        lineTo(w, h * 0.68f)
                        lineTo(w, h)
                        close()
                    }
                    drawPath(near, Color(0xFF0F2027))
                    // Alpine lake reflection sheen
                    drawRect(
                        color = Color(0x33FFFFFF),
                        topLeft = Offset(0f, h * 0.84f),
                        size = Size(w, h * 0.04f),
                    )
                }

                ThumbnailStyle.CULINARY_GLOW -> {
                    drawRect(Brush.radialGradient(listOf(Color(0xFF7C2D12), Color(0xFF29120A), Color(0xFF140905))))
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xAAFB923C), Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.56f),
                            radius = h * 0.55f,
                        ),
                        radius = h * 0.55f,
                        center = Offset(w * 0.5f, h * 0.56f),
                    )
                    // Ceramic bowl
                    drawCircle(Color(0xFF1C1917), radius = h * 0.34f, center = Offset(w * 0.5f, h * 0.58f))
                    drawCircle(Color(0xFFD97706), radius = h * 0.28f, center = Offset(w * 0.5f, h * 0.58f))
                    drawCircle(Color(0xFFFDE68A), radius = h * 0.11f, center = Offset(w * 0.42f, h * 0.52f))
                    drawCircle(Color(0xFFEA580C), radius = h * 0.06f, center = Offset(w * 0.42f, h * 0.52f))
                    // Green garnish dots
                    drawCircle(Color(0xFF22C55E), radius = h * 0.045f, center = Offset(w * 0.58f, h * 0.62f))
                    drawCircle(Color(0xFF16A34A), radius = h * 0.035f, center = Offset(w * 0.63f, h * 0.54f))
                    // Chopsticks
                    drawLine(Color(0xFFF5F5F4), Offset(w * 0.22f, h * 0.24f), Offset(w * 0.80f, h * 0.42f), strokeWidth = 7f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFE7E5E4), Offset(w * 0.26f, h * 0.17f), Offset(w * 0.82f, h * 0.35f), strokeWidth = 7f, cap = StrokeCap.Round)
                }

                ThumbnailStyle.GAMING_ARENA -> {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF042F2E), Color(0xFF065F46), Color(0xFF0F172A))))
                    // Diagonal arena light beams
                    drawLine(Color(0x6634D399), Offset(0f, 0f), Offset(w * 0.65f, h), strokeWidth = 42f)
                    drawLine(Color(0x4438BDF8), Offset(w, 0f), Offset(w * 0.35f, h), strokeWidth = 34f)
                    // Tactical grid circle
                    drawCircle(
                        color = Color(0x55FFFFFF),
                        radius = h * 0.30f,
                        center = Offset(w * 0.5f, h * 0.5f),
                        style = Stroke(width = 4f),
                    )
                    drawCircle(
                        color = Color(0xFF10B981),
                        radius = h * 0.10f,
                        center = Offset(w * 0.5f, h * 0.5f),
                    )
                    drawRoundRect(
                        color = Color(0x33FFFFFF),
                        topLeft = Offset(w * 0.10f, h * 0.72f),
                        size = Size(w * 0.80f, h * 0.08f),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                }

                ThumbnailStyle.PODCAST_MIC -> {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF271808), Color(0xFF451A03), Color(0xFF18181B))))
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xCCF59E0B), Color.Transparent),
                            center = Offset(w * 0.35f, h * 0.45f),
                            radius = h * 0.65f,
                        ),
                        radius = h * 0.65f,
                        center = Offset(w * 0.35f, h * 0.45f),
                    )
                    // Audio waveform bars
                    val bars = listOf(0.20f, 0.38f, 0.62f, 0.48f, 0.76f, 0.52f, 0.34f, 0.66f, 0.42f, 0.25f)
                    val gap = w * 0.045f
                    val startX = w * 0.38f
                    bars.forEachIndexed { idx, bf ->
                        val bh = h * bf * 0.62f
                        drawRoundRect(
                            color = Color(0xFFFBBF24),
                            topLeft = Offset(startX + idx * gap, (h - bh) / 2f),
                            size = Size(gap * 0.52f, bh),
                            cornerRadius = CornerRadius(8f, 8f),
                        )
                    }
                    // Studio mic silhouette
                    drawRoundRect(
                        color = Color(0xFF09090B),
                        topLeft = Offset(w * 0.16f, h * 0.24f),
                        size = Size(w * 0.12f, h * 0.42f),
                        cornerRadius = CornerRadius(40f, 40f),
                    )
                    drawRect(Color(0xFFD97706), Offset(w * 0.205f, h * 0.66f), Size(w * 0.03f, h * 0.20f))
                }

                ThumbnailStyle.MUSIC_VINYL -> {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF311042), Color(0xFF6D28D9), Color(0xFF1E1B4B))))
                    drawCircle(Color(0xFF111111), radius = h * 0.38f, center = Offset(w * 0.58f, h * 0.52f))
                    drawCircle(Color(0x22FFFFFF), radius = h * 0.30f, center = Offset(w * 0.58f, h * 0.52f), style = Stroke(3f))
                    drawCircle(Color(0x22FFFFFF), radius = h * 0.23f, center = Offset(w * 0.58f, h * 0.52f), style = Stroke(3f))
                    drawCircle(Color(0xFFFF0033), radius = h * 0.13f, center = Offset(w * 0.58f, h * 0.52f))
                    drawCircle(Color.White, radius = h * 0.03f, center = Offset(w * 0.58f, h * 0.52f))
                    // Album sleeve
                    drawRoundRect(
                        color = Color(0xFFF5D0FE),
                        topLeft = Offset(w * 0.16f, h * 0.14f),
                        size = Size(h * 0.72f, h * 0.72f),
                        cornerRadius = CornerRadius(14f, 14f),
                    )
                    drawRoundRect(
                        color = Color(0xFF7C3AED),
                        topLeft = Offset(w * 0.20f, h * 0.24f),
                        size = Size(h * 0.48f, h * 0.26f),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                }

                ThumbnailStyle.LIVE_STAGE -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF09090B), Color(0xFF3B0764), Color(0xFF9F1239))))
                    // Stage spotlights
                    val beam1 = Path().apply {
                        moveTo(w * 0.15f, 0f)
                        lineTo(w * 0.42f, h)
                        lineTo(w * 0.10f, h)
                        close()
                    }
                    val beam2 = Path().apply {
                        moveTo(w * 0.85f, 0f)
                        lineTo(w * 0.90f, h)
                        lineTo(w * 0.54f, h)
                        close()
                    }
                    drawPath(beam1, Color(0x44F43F5E))
                    drawPath(beam2, Color(0x4438BDF8))
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xCCFFFFFF), Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.55f),
                            radius = h * 0.38f,
                        ),
                        radius = h * 0.38f,
                        center = Offset(w * 0.5f, h * 0.55f),
                    )
                    drawRect(Color(0xCC000000), Offset(0f, h * 0.82f), Size(w, h * 0.18f))
                }

                ThumbnailStyle.TRAVEL_COAST -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFF0EA5E9))))
                    drawCircle(Color(0xFFFEF08A), radius = h * 0.16f, center = Offset(w * 0.78f, h * 0.25f))
                    // Sea
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF0369A1), Color(0xFF0C4A6E))), Offset(0f, h * 0.58f), Size(w, h * 0.42f))
                    // Cliffside
                    val cliff = Path().apply {
                        moveTo(0f, h * 0.22f)
                        lineTo(w * 0.32f, h * 0.36f)
                        lineTo(w * 0.56f, h * 0.62f)
                        lineTo(w * 0.44f, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(cliff, Color(0xFFB45309))
                    // Pastel cliff houses
                    drawRect(Color(0xFFFDE68A), Offset(w * 0.12f, h * 0.36f), Size(w * 0.10f, h * 0.12f))
                    drawRect(Color(0xFFFECDD3), Offset(w * 0.24f, h * 0.44f), Size(w * 0.08f, h * 0.10f))
                    drawRect(Color(0xFFFFFFFF), Offset(w * 0.18f, h * 0.52f), Size(w * 0.12f, h * 0.10f))
                }

                ThumbnailStyle.SPORTS_COURT -> {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF1E3A8A), Color(0xFF1D4ED8), Color(0xFF0F172A))))
                    // Hardwood court arc
                    drawRect(Color(0xFFD97706), Offset(0f, h * 0.60f), Size(w, h * 0.40f))
                    drawCircle(
                        color = Color(0x88FFFFFF),
                        radius = h * 0.34f,
                        center = Offset(w * 0.5f, h * 0.90f),
                        style = Stroke(5f),
                    )
                    // Basketball
                    drawCircle(Color(0xFFEA580C), radius = h * 0.20f, center = Offset(w * 0.66f, h * 0.38f))
                    drawCircle(Color(0xFF7C2D12), radius = h * 0.20f, center = Offset(w * 0.66f, h * 0.38f), style = Stroke(4f))
                    drawLine(
                        Color(0xFF7C2D12),
                        Offset(w * 0.66f - h * 0.20f, h * 0.38f),
                        Offset(w * 0.66f + h * 0.20f, h * 0.38f),
                        strokeWidth = 4f,
                    )
                    // Motion trail
                    drawLine(Color(0x88FFFFFF), Offset(w * 0.18f, h * 0.54f), Offset(w * 0.54f, h * 0.40f), strokeWidth = 6f, cap = StrokeCap.Round)
                }

                ThumbnailStyle.MINIMAL_TECH -> {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF262626), Color(0xFF171717), Color(0xFF404040))))
                    // Monitor frame
                    drawRoundRect(
                        color = Color(0xFF0A0A0A),
                        topLeft = Offset(w * 0.18f, h * 0.16f),
                        size = Size(w * 0.64f, h * 0.50f),
                        cornerRadius = CornerRadius(14f, 14f),
                    )
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF0EA5E9), Color(0xFF6366F1))),
                        topLeft = Offset(w * 0.20f, h * 0.19f),
                        size = Size(w * 0.60f, h * 0.44f),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                    drawRect(Color(0xFF737373), Offset(w * 0.46f, h * 0.66f), Size(w * 0.08f, h * 0.12f))
                    drawRoundRect(Color(0xFF525252), Offset(w * 0.38f, h * 0.77f), Size(w * 0.24f, h * 0.04f), CornerRadius(6f, 6f))
                }

                ThumbnailStyle.SYNTH_WAVE -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF190A2E), Color(0xFF5B1B6D), Color(0xFFE11D48))))
                    // Retro sun
                    drawCircle(
                        brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFFF0033))),
                        radius = h * 0.26f,
                        center = Offset(w * 0.5f, h * 0.44f),
                    )
                    // Horizon grid
                    val horizonY = h * 0.64f
                    drawRect(Color(0xFF120624), Offset(0f, horizonY), Size(w, h - horizonY))
                    for (i in 0..5) {
                        val y = horizonY + (i * i) * (h - horizonY) / 25f
                        drawLine(Color(0xAAEC4899), Offset(0f, y), Offset(w, y), strokeWidth = 2f)
                    }
                    for (i in -4..4) {
                        drawLine(
                            Color(0x88EC4899),
                            Offset(w * 0.5f, horizonY),
                            Offset(w * 0.5f + i * w * 0.22f, h),
                            strokeWidth = 2f,
                        )
                    }
                }
            }
        }

        // Subtle bottom scrim for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.65f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.45f),
                    )
                )
        )

        if (showTopBadge && video.badgeText.isNotEmpty() && !video.live) {
            Surface(
                color = Color.Black.copy(alpha = 0.62f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
            ) {
                Text(
                    text = video.badgeText,
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
        }

        if (showDurationBadge) {
            Surface(
                color = if (video.live) LiveRed else Color.Black.copy(alpha = 0.80f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                ) {
                    if (video.live) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = video.duration,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Red YouTube watch-progress bar at the bottom edge of the thumbnail
        if (progressPercent > 0 && !video.live) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxSize(1f)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.35f))
                        .fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .height(3.dp)
                        .background(Color(0xFFFF0033))
                        .fillMaxSize(fraction = (progressPercent.coerceIn(0, 100) / 100f))
                )
            }
        }
    }
}
