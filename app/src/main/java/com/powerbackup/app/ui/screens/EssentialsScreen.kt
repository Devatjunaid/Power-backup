package com.powerbackup.app.ui.screens

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ElectricalServices
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PowerOff
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.powerbackup.app.R
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.FoodSafety
import com.powerbackup.app.service.Notifications
import com.powerbackup.app.service.OutageTileService
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.FeatureCard
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.IconBadge
import com.powerbackup.app.ui.components.ListCard
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NavyCard
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.StatusBadge
import com.powerbackup.app.ui.components.TextLink
import com.powerbackup.app.ui.components.ToggleRow
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.components.ValueRow
import com.powerbackup.app.ui.components.surface
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.theme.PB
import com.powerbackup.app.widget.PowerWidget

/** The one-time setup steps that make PowerBackup work on its own. */
data class SetupStatus(
    val autoDetect: Boolean,
    val notifications: Boolean,
    val battery: Boolean,
    val widget: Boolean,
    val tile: Boolean,
    val schedule: Boolean,
) {
    val done: Int get() = listOf(autoDetect, notifications, battery, widget, tile, schedule).count { it }
    val total: Int get() = 6
}

fun setupStatus(context: Context, s: AppSettings, hasSchedule: Boolean) = SetupStatus(
    autoDetect = s.autoDetect,
    notifications = Notifications.canPost(context),
    battery = context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true,
    widget = PowerWidget.isPlaced(context),
    tile = s.tileAdded,
    schedule = hasSchedule,
)

private data class Prep(val id: String, val text: String)

private val prepItems = listOf(
    Prep("phones", "Charge phones, power banks and laptops"),
    Prep("water", "Fill water bottles and the overhead tank"),
    Prep("torch", "Torch, candles and spare batteries within reach"),
    Prep("ice", "Freeze water bottles to keep the fridge cold longer"),
    Prep("surge", "Unplug TVs and computers to avoid surge damage"),
    Prep("gen", "Generator fuelled and placed outdoors, away from windows"),
)

/**
 * Essentials: one clear place for the few things every user should set up (automatic detection,
 * reliable alerts, widget, Quick Settings tile, schedule), what to do during a cut, and a map of
 * every feature in the app so nothing stays hidden.
 */
