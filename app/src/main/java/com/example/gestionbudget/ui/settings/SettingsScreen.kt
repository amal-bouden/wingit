package com.example.gestionbudget.ui.settings

import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import com.example.gestionbudget.ui.components.autoMirror
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Cloud
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.Receipt
import com.composables.icons.lucide.RotateCcw
import com.composables.icons.lucide.ShoppingBag
import com.composables.icons.lucide.Sun
import com.composables.icons.lucide.SunMoon
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Trash2
import com.example.gestionbudget.data.AppLanguage
import com.example.gestionbudget.data.Currency
import com.example.gestionbudget.BuildConfig
import com.example.gestionbudget.ui.components.money
import com.composables.icons.lucide.Accessibility
import com.composables.icons.lucide.Code
import com.composables.icons.lucide.Coins
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Target
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.res.pluralStringResource
import com.example.gestionbudget.data.ThemeMode
import com.example.gestionbudget.data.UserSettings
import com.example.gestionbudget.ui.components.Avatar
import com.example.gestionbudget.ui.components.GlassCard
import com.example.gestionbudget.ui.components.IconTile
import com.example.gestionbudget.ui.components.ScreenHeader
import com.example.gestionbudget.ui.components.SegmentedSelector
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.theme.AppTheme

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onReminderDaysChange: (Int) -> Unit,
    onCurrencyChange: (Currency) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onDevModeChange: (Boolean) -> Unit,
    onOpenBudget: () -> Unit,
    onOpenHistory: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenBills: () -> Unit,
    onReset: () -> Unit,
    onLoadDemo: () -> Unit,
    onClearTransactions: () -> Unit,
    onPhotoPicked: (Uri) -> Unit,
    onRemovePhoto: () -> Unit,
    onNotificationsDenied: () -> Unit,
    accountSubtitle: String,
    onOpenAccount: () -> Unit,
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var pickingCurrency by remember { mutableStateOf(false) }
    var versionTaps by remember { mutableIntStateOf(0) }

    // Android 13+ asks the user before an app may show notifications.
    // This launcher opens the system permission popup and gives us the answer.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) onNotificationsChange(true) else onNotificationsDenied() }

    // The system photo picker: no storage permission needed, the user only shares the photo they pick.
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPhotoPicked(uri) }
    val pickPhoto = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun toggleNotifications(enabled: Boolean) {
        val needsPermission = enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onNotificationsChange(enabled)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(kicker = stringResource(R.string.settings_kicker), title = stringResource(R.string.tab_settings))
        Spacer(Modifier.height(4.dp))

        ProfileCard(settings, onClick = onEditProfile, onAvatarClick = pickPhoto)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallAction(Lucide.Camera, stringResource(if (settings.photoVersion == 0L) R.string.add_photo else R.string.change_photo), onClick = pickPhoto)
            if (settings.photoVersion != 0L) {
                SmallAction(Lucide.Trash2, stringResource(R.string.remove_photo), onClick = onRemovePhoto, tint = colors.rose)
            }
        }

        Section(stringResource(R.string.section_appearance))
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(8.dp)) {
            ThemeSelector(selected = settings.themeMode, onSelect = onThemeChange)
        }

        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
            SwitchRow(
                icon = Lucide.Accessibility,
                title = stringResource(R.string.reduce_motion),
                subtitle = stringResource(R.string.reduce_motion_sub),
                checked = settings.reduceMotion,
                onChange = onReduceMotionChange,
            )
        }

        Section(stringResource(R.string.section_money))
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(vertical = 6.dp)) {
            NavRow(Lucide.Coins, stringResource(R.string.currency_setting), settings.currency.code, { pickingCurrency = true })
            NavRow(
                Lucide.Target, stringResource(R.string.monthly_budget),
                settings.monthlyBudget?.let { money(it) } ?: stringResource(R.string.not_set_yet),
                onOpenBudget
            )
            NavRow(Lucide.History, stringResource(R.string.history), stringResource(R.string.history_sub), onOpenHistory)
        }

        Section(stringResource(R.string.section_language))
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(vertical = 6.dp)) {
            AppLanguage.entries.forEach { language ->
                LanguageRow(
                    language = language,
                    selected = language == settings.language,
                    onClick = { onLanguageChange(language) }
                )
            }
        }

        Section(stringResource(R.string.section_notifications))
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Lucide.Bell, colors.lavender)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.bill_reminders), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                    Text(stringResource(R.string.bill_reminders_sub), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                }
                AppSwitch(checked = settings.notifications, onChange = { toggleNotifications(it) })
            }
            // When to be reminded. Only makes sense once reminders are on.
            AnimatedVisibility(visible = settings.notifications) {
                Column {
                    Spacer(Modifier.height(14.dp))
                    SegmentedSelector(
                        options = listOf(0, 1, 3),
                        selected = settings.reminderDays,
                        label = { days ->
                            when (days) {
                                0 -> stringResource(R.string.remind_same_day)
                                else -> pluralStringResource(R.plurals.remind_days_before, days, days)
                            }
                        },
                        onSelect = onReminderDaysChange,
                        height = 42.dp,
                    )
                }
            }
        }

        Section(stringResource(R.string.section_account))
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(vertical = 6.dp)) {
            NavRow(Lucide.Cloud, stringResource(R.string.account_and_sync), accountSubtitle, onOpenAccount, tint = colors.sage)
        }

        Section(stringResource(R.string.section_spending))
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(vertical = 6.dp)) {
            NavRow(Lucide.ShoppingBag, stringResource(R.string.expense_categories), stringResource(R.string.n_selected, settings.categories.size), onOpenCategories)
            NavRow(Lucide.Receipt, stringResource(R.string.bills_and_subscriptions), stringResource(R.string.n_recurring, settings.bills.size), onOpenBills)
        }

        Section(stringResource(R.string.section_data))
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(vertical = 6.dp)) {
            NavRow(Lucide.RotateCcw, stringResource(R.string.reset_app), stringResource(R.string.reset_app_sub), { confirmReset = true }, tint = colors.rose)
        }

        // Developer tools: hidden from normal users (a stranger tapping "Load demo" would mix fake
        // entries into their real budget). Unlocked by tapping the version 7 times, like Android does.
        if (settings.devMode) {
            Section(stringResource(R.string.section_developer))
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(vertical = 6.dp)) {
                NavRow(Lucide.Sparkles, stringResource(R.string.load_demo), stringResource(R.string.load_demo_sub), onLoadDemo)
                NavRow(Lucide.Trash2, stringResource(R.string.clear_transactions), stringResource(R.string.clear_transactions_sub), { confirmClear = true }, tint = colors.rose)
                NavRow(Lucide.Code, stringResource(R.string.hide_dev_tools), stringResource(R.string.hide_dev_tools_sub), { onDevModeChange(false) })
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.version_footer, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    versionTaps++
                    if (versionTaps >= 7) {
                        versionTaps = 0
                        if (!settings.devMode) onDevModeChange(true)
                    }
                }
                .padding(vertical = 12.dp)
        )
    }

    if (pickingCurrency) {
        CurrencyDialog(
            selected = settings.currency,
            onDismiss = { pickingCurrency = false },
            onSelect = { onCurrencyChange(it); pickingCurrency = false },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.clear_title)) },
            text = { Text(stringResource(R.string.clear_body)) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; onClearTransactions() }) { Text(stringResource(R.string.clear), color = colors.rose) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel), color = colors.textMuted) }
            }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.reset_title)) },
            text = { Text(stringResource(R.string.reset_body)) },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; onReset() }) { Text(stringResource(R.string.reset), color = colors.rose) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel), color = colors.textMuted) }
            }
        )
    }
}

