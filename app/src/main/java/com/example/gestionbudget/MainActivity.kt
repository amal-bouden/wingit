package com.example.gestionbudget

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.example.gestionbudget.data.Currency
import com.example.gestionbudget.ui.components.LocalCurrency
import com.example.gestionbudget.ui.components.LocalReduceMotion
import android.graphics.Color
import android.os.Bundle
import android.view.animation.AnticipateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gestionbudget.data.AppLanguage
import com.example.gestionbudget.data.ThemeMode
import com.example.gestionbudget.ui.AppViewModel
import com.example.gestionbudget.ui.GestionBudgetApp
import com.example.gestionbudget.ui.ProvideAppLanguage
import com.example.gestionbudget.ui.components.AuroraBackground
import com.example.gestionbudget.ui.theme.GestionBudgetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Must run BEFORE super.onCreate: it swaps the splash theme for the real app theme.
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Same ViewModel instance that viewModel() returns inside setContent (same owner: this Activity).
        val appViewModel = ViewModelProvider(this)[AppViewModel::class.java]

        // Keep the splash up until saved settings are loaded, so we never flash an empty screen.
        // ...and for at least 900 ms, so the flapping money and the Wingit wordmark are actually seen.
        val shownAt = android.os.SystemClock.uptimeMillis()
        splash.setKeepOnScreenCondition {
            appViewModel.settings.value == null || android.os.SystemClock.uptimeMillis() - shownAt < 900
        }

        // Exit animation: the logo grows and fades while the splash dissolves into the app.
        splash.setOnExitAnimationListener { provider ->
            val icon = provider.iconView
            icon.animate()
                .scaleX(1.6f).scaleY(1.6f).alpha(0f)
                .setDuration(380L)
                .setInterpolator(AnticipateInterpolator())
                .start()
            provider.view.animate()
                .alpha(0f)
                .setStartDelay(120L)
                .setDuration(320L)
                .withEndAction { provider.remove() }
                .start()
        }

        setContent {
            val viewModel: AppViewModel = viewModel()
            // collectAsState turns the Flow into Compose state: when settings change, the UI redraws.
            val settings by viewModel.settings.collectAsState()

            val darkTheme = when (settings?.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                else -> isSystemInDarkTheme()
            }

            // Draw behind the system bars, with icon colors that match the theme.
            LaunchedEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            // The chosen language wraps everything: change it in Settings and the whole app redraws in it.
            val language = settings?.language ?: AppLanguage.ENGLISH
            ProvideAppLanguage(language) {
                GestionBudgetTheme(darkTheme = darkTheme, arabic = language == AppLanguage.ARABIC) {
                    // The phone's own "Remove animations" switch counts too, not only ours.
                    val systemNoMotion = remember {
                        android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
                    }
                    val calm = settings?.reduceMotion == true || systemNoMotion
                    CompositionLocalProvider(
                        LocalCurrency provides (settings?.currency ?: Currency.TND),
                        LocalReduceMotion provides calm,
                    ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AuroraBackground(still = calm)
                        // The splash covers this moment, but we still wait for saved data so
                        // returning users never see the onboarding flash.
                        settings?.let { GestionBudgetApp(viewModel = viewModel, alreadyOnboarded = it.onboarded) }
                    }
                    }
                }
            }
        }
    }
}
