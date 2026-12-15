package com.example.gestionbudget.ui.components

import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gestionbudget.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Round avatar with a gradient ring: shows the profile photo if there is one,
 * otherwise the first letter of the name. A new photo cross-fades in.
 */
@Composable
fun Avatar(name: String, photoVersion: Long, size: Dp, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    // produceState runs a background job and turns its result into state.
    // The key photoVersion means: load again whenever a new photo is saved.
    val photo by produceState<ImageBitmap?>(initialValue = null, photoVersion) {
        value = if (photoVersion == 0L) null else withContext(Dispatchers.IO) {
            val file = File(context.filesDir, "avatar.jpg")
            if (file.exists()) BitmapFactory.decodeFile(file.path)?.asImageBitmap() else null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(colors.lavender, colors.sage)))
            .padding(2.dp)
            .clip(CircleShape)
            .background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(targetState = photo, animationSpec = tween(400), label = "avatar") { bitmap ->
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = stringResource(R.string.profile_photo),
                    contentScale = ContentScale.Crop, // fill the circle, cutting the edges if needed
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = name.firstOrNull()?.uppercase() ?: "?",
                        style = if (size >= 56.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
                        color = colors.text
                    )
                }
            }
        }
    }
}
