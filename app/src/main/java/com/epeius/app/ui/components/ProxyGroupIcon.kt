package com.epeius.app.ui.components

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.svg.SvgDecoder

private object EpeiusImageLoader {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: ImageLoader.Builder(context.applicationContext)
                .components { add(SvgDecoder.Factory()) }
                .crossfade(true)
                .build()
                .also { instance = it }
        }
}

private val IconShape = RoundedCornerShape(10.dp)

@Composable
fun ProxyGroupIcon(
    iconUrl: String?,
    fallbackName: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val initial = remember(fallbackName) { fallbackName.trim().firstOrNull()?.uppercase() ?: "?" }

    Box(
        modifier = modifier
            .size(size)
            .clip(IconShape),
        contentAlignment = Alignment.Center
    ) {
        if (iconUrl.isNullOrBlank()) {
            IconFallback(initial)
        } else {
            val context = LocalContext.current
            val imageLoader = remember(context) { EpeiusImageLoader.get(context) }
            val request = remember(context, iconUrl) {
                ImageRequest.Builder(context)
                    .data(iconUrl)
                    .build()
            }
            val painter = rememberAsyncImagePainter(
                model = request,
                imageLoader = imageLoader,
                contentScale = ContentScale.Fit
            )
            val state by painter.state.collectAsState()
            if (state is AsyncImagePainter.State.Error) {
                IconFallback(initial)
            } else {
                Image(
                    painter = painter,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun IconFallback(initial: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
