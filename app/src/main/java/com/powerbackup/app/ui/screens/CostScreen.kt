package com.powerbackup.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.R
import com.powerbackup.app.domain.Costs
import com.powerbackup.app.domain.Describe
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.OutageAnalytics
import com.powerbackup.app.domain.Units
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.CardTitle
import com.powerbackup.app.ui.components.KeyValue
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.ToggleRow
import com.powerbackup.app.ui.theme.AppTheme
import com.powerbackup.app.ui.theme.NumberStyle
import java.time.LocalDate
import kotlin.math.roundToInt

/** Electricity bill per appliance, the running cost of each backup option, and peak-hour savings. */
@Composable
fun CostScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val appliances by vm.appliances.collectAsState()
    val load by vm.loadSummary.collectAsState()
    val outages by vm.outages.collectAsState()

    // Default outage hours: what the log shows for the last 30 days, or 20 h when the log is empty.
    val today = LocalDate.now()
    val logged = OutageAnalytics.stats(outages, 0.0, today.minusDays(29), today).totalMs / 3_600_000.0
    var outageHours by rememberSaveable { mutableDoubleStateOf(if (logged >= 1) logged else 20.0) }
    val unit = Units.fuelUnit(s.units)

    AppScreen(title = stringResource(R.string.tab_calculate)) {
        CalcTabs(3, nav)

        AppCard {
            CardTitle(stringResource(R.string.costs_price))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    s.currency, { v -> vm.updateSettings { it.copy(currency = v.take(5)) } }, label = { Text(stringResource(R.string.field_currency)) },
                    singleLine = true, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium,
                )
                if (!s.touEnabled) {
                    NumberField(stringResource(R.string.field_tariff), s.tariff, { v -> vm.updateSettings { it.copy(tariff = v) } }, Modifier.weight(1.4f), suffix = "/kWh", decimals = true)
                }
            }
            ToggleRow(stringResource(R.string.costs_tou), stringResource(R.string.costs_tou_sub), s.touEnabled) { on -> vm.updateSettings { it.copy(touEnabled = on) } }
            if (s.touEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(stringResource(R.string.field_peak_rate), s.peakTariff, { v -> vm.updateSettings { it.copy(peakTariff = v) } }, Modifier.weight(1f), suffix = "/kWh", decimals = true)
                    NumberField(stringResource(R.string.field_off_peak_rate), s.offPeakTariff, { v -> vm.updateSettings { it.copy(offPeakTariff = v) } }, Modifier.weight(1f), suffix = "/kWh", decimals = true)
                }
                PercentSlider(stringResource(R.string.costs_peak_share), s.peakSharePercent, 0..100) { v -> vm.updateSettings { it.copy(peakSharePercent = v) } }
            }
        }

        AppCard {
            CardTitle(stringResource(R.string.costs_monthly_bill))
            if (!Costs.hasTariff(s)) {
                BodyMuted(stringResource(R.string.costs_enter_price))
            } else {
                val rows = Costs.perAppliance(s, appliances)
                val total = rows.sumOf { it.costPerMonth }
                val maxKwh = rows.maxOfOrNull { it.kwhPerMonth }?.coerceAtLeast(0.01) ?: 1.0
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(Fmt.money(s.currency, total), style = NumberStyle.copy(fontSize = 28.sp), modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.costs_kwh_month, Fmt.int(rows.sumOf { it.kwhPerMonth })), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                rows.forEach { r ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row {
                            Text(
                                if (r.appliance.quantity > 1) "${r.appliance.name} × ${r.appliance.quantity}" else r.appliance.name,
                                style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                            )
                            Text(Fmt.money(s.currency, r.costPerMonth), style = NumberStyle.copy(fontSize = 14.sp))
                        }
                        Meter((r.kwhPerMonth / maxKwh).toFloat(), track = MaterialTheme.colorScheme.surfaceContainerHighest, fill = MaterialTheme.colorScheme.primary, height = 6.dp)
                    }
                }
                BodyMuted(stringResource(R.string.costs_bill_note))
            }
        }

        AppCard {
            CardTitle(stringResource(R.string.costs_backup_title))
            BodyMuted(stringResource(R.string.costs_backup_sub, load.backupWatts))
            NumberField(stringResource(R.string.field_outage_hours), outageHours, { outageHours = it.coerceIn(0.0, 744.0) }, Modifier.fillMaxWidth(), suffix = "h", decimals = true)
            NumberField(
                stringResource(R.string.field_fuel_price), Units.pricePerUnit(s.fuelPrice, s.units),
                { v -> vm.updateSettings { it.copy(fuelPrice = Units.pricePerLiter(v, s.units)) } }, Modifier.fillMaxWidth(), suffix = "/$unit", decimals = true,
            )
            val c = Costs.backupCosts(s, load.backupWatts, outageHours)
            val maxCost = maxOf(c.generatorCost, c.gridChargeCost, 0.01)
            CostBar(stringResource(R.string.costs_generator), if (s.fuelPrice > 0) Fmt.money(s.currency, c.generatorCost) else "–", c.generatorCost / maxCost, AppTheme.colors.chartHighlight)
            BodyMuted(stringResource(R.string.costs_generator_fuel, Describe.fuel(c.generatorLiters, s.units)))
            CostBar(stringResource(R.string.costs_battery_grid), if (Costs.hasTariff(s)) Fmt.money(s.currency, c.gridChargeCost) else "–", c.gridChargeCost / maxCost, MaterialTheme.colorScheme.primary)
            CostBar(stringResource(R.string.costs_battery_solar), Fmt.money(s.currency, 0.0), 0.0, AppTheme.colors.good)
            if (s.fuelPrice <= 0 || !Costs.hasTariff(s)) BodyMuted(stringResource(R.string.costs_need_prices))

            Text(stringResource(R.string.costs_upfront), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(stringResource(R.string.field_battery_price), s.batterySystemCost, { v -> vm.updateSettings { it.copy(batterySystemCost = v) } }, Modifier.weight(1f))
                NumberField(stringResource(R.string.field_generator_price), s.generatorCost, { v -> vm.updateSettings { it.copy(generatorCost = v) } }, Modifier.weight(1f))
            }
            when {
                c.breakEvenMonths != null -> KeyValue(stringResource(R.string.costs_break_even), stringResource(R.string.costs_months, Fmt.num(c.breakEvenMonths)))
                s.batterySystemCost > 0 && s.generatorCost > 0 -> BodyMuted(stringResource(R.string.costs_no_break_even))
            }
        }

        val shift = Costs.shiftSaving(s, load.dailyWh)
        if (s.touEnabled && s.systemKind.usesBattery && s.hasInverter) {
            AppCard {
                CardTitle(stringResource(R.string.costs_shift_title))
                BodyMuted(stringResource(R.string.costs_shift_sub))
                PercentSlider(stringResource(R.string.costs_reserve), s.reservePercent, 0..90) { v -> vm.updateSettings { it.copy(reservePercent = v) } }
                if (shift != null) {
                    KeyValue(stringResource(R.string.costs_shift_kwh), "${Fmt.num(shift.kwhPerDay)} kWh")
                    KeyValue(stringResource(R.string.costs_shift_saving), Fmt.money(s.currency, shift.savingPerMonth))
                } else {
                    BodyMuted(stringResource(R.string.costs_shift_need_rates))
                }
            }
        }
    }
}

@Composable
private fun CostBar(label: String, value: String, fraction: Double, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(128.dp), maxLines = 2)
        Meter(fraction.toFloat(), Modifier.weight(1f), track = MaterialTheme.colorScheme.surfaceContainerHighest, fill = color, height = 12.dp)
        Text(value, style = NumberStyle.copy(fontSize = 13.sp), textAlign = TextAlign.End, modifier = Modifier.width(84.dp))
    }
}

/** Slider that only saves when the drag ends, so settings aren't rewritten on every frame. */
@Composable
private fun PercentSlider(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    var local by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("${local.roundToInt()}%", style = NumberStyle.copy(fontSize = 14.sp))
        }
        Slider(
            value = local, onValueChange = { local = it }, onValueChangeFinished = { onChange(local.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(), steps = (range.last - range.first) / 5 - 1,
        )
    }
}
