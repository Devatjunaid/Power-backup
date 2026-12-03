@file:OptIn(ExperimentalMaterial3Api::class)

package com.powerbackup.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.powerbackup.app.R
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.BatteryType
import com.powerbackup.app.data.FuelType
import com.powerbackup.app.data.SystemKind
import com.powerbackup.app.domain.Region
import com.powerbackup.app.domain.UnitSystem
import com.powerbackup.app.domain.Units
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.CardTitle
import com.powerbackup.app.ui.components.FieldLabel
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.PrimaryButton
import com.powerbackup.app.ui.components.Segmented

private const val MONTH_MS = 30.44 * 24 * 3600 * 1000

/** Index 0..3 = SystemKind, 4 = no backup yet. */
private const val NONE = 4

@Composable
fun SetupScreen(vm: MainViewModel, onboarding: Boolean, onDone: () -> Unit, onBack: (() -> Unit)?) {
    val saved = vm.settings.collectAsState().value ?: return
    var region by remember { mutableStateOf(saved.region) }
    var units by remember { mutableStateOf(saved.units) }
    var kindIdx by remember { mutableStateOf(if (saved.hasInverter) saved.systemKind.ordinal else NONE) }
    // Edits to the system are collected in one copy of the settings and written on save.
    var draft by remember { mutableStateOf(saved) }
    var ageMonths by remember {
        mutableStateOf(if (saved.installedMillis > 0) ((System.currentTimeMillis() - saved.installedMillis) / MONTH_MS).toInt().toDouble() else 0.0)
    }
    fun edit(t: (AppSettings) -> AppSettings) { draft = t(draft) }

    AppScreen(
        title = stringResource(if (onboarding) R.string.setup_welcome else R.string.my_system),
        subtitle = if (onboarding) stringResource(R.string.setup_welcome_sub) else null,
        onBack = onBack,
    ) {
        AppCard {
            CardTitle(stringResource(R.string.setup_where))
            RegionPicker(region) { r -> region = r; units = r.units }
            FieldLabel(stringResource(R.string.setup_units))
            Segmented(listOf(stringResource(R.string.units_metric), stringResource(R.string.units_us)), units.ordinal, { units = UnitSystem.entries[it] })
        }

        AppCard {
            CardTitle(stringResource(R.string.setup_what_backup))
            Pills(SystemKind.entries.map { stringResource(it.label) } + stringResource(R.string.setup_none_yet), kindIdx) { kindIdx = it }
            if (kindIdx == NONE) BodyMuted(stringResource(R.string.setup_none_hint))
        }

        AnimatedContent(kindIdx, label = "kindFields") { k ->
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (k) {
                    SystemKind.INVERTER.ordinal -> InverterFields(draft, ::edit, ageMonths) { ageMonths = it }
                    SystemKind.POWER_STATION.ordinal, SystemKind.HOME_BATTERY.ordinal -> StorageFields(draft, k == SystemKind.HOME_BATTERY.ordinal, ::edit)
                    SystemKind.GENERATOR.ordinal -> GeneratorFields(draft, units, ::edit)
                    else -> Unit
                }
            }
        }

        PrimaryButton(
            text = stringResource(if (onboarding) R.string.continue_ else R.string.save),
            icon = if (onboarding) Icons.AutoMirrored.Filled.ArrowForward else Icons.Outlined.Check,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val d = draft
                val regionChanged = region != saved.region || !saved.regionChosen
                if (regionChanged) vm.applyRegion(region, units, replaceStarter = onboarding)
                vm.updateSettings {
                    it.copy(
                        units = units,
                        hasInverter = kindIdx != NONE,
                        systemKind = if (kindIdx == NONE) it.systemKind else SystemKind.entries[kindIdx],
                        inverterVa = d.inverterVa.coerceIn(100, 20000),
                        pureSine = d.pureSine,
                        batteryType = d.batteryType,
                        dodPercent = if (d.batteryType != it.batteryType) d.batteryType.defaultDod else it.dodPercent,
                        batteryAh = d.batteryAh.coerceIn(7, 2000),
                        batteryVoltage = d.batteryVoltage,
                        batteryCount = d.batteryCount.coerceIn(1, 16),
                        chargerAmps = d.chargerAmps.coerceIn(1, 200),
                        installedMillis = System.currentTimeMillis() - (ageMonths * MONTH_MS).toLong(),
                        storageWh = d.storageWh.coerceIn(100, 200_000),
                        outputW = d.outputW.coerceIn(100, 50_000),
                        surgeW = d.surgeW.coerceIn(100, 100_000),
                        acChargeW = d.acChargeW.coerceIn(50, 20_000),
                        genRatedW = d.genRatedW.coerceIn(500, 50_000),
                        genSurgeW = d.genSurgeW.coerceIn(500, 60_000),
                        genFuel = d.genFuel,
                        genTankLiters = d.genTankLiters.coerceIn(1.0, 2000.0),
                        genFullLoadLph = d.genFullLoadLph.coerceIn(0.0, 100.0),
                    )
                }
                onDone()
            },
        )
    }
}

@Composable
private fun RegionPicker(selected: Region, onSelect: (Region) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val res = LocalResources.current
    val sorted = remember(res) { Region.entries.filter { it != Region.OTHER }.sortedBy { res.getString(it.label) } + Region.OTHER }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        OutlinedTextField(
            value = stringResource(selected.label),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.setup_country)) },
            supportingText = { Text(stringResource(R.string.setup_country_hint, selected.volts, selected.currency.ifBlank { "–" })) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            sorted.forEach { r ->
                DropdownMenuItem(text = { Text(stringResource(r.label)) }, onClick = { onSelect(r); open = false })
            }
        }
    }
}

