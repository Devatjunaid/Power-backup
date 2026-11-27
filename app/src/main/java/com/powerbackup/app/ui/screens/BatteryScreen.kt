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
import com.powerbackup.app.data.BatteryType
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.HeroCard
import com.powerbackup.app.ui.components.HeroStat
import com.powerbackup.app.ui.components.ListCard
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.StatusBadge
import com.powerbackup.app.ui.components.TonalButton
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.AppTheme
import com.powerbackup.app.ui.theme.NumberStyle

private data class Task(val id: String, val name: String, val how: String, val intervalDays: Int, val applies: (BatteryType) -> Boolean)

private val TASKS = listOf(
    Task("water", "Top up distilled water", "Fill to the max mark. Never use tap water.", 45) { it.needsWater },
    Task("equalize", "Equalizing / boost charge", "From the inverter menu, about once a month.", 30) { !it.isLithium },
    Task("terminals", "Clean & tighten terminals", "Remove white powder, apply petroleum jelly.", 90) { true },
    Task("vent", "Check ventilation & dust", "Keep space around the battery, away from heat.", 30) { true },
    Task("test", "Timed backup test", "Keeps the health estimate accurate.", 90) { true },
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

    AppScreen(title = "Battery health", subtitle = "${s.batteryCount} × ${s.batteryAh} Ah · ${s.batteryType.label}", onBack = { nav.back() }) {
        HeroCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(116.dp).semantics { contentDescription = "Estimated health ${health.percent} percent" }) {
                        val stroke = 12.dp.toPx()
                        val inset = stroke / 2
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(ringTrack, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                        drawArc(ringFill, -90f, 360f * animatedPct, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${health.percent}%", style = NumberStyle.copy(fontSize = 26.sp))
                        Text(if (health.calibrated) "measured" else "health est.", style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.onHeroMuted)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroStat("Real backup now", Fmt.hours(backupH * health.percent / 100.0), big = true)
                    Text("was ${Fmt.hours(backupH)} when new", style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.onHeroMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        HeroStat("Age", if (s.installedMillis > 0) "${health.ageMonths / 12}y ${health.ageMonths % 12}m" else "—")
                        HeroStat("Cycles", "${health.cycles}")
                    }
                }
            }
        }

        TonalButton("Record a timed backup test", { testing = true }, Modifier.fillMaxWidth(), icon = Icons.Outlined.Timer)

        ListCard(
            title = "Maintenance",
            rows = TASKS.filter { it.applies(s.batteryType) }.map { t ->
                @Composable {
                    val last = s.maintenanceDone[t.id]
                    val daysSince = last?.let { ((now - it) / DAY_MS).toInt() }
                    val doneRecently = daysSince != null && daysSince < t.intervalDays
                    ListItem(
                        leadingContent = { Checkbox(doneRecently, onCheckedChange = null) },
                        headlineContent = { Text(t.name) },
                        supportingContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Every ${t.intervalDays} days · ${t.how}")
                                when {
                                    daysSince == null -> StatusBadge("Not logged", Tone.Info)
                                    daysSince == 0 -> StatusBadge("Done today", Tone.Good)
                                    daysSince < t.intervalDays - 7 -> StatusBadge("Next in ${t.intervalDays - daysSince} d", Tone.Good)
                                    daysSince < t.intervalDays -> StatusBadge("Due in ${t.intervalDays - daysSince} d", Tone.Warn)
                                    else -> StatusBadge("${daysSince - t.intervalDays} d late", Tone.Bad)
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

        Banner(
            if (health.calibrated) "Health is measured from your last backup test (${s.testMinutes} min at ${s.testLoadWatts} W)."
            else "Health is estimated from battery age and the cycles in your outage log. Record a timed backup test for a measured value.",
        )
        Banner("Batteries last longest when they are not drained below ${s.dodPercent}% and are recharged fully after every outage.", Tone.Warn)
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
        title = { Text("Timed backup test") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Fully charge the battery, switch off the mains, run a steady known load and note how long until the inverter cuts off.")
                NumberField("Load during test", watts, { watts = it }, Modifier.fillMaxWidth(), suffix = "W")
                NumberField("Ran for", minutes, { minutes = it }, Modifier.fillMaxWidth(), suffix = "minutes")
                if (onClear != null) {
                    TextButton(onClick = onClear, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Text("Clear previous test result")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = minutes >= 1 && watts >= 1, onClick = { onSave(minutes.toInt(), watts.toInt()) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
