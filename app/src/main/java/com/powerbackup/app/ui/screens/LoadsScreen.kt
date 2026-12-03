@file:OptIn(ExperimentalLayoutApi::class)

package com.powerbackup.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.data.Appliance
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.domain.Presets
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.CardShape
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.HeroStat
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NavyCard
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pill
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.PrimaryButton
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ToolTile
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.components.surface
import com.powerbackup.app.ui.theme.PB

@Composable
fun LoadsScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val appliances by vm.appliances.collectAsState()
    val load by vm.loadSummary.collectAsState()
    var editing by remember { mutableStateOf<Appliance?>(null) }
    var adding by remember { mutableStateOf(false) }
    val capacity = PowerCalc.inverterWattCapacity(s)

    ScreenColumn {
        ScreenHeader("Calculate")
        CalcTabs(0, nav)

        NavyCard {
            Row {
                HeroStat("On backup (${load.onBackupCount} of ${load.totalCount})", "${load.backupWatts} W", Modifier.weight(1f), big = true, valueColor = PB.Amber)
                HeroStat("Est. backup time", Fmt.hours(PowerCalc.backupHours(s, load.backupWatts)), Modifier.weight(1f), big = true)
            }
            Row {
                HeroStat("Peak incl. motor start", "${load.peakWatts} W", Modifier.weight(1f))
                HeroStat("Daily use (all loads)", "${Fmt.num(load.dailyWh / 1000, 2)} kWh", Modifier.weight(1f))
            }
            val frac = if (capacity > 0) load.backupWatts / capacity.toFloat() else 0f
            val surgeOk = load.peakWatts <= capacity * 2
            Row {
                Text("Fits your ${s.inverterVa} VA inverter?", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted, modifier = Modifier.weight(1f))
                Text(
                    "${(frac * 100).toInt()}% of $capacity W · " + when {
                        frac > 1f -> "overloaded"
                        !surgeOk -> "surge too high"
                        frac > 0.8f -> "tight"
                        else -> "OK"
                    },
                    style = MaterialTheme.typography.bodySmall, color = Color.White,
                )
            }
            Meter(frac, fill = if (frac > 0.8f) Color(0xFFF28B5B) else PB.Amber)
        }

        SectionTitle("Your appliances") { Text("Switch = runs on backup", fontSize = 12.sp, color = PB.Muted) }
        Column(Modifier.fillMaxWidth().surface()) {
            if (appliances.isEmpty()) {
                Text("No appliances yet. Add what you run during an outage.", color = PB.Muted, modifier = Modifier.padding(16.dp))
            }
            appliances.forEachIndexed { i, a ->
                if (i > 0) Hairline()
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { editing = a }.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (a.quantity > 1) "${a.name} × ${a.quantity}" else a.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${a.watts} W each · ${Fmt.num(a.hoursPerDay)} h/day" + if (a.surgeFactor > 1) " · ${Fmt.num(a.surgeFactor)}× surge" else "",
                            style = MaterialTheme.typography.bodySmall, color = PB.Muted,
                        )
                    }
                    Text("${a.totalWatts} W", style = NumberStyle.copy(fontSize = 13.sp), modifier = Modifier.padding(end = 6.dp))
                    Switch(
                        checked = a.onBackup,
                        onCheckedChange = { vm.updateAppliance(a.copy(onBackup = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = PB.Navy, checkedThumbColor = Color.White, uncheckedTrackColor = PB.Track, uncheckedBorderColor = PB.Line, uncheckedThumbColor = PB.Faint),
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Add appliance", { adding = true }, Modifier.weight(1f), icon = Icons.Outlined.Add)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolTile(Icons.Outlined.Bolt, "What can I run?", "Plan an outage", Modifier.weight(1f), tint = PB.OutageInk, badge = PB.OutageSoft) { nav.open(Routes.PLANNER) }
            ToolTile(Icons.AutoMirrored.Outlined.ReceiptLong, "Energy & bill", "${Fmt.int(load.dailyWh / 1000 * 30)} units / month", Modifier.weight(1f), tint = PB.GoodInk, badge = PB.GoodSoft) { nav.open(Routes.ENERGY) }
        }
        NativeAdCard()
        PrimaryButton("Size my inverter & battery", { nav.open(Routes.SIZING) }, Modifier.fillMaxWidth(), amber = true, icon = Icons.AutoMirrored.Filled.ArrowForward)
    }

    if (adding || editing != null) {
        ApplianceDialog(
            initial = editing,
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
private fun ApplianceDialog(initial: Appliance?, onDismiss: () -> Unit, onSave: (Appliance) -> Unit, onDelete: (() -> Unit)?) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var watts by remember { mutableStateOf((initial?.watts ?: 0).toDouble()) }
    var qty by remember { mutableStateOf((initial?.quantity ?: 1).toDouble()) }
    var hours by remember { mutableStateOf(initial?.hoursPerDay ?: 4.0) }
    var surge by remember { mutableStateOf(initial?.surgeFactor ?: 1.0) }
    var category by remember { mutableStateOf(0) }
    // Bumping this re-creates the number fields so preset values show up.
    var presetKey by remember { mutableStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add appliance" else "Edit appliance") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (initial == null) {
                    Text("Pick a preset", style = MaterialTheme.typography.titleSmall)
                    Pills(Presets.categories, category) { category = it }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Presets.all.filter { it.category == Presets.categories[category] }.forEach { p ->
                            Pill("${p.name} · ${p.watts} W", p.name == name) {
                                name = p.name; watts = p.watts.toDouble(); hours = p.hours; surge = p.surge; presetKey++
                            }
                        }
                    }
                }
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                androidx.compose.runtime.key(presetKey) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("Watts", watts, { watts = it }, Modifier.weight(1f), suffix = "W")
                        NumberField("Qty", qty, { qty = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("Hours/day", hours, { hours = it }, Modifier.weight(1f), decimals = true)
                        NumberField("Start surge", surge, { surge = it }, Modifier.weight(1f), suffix = "×", decimals = true)
                    }
                }
                Text("Surge: motors (fridge, pump, cooler) briefly draw 2–3× at start-up. Leave 1 for others.", fontSize = 12.sp, color = PB.Muted)
                if (onDelete != null) {
                    TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 44.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, tint = PB.Outage)
                        Text("  Delete appliance", color = PB.Outage)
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
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        shape = RoundedCornerShape(20.dp),
    )
}
