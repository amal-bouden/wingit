package com.example.gestionbudget.ui

import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import com.example.gestionbudget.data.resolve
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.gestionbudget.data.computeAntRatio
import com.example.gestionbudget.ui.ratio.AntRatioScreen
import com.example.gestionbudget.ui.account.AccountScreen
import com.example.gestionbudget.ui.auth.AuthScreen
import kotlinx.coroutines.launch
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.composables.icons.lucide.ChartColumn
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Target
import com.composables.icons.lucide.Settings
import com.example.gestionbudget.data.Period
import com.example.gestionbudget.data.Transaction
import com.example.gestionbudget.data.UserSettings
import com.example.gestionbudget.data.VibeCheck
import com.example.gestionbudget.data.computeVibeCheck
import com.example.gestionbudget.data.periodRange
import com.example.gestionbudget.ui.add.AddTransactionScreen
import com.example.gestionbudget.ui.stats.StatsScreen
import com.example.gestionbudget.ui.stats.VibeCheckScreen
import com.example.gestionbudget.ui.plan.PlanActions
import com.example.gestionbudget.ui.plan.PlanScreen
import com.example.gestionbudget.ui.history.HistoryScreen
import com.example.gestionbudget.ui.home.PAYDAY_TEMPLATE
import com.example.gestionbudget.data.goalProgress
import com.example.gestionbudget.data.monthSummary
import com.example.gestionbudget.data.paydayDue
import com.example.gestionbudget.BuildConfig
import com.example.gestionbudget.ui.components.AppSnackbar
import com.example.gestionbudget.ui.components.AppSnackbarVisuals
import com.example.gestionbudget.ui.components.BottomBarItem
import com.example.gestionbudget.ui.components.GlassBottomBar
import com.example.gestionbudget.ui.home.HomeScreen
import com.example.gestionbudget.ui.onboarding.OnboardingScreen
import com.example.gestionbudget.ui.settings.CategoriesScreen
import com.example.gestionbudget.ui.settings.SettingsScreen

/** Every screen has a "route": a unique name used to navigate to it. */
object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val PLAN = "plan"         // budget, bills and savings goals
    const val HISTORY = "history"
    const val EDIT = "edit/{id}"     // edit one entry; "edit/payday" = new salary entry
    fun edit(id: String) = "edit/$id"
    const val SETTINGS = "settings"
    const val CATEGORIES = "categories"
    const val EDIT_PROFILE = "edit_profile"
    const val STATS = "stats"
    const val ADD = "add"
    const val VIBE = "vibe"
    const val ANT = "ant_ratio"
    const val ACCOUNT = "account"
    const val AUTH_START = "auth_start" // first launch: the front door
    const val AUTH = "auth"             // from Settings, when signed out
}

private val tabs = listOf(
    BottomBarItem(Routes.HOME, R.string.tab_home, Lucide.House),
    BottomBarItem(Routes.STATS, R.string.tab_stats, Lucide.ChartColumn),
    BottomBarItem(Routes.PLAN, R.string.tab_plan, Lucide.Target),
    BottomBarItem(Routes.SETTINGS, R.string.tab_settings, Lucide.Settings),
)

/** Switches tab without piling screens on top of each other. */
private fun NavHostController.openTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** After switching person: their home if they have a profile, the questions if not. History is cleared. */
private fun NavHostController.enterAccount(hasProfile: Boolean) {
    navigate(if (hasProfile) Routes.HOME else Routes.ONBOARDING) {
        popUpTo(0) { inclusive = true }
    }
}

/**
 * The sign-in screen, in its two places: first launch (with "Skip") and from Settings (with "Back").
 * Every way in (password, demo person, saved account) ends the same way: enterAccount().
 */
@Composable
private fun AuthRoute(viewModel: AppViewModel, navController: NavHostController, fromSettings: Boolean) {
    val saved by viewModel.savedAccounts.collectAsState()
    val activeKey by viewModel.activeAccountKey.collectAsState()
    val switchingTo by viewModel.switchingTo.collectAsState()
    AuthScreen(
        configured = viewModel.cloudConfigured,
        onAuthenticate = { email, password, create, onDone ->
            viewModel.authenticate(email, password, create) { ok, hasProfile ->
                onDone(ok)
                if (ok) navController.enterAccount(hasProfile)
            }
        },
        onDemo = { persona, onDone ->
            viewModel.useDemoPersona(persona) { ok, hasProfile ->
                onDone(ok)
                if (ok) navController.enterAccount(hasProfile)
            }
        },
        onSkip = if (fromSettings) null else ({ navController.navigate(Routes.ONBOARDING) }),
        onBack = if (fromSettings) ({ navController.popBackStack() }) else null,
        savedAccounts = saved,
        activeAccountKey = activeKey,
        switchingTo = switchingTo,
        onSwitchAccount = { target ->
            viewModel.switchAccount(target) { ok, hasProfile -> if (ok) navController.enterAccount(hasProfile) }
        },
    )
}

