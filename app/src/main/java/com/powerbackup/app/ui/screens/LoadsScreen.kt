@file:OptIn(ExperimentalLayoutApi::class)

package com.powerbackup.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PowerOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.powerbackup.app.R
import com.powerbackup.app.data.Appliance
import com.powerbackup.app.domain.Market
import com.powerbackup.app.domain.PresetCategory
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.domain.Presets
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.HeroCard
import com.powerbackup.app.ui.components.HeroStat
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pill
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.PrimaryButton
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.TonalButton
import com.powerbackup.app.ui.theme.AppTheme

@Composable
fun LoadsScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val appliances by vm.appliances.collectAsState()
    val load by vm.loadSummary.collectAsState()
    var editing by remember { mutableStateOf<Appliance?>(null) }
    var adding by remember { mutableStateOf(false) }
    val capacity = PowerCalc.outputCapacityW(s)
    val surgeCap = PowerCalc.surgeCapacityW(s)

    AppScreen(title = stringResource(R.string.tab_calculate)) {
        CalcTabs(0, nav)

        HeroCard {
            Row {
                HeroStat(stringResource(R.string.loads_on_backup, load.onBackupCount, load.totalCount), "${load.backupWatts} W", Modifier.weight(1f), big = true, valueColor = AppTheme.colors.heroAccent)
                HeroStat(stringResource(R.string.loads_est_backup), if (s.hasInverter) Fmt.hours(PowerCalc.backupHours(s, load.backupWatts)) else "–", Modifier.weight(1f), big = true)
            }
            Row {
                HeroStat(stringResource(R.string.loads_peak), "${load.peakWatts} W", Modifier.weight(1f))
                HeroStat(stringResource(R.string.loads_daily), "${Fmt.num(load.dailyWh / 1000, 2)} kWh", Modifier.weight(1f))
            }
            if (s.hasInverter) {
                val frac = if (capacity > 0) load.backupWatts / capacity.toFloat() else 0f
                Row {
                    Text(stringResource(R.string.loads_fits), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted, modifier = Modifier.weight(1f))
                    Text(
                        stringResource(
                            R.string.loads_fit_value, (frac * 100).toInt(), capacity,
                            stringResource(
                                when {
                                    frac > 1f -> R.string.fit_overloaded
                                    load.peakWatts > surgeCap -> R.string.fit_surge
                                    frac > 0.8f -> R.string.fit_tight
                                    else -> R.string.fit_ok
                                }
                            ),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Meter(frac, fill = if (frac > 0.8f) AppTheme.colors.chartHighlight else AppTheme.colors.heroAccent)
            }
        }

        SectionTitle(stringResource(R.string.loads_yours))
        BodyMuted(stringResource(R.string.loads_hint))
        Card(
            modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            if (appliances.isEmpty()) {
                Text(stringResource(R.string.loads_empty), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
            }
            appliances.forEachIndexed { i, a ->
                if (i > 0) Hairline(Modifier.padding(horizontal = 16.dp))
                ListItem(
                    headlineContent = { Text(if (a.quantity > 1) "${a.name} × ${a.quantity}" else a.name) },
                    supportingContent = {
                        Text(
                            stringResource(R.string.loads_row, a.totalWatts, Fmt.num(a.hoursPerDay)) +
                                if (a.surgeFactor > 1) " · " + stringResource(R.string.loads_row_surge, Fmt.num(a.surgeFactor)) else ""
                        )
                    },
                    trailingContent = {
                        Switch(checked = a.onBackup, onCheckedChange = { vm.updateAppliance(a.copy(onBackup = it)) })
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable(role = Role.Button) { editing = a },
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(stringResource(R.string.loads_add), { adding = true }, Modifier.weight(1f), icon = Icons.Outlined.Add)
            TonalButton(stringResource(R.string.loads_stretch), { nav.open(Routes.PLANNER) }, Modifier.weight(1f), icon = Icons.Outlined.PowerOff)
        }
        PrimaryButton(stringResource(R.string.loads_size_next), { nav.switchTo(Routes.SIZING) }, Modifier.fillMaxWidth(), amber = true, icon = Icons.AutoMirrored.Filled.ArrowForward)
    }

    if (adding || editing != null) {
        ApplianceDialog(
            initial = editing,
            market = s.region.market,
            onDismiss = { adding = false; editing = null },
            onSave = { a ->
                if (editing == null) vm.addAppliance(a) else vm.updateAppliance(a)
                adding = false; editing = null
            },
            onDelete = editing?.let { e -> { vm.deleteAppliance(e); editing = null } },
        )
    }
}

@Composable
private fun ApplianceDialog(initial: Appliance?, market: Market, onDismiss: () -> Unit, onSave: (Appliance) -> Unit, onDelete: (() -> Unit)?) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var watts by remember { mutableStateOf((initial?.watts ?: 0).toDouble()) }
    var qty by remember { mutableStateOf((initial?.quantity ?: 1).toDouble()) }
    var hours by remember { mutableStateOf(initial?.hoursPerDay ?: 4.0) }
    var surge by remember { mutableStateOf(initial?.surgeFactor ?: 1.0) }
    var category by remember { mutableStateOf(0) }
    val groups = remember(market) { Presets.forMarket(market) }
    val categories = remember(groups) { PresetCategory.entries.filter { it in groups } }
    // Bumping this re-creates the number fields so preset values show up.
    var presetKey by remember { mutableStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.loads_add else R.string.loads_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (initial == null) {
                    Text(stringResource(R.string.loads_pick_preset), style = MaterialTheme.typography.titleSmall)
                    Pills(categories.map { stringResource(it.label) }, category) { category = it }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        groups[categories[category]].orEmpty().forEach { p ->
                            val label = stringResource(p.name)
                            Pill("$label · ${p.watts} W", label == name) {
                                name = label; watts = p.watts.toDouble(); hours = p.hours; surge = p.surge; presetKey++
                            }
                        }
                    }
                }
                OutlinedTextField(name, { name = it.take(40) }, label = { Text(stringResource(R.string.field_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium)
                androidx.compose.runtime.key(presetKey) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField(stringResource(R.string.field_watts), watts, { watts = it }, Modifier.weight(1f), suffix = "W")
                        NumberField(stringResource(R.string.field_qty), qty, { qty = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField(stringResource(R.string.field_hours_day), hours, { hours = it }, Modifier.weight(1f), decimals = true)
                        NumberField(stringResource(R.string.field_start_surge), surge, { surge = it }, Modifier.weight(1f), suffix = "×", decimals = true)
                    }
                }
                BodyMuted(stringResource(R.string.loads_surge_hint))
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete, modifier = Modifier.heightIn(min = 44.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null)
                        Text("  " + stringResource(R.string.loads_delete))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && watts > 0,
                onClick = {
                    val base = initial ?: Appliance(name = name, watts = 0)
                    onSave(
                        base.copy(
                            name = name.trim(),
                            watts = watts.toInt().coerceIn(1, 20000),
                            quantity = qty.toInt().coerceIn(1, 99),
                            hoursPerDay = hours.coerceIn(0.0, 24.0),
                            surgeFactor = surge.coerceIn(1.0, 7.0),
                        )
                    )
                },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
