package com.example.gestionbudget.ui.components

import com.example.gestionbudget.R
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.example.gestionbudget.ui.theme.AppTheme

data class BottomBarItem(val route: String, @StringRes val label: Int, val icon: ImageVector)

/**
 * Floating glass navigation bar with a raised "+" button in the middle.
 * The selected tab gets a lavender pill and a little bounce.
 */
@Composable
fun GlassBottomBar(
    items: List<BottomBarItem>,
    selectedRoute: String?,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(30.dp)
    // In light mode the bar needs to be more opaque to stay readable over content.
    val fill = if (colors.isDark) Color(0xCC0E1019) else Color(0xE6FFFFFF)
    val half = items.size / 2

    Row(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, Brush.linearGradient(listOf(colors.glassStrokeTop, colors.glassStrokeBottom)), shape)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.take(half).forEach { TabButton(it, it.route == selectedRoute, onSelect) }
        AddButton(onAdd)
        items.drop(half).forEach { TabButton(it, it.route == selectedRoute, onSelect) }
    }
}

@Composable
private fun TabButton(item: BottomBarItem, selected: Boolean, onSelect: (String) -> Unit) {
    val colors = AppTheme.colors
    val background by animateColorAsState(if (selected) colors.lavender else Color.Transparent, tween(300), label = "tabBg")
    val tint by animateColorAsState(if (selected) colors.onAccent else colors.textMuted, tween(300), label = "tabTint")
    val scale by animateFloatAsState(
        if (selected) 1f else 0.9f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tabScale"
    )
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(52.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                onSelect(item.route)
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(item.icon, contentDescription = stringResource(item.label), tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun AddButton(onClick: () -> Unit) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    // Pressing spins the plus a little and squashes the button.
    val rotation by animateFloatAsState(if (pressed) 90f else 0f, spring(stiffness = Spring.StiffnessMediumLow), label = "addRotation")
    val scale by animateFloatAsState(
        if (pressed) 0.88f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "addScale"
    )
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(56.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(colors.lavender, colors.rose)))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Lucide.Plus,
            contentDescription = stringResource(R.string.add),
            tint = colors.onAccent,
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer { rotationZ = rotation }
        )
    }
}
