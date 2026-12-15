package com.example.gestionbudget.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.gestionbudget.data.Currency
import com.example.gestionbudget.data.formatAmount
import com.example.gestionbudget.data.label
import com.example.gestionbudget.ui.text

/*
 * Two app-wide settings that almost every screen needs, passed down like the colors (CompositionLocal)
 * instead of adding a parameter to every single function:
 *  - LocalCurrency: what to write next to amounts ("TND", "EUR"...).
 *  - LocalReduceMotion: true when the user asked for a calmer app. Animations then jump to their end.
 * MainActivity provides both, from the saved settings.
 */
val LocalCurrency = staticCompositionLocalOf { Currency.TND }
val LocalReduceMotion = staticCompositionLocalOf { false }

/** "TND" / "د.ت" / "EUR", in the current language. */
@Composable
fun currencyLabel(): String = LocalCurrency.current.label().text()

/** "1,250.00 TND". Use for amounts in sentences, dialogs and accessibility labels. */
@Composable
fun money(amount: Double): String = "${formatAmount(amount)} ${currencyLabel()}"

/** "+1,250.00" / "−45.00": the sign makes direction readable without color (color-blind friendly). */
fun signedAmount(amount: Double, positive: Boolean): String = (if (positive) "+" else "−") + formatAmount(amount)

/** True when the system-wide "remove animations" option or our own setting is on. */
val reduceMotion: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalReduceMotion.current