@Composable
fun EssentialsScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val cuts by vm.cuts.collectAsState()
    val outages by vm.outages.collectAsState()
    val context = LocalContext.current
    val now by rememberNow()
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    val status = remember(s, cuts.isNotEmpty(), tick) { setupStatus(context, s, cuts.isNotEmpty()) }
    var help by remember { mutableStateOf<Pair<String, String>?>(null) }
    val open = outages.firstOrNull { it.endMillis == null }

    val askThenDetect = rememberNotificationPermission { vm.setAutoDetect(true); tick++ }
    val askNotifications = rememberNotificationPermission { granted -> vm.setNotifications(granted); tick++ }

    ScreenColumn {
        ScreenHeader("Essentials", subtitle = "Start here")

        // ---- Setup progress ----
        NavyCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (status.done == status.total) "You're all set" else "Never miss a power cut",
                        color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp,
                    )
                    Text(
                        if (status.done == status.total) "PowerBackup now tracks power cuts and alerts you on its own."
                        else "Finish these steps so PowerBackup works on its own, even when the app is closed.",
                        color = PB.OnNavyMuted, fontSize = 13.sp,
                    )
                }
                Text(
                    "${status.done}/${status.total}",
                    style = NumberStyle.copy(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold), color = PB.Amber,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Meter(status.done / status.total.toFloat())
        }

        // ---- One-time setup ----
        SectionTitle("Set up once")
        ListCard(
            rows = listOf(
                {
                    ToggleRow(
                        "Detect power cuts automatically",
                        "Notices when your phone stops charging from the wall",
                        s.autoDetect, Icons.Outlined.PowerOff,
                    ) { on -> if (on) askThenDetect() else { vm.setAutoDetect(false); tick++ } }
                },
                {
                    if (s.autoDetect) {
                        ToggleRow(
                            "Start the timer without asking",
                            if (s.autoStart) "Starts and stops on its own" else "Asks you first with a notification",
                            s.autoStart, Icons.Outlined.Timer,
                        ) { on -> vm.updateSettings { it.copy(autoStart = on) } }
                    } else {
                        Text(
                            "Works when the phone charges from a socket that is not on the inverter or UPS. When the grid fails, charging stops and PowerBackup starts your outage timer.",
                            fontSize = 12.sp, color = PB.Muted, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                },
                {
                    SetupRow(Icons.Outlined.NotificationsActive, "Allow alerts", "Cut reminders, low backup and food safety", status.notifications) {
                        askNotifications()
                    }
                },
                {
                    SetupRow(Icons.Outlined.BatterySaver, "Make alerts reliable", "Set battery use to Unrestricted so alerts aren't delayed", status.battery) {
                        openBatterySettings(context)
                        help = "Make alerts reliable" to "On the screen that opens, tap Battery (or App battery usage) and choose Unrestricted or No restrictions. On Xiaomi, Oppo, Vivo and Infinix phones also turn on Autostart if you see it."
                    }
                },
                {
                    SetupRow(Icons.Outlined.Widgets, "Add the home-screen widget", "Status, live timer and a one-tap button", status.widget) {
                        if (!PowerWidget.requestPin(context)) {
                            help = "Add the widget" to "Long-press an empty spot on your home screen, tap Widgets, find PowerBackup and drag the Power status widget onto your home screen."
                        }
                    }
                },
                {
                    SetupRow(Icons.Outlined.ElectricalServices, "Add the Quick Settings tile", "Start or stop the timer from the notification shade", status.tile) {
                        if (!requestTile(context) { added -> if (added) vm.updateSettings { it.copy(tileAdded = true) } }) {
                            help = "Add the Quick Settings tile" to "Swipe down twice from the top of the screen, tap the pencil (Edit) icon, then drag the Power cut tile into your active tiles."
                        }
                    }
                },
                {
                    SetupRow(Icons.Outlined.CalendarMonth, "Add your load-shedding schedule", "Get a reminder before every cut", status.schedule) {
                        nav.open(Routes.SCHEDULE)
                    }
                },
            )
        )

        // ---- During a cut ----
        SectionTitle("During a power cut")
        FoodSafetyCard(open?.startMillis, now, s.foodAlert) { on -> vm.updateSettings { it.copy(foodAlert = on) } }
        PrepChecklist(s, onToggle = { vm.togglePrep(it) }, onReset = { vm.resetPrep() })

        // ---- Backup power ----
        SectionTitle("Generator or power station?")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureCard(
                Icons.Outlined.PrecisionManufacturing, "Generator", "Size, fuel use and running cost",
                PB.OutageBrush, Modifier.weight(1f), cta = "Calculate",
            ) { nav.open(Routes.GENERATOR) }
            FeatureCard(
                Icons.Outlined.BatteryChargingFull, "Power station", "How long it runs your loads",
                PB.GoodBrush, Modifier.weight(1f), cta = "Calculate",
            ) { nav.open(Routes.GENERATOR + "?tab=1") }
        }

        // ---- Feature map ----
        SectionTitle("Everything in PowerBackup")
        Text(
            "Every tool in the app, in one place. Tap one to open it.",
            fontSize = 13.sp, color = PB.Muted, modifier = Modifier.padding(start = 6.dp),
        )
        FeatureGroup(
            "Track power cuts",
            listOf(
                Feature(Icons.Outlined.History, "Outage log", "Timer, notes and history of every cut") { nav.switchTo(Routes.OUTAGES) },
                Feature(Icons.Outlined.CalendarMonth, "Schedule", "Your load-shedding times and reminders") { nav.open(Routes.SCHEDULE) },
                Feature(Icons.Outlined.Insights, "Insights", "Patterns, worst days and PDF reports") { nav.open(Routes.INSIGHTS) },
            ),
        )
        FeatureGroup(
            "Plan your backup",
            listOf(
                Feature(Icons.Outlined.Bolt, "What can I run?", "Pick loads, see how long backup lasts") { nav.open(Routes.PLANNER) },
                Feature(Icons.Outlined.Timer, "Backup time", "How long your battery lasts and recharge time") { nav.open(Routes.BACKUP) },
                Feature(Icons.AutoMirrored.Outlined.ReceiptLong, "Energy & bill", "Monthly units and cost by appliance") { nav.open(Routes.ENERGY) },
            ),
        )
        FeatureGroup(
            "Size and buy",
            listOf(
                Feature(Icons.Outlined.Lightbulb, "Load builder", "List your appliances and their watts") { nav.switchTo(Routes.LOADS) },
                Feature(Icons.Outlined.Calculate, "Inverter size", "Inverter, battery, cable and fuse") { nav.open(Routes.SIZING) },
                Feature(Icons.Outlined.WbSunny, "Solar size", "Panels, controller and roof space") { nav.open(Routes.SOLAR) },
                Feature(Icons.Outlined.PrecisionManufacturing, "Generator & power station", "Size, fuel and runtime") { nav.open(Routes.GENERATOR) },
                Feature(Icons.AutoMirrored.Outlined.MenuBook, "Buying guide", "Batteries and inverters explained") { nav.open(Routes.GUIDE) },
            ),
        )
        FeatureGroup(
            "Look after your system",
            listOf(
                Feature(Icons.Outlined.BatteryChargingFull, "Battery health", "Health estimate, tests and care tasks") { nav.open(Routes.BATTERY) },
                Feature(Icons.Outlined.Tune, "My system", "Inverter and battery details") { nav.open(Routes.SETUP) },
                Feature(Icons.Outlined.Settings, "Settings & backup", "Alerts, theme, backup and restore") { nav.switchTo(Routes.SETTINGS) },
            ),
        )
    }

    help?.let { (title, text) ->
        AlertDialog(
            onDismissRequest = { help = null },
            containerColor = PB.Card,
            title = { Text(title, color = PB.Ink) },
            text = { Text(text, color = PB.Muted) },
            confirmButton = { TextButton(onClick = { help = null }) { Text("Got it", color = PB.Navy, fontWeight = FontWeight.Bold) } },
        )
    }
}

