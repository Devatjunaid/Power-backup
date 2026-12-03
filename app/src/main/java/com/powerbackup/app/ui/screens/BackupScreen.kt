package com.powerbackup.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.R
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.BatteryType
import com.powerbackup.app.data.FuelType
import com.powerbackup.app.data.SystemKind
import com.powerbackup.app.domain.Describe
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.domain.Units
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.CardTitle
import com.powerbackup.app.ui.components.FieldLabel
import com.powerbackup.app.ui.components.HeroCard
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.StatTile
import com.powerbackup.app.ui.theme.AppTheme
import com.powerbackup.app.ui.theme.NumberStyle
import kotlin.math.abs
import kotlin.math.max

/** Runtime calculator for any backup type. Edits a local copy, saved as "my system" on request. */
@Composable
fun BackupScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val load by vm.loadSummary.collectAsState()
    var local by remember { mutableStateOf(s) }
    var loadW by remember { mutableStateOf(load.backupWatts.coerceIn(50, 5000).toFloat()) }
    var saved by remember { mutableStateOf(false) }
    val maxLoad = max(PowerCalc.outputCapacityW(local), 1000).toFloat()
    val generator = local.systemKind == SystemKind.GENERATOR

    fun edit(t: (AppSettings) -> AppSettings) { local = t(local); saved = false }

    AppScreen(title = stringResource(R.string.tab_calculate)) {
        CalcTabs(2, nav)

        AppCard {
            CardTitle(stringResource(R.string.size_system_type))
            Pills(SystemKind.entries.map { stringResource(it.label) }, local.systemKind.ordinal) { i -> edit { it.copy(systemKind = SystemKind.entries[i]) } }
            when (local.systemKind) {
                SystemKind.INVERTER -> InverterInputs(local, ::edit)
                SystemKind.POWER_STATION, SystemKind.HOME_BATTERY -> StorageInputs(local, ::edit)
                SystemKind.GENERATOR -> GeneratorInputs(local, ::edit)
            }
        }

        val w = loadW.toInt()
        val ideal = PowerCalc.backupHours(local, w)
        HeroCard {
            Row {
                Text(stringResource(R.string.runtime_load), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.onHeroMuted, modifier = Modifier.weight(1f))
                Text("$w W", style = NumberStyle.copy(fontSize = 16.sp))
            }
            Slider(
                value = loadW.coerceIn(50f, maxLoad), onValueChange = { loadW = it }, valueRange = 50f..maxLoad,
                colors = SliderDefaults.colors(
                    thumbColor = AppTheme.colors.heroAccent, activeTrackColor = AppTheme.colors.heroAccent,
                    inactiveTrackColor = AppTheme.colors.heroTrack,
                ),
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(if (generator) R.string.runtime_per_tank else R.string.runtime_backup_time), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted)
                    Text(if (generator && ideal == 0.0) stringResource(R.string.runtime_overloaded) else Fmt.hours(ideal), style = NumberStyle.copy(fontSize = 42.sp), color = AppTheme.colors.heroAccent)
                }
                if (local.systemKind == SystemKind.INVERTER) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(stringResource(R.string.runtime_realistic), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted)
                        Text(Fmt.hours(PowerCalc.realisticHours(local, w)), style = NumberStyle.copy(fontSize = 20.sp))
                    }
                }
                if (generator) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(stringResource(R.string.runtime_fuel_hour), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted)
                        Text(Describe.fuel(PowerCalc.fuelLph(local, w), local.units), style = NumberStyle.copy(fontSize = 20.sp))
                    }
                }
            }
            Text(
                stringResource(
                    when (local.systemKind) {
                        SystemKind.INVERTER -> R.string.runtime_note_inverter
                        SystemKind.POWER_STATION -> R.string.runtime_note_station
                        SystemKind.HOME_BATTERY -> R.string.runtime_note_home
                        SystemKind.GENERATOR -> R.string.runtime_note_generator
                    }
                ),
                style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted,
            )
        }

        AppCard {
            CardTitle(stringResource(R.string.runtime_by_load))
            val steps = listOf(100, 200, 300, 400, 500, 600, 800, 1000, 1500, 2000, 3000, 5000).filter { it <= maxLoad }
            val maxH = steps.maxOf { PowerCalc.backupHours(local, it) }.coerceAtLeast(0.01)
            val closest = steps.minByOrNull { abs(it - w) }
            steps.forEach { step ->
                val h = PowerCalc.backupHours(local, step)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$step W", style = NumberStyle.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(60.dp))
                    Meter(
                        (h / maxH).toFloat(), Modifier.weight(1f), track = MaterialTheme.colorScheme.surfaceContainerHighest,
                        fill = if (step == closest) AppTheme.colors.accent else MaterialTheme.colorScheme.primary, height = 12.dp,
                    )
                    Text(Fmt.hours(h), style = NumberStyle.copy(fontSize = 12.sp), textAlign = TextAlign.End, modifier = Modifier.width(64.dp))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (generator) {
                StatTile(Describe.fuel(local.genTankLiters, local.units), stringResource(R.string.runtime_tank_size), Modifier.weight(1f))
                StatTile(
                    if (local.fuelPrice > 0) Fmt.money(local.currency, PowerCalc.fuelLph(local, w) * local.fuelPrice) else "–",
                    stringResource(R.string.runtime_cost_hour), Modifier.weight(1f),
                )
            } else {
                val recharge = PowerCalc.rechargeHours(local)
                StatTile(
                    "~" + Fmt.hours(recharge ?: 0.0),
                    if (local.systemKind == SystemKind.INVERTER) stringResource(R.string.runtime_recharge_amps, local.chargerAmps) else stringResource(R.string.runtime_recharge_watts, local.acChargeW),
                    Modifier.weight(1f),
                )
                StatTile(Fmt.energy(PowerCalc.usableWh(local)), stringResource(R.string.runtime_usable), Modifier.weight(1f))
            }
        }

        SecondaryButton(stringResource(if (saved) R.string.saved else R.string.save_as_my_system), {
            val l = local
            vm.updateSettings {
                it.copy(
                    hasInverter = true, systemKind = l.systemKind,
                    batteryAh = l.batteryAh, batteryVoltage = l.batteryVoltage, batteryCount = l.batteryCount,
                    batteryType = l.batteryType, dodPercent = l.dodPercent, inverterEfficiency = l.inverterEfficiency,
                    storageWh = l.storageWh, outputW = l.outputW, surgeW = l.surgeW, acChargeW = l.acChargeW,
                    genRatedW = l.genRatedW, genSurgeW = l.genSurgeW, genFuel = l.genFuel, genTankLiters = l.genTankLiters,
                    genFullLoadLph = l.genFullLoadLph, fuelPrice = l.fuelPrice,
                )
            }
            saved = true
        }, Modifier.fillMaxWidth(), icon = if (saved) Icons.Outlined.Check else Icons.Outlined.Save)
    }
}