/**
 * The currency only changes the label next to your amounts (and the size of a few thresholds,
 * like what counts as a "small" purchase). Amounts are NOT converted: 45 stays 45.
 */
@Composable
private fun CurrencyDialog(selected: Currency, onDismiss: () -> Unit, onSelect: (Currency) -> Unit) {
    val colors = AppTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(stringResource(R.string.currency_setting)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.currency_note), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                Spacer(Modifier.height(8.dp))
                Currency.entries.forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(c) }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(c.code, style = MaterialTheme.typography.titleMedium, color = colors.text, modifier = Modifier.width(56.dp))
                        Text(stringResource(c.nameRes()), style = MaterialTheme.typography.bodyLarge, color = colors.textMuted, modifier = Modifier.weight(1f))
                        if (c == selected) Icon(Lucide.Check, contentDescription = stringResource(R.string.selected), tint = colors.lavender, modifier = Modifier.size(20.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.textMuted) } }
    )
}

private fun Currency.nameRes(): Int = when (this) {
    Currency.TND -> R.string.cur_tnd
    Currency.EUR -> R.string.cur_eur
    Currency.USD -> R.string.cur_usd
    Currency.GBP -> R.string.cur_gbp
    Currency.CAD -> R.string.cur_cad
    Currency.MAD -> R.string.cur_mad
    Currency.DZD -> R.string.cur_dzd
    Currency.EGP -> R.string.cur_egp
    Currency.SAR -> R.string.cur_sar
    Currency.AED -> R.string.cur_aed
    Currency.QAR -> R.string.cur_qar
    Currency.TRY -> R.string.cur_try
}