/** The vibe check plus whether it's "new" (not opened yet this week). */
private data class VibeState(val vibe: VibeCheck?, val isNew: Boolean)

@Composable
private fun rememberVibeState(settings: UserSettings, transactions: List<Transaction>): VibeState {
    val vibe = remember(transactions, settings.occupation, settings.living) { computeVibeCheck(transactions, settings) }
    val weekStart = remember { periodRange(Period.WEEK, 0, System.currentTimeMillis()).first }
    return VibeState(vibe, vibe != null && settings.lastVibeSeen < weekStart)
}

/** Each screen reads the latest saved settings itself, so it redraws when they change. */
@Composable
private fun AppViewModel.currentSettings(): UserSettings =
    settings.collectAsState().value ?: UserSettings()

@Composable
fun GestionBudgetApp(viewModel: AppViewModel, alreadyOnboarded: Boolean) {
    val navController = rememberNavController()
    // Decided once: new users start with the questions, returning users go straight home.
    val startRoute = remember { if (alreadyOnboarded) Routes.HOME else Routes.AUTH_START }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in tabs.map { it.route }

    // Snackbars: the ViewModel sends messages, we show them one at a time.
    val snackbarHostState = remember { SnackbarHostState() }
    // The message is a Txt: we translate it right before showing it, with the language of that moment.
    val resources by rememberUpdatedState(LocalResources.current)
    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            // A new message replaces the one on screen instead of waiting in line.
            snackbarHostState.currentSnackbarData?.dismiss()
            launch {
                val result = snackbarHostState.showSnackbar(
                    AppSnackbarVisuals(message.text.resolve(resources), message.actionLabel?.resolve(resources), message.tone)
                )
                if (result == SnackbarResult.ActionPerformed) message.onAction?.invoke()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startRoute,
            // Screens fade and lift slightly when they appear.
            enterTransition = { fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 24 } },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(350)) },
            popExitTransition = { fadeOut(tween(200)) + slideOutVertically(tween(250)) { it / 24 } },
        ) {
            composable(Routes.AUTH_START) { AuthRoute(viewModel, navController, fromSettings = false) }
            composable(Routes.AUTH) { AuthRoute(viewModel, navController, fromSettings = true) }
            composable(Routes.ONBOARDING) {
                val settings = viewModel.currentSettings()
                OnboardingScreen(
                    initial = settings,
                    isEditing = false,
                    onFinish = { profile ->
                        viewModel.saveProfile(profile, isEditing = false)
                        navController.navigate(Routes.HOME) {
                            popUpTo(0) { inclusive = true } // clear the history: no going "back" to the welcome screens
                        }
                    }
                )
            }
            composable(Routes.HOME) {
                val settings = viewModel.currentSettings()
                val transactions by viewModel.transactions.collectAsState()
                val goals by viewModel.goals.collectAsState()
                val vibeState = rememberVibeState(settings, transactions)
                val antRatio = remember(settings, transactions, goals) { computeAntRatio(transactions, settings, goals) }
                // "remember(keys)": recomputed only when one of the keys changes, not on every redraw.
                val summary = remember(settings, transactions) { monthSummary(transactions, settings) }
                val goalProgress = remember(goals, transactions) { goals.map { goalProgress(it, transactions) } }
                val payday = remember(settings, transactions) { paydayDue(transactions, settings) }
                HomeScreen(
                    settings = settings,
                    transactions = transactions,
                    summary = summary,
                    goals = goalProgress,
                    paydayDue = payday,
                    vibeIsNew = vibeState.isNew,
                    antState = antRatio?.state,
                    onOpenAntRatio = { navController.navigate(Routes.ANT) },
                    onOpenSettings = { navController.openTab(Routes.SETTINGS) },
                    onOpenPlan = { section ->
                        viewModel.planSection.value = section
                        navController.openTab(Routes.PLAN)
                    },
                    onOpenVibeCheck = { navController.navigate(Routes.VIBE) },
                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                    onOpenEntry = { tx -> navController.navigate(Routes.edit(if (tx.id.isEmpty()) "payday" else tx.id)) },
                    onLogPayday = { viewModel.logPayday(it) },
                )
            }
            composable(Routes.HISTORY) {
                val settings = viewModel.currentSettings()
                val transactions by viewModel.transactions.collectAsState()
                val goals by viewModel.goals.collectAsState()
                HistoryScreen(
                    transactions = transactions,
                    goals = goals,
                    bills = settings.bills,
                    onOpen = { navController.navigate(Routes.edit(it.id)) },
                    onDelete = { viewModel.removeTransaction(it.id) },
                    onExport = { uri, items -> viewModel.exportCsv(uri, items) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.EDIT) { entry ->
                val settings = viewModel.currentSettings()
                val transactions by viewModel.transactions.collectAsState()
                val goals by viewModel.goals.collectAsState()
                val id = entry.arguments?.getString("id").orEmpty()
                // Looked up once: if the entry changes while you edit (sync), your edits are not overwritten.
                val initial = remember { if (id == "payday") PAYDAY_TEMPLATE else transactions.firstOrNull { it.id == id } }
                if (initial == null) {
                    // Deleted meanwhile (another phone, or Undo): nothing to edit.
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@composable
                }
                AddTransactionScreen(
                    userCategories = settings.categories,
                    initial = initial,
                    goalName = initial.goalId?.let { gid -> goals.firstOrNull { it.id == gid }?.name },
                    onSave = { amount, isIncome, category, note, time, source ->
                        if (initial.id.isEmpty()) viewModel.addTransaction(amount, isIncome, category, note, time, source)
                        else viewModel.updateTransaction(initial.copy(amount = amount, isIncome = isIncome, category = category, note = note, timestamp = time, source = source))
                        navController.popBackStack()
                    },
                    onDelete = if (initial.id.isEmpty()) null else ({
                        viewModel.removeTransaction(initial.id)
                        navController.popBackStack()
                    }),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.STATS) {
                val settings = viewModel.currentSettings()
                val transactions by viewModel.transactions.collectAsState()
                val vibeState = rememberVibeState(settings, transactions)
                StatsScreen(
                    transactions = transactions,
                    vibeIsNew = vibeState.isNew,
                    onOpenVibeCheck = { navController.navigate(Routes.VIBE) }
                )
            }
            composable(Routes.ADD) {
                val settings = viewModel.currentSettings()
                AddTransactionScreen(
                    userCategories = settings.categories,
                    onSave = { amount, isIncome, category, note, time, source ->
                        viewModel.addTransaction(amount, isIncome, category, note, time, source)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.VIBE) {
                val settings = viewModel.currentSettings()
                val transactions by viewModel.transactions.collectAsState()
                val vibeState = rememberVibeState(settings, transactions)
                // Opening the screen marks this week's verdict as seen (removes the NEW badge).
                LaunchedEffect(Unit) { viewModel.markVibeSeen() }
                VibeCheckScreen(
                    vibe = vibeState.vibe,
                    onBack = { navController.popBackStack() },
                    onLoadDemo = if (settings.devMode) ({ viewModel.loadDemoData() }) else null
                )
            }
            composable(Routes.ANT) {
                val settings = viewModel.currentSettings()
                val transactions by viewModel.transactions.collectAsState()
                val goals by viewModel.goals.collectAsState()
                val antRatio = remember(settings, transactions, goals) { computeAntRatio(transactions, settings, goals) }
                AntRatioScreen(
                    ratio = antRatio,
                    onBack = { navController.popBackStack() },
                    onLoadDemo = if (settings.devMode) ({ viewModel.loadDemoData() }) else null
                )
            }
            composable(Routes.ACCOUNT) {
                val account by viewModel.account.collectAsState()
                val status by viewModel.syncStatus.collectAsState()
                val saved by viewModel.savedAccounts.collectAsState()
                val activeKey by viewModel.activeAccountKey.collectAsState()
                val switchingTo by viewModel.switchingTo.collectAsState()
                AccountScreen(
                    configured = viewModel.cloudConfigured,
                    account = account,
                    status = status,
                    savedAccounts = saved,
                    activeAccountKey = activeKey,
                    switchingTo = switchingTo,
                    onSwitchAccount = { target ->
                        viewModel.switchAccount(target) { ok, hasProfile -> if (ok) navController.enterAccount(hasProfile) }
                    },
                    onForgetAccount = { viewModel.forgetAccount(it) },
                    onAddAccount = { navController.navigate(Routes.AUTH) },
                    onSyncNow = { viewModel.syncNow() },
                    onSignOut = {
                        viewModel.signOut()
                        // The phone is empty now: back to the front door, with the remaining saved accounts.
                        navController.navigate(Routes.AUTH_START) { popUpTo(0) { inclusive = true } }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.PLAN) {
                val settings = viewModel.currentSettings()
                val transactions by viewModel.transactions.collectAsState()
                val goals by viewModel.goals.collectAsState()
                val section by viewModel.planSection.collectAsState()
                val summary = remember(settings, transactions) { monthSummary(transactions, settings) }
                val goalProgress = remember(goals, transactions) { goals.map { goalProgress(it, transactions) } }
                val actions = remember(viewModel) {
                    PlanActions(
                        savePlan = { viewModel.savePlan(it) },
                        setLimit = { category, limit -> viewModel.setCategoryLimit(category, limit) },
                        addBill = { name, amount, day, category -> viewModel.addBill(name, amount, day, category) },
                        updateBill = { viewModel.updateBill(it) },
                        removeBill = { viewModel.removeBill(it.id) },
                        payBill = { viewModel.payBill(it) },
                        unpayBill = { viewModel.unpayBill(it) },
                        saveGoal = { goal, name, target, deadline, auto -> viewModel.saveGoal(goal, name, target, deadline, auto) },
                        removeGoal = { viewModel.removeGoal(it) },
                        moveMoney = { goal, amount, withdraw -> viewModel.moveMoney(goal, amount, withdraw) },
                        openSettings = { navController.openTab(Routes.SETTINGS) },
                    )
                }
                PlanScreen(
                    settings = settings,
                    summary = summary,
                    goals = goalProgress,
                    section = section,
                    onSectionChange = { viewModel.planSection.value = it },
                    actions = actions,
                )
            }
            composable(Routes.SETTINGS) {
                val settings = viewModel.currentSettings()
                val account by viewModel.account.collectAsState()
                val saved by viewModel.savedAccounts.collectAsState()
                val activeKey by viewModel.activeAccountKey.collectAsState()
                SettingsScreen(
                    settings = settings,
                    onThemeChange = { viewModel.setTheme(it) },
                    onLanguageChange = { viewModel.setLanguage(it) },
                    onNotificationsChange = { viewModel.setNotifications(it) },
                    onReminderDaysChange = { viewModel.setReminderDays(it) },
                    onCurrencyChange = { viewModel.setCurrency(it) },
                    onReduceMotionChange = { viewModel.setReduceMotion(it) },
                    onDevModeChange = { viewModel.setDevMode(it) },
                    onOpenBudget = {
                        viewModel.planSection.value = com.example.gestionbudget.ui.plan.PlanSection.BUDGET
                        navController.openTab(Routes.PLAN)
                    },
                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                    onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                    onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                    onOpenBills = {
                        viewModel.planSection.value = com.example.gestionbudget.ui.plan.PlanSection.BILLS
                        navController.openTab(Routes.PLAN)
                    },
                    onLoadDemo = { viewModel.loadDemoData() },
                    onClearTransactions = { viewModel.clearTransactions() },
                    onPhotoPicked = { viewModel.setProfilePhoto(it) },
                    onRemovePhoto = { viewModel.removeProfilePhoto() },
                    onNotificationsDenied = { viewModel.notificationsDenied() },
                    accountSubtitle = when {
                        account != null -> (account?.email ?: stringResource(R.string.signed_in)) +
                            if (saved.size > 1) " · " + stringResource(R.string.n_saved, saved.size) else ""
                        saved.size > 1 -> stringResource(
                            R.string.name_accounts_on_phone,
                            saved.firstOrNull { it.key == activeKey }?.name ?: stringResource(R.string.offline),
                            saved.size,
                        )
                        !viewModel.cloudConfigured -> stringResource(R.string.offline_only)
                        else -> stringResource(R.string.sign_in_to_sync)
                    },
                    onOpenAccount = { navController.navigate(Routes.ACCOUNT) },
                    onReset = {
                        viewModel.reset()
                        navController.navigate(Routes.AUTH_START) {
                            popUpTo(0) { inclusive = true } // clear the whole history
                        }
                    }
                )
            }
            composable(Routes.CATEGORIES) {
                val settings = viewModel.currentSettings()
                CategoriesScreen(
                    selected = settings.categories,
                    onToggle = { viewModel.toggleCategory(it) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.EDIT_PROFILE) {
                val settings = viewModel.currentSettings()
                OnboardingScreen(
                    initial = settings,
                    isEditing = true,
                    onFinish = { profile ->
                        viewModel.saveProfile(profile, isEditing = true)
                        navController.popBackStack()
                    },
                    onClose = { navController.popBackStack() }
                )
            }
        }

        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically(tween(400)) { it } + fadeIn(tween(400)),
            exit = slideOutVertically(tween(300)) { it } + fadeOut(tween(200)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            GlassBottomBar(
                items = tabs,
                selectedRoute = currentRoute,
                onSelect = { navController.openTab(it) },
                onAdd = { navController.navigate(Routes.ADD) }
            )
        }

        // Sits above the tab bar when it's visible, near the bottom edge otherwise.
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (showBottomBar) 96.dp else 16.dp)
        ) { data -> AppSnackbar(data) }
    }
}