@Composable
private fun SetupRow(icon: ImageVector, title: String, subtitle: String, done: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(icon, tint = if (done) PB.GoodInk else PB.Navy, background = if (done) PB.GoodSoft else PB.Info)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = PB.Ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PB.Muted)
        }
        if (done) StatusBadge("Done", Tone.Good) else StatusBadge("Set up", Tone.Info)
    }
}

@Composable
private fun FoodSafetyCard(startMillis: Long?, now: Long, alert: Boolean, onAlert: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth().surface()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(Icons.Outlined.Kitchen, tint = PB.InfoInk, background = PB.Info)
                Column(Modifier.weight(1f)) {
                    Text("Fridge & freezer timer", style = MaterialTheme.typography.titleSmall, color = PB.Ink)
                    Text(
                        if (startMillis == null) "Starts with the outage timer" else "Keep the doors closed",
                        fontSize = 12.sp, color = PB.Muted,
                    )
                }
            }
            if (startMillis != null) {
                val elapsed = now - startMillis
                FoodMeter("Fridge", elapsed, FoodSafety.FRIDGE_SAFE_MS, "Throw out meat, milk and leftovers that are above 4 °C")
                FoodMeter("Freezer (full)", elapsed, FoodSafety.FREEZER_FULL_MS, "Check food; refreeze only if it still has ice crystals")
                FoodMeter("Freezer (half full)", elapsed, FoodSafety.FREEZER_HALF_MS, "Check food; refreeze only if it still has ice crystals")
            } else {
                Text(
                    "A closed fridge keeps food safe for about 4 hours without power. A full freezer lasts about 48 hours, a half-full one about 24.",
                    fontSize = 13.sp, color = PB.Muted,
                )
            }
        }
        Hairline()
        ToggleRow("Alert me after 4 hours", "Reminder to check fridge food during long cuts", alert, Icons.Outlined.AcUnit, onAlert)
    }
}

@Composable
private fun FoodMeter(label: String, elapsed: Long, limit: Long, overText: String) {
    val left = limit - elapsed
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            Text(label, fontSize = 13.sp, color = PB.Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(
                if (left > 0) "safe for ${Fmt.millis(left)}" else "over ${Fmt.millis(limit)}",
                style = NumberStyle.copy(fontSize = 13.sp), color = if (left > 0) PB.GoodInk else PB.OutageInk,
            )
        }
        Meter((elapsed / limit.toFloat()).coerceIn(0f, 1f), track = PB.Track, fill = if (left > 0) PB.Good else PB.Outage, height = 6.dp)
        if (left <= 0) Text(overText, fontSize = 12.sp, color = PB.OutageInk)
    }
}

@Composable
private fun PrepChecklist(s: AppSettings, onToggle: (String) -> Unit, onReset: () -> Unit) {
    val done = prepItems.count { it.id in s.prepDone }
    Column(Modifier.fillMaxWidth().surface()) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Outlined.Checklist, tint = PB.AmberInk, background = PB.AmberSoft)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Before a cut", style = MaterialTheme.typography.titleSmall, color = PB.Ink)
                Text("$done of ${prepItems.size} ready", fontSize = 12.sp, color = PB.Muted)
            }
            if (done > 0) TextLink("Reset", onReset)
        }
        prepItems.forEach { item ->
            val checked = item.id in s.prepDone
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Checkbox) { onToggle(item.id) }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(24.dp).clip(CircleShape)
                        .background(if (checked) PB.Good else PB.Track),
                    contentAlignment = Alignment.Center,
                ) { if (checked) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                Text(
                    item.text, fontSize = 14.sp, color = if (checked) PB.Muted else PB.Ink, modifier = Modifier.weight(1f),
                )
            }
        }
        Box(Modifier.padding(bottom = 6.dp))
    }
}

private class Feature(val icon: ImageVector, val title: String, val subtitle: String, val onClick: () -> Unit)

@Composable
private fun FeatureGroup(title: String, items: List<Feature>) {
    ListCard(title, items.map { f -> @Composable { ValueRow(f.title, f.subtitle, "", f.icon, f.onClick) } })
}

private fun openBatterySettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}

/** Android 13+: system dialog to add the tile. Returns false when not supported (show instructions). */
private fun requestTile(context: Context, onResult: (Boolean) -> Unit): Boolean {
    if (Build.VERSION.SDK_INT < 33) return false
    val sbm = context.getSystemService(StatusBarManager::class.java) ?: return false
    return runCatching {
        sbm.requestAddTileService(
            ComponentName(context, OutageTileService::class.java),
            context.getString(R.string.tile_label),
            Icon.createWithResource(context, R.drawable.ic_notification),
            context.mainExecutor,
        ) { result ->
            onResult(result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED || result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)
        }
        true
    }.getOrDefault(false)
}
