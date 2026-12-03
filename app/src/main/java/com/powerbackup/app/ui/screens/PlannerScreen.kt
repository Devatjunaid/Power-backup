package com.powerbackup.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.data.Appliance
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.ScheduledCut
import com.powerbackup.app.R
import com.powerbackup.app.data.SystemKind
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.outlined.Check
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.HeroCard
import com.powerbackup.app.ui.components.HeroChip
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.PrimaryButton
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.StatusBadge
import com.powerbackup.app.ui.components.TonalButton
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.AppTheme
import com.powerbackup.app.ui.theme.NumberStyle
import java.time.LocalDateTime
import kotlin.math.roundToInt

/**
 * "Stretch my backup": choose how long the battery must last and see which appliances to switch off.
 * During an outage the starting charge is estimated from how long the battery has already been running.
 */
@Composable
fun PlannerScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val appliances by vm.appliances.collectAsState()
    val load by vm.loadSummary.collectAsState()
    val outages by vm.outages.collectAsState()
    val cuts by vm.cuts.collectAsState()
    val now by rememberNow()

    val open = outages.firstOrNull { it.endMillis == null }
    val estimatedCharge = if (open != null) {
        PowerCalc.remainingFraction(s, load.backupWatts, (now - open.startMillis) / 3_600_000.0)
    } else 1.0

    var selected by remember { mutableStateOf<Set<Long>?>(null) }
    var pinned by rememberSaveable { mutableStateOf(setOf<Long>()) }
    var charge by remember { mutableFloatStateOf(estimatedCharge.toFloat()) }
    var targetIdx by rememberSaveable { mutableStateOf(1) }
    var applied by remember { mutableStateOf(false) }

    LaunchedEffect(appliances) {
        if (selected == null && appliances.isNotEmpty()) selected = appliances.filter { it.onBackup }.map { it.id }.toSet()
    }
    val chosen = selected ?: appliances.filter { it.onBackup }.map { it.id }.toSet()

    // Target options: fixed hours, plus "until the current cut ends" when a scheduled cut is running now.
    val cutEndsIn = currentCutRemainingHours(cuts)
    val untilCut = stringResource(R.string.planner_until_cut)
    val isGen = s.systemKind == SystemKind.GENERATOR
    val targets = buildList {
        if (cutEndsIn != null) add(untilCut to cutEndsIn)
        listOf(1.0, 2.0, 3.0, 4.0, 6.0, 8.0).forEach { add("${it.toInt()} h" to it) }
    }
    val target = targets[targetIdx.coerceIn(0, targets.lastIndex)].second

    fun wattsOf(ids: Set<Long>) = appliances.filter { it.id in ids }.sumOf { it.totalWatts }
    fun runtime(ids: Set<Long>) = PowerCalc.hoursLeft(s, wattsOf(ids), charge.toDouble())

    val watts = wattsOf(chosen)
    val hours = runtime(chosen)
    val meets = watts == 0 || hours >= target

    AppScreen(title = stringResource(R.string.planner_title), subtitle = stringResource(R.string.planner_sub), onBack = { nav.back() }) {
        HeroCard {
            Text(stringResource(R.string.planner_with_selected, watts), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.onHeroMuted)
            Text(
                if (watts == 0) stringResource(R.string.planner_nothing_on) else Fmt.hours(hours),
                style = NumberStyle.copy(fontSize = 44.sp),
                color = if (meets) AppTheme.colors.heroAccent else AppTheme.colors.chartHighlight,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip(stringResource(R.string.planner_need, Fmt.hours(target)))
                HeroChip(stringResource(if (isGen) R.string.planner_fuel_chip else R.string.planner_battery_chip, (charge * 100).roundToInt()))
                if (watts > 0) HeroChip(if (meets) stringResource(R.string.planner_on_track) else stringResource(R.string.planner_short, Fmt.hours(target - hours)))
            }
            Meter(if (target > 0) (hours / target).toFloat() else 1f, fill = if (meets) AppTheme.colors.heroAccent else AppTheme.colors.chartHighlight)
        }

        AppCard {
            Text(stringResource(R.string.planner_need_for), style = MaterialTheme.typography.titleSmall)
            Pills(targets.map { it.first }, targetIdx.coerceIn(0, targets.lastIndex)) { targetIdx = it }
            Row {
                Text(stringResource(if (isGen) R.string.planner_fuel_now else R.string.planner_charge_now), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("${(charge * 100).roundToInt()}%", style = NumberStyle.copy(fontSize = 14.sp))
            }
            Slider(
                value = charge, onValueChange = { charge = it }, valueRange = 0.05f..1f,
                colors = SliderDefaults.colors(),
            )
            BodyMuted(
                if (open != null) stringResource(R.string.planner_estimated, Fmt.millis(now - open.startMillis), load.backupWatts)
                else stringResource(if (isGen) R.string.planner_assumes_full_tank else R.string.planner_assumes_full)
            )
        }

        AnimatedVisibility(!meets) {
            Banner(stringResource(R.string.planner_hint), Tone.Warn)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TonalButton(stringResource(R.string.planner_auto), {
                selected = autoPlan(s, appliances, chosen, pinned, charge.toDouble(), target)
                applied = false
            }, Modifier.weight(1f), icon = Icons.Outlined.AutoFixHigh)
            SecondaryButton(stringResource(R.string.reset), {
                selected = appliances.filter { it.onBackup }.map { it.id }.toSet()
                applied = false
            }, Modifier.weight(1f), icon = Icons.Outlined.Restore)
        }

        SectionTitle(stringResource(R.string.planner_appliances))
        BodyMuted(stringResource(R.string.planner_appliances_hint))
        Card(
            modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            if (appliances.isEmpty()) {
                Text(stringResource(R.string.planner_empty), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
            }
            appliances.sortedByDescending { it.totalWatts }.forEachIndexed { i, a ->
                if (i > 0) Hairline(Modifier.padding(horizontal = 16.dp))
                val on = a.id in chosen
                val gain = if (on) runtime(chosen - a.id) - hours else 0.0
                ListItem(
                    leadingContent = { Checkbox(checked = on, onCheckedChange = null) },
                    headlineContent = { Text(if (a.quantity > 1) "${a.name} × ${a.quantity}" else a.name) },
                    supportingContent = { Text(if (a.surgeFactor > 1) stringResource(R.string.planner_watts_motor, a.totalWatts) else "${a.totalWatts} W") },
                    trailingContent = {
                        Row {
                            if (on && gain > 0.01 && a.id !in pinned) {
                                Column(Modifier.padding(top = 12.dp)) { StatusBadge("+${Fmt.hours(gain)}", Tone.Good) }
                            }
                            IconToggleButton(checked = a.id in pinned, onCheckedChange = { p ->
                                pinned = if (p) pinned + a.id else pinned - a.id
                                if (p) selected = chosen + a.id
                            }) {
                                Icon(
                                    if (a.id in pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = stringResource(if (a.id in pinned) R.string.planner_unpin else R.string.planner_pin, a.name),
                                    tint = if (a.id in pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.toggleable(value = on, role = Role.Checkbox) { checked ->
                        selected = if (checked) chosen + a.id else chosen - a.id
                        if (!checked) pinned = pinned - a.id
                        applied = false
                    },
                )
            }
        }

        PrimaryButton(
            stringResource(if (applied) R.string.planner_saved else R.string.planner_save),
            { vm.applyBackupPlan(chosen); applied = true },
            Modifier.fillMaxWidth(), icon = if (applied) Icons.Outlined.Check else Icons.Outlined.Save,
        )
        BodyMuted(stringResource(R.string.planner_save_note))
    }
}

/**
 * Greedy plan: from the current selection, switch off the highest-wattage unpinned appliance until the
 * runtime reaches [target]. Big loads first means the fewest appliances get switched off.
 */
private fun autoPlan(
    s: AppSettings,
    appliances: List<Appliance>,
    current: Set<Long>,
    pinned: Set<Long>,
    charge: Double,
    target: Double,
): Set<Long> {
    val plan = (current + pinned).toMutableSet()
    fun hours() = PowerCalc.hoursLeft(s, appliances.filter { it.id in plan }.sumOf { it.totalWatts }, charge)
    val candidates = appliances.filter { it.id in plan && it.id !in pinned }.sortedByDescending { it.totalWatts }
    for (a in candidates) {
        if (hours() >= target) break
        plan -= a.id
    }
    return plan
}

/** Hours left in a scheduled cut happening right now, or null when none is running. */
private fun currentCutRemainingHours(cuts: List<ScheduledCut>): Double? {
    val now = LocalDateTime.now()
    val minute = now.hour * 60 + now.minute
    val today = now.dayOfWeek.value
    val yesterday = now.dayOfWeek.minus(1).value
    val endMinute = cuts.mapNotNull { c ->
        when {
            c.dayOfWeek == today && minute in c.startMinute until c.endMinute -> c.endMinute
            c.dayOfWeek == yesterday && c.endMinute > 1440 && minute < c.endMinute - 1440 -> c.endMinute - 1440
            else -> null
        }
    }.maxOrNull() ?: return null
    return ((endMinute - minute) / 60.0).coerceAtLeast(0.25)
}
