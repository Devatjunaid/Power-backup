package com.powerbackup.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.NativeAdCard
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.powerbackup.app.R
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.FuelType
import com.powerbackup.app.data.SystemKind
import com.powerbackup.app.domain.Describe
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.HeroCard
import com.powerbackup.app.ui.components.HeroStat
import com.powerbackup.app.ui.components.ListCard
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.StatusBadge
import com.powerbackup.app.ui.components.TonalButton
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.AppTheme
import com.powerbackup.app.ui.theme.NumberStyle

private data class Task(
    val id: String,
    @StringRes val name: Int,
    @StringRes val how: Int,
    val intervalDays: Int,
    val applies: (AppSettings) -> Boolean,
)

private val TASKS = listOf(
    Task("water", R.string.care_water, R.string.care_water_how, 45) { it.systemKind == SystemKind.INVERTER && it.batteryType.needsWater },
    Task("equalize", R.string.care_equalize, R.string.care_equalize_how, 30) { it.systemKind == SystemKind.INVERTER && !it.batteryType.isLithium },
    Task("terminals", R.string.care_terminals, R.string.care_terminals_how, 90) { it.systemKind == SystemKind.INVERTER },
    Task("vent", R.string.care_vent, R.string.care_vent_how, 30) { it.systemKind == SystemKind.INVERTER || it.systemKind == SystemKind.HOME_BATTERY },
    Task("station_storage", R.string.care_station_storage, R.string.care_station_storage_how, 90) { it.systemKind == SystemKind.POWER_STATION },
    Task("firmware", R.string.care_firmware, R.string.care_firmware_how, 90) { it.systemKind == SystemKind.POWER_STATION || it.systemKind == SystemKind.HOME_BATTERY },
    Task("test", R.string.care_test, R.string.care_test_how, 90) { it.systemKind.usesBattery },
    Task("gen_run", R.string.care_gen_run, R.string.care_gen_run_how, 30) { it.systemKind == SystemKind.GENERATOR },
    Task("gen_fuel", R.string.care_gen_fuel, R.string.care_gen_fuel_how, 90) { it.systemKind == SystemKind.GENERATOR && it.genFuel != FuelType.PROPANE },
    Task("gen_oil", R.string.care_gen_oil, R.string.care_gen_oil_how, 180) { it.systemKind == SystemKind.GENERATOR },
    Task("gen_air", R.string.care_gen_air, R.string.care_gen_air_how, 365) { it.systemKind == SystemKind.GENERATOR },
    Task("gen_co", R.string.care_gen_co, R.string.care_gen_co_how, 30) { it.systemKind == SystemKind.GENERATOR },
)

private const val DAY_MS = 24L * 3600 * 1000

