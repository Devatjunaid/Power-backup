package com.powerbackup.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.powerbackup.app.BuildConfig
import com.powerbackup.app.ads.AdManager
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.ads.findActivity
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.export.ReportExporter
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.ConfirmDialog
import com.powerbackup.app.ui.components.ListCard
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.components.ToolTile
import com.powerbackup.app.ui.theme.PB
import com.powerbackup.app.ui.theme.ThemeMode
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.RewardGateDialog
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.ToggleRow
import com.powerbackup.app.ui.components.ValueRow
import com.powerbackup.app.ui.openStore

/** Replace with your hosted privacy policy before publishing (required by Play for apps with ads). */
private const val PRIVACY_POLICY_URL = "https://superdevlabs.blogspot.com/p/privacy-policy-powerbackup.html"

private data class NumberEdit(
    val title: String,
    val value: Double,
    val suffix: String?,
    val decimals: Boolean,
    val apply: (AppSettings, Double) -> AppSettings,
)

@Composable
fun SettingsScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val outages by vm.outages.collectAsState()
    val context = LocalContext.current
    val activity = context.findActivity()
    var edit by remember { mutableStateOf<NumberEdit?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var exportGate by remember { mutableStateOf(false) }
    val askForNotifications = rememberNotificationPermission { granted -> vm.setNotifications(granted) }
    val askForOutageNotify = rememberNotificationPermission { granted -> vm.updateSettings { it.copy(outageNotify = granted) } }
    val askForLowBackup = rememberNotificationPermission { granted -> vm.updateSettings { it.copy(lowBackupAlert = granted) } }
    var confirmRestore by remember { mutableStateOf<android.net.Uri?>(null) }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { vm.exportBackup(it) }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        confirmRestore = uri
    }

    ScreenColumn {
        ScreenHeader("More")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolTile(Icons.Outlined.Tune, "My system", "${s.inverterVa} VA · ${s.batteryAh} Ah", Modifier.weight(1f)) { nav.open(Routes.SETUP) }
            ToolTile(Icons.Outlined.BatteryChargingFull, "Battery health", "Care & tests", Modifier.weight(1f), tint = PB.GoodInk, badge = PB.GoodSoft) { nav.open(Routes.BATTERY) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolTile(Icons.Outlined.CalendarMonth, "Schedule", "Cuts & reminders", Modifier.weight(1f), tint = PB.AmberInk, badge = PB.AmberSoft) { nav.open(Routes.SCHEDULE) }
            ToolTile(Icons.AutoMirrored.Outlined.MenuBook, "Buying guide", "Batteries, inverters", Modifier.weight(1f)) { nav.open(Routes.GUIDE) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolTile(Icons.Outlined.Bolt, "What can I run?", "Outage load planner", Modifier.weight(1f), tint = PB.OutageInk, badge = PB.OutageSoft) { nav.open(Routes.PLANNER) }
            ToolTile(Icons.AutoMirrored.Outlined.ReceiptLong, "Energy & bill", "Units and cost", Modifier.weight(1f), tint = PB.GoodInk, badge = PB.GoodSoft) { nav.open(Routes.ENERGY) }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("APPEARANCE", style = MaterialTheme.typography.labelSmall, color = PB.Muted, modifier = Modifier.padding(start = 6.dp))
            Segmented(ThemeMode.labels, s.themeMode, { vm.setThemeMode(it) })
        }

        ListCard(
            title = "Notifications",
            rows = listOf<@Composable () -> Unit>(
                { ToggleRow("Schedule reminders", "Notify ${s.reminderMinutes} min before each load-shedding cut", s.notifications, Icons.Outlined.CalendarMonth) { on -> if (on) askForNotifications() else vm.setNotifications(false) } },
                { ToggleRow("Outage timer", "Live timer with a Power is back button", s.outageNotify, Icons.Outlined.Timer) { on -> if (on) askForOutageNotify() else vm.updateSettings { it.copy(outageNotify = false) } } },
                { ToggleRow("Low backup alert", "Warn ${s.lowBackupMinutes} min before backup runs out", s.lowBackupAlert, Icons.Outlined.BatteryAlert) { on -> if (on) askForLowBackup() else vm.updateSettings { it.copy(lowBackupAlert = false) } } },
                { ValueRow("Alert timing", "Minutes before backup ends", "${s.lowBackupMinutes} min", Icons.Outlined.Schedule) { edit = NumberEdit("Low backup alert", s.lowBackupMinutes.toDouble(), "min", false) { a, v -> a.copy(lowBackupMinutes = v.toInt().coerceIn(5, 60)) } } },
            ),
        )

        ListCard(
            title = "Calculation defaults",
            rows = listOf<@Composable () -> Unit>(
                { ValueRow("Power factor", "Converts VA to watts", s.powerFactor.toString()) { edit = NumberEdit("Power factor", s.powerFactor, null, true) { a, v -> a.copy(powerFactor = v.coerceIn(0.5, 1.0)) } } },
                { ValueRow("Safety headroom", "Added to inverter size", "${s.headroomPercent}%") { edit = NumberEdit("Safety headroom", s.headroomPercent.toDouble(), "%", false) { a, v -> a.copy(headroomPercent = v.toInt().coerceIn(0, 100)) } } },
                { ValueRow("Inverter efficiency", "Battery → AC losses", "${s.inverterEfficiency}%") { edit = NumberEdit("Inverter efficiency", s.inverterEfficiency.toDouble(), "%", false) { a, v -> a.copy(inverterEfficiency = v.toInt().coerceIn(50, 99)) } } },
                { ValueRow("Usable battery depth", "How deep you drain the battery", "${s.dodPercent}%") { edit = NumberEdit("Usable depth", s.dodPercent.toDouble(), "%", false) { a, v -> a.copy(dodPercent = v.toInt().coerceIn(10, 100)) } } },
                { ValueRow("Grid voltage", "Shown in reports", "${s.gridVoltage} V") { edit = NumberEdit("Grid voltage", s.gridVoltage.toDouble(), "V", false) { a, v -> a.copy(gridVoltage = v.toInt().coerceIn(100, 260)) } } },
            ),
        )

        NativeAdCard()

        ListCard(
            title = "Data",
            rows = listOf<@Composable () -> Unit>(
                { ValueRow("Back up all data", "Save a file to Drive or your phone", "", Icons.Outlined.CloudUpload) { backupLauncher.launch("powerbackup-${java.time.LocalDate.now()}.json") } },
                { ValueRow("Restore from backup", "Replace data with a backup file", "", Icons.Outlined.Restore) { restoreLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) } },
                { ValueRow("Export outage log", "CSV for Excel / Sheets", "${outages.size}", Icons.Outlined.TableChart) { exportGate = true } },
                { ValueRow("Clear outage log", "Deletes every logged outage", "", Icons.Outlined.DeleteOutline) { confirmClear = true } },
            ),
        )

        val aboutRows = mutableListOf<@Composable () -> Unit>(
            { ValueRow("Rate PowerBackup", null, "") { openStore(context) } },
            { ValueRow("Privacy policy", null, "") { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))) } },
        )
        if (AdManager.privacyOptionsRequired && activity != null) {
            aboutRows += { ValueRow("Ad privacy choices", "Change your consent", "") { AdManager.showPrivacyOptions(activity) } }
        }
        aboutRows += { ValueRow("Version", null, BuildConfig.VERSION_NAME) { } }
        ListCard(title = "About", rows = aboutRows)
    }

    edit?.let { e ->
        var value by remember(e) { mutableStateOf(e.value) }
        AlertDialog(
            onDismissRequest = { edit = null },
            title = { Text(e.title) },
            text = { NumberField(e.title, value, { value = it }, Modifier.fillMaxWidth(), suffix = e.suffix, decimals = e.decimals) },
            confirmButton = { TextButton(onClick = { vm.updateSettings { e.apply(it, value) }; edit = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { edit = null }) { Text("Cancel") } },
        )
    }

    confirmRestore?.let { uri ->
        ConfirmDialog(
            title = "Restore this backup?",
            text = "Your current appliances, outage log, schedule and settings will be replaced by the ones in the file.",
            confirm = "Restore",
            onConfirm = { vm.restoreBackup(uri); confirmRestore = null },
            onDismiss = { confirmRestore = null },
            destructive = true,
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear outage log?") },
            text = { Text("All ${outages.size} logged outages will be deleted. Export them first if you need a record.") },
            confirmButton = { TextButton(onClick = { vm.clearOutages(); confirmClear = false }) { Text("Delete all") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }

    if (exportGate) {
        RewardGateDialog(
            feature = "CSV export",
            description = "Your full outage log as a spreadsheet for Excel or Google Sheets.",
            onDismiss = { exportGate = false },
            onWatch = {
                exportGate = false
                AdManager.showRewarded(activity, onReward = {
                    val uri = ReportExporter.outageCsv(context, outages)
                    ReportExporter.share(context, uri, "text/csv", "Outage log")
                })
            },
        )
    }
}
