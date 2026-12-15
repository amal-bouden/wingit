package com.example.gestionbudget.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.example.gestionbudget.ui.theme.AppTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Swipe a row sideways to delete it, in either direction.
 *
 * Built by hand from two simple pieces, so you can see how it works:
 *  - detectHorizontalDragGestures tells us how far the finger moves;
 *  - an Animatable holds the row's offset and can glide it back (spring) or away (tween).
 * Past 35% of the width, letting go deletes; before that, the row springs back.
 * A light vibration marks the moment you cross the line.
 */
@Composable
fun SwipeToDelete(onDelete: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = AppTheme.colors
    val offset = remember { Animatable(0f) }
    val width = remember { floatArrayOf(1f) } // plain holder: changing it must not redraw anything
    val armed = remember { booleanArrayOf(false) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    Box(modifier = modifier.fillMaxWidth().onSizeChanged { width[0] = it.width.toFloat().coerceAtLeast(1f) }) {
        // Behind the row: a rose strip with a bin, getting stronger as you swipe.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(22.dp))
                .graphicsLayer { alpha = (abs(offset.value) / (width[0] * 0.35f)).coerceIn(0f, 1f) }
                .background(colors.rose.copy(alpha = 0.22f))
                .padding(horizontal = 22.dp),
            contentAlignment = if (offset.value > 0) Alignment.CenterStart else Alignment.CenterEnd
        ) {
            Icon(Lucide.Trash2, contentDescription = null, tint = colors.rose, modifier = Modifier.size(22.dp))
        }
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = offset.value }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch { offset.snapTo(offset.value + dragAmount) }
                            val past = abs(offset.value) > width[0] * 0.35f
                            if (past != armed[0]) {
                                armed[0] = past
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (abs(offset.value) > width[0] * 0.35f) {
                                    val direction = if (offset.value > 0) 1f else -1f
                                    offset.animateTo(direction * width[0] * 1.1f, tween(180))
                                    onDelete()
                                    offset.snapTo(0f) // in case Undo brings the same row back
                                } else {
                                    offset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                }
                                armed[0] = false
                            }
                        },
                        onDragCancel = { scope.launch { offset.animateTo(0f) } },
                    )
                }
        ) {
            content()
        }
    }
}