/** Our switch colors, in one place. */
@Composable
private fun AppSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = AppTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = colors.lavender,
            uncheckedThumbColor = colors.textMuted,
            uncheckedTrackColor = colors.track,
            uncheckedBorderColor = Color.Transparent,
        )
    )
}

@Composable
private fun SwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = AppTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, colors.lavender)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        }
        AppSwitch(checked = checked, onChange = onChange)
    }
}

@Composable
private fun Section(title: String) {
    SectionLabel(title, modifier = Modifier.padding(start = 4.dp, top = 10.dp))
}

@Composable
private fun ProfileCard(settings: UserSettings, onClick: () -> Unit, onAvatarClick: () -> Unit) {
    val colors = AppTheme.colors
    // Builds "Student · 18 – 24 · With parents", skipping anything not answered.
    val details = listOfNotNull(settings.occupation?.label, settings.ageRange?.label, settings.living?.label)
        .map { stringResource(it) }
        .joinToString(" · ")

    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, contentPadding = PaddingValues(18.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Avatar with a small camera badge in the corner. Tapping it opens the photo picker.
            Box(modifier = Modifier.clickable(onClick = onAvatarClick)) {
                Avatar(name = settings.name, photoVersion = settings.photoVersion, size = 64.dp)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(colors.lavender),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Lucide.Camera, contentDescription = stringResource(R.string.change_photo), tint = colors.onAccent, modifier = Modifier.size(13.dp))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(settings.name.ifBlank { stringResource(R.string.your_profile) }, style = MaterialTheme.typography.titleMedium, color = colors.text)
                Spacer(Modifier.height(2.dp))
                Text(details.ifBlank { stringResource(R.string.tap_to_complete) }, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
            SectionLabel(stringResource(R.string.edit), color = colors.lavender)
        }
    }
}

@Composable
private fun SmallAction(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = AppTheme.colors.lavender) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.glassFillTop)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.text)
    }
}

@Composable
private fun ThemeSelector(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    SegmentedSelector(
        options = ThemeMode.entries,
        selected = selected,
        label = { stringResource(it.label) },
        onSelect = onSelect,
        icon = { mode ->
            when (mode) {
                ThemeMode.SYSTEM -> Lucide.SunMoon
                ThemeMode.LIGHT -> Lucide.Sun
                ThemeMode.DARK -> Lucide.Moon
            }
        }
    )
}

@Composable
private fun LanguageRow(language: AppLanguage, selected: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(Lucide.Globe, if (selected) colors.lavender else colors.textMuted, size = 40.dp, iconSize = 18.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            // The name in its own language ("Français"), so everyone can find theirs...
            Text(language.label, style = MaterialTheme.typography.bodyLarge, color = colors.text)
            // ...and, under it, the name in the CURRENT language ("French" / "Anglais"), for context.
            val translated = stringResource(language.nameInCurrentLanguage())
            if (translated != language.label) {
                Text(translated, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
        }
        if (selected) Icon(Lucide.Check, contentDescription = stringResource(R.string.selected), tint = colors.lavender, modifier = Modifier.size(20.dp))
    }
}

private fun AppLanguage.nameInCurrentLanguage(): Int = when (this) {
    AppLanguage.ENGLISH -> R.string.language_english
    AppLanguage.FRENCH -> R.string.language_french
    AppLanguage.ARABIC -> R.string.language_arabic
}

@Composable
private fun NavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = AppTheme.colors.lavender,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon, tint, size = 40.dp, iconSize = 18.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp).autoMirror(Lucide.ChevronRight))
    }
}
