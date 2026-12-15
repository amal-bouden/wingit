package com.example.gestionbudget.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.text.TextUtils
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.LayoutDirection
import com.example.gestionbudget.data.AppLanguage
import com.example.gestionbudget.data.Txt
import com.example.gestionbudget.data.resolve
import java.util.Locale

/*
 * HOW THE LANGUAGE SWITCH WORKS
 *
 * 1. Every text lives in res/values/strings.xml (English), with the same names translated in
 *    res/values-fr/strings.xml and res/values-ar/strings.xml.
 * 2. Screens never write text directly; they ask stringResource(R.string.xxx).
 * 3. stringResource reads LocalResources: the "dictionary" for the current language.
 * 4. ProvideAppLanguage (below) swaps that dictionary for the one of the chosen language,
 *    and flips the layout right-to-left for Arabic. Everything inside redraws instantly,
 *    no restart needed.
 */

fun AppLanguage.locale(): Locale = Locale.forLanguageTag(tag)

@Composable
fun ProvideAppLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    val activityContext = LocalContext.current
    val systemConfig = LocalConfiguration.current // still read it, so a rotation or dark mode change updates us
    val locale = language.locale()
    val localized = remember(activityContext, systemConfig, locale) {
        // A copy of the phone's configuration with only the language changed...
        val config = Configuration(systemConfig).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        // ...and the resources (strings, layouts) that go with it.
        LocalizedContext(activityContext, activityContext.createConfigurationContext(config).resources)
    }
    val rtl = TextUtils.getLayoutDirectionFromLocale(locale) == View.LAYOUT_DIRECTION_RTL
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides localized.resources.configuration,
        LocalResources provides localized.resources,
        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        content = content,
    )
}

/** The Activity itself, except that it answers getResources() with the chosen language. */
private class LocalizedContext(base: Context, private val localizedResources: Resources) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}

/** Finds the Activity behind a (possibly wrapped) context. Used to close the app on double back. */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Turns a Txt from the data layer into words, in the current language. */
@Composable
fun Txt.text(): String = resolve(LocalResources.current)
