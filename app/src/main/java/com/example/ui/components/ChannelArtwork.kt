package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R

fun artworkResForKey(key: String): Int = when (key) {
    "hero" -> R.drawable.img_hero_featured_1798219816780
    "nature" -> R.drawable.img_vod_nature_1798219816221
    "banner" -> R.drawable.img_tv_banner_1798219815061
    else -> R.drawable.img_vod_cinema_1798219816631
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF00D4FF)): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

@Composable
fun LocalArtworkImage(
    resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier,
    )
}

@Composable
fun VodArtworkImage(
    posterUrl: String,
    artworkKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val fallbackRes = artworkResForKey(artworkKey)
    val fallbackPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null
    if (posterUrl.isNotBlank()) {
        AsyncImage(
            model = posterUrl,
            contentDescription = contentDescription,
            placeholder = fallbackPainter,
            error = painterResource(fallbackRes),
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        LocalArtworkImage(
            resId = fallbackRes,
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }
}

@Composable
fun ChannelLogoAvatar(
    name: String,
    logoUrl: String,
    accentHex: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val accent = parseHexColor(accentHex)
    val initials = name
        .split(" ", "-")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "TV" }

    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.08f))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.45f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = accent,
        )
        if (logoUrl.isNotBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = "$name logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().clip(shape),
            )
        }
    }
}