@Composable
private fun InverterFields(d: AppSettings, edit: ((AppSettings) -> AppSettings) -> Unit, ageMonths: Double, onAge: (Double) -> Unit) {
    AppCard {
        CardTitle(stringResource(R.string.setup_inverter))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(stringResource(R.string.field_rating), d.inverterVa.toDouble(), { v -> edit { it.copy(inverterVa = v.toInt()) } }, Modifier.weight(1f), suffix = "VA")
            NumberField(stringResource(R.string.field_charger), d.chargerAmps.toDouble(), { v -> edit { it.copy(chargerAmps = v.toInt()) } }, Modifier.weight(1f), suffix = "A")
        }
        FieldLabel(stringResource(R.string.setup_waveform))
        Segmented(listOf(stringResource(R.string.pure_sine), stringResource(R.string.modified_sine)), if (d.pureSine) 0 else 1, { i -> edit { it.copy(pureSine = i == 0) } })
    }
    AppCard {
        CardTitle(stringResource(R.string.setup_battery))
        Pills(BatteryType.entries.map { stringResource(it.label) }, d.batteryType.ordinal) { i -> edit { it.copy(batteryType = BatteryType.entries[i]) } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField(stringResource(R.string.field_capacity), d.batteryAh.toDouble(), { v -> edit { it.copy(batteryAh = v.toInt()) } }, Modifier.weight(1f), suffix = "Ah")
            NumberField(stringResource(R.string.field_batteries), d.batteryCount.toDouble(), { v -> edit { it.copy(batteryCount = v.toInt()) } }, Modifier.weight(1f), suffix = "×")
        }
        FieldLabel(stringResource(R.string.setup_battery_voltage))
        val voltOptions = listOf(12, 24, 48)
        Segmented(voltOptions.map { "$it V" }, voltOptions.indexOf(d.batteryVoltage).coerceAtLeast(0), { i -> edit { it.copy(batteryVoltage = voltOptions[i]) } })
        NumberField(stringResource(R.string.field_battery_age), ageMonths, onAge, Modifier.fillMaxWidth(), suffix = stringResource(R.string.unit_months))
        BodyMuted(stringResource(R.string.setup_inverter_hint))
    }
}

@Composable
private fun StorageFields(d: AppSettings, home: Boolean, edit: ((AppSettings) -> AppSettings) -> Unit) {
    AppCard {
        CardTitle(stringResource(if (home) R.string.kind_home_battery else R.string.kind_power_station))
        if (home) {
            NumberField(stringResource(R.string.field_usable_capacity), d.storageWh / 1000.0, { v -> edit { it.copy(storageWh = (v * 1000).toInt()) } }, Modifier.fillMaxWidth(), suffix = "kWh", decimals = true)
        } else {
            NumberField(stringResource(R.string.field_capacity), d.storageWh.toDouble(), { v -> edit { it.copy(storageWh = v.toInt()) } }, Modifier.fillMaxWidth(), suffix = "Wh")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField(stringResource(R.string.field_output), d.outputW.toDouble(), { v -> edit { it.copy(outputW = v.toInt()) } }, Modifier.weight(1f), suffix = "W")
            NumberField(stringResource(R.string.field_surge), d.surgeW.toDouble(), { v -> edit { it.copy(surgeW = v.toInt()) } }, Modifier.weight(1f), suffix = "W")
        }
        NumberField(stringResource(R.string.field_ac_charge), d.acChargeW.toDouble(), { v -> edit { it.copy(acChargeW = v.toInt()) } }, Modifier.fillMaxWidth(), suffix = "W")
        BodyMuted(stringResource(if (home) R.string.setup_home_battery_hint else R.string.setup_station_hint))
    }
}

@Composable
private fun GeneratorFields(d: AppSettings, units: UnitSystem, edit: ((AppSettings) -> AppSettings) -> Unit) {
    AppCard {
        CardTitle(stringResource(R.string.kind_generator))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField(stringResource(R.string.field_running_watts), d.genRatedW.toDouble(), { v -> edit { it.copy(genRatedW = v.toInt()) } }, Modifier.weight(1f), suffix = "W")
            NumberField(stringResource(R.string.field_starting_watts), d.genSurgeW.toDouble(), { v -> edit { it.copy(genSurgeW = v.toInt()) } }, Modifier.weight(1f), suffix = "W")
        }
        FieldLabel(stringResource(R.string.setup_fuel))
        Pills(FuelType.entries.map { stringResource(it.label) }, d.genFuel.ordinal) { i -> edit { it.copy(genFuel = FuelType.entries[i]) } }
        val unit = Units.fuelUnit(units)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField(stringResource(R.string.field_tank), Units.fuelVolume(d.genTankLiters, units), { v -> edit { it.copy(genTankLiters = Units.litersFrom(v, units)) } }, Modifier.weight(1f), suffix = unit, decimals = true)
            NumberField(stringResource(R.string.field_full_load_use), Units.fuelVolume(d.genFullLoadLph, units), { v -> edit { it.copy(genFullLoadLph = Units.litersFrom(v, units)) } }, Modifier.weight(1f), suffix = "$unit/h", decimals = true)
        }
        BodyMuted(stringResource(R.string.setup_generator_hint))
    }
}
