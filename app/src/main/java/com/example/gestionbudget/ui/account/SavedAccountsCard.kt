package com.example.gestionbudget.ui.account

import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Cloud
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Smartphone
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.X
import com.example.gestionbudget.data.DemoPersona
import com.example.gestionbudget.data.accounts.SavedAccount
import com.example.gestionbudget.ui.components.GlassCard
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.theme.AppTheme
import com.example.gestionbudget.ui.theme.Blush
import com.example.gestionbudget.ui.theme.Clay

/**
 * The list of accounts remembered on this phone. Tap one to switch to it instantly
 * (no password: the phone kept its "stay signed in" key).
 *
 * Used on the sign-in screen and on the Account screen.
 */
@Composable
fun SavedAccountsCard(
    accounts: List<SavedAccount>,
    activeKey: String?,
    switchingTo: String?,
    onSwitch: (SavedAccount) -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.accounts_on_phone),
    onForget: ((SavedAccount) -> Unit)? = null,
    onAdd: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    GlassCard(modifier = modifier.fillMaxWidth(), cornerRadius = 24.dp, contentPadding = PaddingValues(vertical = 14.dp)) {
        SectionLabel(title, modifier = Modifier.padding(horizontal = 18.dp))
        Spacer(Modifier.height(6.dp))
        accounts.forEach { account ->
            AccountRow(
                account = account,
                active = account.key == activeKey,
                loading = switchingTo == account.key || (account.persona != null && switchingTo == account.persona.name),
                enabled = switchingTo == null,
                onClick = { onSwitch(account) },
                onForget = onForget?.let { forget -> { forget(account) } },
            )
        }
        if (onAdd != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onAdd)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.dp, colors.glassStrokeTop, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Lucide.UserPlus, contentDescription = null, tint = colors.lavender, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(14.dp))
                Text(stringResource(R.string.add_another_account), style = MaterialTheme.typography.titleMedium, color = colors.lavender)
            }
        }
    }
}

@Composable
private fun AccountRow(
    account: SavedAccount,
    active: Boolean,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onForget: (() -> Unit)?,
) {
    val colors = AppTheme.colors
    val background by animateColorAsState(
        if (active) colors.lavender.copy(alpha = 0.12f) else Color.Transparent, tween(250), label = "rowBg"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .clickable(enabled = enabled && !active, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AccountMonogram(account, loading)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                account.name,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (account.cloud) Lucide.Cloud else Lucide.Smartphone,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    when {
                        loading -> stringResource(R.string.opening)
                        account.cloud -> account.email ?: stringResource(R.string.synced_account)
                        else -> stringResource(R.string.saved_on_phone)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        when {
            active -> Icon(Lucide.Check, contentDescription = stringResource(R.string.in_use), tint = colors.sage, modifier = Modifier.size(20.dp))
            onForget != null -> Icon(
                Lucide.X,
                contentDescription = stringResource(R.string.remove_from_phone),
                tint = colors.textMuted,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = enabled, onClick = onForget)
                    .padding(6.dp)
                    .size(16.dp)
            )
        }
    }
}

/** Initial on a gradient circle (demo people keep their own colors). A spinning arc while it opens. */
@Composable
private fun AccountMonogram(account: SavedAccount, loading: Boolean) {
    val colors = AppTheme.colors
    val gradient = when (account.persona) {
        DemoPersona.AMAL -> listOf(colors.lavender, Blush)
        DemoPersona.WIEM -> listOf(Clay, colors.rose)
        null -> listOf(colors.sage, colors.lavender)
    }
    val sweep by rememberInfiniteTransition(label = "accountSpin").animateFloat(
        0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "sweep"
    )
    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(gradient)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                account.name.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = colors.onAccent
            )
        }
        if (loading) {
            Canvas(Modifier.size(44.dp)) {
                drawArc(gradient.first(), sweep, 100f, false, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}
