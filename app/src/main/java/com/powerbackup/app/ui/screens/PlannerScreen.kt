package com.powerbackup.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.service.ReminderScheduler
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.HeroChip
import com.powerbackup.app.ui.components.NavyCard
import com.powerbackup.app.ui.components.PrimaryButton
import com.powerbackup.app.ui.components.RingGauge
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.TextLink
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.components.surface
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.theme.PB
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * "What can I run?": tick the appliances you want on, set how long you need power, and see the
 * runtime against your battery live. During a running outage it uses the energy that's left.
 * It flags inverter overload and suggests which loads to switch off to reach the target.
 */
@Composable
fun PlannerScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val appliances by vm.appliances.collectAsState()
    val outages by vm.outages.collectAsState()
    val cuts by vm.cuts.collectAsState()
    val typical by vm.loadSummary.collectAsState()
    val now by rememberNow()

    var selectedIds by rememberSaveable { mutableStateOf<List<Long>?>(null) }
    LaunchedEffect(appliances) {
        if (selectedIds == null && appliances.isNotEmpty()) selectedIds = appliances.filter { it.onBackup }.map { it.id }
    }
    val selected = selectedIds.orEmpty().toSet()

    val nextCut = ReminderScheduler.nextCut(cuts, now)
    var targetH by rememberSaveable { mutableFloatStateOf(((nextCut?.cut?.lengthMinutes ?: 240) / 60f).coerceIn(0.5f, 12f)) }

    val open = outages.firstOrNull { it.endMillis == null }
    val fullWh = PowerCalc.usableWh(s)
    // During an outage, estimate what's left: energy used so far at the typical backup load.
    val usedWh = if (open != null) typical.backupWatts * (now - open.startMillis) / 3_600_000.0 else 0.0
    val availableWh = (fullWh - usedWh).coerceAtLeast(0.0)

    val chosen = appliances.filter { it.id in selected }
    val summary = PowerCalc.summarize(chosen.map { it.copy(onBackup = true) })
    val loadW = summary.backupWatts
    // Real batteries give less at high current (Peukert); reuse the ratio from the full-bank model.
    val derate = if (loadW > 0) (PowerCalc.realisticHours(s, loadW) / PowerCalc.backupHours(s, loadW)).takeIf { it.isFinite() && it > 0 } ?: 1.0 else 1.0
    val runtimeH = if (loadW > 0) availableWh * derate / loadW else 0.0
    val capacity = PowerCalc.inverterWattCapacity(s)
    val maxForTarget = (availableWh * derate / targetH).roundToInt()
    val meetsTarget = loadW == 0 || runtimeH >= targetH
    val overloaded = loadW > capacity
    val surgeHigh = summary.peakWatts > capacity * 2

    // Greedy suggestion: switch off the biggest loads until the target is met.
    val toSwitchOff = buildList {
        var w = loadW
        for (a in chosen.sortedByDescending { it.totalWatts }) {
            if (w <= maxForTarget) break
            add(a); w -= a.totalWatts
        }
    }

    ScreenColumn {
        ScreenHeader("What can I run?", subtitle = "Plan your loads for an outage", onBack = { nav.back() })

        NavyCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                RingGauge(
                    fraction = if (targetH > 0) (runtimeH / targetH).toFloat() else 0f,
                    fill = when {
                        overloaded -> Color(0xFFFF8A65)
                        meetsTarget -> Color(0xFF5BE3A6)
                        else -> PB.Amber
                    },
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (loadW > 0) Fmt.hours(runtimeH) else "—", style = NumberStyle.copy(fontSize = 21.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
                        Text("runtime", fontSize = 12.sp, color = PB.OnNavyMuted)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Selected load", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted)
                    Text("$loadW W", style = NumberStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold), color = PB.Amber)
                    Text(
                        when {
                            loadW == 0 -> "Tick the appliances you want on"
                            overloaded -> "Over your inverter's $capacity W"
                            meetsTarget -> "Covers your ${Fmt.hours(targetH.toDouble())} target"
                            else -> "Short by ${Fmt.hours(targetH - runtimeH)}"
                        },
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip("${Fmt.int(availableWh)} Wh usable")
                HeroChip("Max ${max(0, maxForTarget)} W for target")
            }
            if (open != null) {
                Text(
                    "Outage running for ${Fmt.millis(now - open.startMillis)}: about ${Fmt.int(usedWh)} Wh already used at ${typical.backupWatts} W.",
                    fontSize = 12.sp, color = PB.OnNavyMuted,
                )
            }
        }

        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("I need power for", style = MaterialTheme.typography.titleSmall, color = PB.Ink, modifier = Modifier.weight(1f))
                Text(Fmt.hours(targetH.toDouble()), style = NumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold), color = PB.Navy)
            }
            Slider(
                value = targetH, onValueChange = { targetH = (it * 4).roundToInt() / 4f }, valueRange = 0.5f..12f,
                colors = SliderDefaults.colors(thumbColor = PB.Navy, activeTrackColor = PB.Navy, inactiveTrackColor = PB.Track),
            )
            if (nextCut != null) {
                Text("Your next scheduled cut is ${Fmt.hours(nextCut.cut.lengthMinutes / 60.0)} long (${Fmt.time(nextCut.startMillis)}).", fontSize = 12.sp, color = PB.Muted)
            }
        }

        if (!s.hasInverter) {
            Banner("You haven't added an inverter yet, so this uses the default battery from My system.", Tone.Info) { nav.go(Routes.SETUP) }
        }
        if (overloaded) {
            Banner("$loadW W is more than your ${s.inverterVa} VA inverter can supply ($capacity W). It will trip or shut down.", Tone.Bad)
        } else if (surgeHigh) {
            Banner("Motor start-up surge (${summary.peakWatts} W) is high. Switch motors on one at a time.", Tone.Warn)
        }
        if (toSwitchOff.isNotEmpty() && !meetsTarget) {
            Banner(
                "To last ${Fmt.hours(targetH.toDouble())}, switch off " + toSwitchOff.joinToString(", ") { it.name } + ".",
                Tone.Warn, Icons.Outlined.AutoFixHigh,
            ) { selectedIds = selected.minus(toSwitchOff.map { it.id }.toSet()).toList() }
        } else if (loadW > 0 && meetsTarget && !overloaded) {
            Banner("Looks good: this selection should last ${Fmt.hours(runtimeH)}.", Tone.Good, Icons.Outlined.CheckCircle)
        }

        SectionTitle("Appliances") {
            TextLink(if (selected.size == appliances.size) "None" else "All") {
                selectedIds = if (selected.size == appliances.size) emptyList() else appliances.map { it.id }
            }
        }
        if (appliances.isEmpty()) {
            AppCard { Text("No appliances yet. Add them in the load builder.", color = PB.Muted) }
        } else {
            Column(Modifier.fillMaxWidth().surface()) {
                appliances.forEachIndexed { i, a ->
                    if (i > 0) Hairline()
                    val on = a.id in selected
                    val alone = if (a.totalWatts > 0) availableWh * derate / a.totalWatts else 0.0
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Checkbox) {
                            selectedIds = if (on) selected.minus(a.id).toList() else selected.plus(a.id).toList()
                        }.padding(start = 14.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = on, onCheckedChange = null,
                            colors = CheckboxDefaults.colors(checkedColor = PB.Navy, uncheckedColor = PB.Faint),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (a.quantity > 1) "${a.name} × ${a.quantity}" else a.name, style = MaterialTheme.typography.titleSmall, color = PB.Ink)
                            Text("Alone: ${Fmt.hours(alone)}" + if (a.surgeFactor > 1) " · ${Fmt.num(a.surgeFactor)}× start surge" else "", fontSize = 12.sp, color = PB.Muted)
                        }
                        Text("${a.totalWatts} W", style = NumberStyle.copy(fontSize = 14.sp), color = if (on) PB.Ink else PB.Faint)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Load builder", { nav.go(Routes.LOADS) }, Modifier.weight(1f), icon = Icons.Outlined.Bolt)
            PrimaryButton("Save as backup", { vm.applyBackupSelection(selected) }, Modifier.weight(1f), icon = Icons.Outlined.Save, enabled = appliances.isNotEmpty())
        }
        Text("Saving marks these appliances as your typical backup load, used on Home, in reminders and outage alerts.", fontSize = 12.sp, color = PB.Muted)

        NativeAdCard()
    }
}