@Composable
private fun InverterInputs(local: AppSettings, edit: ((AppSettings) -> AppSettings) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(stringResource(R.string.field_battery), local.batteryAh.toDouble(), { v -> edit { it.copy(batteryAh = v.toInt().coerceAtLeast(1)) } }, Modifier.weight(1f), suffix = "Ah")
        NumberField(stringResource(R.string.field_volts), local.batteryVoltage.toDouble(), { v -> edit { it.copy(batteryVoltage = v.toInt().coerceAtLeast(1)) } }, Modifier.weight(1f), suffix = "V")
        NumberField(stringResource(R.string.field_count), local.batteryCount.toDouble(), { v -> edit { it.copy(batteryCount = v.toInt().coerceAtLeast(1)) } }, Modifier.weight(1f), suffix = "×")
    }
    Pills(BatteryType.entries.map { stringResource(it.label) }, local.batteryType.ordinal) { i ->
        val t = BatteryType.entries[i]
        edit { it.copy(batteryType = t, dodPercent = t.defaultDod) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(stringResource(R.string.field_usable_depth), local.dodPercent.toDouble(), { v -> edit { it.copy(dodPercent = v.toInt().coerceIn(10, 100)) } }, Modifier.weight(1f), suffix = "%")
        NumberField(stringResource(R.string.field_inverter_eff), local.inverterEfficiency.toDouble(), { v -> edit { it.copy(inverterEfficiency = v.toInt().coerceIn(50, 99)) } }, Modifier.weight(1f), suffix = "%")
    }
}

@Composable
private fun StorageInputs(local: AppSettings, edit: ((AppSettings) -> AppSettings) -> Unit) {
    val home = local.systemKind == SystemKind.HOME_BATTERY
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (home) {
            NumberField(stringResource(R.string.field_usable_capacity), local.storageWh / 1000.0, { v -> edit { it.copy(storageWh = (v * 1000).toInt().coerceAtLeast(100)) } }, Modifier.weight(1f), suffix = "kWh", decimals = true)
        } else {
            NumberField(stringResource(R.string.field_capacity), local.storageWh.toDouble(), { v -> edit { it.copy(storageWh = v.toInt().coerceAtLeast(50)) } }, Modifier.weight(1f), suffix = "Wh")
        }
        NumberField(stringResource(R.string.field_output), local.outputW.toDouble(), { v -> edit { it.copy(outputW = v.toInt().coerceAtLeast(50)) } }, Modifier.weight(1f), suffix = "W")
    }
    NumberField(stringResource(R.string.field_ac_charge), local.acChargeW.toDouble(), { v -> edit { it.copy(acChargeW = v.toInt().coerceAtLeast(50)) } }, Modifier.fillMaxWidth(), suffix = "W")
}

@Composable
private fun GeneratorInputs(local: AppSettings, edit: ((AppSettings) -> AppSettings) -> Unit) {
    val units = local.units
    val unit = Units.fuelUnit(units)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(stringResource(R.string.field_running_watts), local.genRatedW.toDouble(), { v -> edit { it.copy(genRatedW = v.toInt().coerceAtLeast(100)) } }, Modifier.weight(1f), suffix = "W")
        NumberField(stringResource(R.string.field_tank), Units.fuelVolume(local.genTankLiters, units), { v -> edit { it.copy(genTankLiters = Units.litersFrom(v, units).coerceAtLeast(0.5)) } }, Modifier.weight(1f), suffix = unit, decimals = true)
    }
    FieldLabel(stringResource(R.string.setup_fuel))
    Pills(FuelType.entries.map { stringResource(it.label) }, local.genFuel.ordinal) { i -> edit { it.copy(genFuel = FuelType.entries[i]) } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(stringResource(R.string.field_full_load_use), Units.fuelVolume(local.genFullLoadLph, units), { v -> edit { it.copy(genFullLoadLph = Units.litersFrom(v, units)) } }, Modifier.weight(1f), suffix = "$unit/h", decimals = true)
        NumberField(
            stringResource(R.string.field_fuel_price), Units.pricePerUnit(local.fuelPrice, units),
            { v -> edit { it.copy(fuelPrice = Units.pricePerLiter(v, units)) } }, Modifier.weight(1f), suffix = "/$unit", decimals = true,
        )
    }
    BodyMuted(stringResource(R.string.runtime_fuel_hint))
}
