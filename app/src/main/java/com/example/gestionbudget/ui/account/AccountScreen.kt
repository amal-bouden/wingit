package com.example.gestionbudget.ui.account

import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CloudCheck
import com.composables.icons.lucide.CloudOff
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mail
import com.composables.icons.lucide.RefreshCw
import com.example.gestionbudget.data.remote.Account
import com.example.gestionbudget.data.accounts.SavedAccount
import com.example.gestionbudget.data.sync.SyncStatus
import com.example.gestionbudget.ui.components.GlassCard
import com.example.gestionbudget.ui.components.IconTile
import com.example.gestionbudget.ui.components.PrimaryButton
import com.example.gestionbudget.ui.components.ScreenHeader
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.theme.AppTheme

/**
 * Sign in / create account, and once signed in: sync status, "Sync now" and sign out.
 * Three possible screens, picked from the state: not configured, signed out, signed in.
 */
@Composable
fun AccountScreen(
    configured: Boolean,
    account: Account?,
    status: SyncStatus,
    savedAccounts: List<SavedAccount>,
    activeAccountKey: String?,
    switchingTo: String?,
    onSwitchAccount: (SavedAccount) -> Unit,
    onForgetAccount: (SavedAccount) -> Unit,
    onAddAccount: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .imePadding() // moves content up when the keyboard opens
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(kicker = stringResource(R.string.cloud), title = stringResource(R.string.account_and_sync), onBack = onBack)

        // AnimatedContent cross-fades when we switch between the three states.
        val mode = when {
            !configured -> 0
            account == null -> 1
            else -> 2
        }
        AnimatedContent(targetState = mode, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) }, label = "account") { m ->
            when (m) {
                0 -> NotConfigured()
                1 -> SignInPrompt(onAddAccount)
                else -> account?.let { SignedIn(it, status, onSyncNow, onSignOut) }
            }
        }

        // Every account this phone remembers, with one-tap switching.
        SavedAccountsCard(
            accounts = savedAccounts,
            activeKey = activeAccountKey,
            switchingTo = switchingTo,
            onSwitch = onSwitchAccount,
            onForget = onForgetAccount,
            onAdd = onAddAccount,
        )

        HowItWorks()
    }
}

@Composable
private fun SignInPrompt(onSignIn: () -> Unit) {
    val colors = AppTheme.colors
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        IconTile(Lucide.LogIn, colors.lavender)
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.not_signed_in), style = MaterialTheme.typography.titleMedium, color = colors.text)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.not_signed_in_sub),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textMuted
        )
        Spacer(Modifier.height(18.dp))
        PrimaryButton(text = stringResource(R.string.sign_in_or_create), trailingIcon = Lucide.LogIn, modifier = Modifier.fillMaxWidth(), onClick = onSignIn)
    }
}

@Composable
private fun NotConfigured() {
    val colors = AppTheme.colors
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        IconTile(Lucide.CloudOff, colors.rose)
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.cloud_not_connected), style = MaterialTheme.typography.titleMedium, color = colors.text)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.cloud_not_connected_sub),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textMuted
        )
    }
}

@Composable
private fun SignedIn(account: Account, status: SyncStatus, onSyncNow: () -> Unit, onSignOut: () -> Unit) {
    val colors = AppTheme.colors
    var confirmSignOut by remember { mutableStateOf(false) }
    val syncing = status is SyncStatus.Syncing

    // The refresh icon spins while syncing.
    val spin by rememberInfiniteTransition(label = "spin").animateFloat(
        0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "angle"
    )

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(if (status is SyncStatus.Failed) Lucide.CloudOff else Lucide.CloudCheck, if (status is SyncStatus.Failed) colors.rose else colors.sage)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel(stringResource(R.string.signed_in_as))
                Text(account.email ?: stringResource(R.string.your_account), style = MaterialTheme.typography.titleMedium, color = colors.text)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(statusText(status), style = MaterialTheme.typography.bodyLarge, color = if (status is SyncStatus.Failed) colors.rose else colors.textMuted)
        Spacer(Modifier.height(18.dp))
        Box(contentAlignment = Alignment.CenterEnd) {
            PrimaryButton(
                text = stringResource(if (syncing) R.string.syncing else R.string.sync_now),
                enabled = !syncing,
                modifier = Modifier.fillMaxWidth(),
                onClick = onSyncNow
            )
            Icon(
                Lucide.RefreshCw,
                contentDescription = null,
                tint = AppTheme.colors.onAccent,
                modifier = Modifier
                    .padding(end = 22.dp)
                    .size(18.dp)
                    .rotate(if (syncing) spin else 0f)
            )
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { confirmSignOut = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(Lucide.LogOut, contentDescription = null, tint = colors.rose, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.sign_out), color = colors.rose)
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.sign_out_title)) },
            text = { Text(stringResource(R.string.sign_out_body)) },
            confirmButton = {
                TextButton(onClick = { confirmSignOut = false; onSignOut() }) { Text(stringResource(R.string.sign_out), color = colors.rose) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text(stringResource(R.string.cancel), color = colors.textMuted) }
            }
        )
    }
}

@Composable
private fun statusText(status: SyncStatus): String = when (status) {
    SyncStatus.Syncing -> stringResource(R.string.sync_syncing)
    is SyncStatus.Synced -> {
        val minutes = ((System.currentTimeMillis() - status.at) / 60_000).toInt()
        when {
            minutes < 1 -> stringResource(R.string.sync_just_now)
            minutes < 60 -> stringResource(R.string.sync_minutes_ago, minutes)
            else -> stringResource(R.string.sync_hours_ago, minutes / 60)
        }
    }
    is SyncStatus.Failed -> stringResource(R.string.sync_failed_detail, status.message)
    SyncStatus.SignedOut, SyncStatus.NotConfigured -> stringResource(R.string.sync_off)
}

@Composable
private fun HowItWorks() {
    val colors = AppTheme.colors
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
        SectionLabel(stringResource(R.string.how_it_works))
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.how_it_works_body),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
    }
}
