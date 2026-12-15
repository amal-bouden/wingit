package com.example.gestionbudget.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.example.gestionbudget.ui.MessageTone
import com.example.gestionbudget.ui.theme.AppTheme

/**
 * Material's snackbar only knows "message + action". We add a tone (success/info/error)
 * by making our own SnackbarVisuals, then draw it in our glass style.
 */
class AppSnackbarVisuals(
    override val message: String,
    override val actionLabel: String?,
    val tone: MessageTone,
) : SnackbarVisuals {
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration =
        if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
}

@Composable
fun AppSnackbar(data: SnackbarData) {
    val colors = AppTheme.colors
    val tone = (data.visuals as? AppSnackbarVisuals)?.tone ?: MessageTone.INFO
    val (icon, tint) = when (tone) {
        MessageTone.SUCCESS -> Lucide.CircleCheck to colors.sage
        MessageTone.INFO -> Lucide.Info to colors.lavender
        MessageTone.ERROR -> Lucide.CircleAlert to colors.rose
    }
    val shape = RoundedCornerShape(20.dp)
    // Snackbars must stay readable over anything, so they're more opaque than our cards.
    val fill = if (colors.isDark) Color(0xF2161824) else Color(0xF7FFFFFF)

    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(1.dp, tint.copy(alpha = 0.35f), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            data.visuals.message,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.text,
            modifier = Modifier.weight(1f)
        )
        data.visuals.actionLabel?.let { label ->
            Spacer(Modifier.width(12.dp))
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.lavender,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { data.performAction() }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}
