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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.powerbackup.app.R
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.domain.Costs
import com.powerbackup.app.domain.Units
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.data.SystemKind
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

private val PanelEdge = Color(0xFF6E95D1)

@Composable
fun SolarScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val load by vm.loadSummary.collectAsState()
    var goalIdx by rememberSaveable { mutableStateOf(2) }
    var systemType by rememberSaveable { mutableStateOf(0) }

    val recharge = PowerCalc.usableWh(s) / 0.85
    val goals = buildList {
        if (recharge > 0) add(Goal(stringResource(R.string.solar_goal_recharge), stringResource(R.string.solar_goal_recharge_sub), recharge))
        add(Goal(stringResource(R.string.solar_goal_day), stringResource(R.string.solar_goal_day_sub), recharge + load.dailyWh * 0.4))
        add(Goal(stringResource(R.string.solar_goal_all), stringResource(R.string.solar_goal_all_sub, load.totalCount), load.dailyWh.coerceAtLeast(recharge)))
    }
    val goal = goals[goalIdx.coerceIn(0, goals.lastIndex)]
    val panelOptions = listOf(400, 450, 550, 585, 610)
    val r = PowerCalc.solar(goal.wh, s.peakSunHours, s.panelWatts)
    val bankV = PowerCalc.systemVoltage(s)

    AppScreen(title = stringResource(R.string.solar_title), subtitle = stringResource(R.string.solar_sub)) {
        AppCard {
            Text(stringResource(R.string.solar_sunshine), style = MaterialTheme.typography.titleSmall)
            val cities = s.region.cities
            if (cities.isNotEmpty()) {
                Pills(cities.map { "${it.name} ${Fmt.num(it.sunHours)}" }, cities.indexOfFirst { it.sunHours == s.peakSunHours }) { i ->
                    vm.updateSettings { it.copy(peakSunHours = cities[i].sunHours) }
                }
            } else {
                val presets = listOf(3.0, 4.0, 5.0, 6.0)
                Pills(presets.map { Fmt.num(it) + " h" }, presets.indexOf(s.peakSunHours)) { i -> vm.updateSettings { it.copy(peakSunHours = presets[i]) } }
            }
            NumberField(stringResource(R.string.solar_psh), s.peakSunHours, { v -> vm.updateSettings { it.copy(peakSunHours = v.coerceIn(1.0, 9.0)) } },
                Modifier.fillMaxWidth(), suffix = "h", decimals = true)
            BodyMuted(stringResource(R.string.solar_psh_hint))
        }

        SectionTitle(stringResource(R.string.solar_goal_title))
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

        SectionTitle(stringResource(R.string.solar_panel_size))
        Pills(panelOptions.map { "$it W" }, panelOptions.indexOf(s.panelWatts)) { i -> vm.updateSettings { it.copy(panelWatts = panelOptions[i]) } }
        Segmented(listOf(stringResource(R.string.solar_hybrid), stringResource(R.string.solar_off_grid), stringResource(R.string.solar_on_grid)), systemType, { systemType = it })

        HeroCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PanelArt(r.panels)
                Column {
                    Text("${r.panels} × ${s.panelWatts} W", style = NumberStyle.copy(fontSize = 28.sp), color = AppTheme.colors.heroAccent)
                    Text(stringResource(R.string.solar_array, Fmt.num(r.arrayWatts / 1000.0, 2), r.minArrayWatts), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted)
                }
            }
            Row {
                HeroStat(stringResource(R.string.solar_generation), "${Fmt.num(r.dailyGenKwh)} kWh", Modifier.weight(1f))
                HeroStat(stringResource(R.string.solar_roof), Units.area(r.roofAreaM2, s.units), Modifier.weight(1f))
            }
            if (s.systemKind == SystemKind.INVERTER || !s.hasInverter) {
                Row {
                    HeroStat(stringResource(R.string.solar_controller), "${r.mpptAmps} A MPPT", Modifier.weight(1f))
                    HeroStat(stringResource(R.string.solar_voltage), "${r.systemVoltage} V", Modifier.weight(1f))
                }
            }
            Text(
                when {
                    systemType == 2 -> stringResource(R.string.solar_note_on_grid)
                    s.hasInverter && s.systemKind == SystemKind.POWER_STATION -> stringResource(R.string.solar_note_station)
                    s.hasInverter && s.systemKind == SystemKind.HOME_BATTERY -> stringResource(R.string.solar_note_home)
                    s.hasInverter && s.systemKind == SystemKind.GENERATOR -> stringResource(R.string.solar_note_generator)
                    !s.hasInverter -> stringResource(R.string.solar_note_none, r.systemVoltage)
                    r.systemVoltage == bankV -> stringResource(R.string.solar_note_match, bankV)
                    else -> stringResource(R.string.solar_note_mismatch, bankV, r.systemVoltage)
                },
                style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted,
            )
        }

        AppCard {
            Text(stringResource(R.string.solar_savings), style = MaterialTheme.typography.titleSmall)
            KeyValue(stringResource(R.string.solar_units_offset), "${r.monthlyUnits} kWh")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(s.currency, { v -> vm.updateSettings { it.copy(currency = v.take(5)) } }, label = { Text(stringResource(R.string.field_currency)) },
                    singleLine = true, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium)
                NumberField(stringResource(R.string.field_tariff), Costs.averageTariff(s), { v -> vm.updateSettings { it.copy(tariff = v, touEnabled = false) } }, Modifier.weight(1.4f), suffix = "/kWh", decimals = true)
            }
            NumberField(stringResource(R.string.solar_system_cost), s.solarCost, { v -> vm.updateSettings { it.copy(solarCost = v) } }, Modifier.fillMaxWidth())
            val price = Costs.averageTariff(s)
            if (price > 0) {
                val yearly = r.monthlyUnits * price * 12
                KeyValue(stringResource(R.string.solar_saving_month), Fmt.money(s.currency, r.monthlyUnits * price))
                KeyValue(stringResource(R.string.solar_saving_year), Fmt.money(s.currency, yearly))
                Costs.solarPaybackYears(s.solarCost, yearly)?.let { KeyValue(stringResource(R.string.solar_payback), stringResource(R.string.solar_years, Fmt.num(it))) }
                    ?: BodyMuted(stringResource(R.string.solar_enter_cost))
            } else {
                BodyMuted(stringResource(R.string.solar_enter_tariff))
            }
        }

        NativeAdCard(large = true)
        AppCard {
            BodyMuted(stringResource(R.string.solar_tip))
            BodyMuted(stringResource(R.string.solar_losses))
        }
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
                    Box(Modifier.size(16.dp, 26.dp).clip(RoundedCornerShape(3.dp)).background(panel).border(1.dp, PanelEdge, RoundedCornerShape(3.dp)))
                }
            }
        }
        if (count > 6) Text("+${count - 6}", color = AppTheme.colors.onHeroMuted, style = MaterialTheme.typography.labelSmall)
    }
}
