package com.powerbackup.app.ui

import android.app.Activity
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.powerbackup.app.R
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.powerbackup.app.ads.AdManager
import com.powerbackup.app.ads.BannerAd
import com.powerbackup.app.ads.findActivity
import com.powerbackup.app.ui.screens.BackupScreen
import com.powerbackup.app.ui.screens.BatteryScreen
import com.powerbackup.app.ui.screens.CostScreen
import com.powerbackup.app.ui.screens.GuideScreen
import com.powerbackup.app.ui.screens.HomeScreen
import com.powerbackup.app.ui.screens.InsightsScreen
import com.powerbackup.app.ui.screens.LoadsScreen
import com.powerbackup.app.ui.screens.MedicalScreen
import com.powerbackup.app.ui.screens.OutagesScreen
import com.powerbackup.app.ui.screens.PlannerScreen
import com.powerbackup.app.ui.screens.PrepScreen
import com.powerbackup.app.ui.screens.ScheduleScreen
import com.powerbackup.app.ui.screens.SettingsScreen
import com.powerbackup.app.ui.screens.SetupScreen
import com.powerbackup.app.ui.screens.SizingScreen
import com.powerbackup.app.ui.screens.SolarScreen
import com.powerbackup.app.ui.theme.PowerBackupTheme

object Routes {
    const val SETUP = "setup"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val LOADS = "loads"
    const val SIZING = "sizing"
    const val BACKUP = "backup"
    const val SOLAR = "solar"
    const val OUTAGES = "outages"
    const val INSIGHTS = "insights"
    const val SCHEDULE = "schedule"
    const val BATTERY = "battery"
    const val GUIDE = "guide"
    const val SETTINGS = "settings"
    const val PLANNER = "planner"
    const val COSTS = "costs"
    const val MEDICAL = "medical"
    const val PREP = "prep"

    /** Routes a notification may open directly. */
    val deepLinkable = setOf(OUTAGES, PREP, PLANNER, SCHEDULE)
}

private data class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector, val selectedIcon: ImageVector, val group: Set<String>)

private val tabs = listOf(
    Tab(Routes.HOME, R.string.tab_home, Icons.Outlined.Home, Icons.Filled.Home, setOf(Routes.HOME, Routes.MEDICAL, Routes.PREP)),
    Tab(Routes.LOADS, R.string.tab_calculate, Icons.Outlined.Calculate, Icons.Filled.Calculate, setOf(Routes.LOADS, Routes.SIZING, Routes.BACKUP, Routes.COSTS)),
    Tab(Routes.OUTAGES, R.string.tab_outages, Icons.Outlined.Bolt, Icons.Filled.Bolt, setOf(Routes.OUTAGES, Routes.INSIGHTS, Routes.SCHEDULE, Routes.PLANNER)),
    Tab(Routes.SOLAR, R.string.tab_solar, Icons.Outlined.WbSunny, Icons.Filled.WbSunny, setOf(Routes.SOLAR)),
    Tab(Routes.SETTINGS, R.string.tab_more, Icons.Outlined.MoreHoriz, Icons.Filled.MoreHoriz, setOf(Routes.SETTINGS, Routes.BATTERY, Routes.GUIDE, Routes.SETUP)),
)

/**
 * Navigation helper handed to every screen.
 * [open] is for opening a feature (tool tiles, links) and may show an interstitial first, within
 * AdManager's frequency limits. [switchTo] is for tabs and calculator tabs and never shows an ad.
 */
class Navigator(private val nav: NavHostController, private val activity: Activity?) {
    fun open(route: String) {
        AdManager.showInterstitial(activity) { go(route) }
    }

