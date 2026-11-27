package com.powerbackup.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.powerbackup.app.ui.screens.GuideScreen
import com.powerbackup.app.ui.screens.HomeScreen
import com.powerbackup.app.ui.screens.InsightsScreen
import com.powerbackup.app.ui.screens.LoadsScreen
import com.powerbackup.app.ui.screens.OutagesScreen
import com.powerbackup.app.ui.screens.ScheduleScreen
import com.powerbackup.app.ui.screens.SettingsScreen
import com.powerbackup.app.ui.screens.SetupScreen
import com.powerbackup.app.ui.screens.SizingScreen
import com.powerbackup.app.ui.screens.SolarScreen
import com.powerbackup.app.ui.splash.AnimatedSplash
import com.powerbackup.app.ui.theme.PB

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
}

private data class Tab(val route: String, val label: String, val icon: ImageVector, val group: Set<String>)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Outlined.Home, setOf(Routes.HOME)),
    Tab(Routes.LOADS, "Calculate", Icons.Outlined.Calculate, setOf(Routes.LOADS, Routes.SIZING, Routes.BACKUP)),
    Tab(Routes.OUTAGES, "Outages", Icons.Outlined.Bolt, setOf(Routes.OUTAGES, Routes.INSIGHTS, Routes.SCHEDULE)),
    Tab(Routes.SOLAR, "Solar", Icons.Outlined.WbSunny, setOf(Routes.SOLAR)),
    Tab(Routes.SETTINGS, "More", Icons.Outlined.MoreHoriz, setOf(Routes.SETTINGS, Routes.BATTERY, Routes.GUIDE, Routes.SETUP)),
)

/**
 * Navigation helper handed to every screen. [open] is used for every main function: it shows an
 * interstitial first (when one is loaded) and then navigates.
 */
class Navigator(private val nav: NavHostController, private val activity: Activity?) {
    fun open(route: String) {
        AdManager.showInterstitial(activity) { go(route) }
    }

    /** Switch between sibling tabs (e.g. calculator tabs) — also a main function, so also ad-gated. */
    fun switchTo(route: String) {
        AdManager.showInterstitial(activity) {
            nav.navigate(route) {
                popUpTo(Routes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    private fun go(route: String) = nav.navigate(route) { launchSingleTop = true }

    fun back() { nav.popBackStack() }
}

@Composable
fun AppRoot(vm: MainViewModel = viewModel()) {
    val settings by vm.settings.collectAsState()
    var splashDone by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        val s = settings
        if (splashDone && s != null) {
            MainScaffold(vm, startOnboarding = !s.onboardingDone)
        }
        AnimatedVisibility(visible = !splashDone || s == null, enter = fadeIn(), exit = fadeOut()) {
            AnimatedSplash(onFinished = { splashDone = true })
        }
    }
}

@Composable
private fun MainScaffold(vm: MainViewModel, startOnboarding: Boolean) {
    val nav = rememberNavController()
    val activity = LocalContext.current.findActivity()
    val navigator = remember(nav, activity) { Navigator(nav, activity) }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    var showExit by remember { mutableStateOf(false) }
    val start = remember { if (startOnboarding) Routes.ONBOARDING else Routes.HOME }

    BackHandler(enabled = route == Routes.HOME) { showExit = true }

    Scaffold(
        containerColor = PB.Ground,
        bottomBar = {
            if (route != Routes.ONBOARDING) {
                Column {
                    BannerAd()
                    NavigationBar(containerColor = PB.Card) {
                        tabs.forEach { tab ->
                            val selected = route in tab.group
                            NavigationBarItem(
                                selected = selected,
                                onClick = { if (!selected || route != tab.route) navigator.switchTo(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PB.Navy,
                                    selectedTextColor = PB.Navy,
                                    indicatorColor = PB.Amber.copy(alpha = 0.35f),
                                    unselectedIconColor = PB.Muted,
                                    unselectedTextColor = PB.Muted,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = start, modifier = Modifier.padding(padding)) {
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
            composable(Routes.BATTERY) { BatteryScreen(vm, navigator) }
            composable(Routes.GUIDE) { GuideScreen(navigator) }
            composable(Routes.SETTINGS) { SettingsScreen(vm, navigator) }
        }
    }

    if (showExit) {
        ExitDialog(onStay = { showExit = false }, onExit = { activity?.finish() })
    }
}
