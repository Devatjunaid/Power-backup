package com.powerbackup.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.data.BatteryType
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.PrimaryButton
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.theme.PB

private const val MONTH_MS = 30.44 * 24 * 3600 * 1000

@Composable
fun SetupScreen(vm: MainViewModel, onboarding: Boolean, onDone: () -> Unit, onBack: (() -> Unit)?) {
    val s = vm.settings.collectAsState().value ?: return
    var hasInverter by remember { mutableStateOf(s.hasInverter) }
    var va by remember { mutableStateOf(s.inverterVa.toDouble()) }
    var pureSine by remember { mutableStateOf(s.pureSine) }
    var type by remember { mutableStateOf(s.batteryType) }
    var ah by remember { mutableStateOf(s.batteryAh.toDouble()) }
    var volts by remember { mutableStateOf(s.batteryVoltage) }
    var count by remember { mutableStateOf(s.batteryCount.toDouble()) }
    var ageMonths by remember {
        mutableStateOf(if (s.installedMillis > 0) ((System.currentTimeMillis() - s.installedMillis) / MONTH_MS).toInt().toDouble() else 0.0)
    }
    var charger by remember { mutableStateOf(s.chargerAmps.toDouble()) }

    ScreenColumn {
        ScreenHeader(
            title = "Your backup setup",
            subtitle = if (onboarding) "Welcome — step 1 of 1" else "My system",
            onBack = onBack,
        )
        AppCard {
            Text("Do you have an inverter or UPS?", style = MaterialTheme.typography.titleMedium, color = PB.Ink)
            Segmented(listOf("Yes, I have one", "Not yet"), if (hasInverter) 0 else 1, { hasInverter = it == 0 })
            Text(
                "We use this to estimate backup time and check every outage against it. Planning a new system? Choose “Not yet” and the calculators will size one for you.",
                style = MaterialTheme.typography.bodySmall, color = PB.Muted,
            )
        }

        if (hasInverter) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField("Inverter rating", va, { va = it }, Modifier.weight(1f), suffix = "VA")
                NumberField("Charger current", charger, { charger = it }, Modifier.weight(1f), suffix = "A")
            }
            Text("Waveform", style = MaterialTheme.typography.titleSmall)
            Segmented(listOf("Pure sine", "Modified sine"), if (pureSine) 0 else 1, { pureSine = it == 0 })

            Text("Battery type", style = MaterialTheme.typography.titleSmall)
            Pills(BatteryType.entries.map { it.label }, type.ordinal) { type = BatteryType.entries[it] }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField("Capacity", ah, { ah = it }, Modifier.weight(1f), suffix = "Ah")
                NumberField("Batteries", count, { count = it }, Modifier.weight(1f), suffix = "×")
            }
            Text("Voltage of each battery", style = MaterialTheme.typography.titleSmall)
            val voltOptions = listOf(12, 24, 48)
            Pills(voltOptions.map { "$it V" }, voltOptions.indexOf(volts).coerceAtLeast(0)) { volts = voltOptions[it] }
            NumberField("Battery age", ageMonths, { ageMonths = it }, Modifier.fillMaxWidth(), suffix = "months")
            Banner("Find these on the inverter’s side label and the sticker on top of the battery. Two 12 V batteries usually make a 24 V system.")
        }

        if (!onboarding) NativeAdCard()

        PrimaryButton(
            text = if (onboarding) "Continue" else "Save",
            icon = if (onboarding) Icons.AutoMirrored.Filled.ArrowForward else null,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                vm.updateSettings {
                    it.copy(
                        hasInverter = hasInverter,
                        inverterVa = va.toInt().coerceIn(100, 20000),
                        pureSine = pureSine,
                        batteryType = type,
                        dodPercent = if (type != it.batteryType) type.defaultDod else it.dodPercent,
                        batteryAh = ah.toInt().coerceIn(7, 2000),
                        batteryVoltage = volts,
                        batteryCount = count.toInt().coerceIn(1, 16),
                        chargerAmps = charger.toInt().coerceIn(1, 200),
                        installedMillis = System.currentTimeMillis() - (ageMonths * MONTH_MS).toLong(),
                    )
                }
                onDone()
            },
        )
    }
}