    fun switchTo(route: String) {
        nav.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    private fun go(route: String) = nav.navigate(route) { launchSingleTop = true }

    fun back() { nav.popBackStack() }
}

/**
 * Root of the UI. The system splash screen stays up until settings have loaded (see MainActivity),
 * so there is no extra in-app intro. [deepLink] is a route a notification asked to open.
 */
@Composable
fun AppRoot(vm: MainViewModel = viewModel(), deepLink: String? = null, onDeepLinkHandled: () -> Unit = {}) {
    val settings by vm.settings.collectAsState()
    val s = settings ?: return
    PowerBackupTheme(themeMode = s.themeMode, dynamicColor = s.dynamicColor) {
        MainScaffold(vm, startOnboarding = !s.onboardingDone, deepLink = deepLink, onDeepLinkHandled = onDeepLinkHandled)
    }
}

@Composable
private fun MainScaffold(vm: MainViewModel, startOnboarding: Boolean, deepLink: String?, onDeepLinkHandled: () -> Unit) {
    val nav = rememberNavController()
    val activity = LocalContext.current.findActivity()
    val navigator = remember(nav, activity) { Navigator(nav, activity) }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val start = remember { if (startOnboarding) Routes.ONBOARDING else Routes.HOME }
    val topLevel = remember { tabs.map { it.route }.toSet() }

    LaunchedEffect(deepLink, startOnboarding) {
        if (deepLink != null && !startOnboarding && deepLink in Routes.deepLinkable) {
            nav.navigate(deepLink) { launchSingleTop = true }
        }
        if (deepLink != null) onDeepLinkHandled()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = {
            if (route != Routes.ONBOARDING) {
                Column {
                    BannerAd()
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = route in tab.group
                            NavigationBarItem(
                                selected = selected,
                                onClick = { if (!selected || route != tab.route) navigator.switchTo(tab.route) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                                label = { Text(stringResource(tab.label)) },
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            nav, startDestination = start, modifier = Modifier.padding(padding),
            // Material motion: fade-through between tabs, a short shared-axis slide into detail screens.
            enterTransition = {
                if (targetState.destination.route in topLevel) fadeIn(tween(220, delayMillis = 60)) + scaleIn(tween(220, delayMillis = 60), initialScale = 0.97f)
                else slideInHorizontally(tween(280)) { it / 8 } + fadeIn(tween(220))
            },
            exitTransition = { fadeOut(tween(90)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = {
                if (initialState.destination.route in topLevel) fadeOut(tween(90))
                else slideOutHorizontally(tween(240)) { it / 8 } + fadeOut(tween(200))
            },
        ) {
            composable(Routes.ONBOARDING) {
                SetupScreen(vm, onboarding = true, onDone = {
                    vm.completeOnboarding()
                    nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                }, onBack = null)
            }
            composable(Routes.SETUP) { SetupScreen(vm, onboarding = false, onDone = { navigator.back() }, onBack = { navigator.back() }) }
            composable(Routes.HOME) { HomeScreen(vm, navigator) }
            composable(Routes.LOADS) { LoadsScreen(vm, navigator) }
            composable(Routes.SIZING) { SizingScreen(vm, navigator) }
            composable(Routes.BACKUP) { BackupScreen(vm, navigator) }
            composable(Routes.SOLAR) { SolarScreen(vm, navigator) }
            composable(Routes.OUTAGES) { OutagesScreen(vm, navigator) }
            composable(Routes.INSIGHTS) { InsightsScreen(vm, navigator) }
            composable(Routes.SCHEDULE) { ScheduleScreen(vm, navigator) }
            composable(Routes.PLANNER) { PlannerScreen(vm, navigator) }
            composable(Routes.COSTS) { CostScreen(vm, navigator) }
            composable(Routes.MEDICAL) { MedicalScreen(vm, navigator) }
            composable(Routes.PREP) { PrepScreen(vm, navigator) }
            composable(Routes.BATTERY) { BatteryScreen(vm, navigator) }
            composable(Routes.GUIDE) { GuideScreen(navigator) }
            composable(Routes.SETTINGS) { SettingsScreen(vm, navigator) }
        }
    }
}
