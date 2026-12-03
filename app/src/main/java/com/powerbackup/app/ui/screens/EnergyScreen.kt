package com.powerbackup.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.data.Appliance
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.FieldShape
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.HeroStat
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NavyCard
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.components.surface
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.theme.PB
import kotlin.math.roundToInt

private const val DAYS_PER_MONTH = 30.0

/**
 * Energy & bill estimator: monthly units and cost of every appliance from the load list, which
 * appliances drive the bill, what cutting usage would save, and how much solar could offset.
 */
@Composable
fun EnergyScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val appliances by vm.appliances.collectAsState()
    val load by vm.loadSummary.collectAsState()
    var editing by remember { mutableStateOf<Appliance?>(null) }

    val monthlyKwh = load.dailyWh / 1000.0 * DAYS_PER_MONTH
    val bill = monthlyKwh * s.tariff
    val hasTariff = s.tariff > 0
    val ranked = appliances.filter { it.dailyWh > 0 }.sortedByDescending { it.dailyWh }
    val totalWh = load.dailyWh.coerceAtLeast(1.0)

    ScreenColumn {
        ScreenHeader("Energy & bill", subtitle = "Monthly units and cost by appliance", onBack = { nav.back() })

        NavyCard {
            Text("Estimated electricity use", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted)
            Row {
                HeroStat("Per month", "${Fmt.int(monthlyKwh)} units", Modifier.weight(1f), big = true, valueColor = PB.Amber)
                HeroStat("Bill / month", if (hasTariff) "${s.currency} ${Fmt.int(bill)}" else "—", Modifier.weight(1f), big = true)
            }
            Row {
                HeroStat("Per day", "${Fmt.num(load.dailyWh / 1000, 2)} kWh", Modifier.weight(1f))
                HeroStat("Per year", if (hasTariff) "${s.currency} ${Fmt.int(bill * 12)}" else "${Fmt.int(monthlyKwh * 12)} units", Modifier.weight(1f))
            }
            Text("1 unit = 1 kWh. Based on each appliance's watts × hours per day in your load list.", fontSize = 11.sp, color = PB.OnNavyMuted)
        }

        AppCard {
            Text("Your tariff", style = MaterialTheme.typography.titleSmall, color = PB.Ink)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                NumberField("Price per unit", s.tariff, { v -> vm.updateSettings { it.copy(tariff = v) } }, Modifier.weight(1.5f), decimals = true)
                var currency by remember(s.currency) { mutableStateOf(s.currency) }
                OutlinedTextField(
                    currency,
                    { v -> currency = v.take(4); vm.updateSettings { it.copy(currency = currency.trim().ifEmpty { "Rs" }) } },
                    label = { Text("Currency") }, singleLine = true, shape = FieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PB.Card, unfocusedContainerColor = PB.Card,
                        focusedBorderColor = PB.Navy, unfocusedBorderColor = PB.Line,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
            if (!hasTariff) Text("Enter the price per unit from your electricity bill to see costs.", fontSize = 12.sp, color = PB.Muted)
        }

        SectionTitle("Where your units go")
        if (ranked.isEmpty()) {
            AppCard { Text("Add appliances with their daily hours in the load builder to see your bill breakdown.", color = PB.Muted, fontSize = 13.sp) }
        } else {
            Column(Modifier.fillMaxWidth().surface()) {
                ranked.forEachIndexed { i, a ->
                    if (i > 0) Hairline()
                    val share = (a.dailyWh / totalWh).toFloat()
                    val kwhMonth = a.dailyWh / 1000.0 * DAYS_PER_MONTH
                    Column(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { editing = a }.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (a.quantity > 1) "${a.name} × ${a.quantity}" else a.name, style = MaterialTheme.typography.titleSmall, color = PB.Ink)
                                Text("${a.totalWatts} W · ${Fmt.num(a.hoursPerDay)} h/day · ${Fmt.num(kwhMonth)} units", fontSize = 12.sp, color = PB.Muted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(if (hasTariff) "${s.currency} ${Fmt.int(kwhMonth * s.tariff)}" else "${(share * 100).roundToInt()}%", style = NumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = PB.Ink)
                                if (hasTariff) Text("${(share * 100).roundToInt()}% of bill", fontSize = 11.sp, color = PB.Muted)
                            }
                        }
                        Meter(share, track = PB.Track, fill = if (i == 0) PB.ChartHot else PB.Chart, height = 6.dp)
                    }
                }
            }
            Text("Tap an appliance to try different daily hours.", fontSize = 12.sp, color = PB.Muted, modifier = Modifier.padding(start = 6.dp))
        }

        // ---- Savings tips ----
        val top = ranked.firstOrNull()
        if (top != null) {
            val saveKwh = top.totalWatts / 1000.0 * DAYS_PER_MONTH // one hour less per day
            val money = if (hasTariff) " ≈ ${s.currency} ${Fmt.int(saveKwh * s.tariff)}" else ""
            Banner(
                "${top.name} is your biggest user (${((top.dailyWh / totalWh) * 100).roundToInt()}%). Running it 1 hour less a day saves ${Fmt.num(saveKwh)} units a month$money.",
                Tone.Warn, Icons.Outlined.Savings,
            )
        }
        val ac = ranked.firstOrNull { it.name.contains("AC", ignoreCase = true) || it.name.contains("air con", ignoreCase = true) }
        if (ac != null) {
            Banner("Setting the AC 2 °C warmer typically cuts its use by 10–20%. Inverter ACs use far less than fixed-speed units.", Tone.Info, Icons.Outlined.Lightbulb)
        }
        if (load.dailyWh > 0) {
            val solar = PowerCalc.solar(load.dailyWh, s.peakSunHours, s.panelWatts)
            Banner(
                "${solar.panels} × ${s.panelWatts} W solar panels could cover about ${solar.monthlyUnits} units a month" +
                    (if (hasTariff) " (${s.currency} ${Fmt.int(solar.monthlyUnits * s.tariff)})" else "") + ". See the solar calculator.",
                Tone.Good, Icons.Outlined.WbSunny,
            ) { nav.go(Routes.SOLAR) }
        }

        NativeAdCard()
    }

    editing?.let { a ->
        var hours by remember(a) { mutableFloatStateOf(a.hoursPerDay.toFloat()) }
        val kwh = a.totalWatts * hours / 1000.0 * DAYS_PER_MONTH
        AlertDialog(
            onDismissRequest = { editing = null },
            containerColor = PB.Card,
            title = { Text(a.name, color = PB.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${Fmt.num(hours.toDouble())} hours per day", style = NumberStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold), color = PB.Ink)
                    Slider(
                        value = hours, onValueChange = { hours = (it * 2).roundToInt() / 2f }, valueRange = 0f..24f,
                        colors = SliderDefaults.colors(thumbColor = PB.Navy, activeTrackColor = PB.Navy, inactiveTrackColor = PB.Track),
                    )
                    Text(
                        "${Fmt.num(kwh)} units a month" + if (hasTariff) " · ${s.currency} ${Fmt.int(kwh * s.tariff)}" else "",
                        color = PB.Muted,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.updateAppliance(a.copy(hoursPerDay = hours.toDouble())); editing = null }) {
                    Text("Save", color = PB.Navy, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel", color = PB.Muted) } },
        )
    }
}
