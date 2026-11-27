package com.powerbackup.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import com.powerbackup.app.ui.components.ListCard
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

    ScreenColumn {
        ScreenHeader("More")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolTile(Icons.Outlined.Tune, "My system", "${s.inverterVa} VA · ${s.batteryAh} Ah", Modifier.weight(1f)) { nav.open(Routes.SETUP) }
            ToolTile(Icons.Outlined.BatteryChargingFull, "Battery health", "Care & tests", Modifier.weight(1f)) { nav.open(Routes.BATTERY) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolTile(Icons.Outlined.CalendarMonth, "Schedule", "Cuts & reminders", Modifier.weight(1f)) { nav.open(Routes.SCHEDULE) }
            ToolTile(Icons.AutoMirrored.Outlined.MenuBook, "Buying guide", "Batteries, inverters", Modifier.weight(1f)) { nav.open(Routes.GUIDE) }
        }

        ListCard(
            title = "Notifications",
            rows = listOf<@Composable () -> Unit>(
                { ToggleRow("Schedule reminders", "Notify before each load-shedding cut", s.notifications) { on -> if (on) askForNotifications() else vm.setNotifications(false) } },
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
                { ValueRow("Export outage log", "CSV for Excel / Sheets", "${outages.size}") { exportGate = true } },
                { ValueRow("Clear outage log", "Deletes every logged outage", "") { confirmClear = true } },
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
