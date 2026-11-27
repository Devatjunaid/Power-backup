package com.powerbackup.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.HeroCard
import com.powerbackup.app.ui.components.HeroStat
import com.powerbackup.app.ui.components.KeyValue
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.components.TipBanner
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.AppTheme
import com.powerbackup.app.ui.theme.NumberStyle

private data class Goal(val title: String, val sub: String, val wh: Double)

@Composable
fun SolarScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val load by vm.loadSummary.collectAsState()
    var goalIdx by rememberSaveable { mutableStateOf(2) }
    var systemType by rememberSaveable { mutableStateOf(0) }

    val recharge = PowerCalc.storedWh(s) * s.dodPercent / 100.0 / 0.85
    val goals = listOf(
        Goal("Recharge my batteries", "Free backup recharge after outages", recharge),
        Goal("Daytime loads + recharge", "Also cuts part of the daytime bill", recharge + load.dailyWh * 0.4),
        Goal("Cover my whole day", "All ${load.totalCount} appliances", load.dailyWh.coerceAtLeast(recharge)),
    )
    val goal = goals[goalIdx]
    val panelOptions = listOf(400, 450, 550, 585, 610)
    val r = PowerCalc.solar(goal.wh, s.peakSunHours, s.panelWatts)
    val bankV = PowerCalc.systemVoltage(s)

    AppScreen(title = "Solar size", subtitle = "Size panels for your loads") {
        AppCard {
            Text("Sunshine at your location", style = MaterialTheme.typography.titleSmall)
            val presets = listOf(3.5 to "Cloudy 3.5", 4.5 to "Moderate 4.5", 5.5 to "Sunny 5.5", 6.5 to "Desert 6.5")
            Pills(presets.map { it.second }, presets.indexOfFirst { it.first == s.peakSunHours }) { i ->
                vm.updateSettings { it.copy(peakSunHours = presets[i].first) }
            }
            NumberField("Peak sun hours / day", s.peakSunHours, { v -> vm.updateSettings { it.copy(peakSunHours = v.coerceIn(1.0, 9.0)) } },
                Modifier.fillMaxWidth(), suffix = "h", decimals = true)
            BodyMuted("Peak sun hours = full-strength sunlight per day, averaged over the year. Most of South Asia and the Middle East get 5–6.")
        }

        SectionTitle("What should solar do?")
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            goals.forEachIndexed { i, g ->
                val sel = i == goalIdx
                AppCard(
                    color = if (sel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = if (sel) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                    padding = 12.dp,
                    onClick = { goalIdx = i },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = sel, onClick = null)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(g.title, style = MaterialTheme.typography.titleSmall)
                            Text(g.sub, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("${Fmt.num(g.wh / 1000, 2)} kWh", style = NumberStyle.copy(fontSize = 13.sp))
                    }
                }
            }
        }

        SectionTitle("Panel size")
        Pills(panelOptions.map { "$it W" }, panelOptions.indexOf(s.panelWatts)) { i -> vm.updateSettings { it.copy(panelWatts = panelOptions[i]) } }
        Segmented(listOf("Hybrid", "Off-grid", "On-grid"), systemType, { systemType = it })

        HeroCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PanelArt(r.panels)
                Column {
                    Text("${r.panels} × ${s.panelWatts} W", style = NumberStyle.copy(fontSize = 28.sp), color = AppTheme.colors.heroAccent)
                    Text("${Fmt.num(r.arrayWatts / 1000.0, 2)} kWp array · needs ≥ ${r.minArrayWatts} W", style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted)
                }
            }
            Row {
                HeroStat("Generation / day", "${Fmt.num(r.dailyGenKwh)} kWh", Modifier.weight(1f))
                HeroStat("Roof area", "≈ ${Fmt.num(r.roofAreaM2)} m²", Modifier.weight(1f))
            }
            Row {
                HeroStat("Charge controller", "${r.mpptAmps} A MPPT", Modifier.weight(1f))
                HeroStat("System voltage", "${r.systemVoltage} V", Modifier.weight(1f))
            }
            Text(
                when {
                    systemType == 2 -> "On-grid systems have no battery: they cut your bill but switch off during outages for safety."
                    r.systemVoltage == bankV -> "Matches your ${bankV} V battery bank — a standalone MPPT controller or a hybrid inverter works."
                    else -> "Your battery bank is ${bankV} V. This array suits a ${r.systemVoltage} V hybrid inverter with built-in MPPT, or more batteries in series."
                },
                style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted,
            )
        }

        AppCard {
            Text("Savings", style = MaterialTheme.typography.titleSmall)
            KeyValue("Grid units offset / month", "${r.monthlyUnits} kWh")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(s.currency, { v -> vm.updateSettings { it.copy(currency = v.take(5)) } }, label = { Text("Currency") },
                    singleLine = true, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium)
                NumberField("Tariff / kWh", s.tariff, { v -> vm.updateSettings { it.copy(tariff = v) } }, Modifier.weight(1.4f), decimals = true)
            }
            if (s.tariff > 0) {
                KeyValue("Estimated saving / month", "${s.currency} ${Fmt.int(r.monthlyUnits * s.tariff)}")
                KeyValue("Estimated saving / year", "${s.currency} ${Fmt.int(r.monthlyUnits * s.tariff * 12)}")
            } else {
                BodyMuted("Enter your electricity tariff to see savings.")
            }
        }

        NativeAdCard(large = true)
        TipBanner("Face panels toward the equator, tilted roughly at your latitude. Avoid shade from 9 AM to 3 PM — shade on one panel cuts the whole string.")
        Banner("Estimates use 25% system losses (heat, dust, wiring). Ask your installer for a site survey before buying.", Tone.Info, Icons.Outlined.WbSunny)
    }
}

@Composable
private fun PanelArt(count: Int) {
    val shown = count.coerceAtMost(6)
    val panel = AppTheme.colors.panel
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        listOf(0, 3).forEach { start ->
            if (start < shown) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (i in start until minOf(start + 3, shown)) {
                    Box(Modifier.size(16.dp, 26.dp).clip(RoundedCornerShape(3.dp)).background(panel).border(1.dp, Color(0xFF6E95D1), RoundedCornerShape(3.dp)))
                }
            }
        }
        if (count > 6) Text("+${count - 6}", color = AppTheme.colors.onHeroMuted, style = MaterialTheme.typography.labelSmall)
    }
}
