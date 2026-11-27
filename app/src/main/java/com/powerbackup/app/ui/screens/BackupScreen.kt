package com.powerbackup.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.data.BatteryType
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NavyCard
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.StatTile
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.theme.PB
import kotlin.math.abs
import kotlin.math.max

@Composable
fun BackupScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val load by vm.loadSummary.collectAsState()
    var local by remember { mutableStateOf(s) }
    var loadW by remember { mutableStateOf(load.backupWatts.coerceIn(50, 5000).toFloat()) }
    var saved by remember { mutableStateOf(false) }
    val maxLoad = max(PowerCalc.inverterWattCapacity(local), 1000).toFloat()

    fun edit(t: (com.powerbackup.app.data.AppSettings) -> com.powerbackup.app.data.AppSettings) { local = t(local); saved = false }

    ScreenColumn {
        ScreenHeader("Calculate")
        CalcTabs(2, nav)

        AppCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Battery", local.batteryAh.toDouble(), { v -> edit { it.copy(batteryAh = v.toInt().coerceAtLeast(1)) } }, Modifier.weight(1f), suffix = "Ah")
                NumberField("Volts", local.batteryVoltage.toDouble(), { v -> edit { it.copy(batteryVoltage = v.toInt().coerceAtLeast(1)) } }, Modifier.weight(1f), suffix = "V")
                NumberField("Count", local.batteryCount.toDouble(), { v -> edit { it.copy(batteryCount = v.toInt().coerceAtLeast(1)) } }, Modifier.weight(1f), suffix = "×")
            }
            Pills(BatteryType.entries.map { it.label }, local.batteryType.ordinal) { i ->
                val t = BatteryType.entries[i]
                edit { it.copy(batteryType = t, dodPercent = t.defaultDod) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Usable depth", local.dodPercent.toDouble(), { v -> edit { it.copy(dodPercent = v.toInt().coerceIn(10, 100)) } }, Modifier.weight(1f), suffix = "%")
                NumberField("Inverter eff.", local.inverterEfficiency.toDouble(), { v -> edit { it.copy(inverterEfficiency = v.toInt().coerceIn(50, 99)) } }, Modifier.weight(1f), suffix = "%")
            }
        }

        val w = loadW.toInt()
        NavyCard {
            Row {
                Text("Load on inverter", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted, modifier = Modifier.weight(1f))
                Text("$w W", style = NumberStyle.copy(fontSize = 15.sp), color = Color.White)
            }
            Slider(
                value = loadW.coerceIn(50f, maxLoad), onValueChange = { loadW = it }, valueRange = 50f..maxLoad,
                colors = SliderDefaults.colors(thumbColor = PB.Amber, activeTrackColor = PB.Amber, inactiveTrackColor = PB.NavyLine),
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("Backup time", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted)
                    Text(Fmt.hours(PowerCalc.backupHours(local, w)), fontSize = 42.sp, fontWeight = FontWeight.Bold, color = PB.Amber)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Realistic at this draw", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted)
                    Text(Fmt.hours(PowerCalc.realisticHours(local, w)), style = NumberStyle.copy(fontSize = 18.sp), color = Color.White)
                }
            }
            Text(
                "Batteries give less than their rated Ah when drained fast (Peukert effect), lead-acid most of all. Plan around the lower number.",
                fontSize = 12.sp, color = PB.OnNavyMuted,
            )
        }

        AppCard {
            Text("Backup at different loads", style = MaterialTheme.typography.titleSmall)
            val steps = listOf(100, 200, 300, 400, 500, 600, 800, 1000, 1500, 2000).filter { it <= maxLoad }
            val maxH = PowerCalc.backupHours(local, steps.first())
            val closest = steps.minByOrNull { abs(it - w) }
            steps.forEach { step ->
                val h = PowerCalc.backupHours(local, step)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$step W", style = NumberStyle.copy(fontSize = 12.sp), color = PB.Muted, modifier = Modifier.width(60.dp))
                    Meter(
                        (h / maxH).toFloat(), Modifier.weight(1f), track = PB.LineSoft,
                        fill = if (step == closest) PB.Amber else PB.Navy, height = 14.dp,
                    )
                    Text(Fmt.hours(h), style = NumberStyle.copy(fontSize = 12.sp), textAlign = TextAlign.End, modifier = Modifier.width(64.dp))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("~" + Fmt.hours(PowerCalc.rechargeHours(local)), "full recharge at ${local.chargerAmps} A", Modifier.weight(1f))
            StatTile("${Fmt.int(PowerCalc.usableWh(local))} Wh", "usable energy", Modifier.weight(1f))
        }

        NativeAdCard()

        SecondaryButton(if (saved) "Saved as my system ✓" else "Save as my system", {
            val l = local
            vm.updateSettings {
                it.copy(
                    batteryAh = l.batteryAh, batteryVoltage = l.batteryVoltage, batteryCount = l.batteryCount,
                    batteryType = l.batteryType, dodPercent = l.dodPercent, inverterEfficiency = l.inverterEfficiency,
                )
            }
            saved = true
        }, Modifier.fillMaxWidth(), icon = Icons.Outlined.Save)
    }
}
