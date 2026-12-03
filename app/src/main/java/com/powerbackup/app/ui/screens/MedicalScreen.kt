package com.powerbackup.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.R
import com.powerbackup.app.data.SystemKind
import com.powerbackup.app.domain.Describe
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.domain.Presets
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.CardTitle
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.HeroCard
import com.powerbackup.app.ui.components.HeroStat
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.AppTheme
import com.powerbackup.app.ui.theme.NumberStyle

/**
 * Backup plan for medical devices. Uses only the selected devices (not the whole house), applies a
 * safety margin and tells the user what they need to keep the devices running for the chosen time.
 */
@Composable
fun MedicalScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val selected = remember { mutableStateMapOf<String, Int>() }
    val hourOptions = listOf(8.0, 12.0, 24.0, 48.0, 72.0)
    var hoursIdx by rememberSaveable { mutableStateOf(2) }
    var added by remember { mutableStateOf(false) }
    val hours = hourOptions[hoursIdx]
    val margin = s.medicalMarginPercent

    val watts = selected.values.sum()
    // Devices with a duty cycle (fridge, concentrator) average less than their rating, but plan on the full rating.
    val runtime = if (s.hasInverter) PowerCalc.backupHours(s, watts) * (1 - margin / 100.0) else 0.0
    val covered = watts > 0 && runtime >= hours
    val needWh = PowerCalc.storageToCover(s.copy(systemKind = SystemKind.POWER_STATION), watts, hours) * (1 + margin / 100.0)

    AppScreen(title = stringResource(R.string.medical_title), subtitle = stringResource(R.string.medical_sub), onBack = { nav.back() }) {
        Banner(stringResource(R.string.medical_disclaimer), Tone.Warn)

        SectionTitle(stringResource(R.string.medical_devices))
        BodyMuted(stringResource(R.string.medical_devices_hint))
        Card(
            modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Presets.medical.forEachIndexed { i, p ->
                if (i > 0) Hairline(Modifier.padding(horizontal = 16.dp))
                val on = p.id in selected
                ListItem(
                    leadingContent = { Checkbox(checked = on, onCheckedChange = null) },
                    headlineContent = { Text(stringResource(p.name)) },
                    supportingContent = { Text(stringResource(R.string.medical_typical, p.watts)) },
                    trailingContent = {
                        if (on) {
                            NumberField(
                                stringResource(R.string.field_watts), (selected[p.id] ?: p.watts).toDouble(),
                                { v -> selected[p.id] = v.toInt().coerceIn(1, 2000); added = false }, Modifier.width(104.dp), suffix = "W",
                            )
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.toggleable(value = on, role = Role.Checkbox) { checked ->
                        if (checked) selected[p.id] = p.watts else selected.remove(p.id)
                        added = false
                    },
                )
            }
        }

        AppCard {
            CardTitle(stringResource(R.string.medical_how_long))
            Pills(hourOptions.map { "${it.toInt()} h" }, hoursIdx) { hoursIdx = it }
            CardTitle(stringResource(R.string.medical_margin))
            val margins = listOf(10, 20, 30)
            Pills(margins.map { "$it%" }, margins.indexOf(margin)) { i -> vm.updateSettings { it.copy(medicalMarginPercent = margins[i]) } }
            BodyMuted(stringResource(R.string.medical_margin_hint))
        }

        if (watts > 0) {
            HeroCard {
                Text(stringResource(R.string.medical_total, watts), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.onHeroMuted)
                if (s.hasInverter) {
                    Text(
                        if (runtime > 0) Fmt.hours(runtime) else stringResource(R.string.runtime_overloaded),
                        style = NumberStyle.copy(fontSize = 40.sp), color = if (covered) AppTheme.colors.heroAccent else AppTheme.colors.chartHighlight,
                    )
                    Text(stringResource(R.string.medical_on_your_system, margin), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted)
                }
                Row {
                    HeroStat(stringResource(R.string.medical_energy, hours.toInt()), Fmt.energy(needWh), Modifier.weight(1f))
                    if (s.systemKind == SystemKind.GENERATOR && s.hasInverter) {
                        HeroStat(stringResource(R.string.medical_fuel), Describe.fuel(PowerCalc.fuelLph(s, watts) * hours, s.units), Modifier.weight(1f))
                    } else {
                        HeroStat(stringResource(R.string.medical_station_min), Fmt.energy(needWh), Modifier.weight(1f))
                    }
                }
            }
            Banner(
                when {
                    !s.hasInverter -> stringResource(R.string.medical_no_system, Fmt.energy(needWh))
                    covered -> stringResource(R.string.medical_covered, hours.toInt())
                    else -> stringResource(R.string.medical_short, hours.toInt(), Fmt.energy(needWh))
                },
                if (covered) Tone.Good else Tone.Bad,
            )
            SecondaryButton(
                stringResource(if (added) R.string.medical_added else R.string.medical_add),
                {
                    vm.addPresets(selected.map { (id, w) -> Presets.byId(id) to w })
                    added = true
                },
                Modifier.fillMaxWidth(), icon = if (added) Icons.Outlined.Check else Icons.Outlined.Add,
            )
        }

        AppCard {
            CardTitle(stringResource(R.string.medical_tips_title))
            listOf(
                R.string.medical_tip_test, R.string.medical_tip_dc, R.string.medical_tip_humidifier, R.string.medical_tip_oxygen,
                R.string.medical_tip_insulin, R.string.medical_tip_register, R.string.medical_tip_plan,
            ).forEach { tip ->
                Column(Modifier.padding(vertical = 2.dp)) { Text("• " + stringResource(tip), style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}
