package com.powerbackup.app.ui

import android.app.Activity
import android.graphics.Color as AColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ui.components.surface
import com.powerbackup.app.ui.components.tap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.powerbackup.app.ads.AdManager
import com.powerbackup.app.ads.BannerAd
import com.powerbackup.app.ads.findActivity
import com.powerbackup.app.ui.screens.BackupScreen
import com.powerbackup.app.ui.screens.BatteryScreen
import com.powerbackup.app.ui.screens.EnergyScreen
import com.powerbackup.app.ui.screens.EssentialsScreen
import com.powerbackup.app.ui.screens.GeneratorScreen
import com.powerbackup.app.ui.screens.GuideScreen
import com.powerbackup.app.ui.screens.HomeScreen
import com.powerbackup.app.ui.screens.InsightsScreen
import com.powerbackup.app.ui.screens.LoadsScreen
import com.powerbackup.app.ui.screens.OutagesScreen
import com.powerbackup.app.ui.screens.PlannerScreen
import com.powerbackup.app.ui.screens.ScheduleScreen
import com.powerbackup.app.ui.screens.SettingsScreen
import com.powerbackup.app.ui.screens.SetupScreen
import com.powerbackup.app.ui.screens.SizingScreen
import com.powerbackup.app.ui.screens.SolarScreen
import com.powerbackup.app.ui.screens.rememberNotificationPermission
import com.powerbackup.app.ui.splash.AnimatedSplash
import com.powerbackup.app.ui.theme.PB
import com.powerbackup.app.ui.theme.PowerBackupTheme
import com.powerbackup.app.ui.theme.resolveDark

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
    const val ENERGY = "energy"
    const val PLANNER = "planner"
    const val ESSENTIALS = "essentials"
    const val GENERATOR = "generator"
    const val GENERATOR_PATTERN = "generator?tab={tab}"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector, val group: Set<String>)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Outlined.Home, Icons.Filled.Home, setOf(Routes.HOME)),
    Tab(Routes.LOADS, "Calculate", Icons.Outlined.Calculate, Icons.Filled.Calculate, setOf(Routes.LOADS, Routes.SIZING, Routes.BACKUP, Routes.PLANNER, Routes.ENERGY, Routes.SOLAR)),
    Tab(Routes.OUTAGES, "Outages", Icons.Outlined.Bolt, Icons.Filled.Bolt, setOf(Routes.OUTAGES, Routes.INSIGHTS, Routes.SCHEDULE)),
    Tab(Routes.ESSENTIALS, "Essentials", Icons.Outlined.TaskAlt, Icons.Filled.TaskAlt, setOf(Routes.ESSENTIALS, Routes.GENERATOR_PATTERN)),
    Tab(Routes.SETTINGS, "More", Icons.Outlined.MoreHoriz, Icons.Filled.MoreHoriz, setOf(Routes.SETTINGS, Routes.BATTERY, Routes.GUIDE, Routes.SETUP)),
)

/**
 * Navigation helper handed to every screen.
 *  - [open]: opening a tool or feature from a tile/link. Shows an interstitial first when one is
 *    loaded and the cooldown has passed, then navigates.
 *  - [switchTo]: bottom-navigation and calculator tabs. Never ad-gated (AdMob policy: no interstitials
 *    on plain navigation between tabs).
 *  - [go]: urgent or follow-up navigation (e.g. right after starting an outage). Never ad-gated.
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

    fun go(route: String) = nav.navigate(route) { launchSingleTop = true }

    fun back() { nav.popBackStack() }
}

@Composable
fun AppRoot(vm: MainViewModel = viewModel()) {
    val settings by vm.settings.collectAsState()
    var splashDone by rememberSaveable { mutableStateOf(false) }
    val mode = settings?.themeMode ?: 0
    val dark = resolveDark(mode)

    // Status / navigation bar icons follow the app theme, including a manual light/dark choice.
    val activity = LocalContext.current.findActivity() as? ComponentActivity
    LaunchedEffect(dark, splashDone) {
        // Every screen starts with a dark gradient band behind the status bar: always light icons there.
        val nav = if (dark || !splashDone) SystemBarStyle.dark(AColor.TRANSPARENT)
        else SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
        activity?.enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT), navigationBarStyle = nav)
    }

    PowerBackupTheme(mode) {
        Box(Modifier.fillMaxSize().background(PB.Ground)) {
            val s = settings
            if (splashDone && s != null) {
                MainScaffold(vm, startOnboarding = !s.onboardingDone)
            }
            AnimatedVisibility(visible = !splashDone || s == null, enter = fadeIn(), exit = fadeOut()) {
                AnimatedSplash(onFinished = { splashDone = true })
            }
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
    val snackbar = remember { SnackbarHostState() }
    val message by vm.message.collectAsState()
    val askNotifications = rememberNotificationPermission { granted -> vm.setNotifications(granted) }

    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.consumeMessage() }
    }

    BackHandler(enabled = route == Routes.HOME) { showExit = true }

    Scaffold(
        containerColor = PB.Ground,
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (route != Routes.ONBOARDING) {
                Column(Modifier.background(PB.Ground).navigationBarsPadding()) {
                    FloatingNavBar(route) { navigator.switchTo(it) }
                    BannerAd(Modifier.padding(bottom = 4.dp))
                }
            }
        },
    ) { padding ->
        // Screens draw their own gradient header under the status bar, so only bottom padding applies.
        NavHost(nav, startDestination = start, modifier = Modifier.padding(bottom = padding.calculateBottomPadding())) {
            composable(Routes.ONBOARDING) {
                SetupScreen(vm, onboarding = true, onDone = {
                    vm.completeOnboarding()
                    // Reminders, the outage timer and low-backup alerts all need this on Android 13+.
                    askNotifications()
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
            composable(Routes.ENERGY) { EnergyScreen(vm, navigator) }
            composable(Routes.PLANNER) { PlannerScreen(vm, navigator) }
            composable(Routes.ESSENTIALS) { EssentialsScreen(vm, navigator) }
            composable(
                Routes.GENERATOR_PATTERN,
                arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 }),
            ) { entry -> GeneratorScreen(vm, navigator, entry.arguments?.getInt("tab") ?: 0) }
        }
    }

    if (showExit) {
        ExitDialog(onStay = { showExit = false }, onExit = { activity?.finish() })
    }
}

/** Floating pill navigation: the selected tab expands into a gradient capsule with its label. */
@Composable
private fun FloatingNavBar(route: String?, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)
            .surface(RoundedCornerShape(28.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val selected = route in tab.group
            val weight by animateFloatAsState(if (selected) 2.1f else 1f, tween(260), label = "tab")
            Row(
                Modifier.weight(weight).height(52.dp)
                    .tap(RoundedCornerShape(22.dp), role = Role.Tab) { if (route != tab.route) onSelect(tab.route) }
                    .background(if (selected) PB.PrimaryBrush else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label,
                    tint = if (selected) Color.White else PB.Faint, modifier = Modifier.size(22.dp),
                )
                AnimatedVisibility(selected) {
                    Text(
                        tab.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}