@Composable
fun BatteryScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val outages by vm.outages.collectAsState()
    val load by vm.loadSummary.collectAsState()
    var testing by remember { mutableStateOf(false) }

    val backupH = PowerCalc.backupHours(s, load.backupWatts)
    val since = s.installedMillis
    val hoursOnBackup = outages.filter { it.startMillis >= since }.sumOf { minOf(it.durationMillis() / 3_600_000.0, backupH) }
    val health = PowerCalc.batteryHealth(s, hoursOnBackup, load.backupWatts)
    val now = System.currentTimeMillis()

    val ringTrack = AppTheme.colors.heroTrack
    val ringFill = if (health.percent >= 70) AppTheme.colors.heroAccent else AppTheme.colors.chartHighlight
    val animatedPct by animateFloatAsState(health.percent / 100f, label = "health")
    val healthDesc = stringResource(R.string.care_health_desc, health.percent)

    val isGen = s.systemKind == SystemKind.GENERATOR
    val res = LocalResources.current
    AppScreen(
        title = stringResource(if (isGen) R.string.care_title_generator else R.string.care_title_battery),
        subtitle = Describe.system(res, s),
        onBack = { nav.back() },
    ) {
        if (isGen) {
            HeroCard {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    HeroStat(stringResource(R.string.runtime_per_tank), Fmt.hours(backupH), Modifier.weight(1f), big = true)
                    HeroStat(stringResource(R.string.runtime_fuel_hour), Describe.fuel(PowerCalc.fuelLph(s, load.backupWatts), s.units), Modifier.weight(1f))
                }
                Text(stringResource(R.string.watts_load, load.backupWatts), style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.onHeroMuted)
            }
        } else HeroCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(116.dp).semantics { contentDescription = healthDesc }) {
                        val stroke = 12.dp.toPx()
                        val inset = stroke / 2
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(ringTrack, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                        drawArc(ringFill, -90f, 360f * animatedPct, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${health.percent}%", style = NumberStyle.copy(fontSize = 26.sp))
                        Text(stringResource(if (health.calibrated) R.string.care_measured else R.string.care_estimated), style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.onHeroMuted)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroStat(stringResource(R.string.care_real_backup), Fmt.hours(backupH * health.percent / 100.0), big = true)
                    Text(stringResource(R.string.care_when_new, Fmt.hours(backupH)), style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.onHeroMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        HeroStat(stringResource(R.string.care_age), if (s.installedMillis > 0) stringResource(R.string.care_age_value, health.ageMonths / 12, health.ageMonths % 12) else "–")
                        HeroStat(stringResource(R.string.care_cycles), "${health.cycles}")
                    }
                }
            }
        }

        if (!isGen) TonalButton(stringResource(R.string.care_record_test), { testing = true }, Modifier.fillMaxWidth(), icon = Icons.Outlined.Timer)

        ListCard(
            title = stringResource(R.string.care_maintenance),
            rows = TASKS.filter { it.applies(s) }.map { t ->
                @Composable {
                    val last = s.maintenanceDone[t.id]
                    val daysSince = last?.let { ((now - it) / DAY_MS).toInt() }
                    val doneRecently = daysSince != null && daysSince < t.intervalDays
                    ListItem(
                        leadingContent = { Checkbox(doneRecently, onCheckedChange = null) },
                        headlineContent = { Text(stringResource(t.name)) },
                        supportingContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.care_every, t.intervalDays, stringResource(t.how)))
                                when {
                                    daysSince == null -> StatusBadge(stringResource(R.string.care_not_logged), Tone.Info)
                                    daysSince == 0 -> StatusBadge(stringResource(R.string.care_done_today), Tone.Good)
                                    daysSince < t.intervalDays - 7 -> StatusBadge(stringResource(R.string.care_next_in, t.intervalDays - daysSince), Tone.Good)
                                    daysSince < t.intervalDays -> StatusBadge(stringResource(R.string.care_due_in, t.intervalDays - daysSince), Tone.Warn)
                                    else -> StatusBadge(stringResource(R.string.care_late, daysSince - t.intervalDays), Tone.Bad)
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.toggleable(value = doneRecently, role = Role.Checkbox) { vm.markMaintenance(t.id, it) },
                    )
                }
            },
        )

        NativeAdCard()

        AppCard {
            BodyMuted(
                when {
                    isGen -> stringResource(R.string.care_gen_note)
                    health.calibrated -> stringResource(R.string.care_note_measured, s.testMinutes, s.testLoadWatts)
                    else -> stringResource(R.string.care_note_estimated)
                }
            )
            BodyMuted(
                when (s.systemKind) {
                    SystemKind.INVERTER -> stringResource(R.string.care_tip_inverter, s.dodPercent)
                    SystemKind.GENERATOR -> stringResource(R.string.size_gen_safety)
                    else -> stringResource(R.string.care_tip_lithium)
                }
            )
        }
    }

    if (testing) {
        BackupTestDialog(
            defaultLoad = load.backupWatts,
            onDismiss = { testing = false },
            onSave = { minutes, watts ->
                vm.updateSettings { it.copy(testMinutes = minutes, testLoadWatts = watts) }
                vm.markMaintenance("test", true)
                testing = false
            },
            onClear = if (s.testMinutes > 0) ({ vm.updateSettings { it.copy(testMinutes = 0, testLoadWatts = 0) }; testing = false }) else null,
        )
    }
}

@Composable
private fun BackupTestDialog(defaultLoad: Int, onDismiss: () -> Unit, onSave: (Int, Int) -> Unit, onClear: (() -> Unit)?) {
    var minutes by remember { mutableStateOf(0.0) }
    var watts by remember { mutableStateOf(defaultLoad.toDouble()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.care_test)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.care_test_steps))
                NumberField(stringResource(R.string.care_test_load), watts, { watts = it }, Modifier.fillMaxWidth(), suffix = "W")
                NumberField(stringResource(R.string.care_test_ran), minutes, { minutes = it }, Modifier.fillMaxWidth(), suffix = "min")
                if (onClear != null) {
                    TextButton(onClick = onClear, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Text(stringResource(R.string.care_test_clear))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = minutes >= 1 && watts >= 1, onClick = { onSave(minutes.toInt(), watts.toInt()) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
