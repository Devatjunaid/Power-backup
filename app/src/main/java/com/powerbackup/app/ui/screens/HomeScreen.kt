package com.powerbackup.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PowerOff
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.R
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.data.OutageType
import com.powerbackup.app.data.SystemKind
import com.powerbackup.app.domain.Describe
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.OutageAnalytics
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.service.ReminderScheduler
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.HeroCard
import com.powerbackup.app.ui.components.HeroChip
import com.powerbackup.app.ui.components.ListCard
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NavRow
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.StatTile
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.AppTheme
import com.powerbackup.app.ui.theme.NumberStyle
import java.time.LocalDate

@Composable
fun HomeScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val load by vm.loadSummary.collectAsState()
    val outages by vm.outages.collectAsState()
    val cuts by vm.cuts.collectAsState()
    val now by rememberNow()
    val res = LocalResources.current
    val startOutage = rememberNotificationPermission { vm.startOutage(OutageType.UNSCHEDULED) }

    val backupH = PowerCalc.backupHours(s, load.backupWatts)
    val realH = PowerCalc.realisticHours(s, load.backupWatts)
    val open = outages.firstOrNull { it.endMillis == null }
    val today = LocalDate.now()
    val month = OutageAnalytics.stats(outages, backupH, today.withDayOfMonth(1), today, now)
    val next = ReminderScheduler.nextCut(cuts, now)
    val capacity = PowerCalc.outputCapacityW(s)
    val generator = s.systemKind == SystemKind.GENERATOR

    AppScreen(
        title = stringResource(R.string.app_name),
        subtitle = Fmt.day(today) + " · " + stringResource(if (open != null) R.string.status_outage else R.string.status_grid_on),
        actions = { IconButton(onClick = { nav.open(Routes.SETUP) }) { Icon(Icons.Outlined.Tune, contentDescription = stringResource(R.string.my_system)) } },
    ) {
        if (!s.regionChosen) {
            Banner(stringResource(R.string.home_set_region), Tone.Info, Icons.Outlined.Public) { nav.open(Routes.SETUP) }
        }

        HeroCard(onClick = { nav.switchTo(if (s.hasInverter) Routes.BACKUP else Routes.SIZING) }) {
            AnimatedContent(open != null, label = "heroMode") { running ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    when {
                        !s.hasInverter -> {
                            Text(stringResource(R.string.home_no_system), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.onHeroMuted)
                            Text(stringResource(R.string.home_no_system_action), style = MaterialTheme.typography.headlineSmall, color = AppTheme.colors.heroAccent)
                        }
                        running && open != null -> {
                            val leftH = (realH - (now - open.startMillis) / 3_600_000.0).coerceAtLeast(0.0)
                            Text(stringResource(if (generator) R.string.home_fuel_left else R.string.home_backup_left, load.backupWatts), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.onHeroMuted)
                            Text(
                                when {
                                    load.backupWatts <= 0 -> stringResource(R.string.no_loads_on)
                                    leftH > 0 -> Fmt.hours(leftH)
                                    else -> stringResource(if (generator) R.string.home_refuel else R.string.ran_out)
                                },
                                style = NumberStyle.copy(fontSize = 44.sp), color = AppTheme.colors.heroAccent,
                            )
                        }
                        else -> {
                            Text(stringResource(if (generator) R.string.home_runtime_tank else R.string.home_estimated), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.onHeroMuted)
                            Text(
                                if (load.backupWatts <= 0) stringResource(R.string.no_loads_on) else Fmt.hours(backupH),
                                style = NumberStyle.copy(fontSize = 44.sp), color = AppTheme.colors.heroAccent,
                            )
                            if (s.systemKind == SystemKind.INVERTER && load.backupWatts > 0) {
                                Text(stringResource(R.string.home_realistic, Fmt.hours(realH)), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted)
                            }
                            if (generator && load.backupWatts > 0) {
                                Text(
                                    stringResource(R.string.home_fuel_rate, Describe.fuel(PowerCalc.fuelLph(s, load.backupWatts), s.units)),
                                    style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted,
                                )
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip(stringResource(R.string.watts_load, load.backupWatts))
                if (s.hasInverter) HeroChip(Describe.system(res, s))
            }
            if (s.hasInverter) {
                Row {
                    Text(stringResource(R.string.home_load_vs_output), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted, modifier = Modifier.weight(1f))
                    Text("${load.backupWatts} / $capacity W", style = NumberStyle.copy(fontSize = 12.sp))
                }
                val frac = if (capacity > 0) load.backupWatts / capacity.toFloat() else 0f
                Meter(frac, fill = if (frac > 0.8f) AppTheme.colors.chartHighlight else AppTheme.colors.heroAccent)
            }
        }

        OutageActionCard(
            running = open != null,
            elapsed = if (open != null) Fmt.clock((now - open.startMillis) / 1000) else null,
            onClick = {
                if (open == null) startOutage()
                nav.switchTo(Routes.OUTAGES)
            },
        )

        if (open != null) {
            ListCard(
                rows = listOf<@Composable () -> Unit>(
                    { NavRow(Icons.Outlined.PowerOff, stringResource(R.string.planner_title), stringResource(R.string.home_stretch_sub)) { nav.open(Routes.PLANNER) } },
                    { NavRow(Icons.Outlined.Checklist, stringResource(R.string.prep_title), stringResource(R.string.home_prep_during)) { nav.open(Routes.PREP) } },
                ),
            )
        }

        SectionTitle(stringResource(R.string.home_this_month), stringResource(R.string.insights_title)) { nav.open(Routes.INSIGHTS) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("${month.count}", stringResource(R.string.stat_outages), Modifier.weight(1f))
            StatTile(Fmt.millis(month.totalMs), stringResource(R.string.stat_without_grid), Modifier.weight(1f))
            StatTile("${(month.coveredFraction * 100).toInt()}%", stringResource(R.string.stat_backed_up), Modifier.weight(1f), valueColor = AppTheme.colors.good)
        }

        if (next != null) {
            val mins = ((next.startMillis - now) / 60000).toInt()
            val covered = realH * 60 >= next.cut.lengthMinutes
            Banner(
                stringResource(
                    if (covered) R.string.home_next_cut_ok else R.string.home_next_cut_short,
                    Fmt.time(next.startMillis), Fmt.minuteOfDay(next.cut.endMinute), Fmt.hours(mins / 60.0),
                ),
                if (covered) Tone.Good else Tone.Bad, Icons.Outlined.Schedule,
            ) { nav.open(Routes.SCHEDULE) }
        }

        NativeAdCard()

        SectionTitle(stringResource(R.string.home_tools))
        ListCard(
            rows = listOf<@Composable () -> Unit>(
                { NavRow(Icons.Outlined.PowerOff, stringResource(R.string.planner_title), stringResource(R.string.home_tool_stretch)) { nav.open(Routes.PLANNER) } },
                { NavRow(Icons.Outlined.Payments, stringResource(R.string.costs_title), stringResource(R.string.home_tool_costs)) { nav.switchTo(Routes.COSTS) } },
                { NavRow(Icons.Outlined.MedicalServices, stringResource(R.string.medical_title), stringResource(R.string.home_tool_medical)) { nav.open(Routes.MEDICAL) } },
                { NavRow(Icons.Outlined.Checklist, stringResource(R.string.prep_title), stringResource(R.string.home_tool_prep)) { nav.open(Routes.PREP) } },
                { NavRow(Icons.Outlined.CalendarMonth, stringResource(R.string.schedule_title), stringResource(R.string.home_tool_schedule)) { nav.open(Routes.SCHEDULE) } },
                { NavRow(Icons.Outlined.Insights, stringResource(R.string.insights_title), stringResource(R.string.home_tool_insights)) { nav.open(Routes.INSIGHTS) } },
                {
                    NavRow(
                        if (generator) Icons.Outlined.Build else Icons.Outlined.BatteryChargingFull,
                        stringResource(if (generator) R.string.care_title_generator else R.string.care_title_battery),
                        stringResource(R.string.home_tool_care),
                    ) { nav.open(Routes.BATTERY) }
                },
                { NavRow(Icons.AutoMirrored.Outlined.MenuBook, stringResource(R.string.guide_title), stringResource(R.string.home_tool_guide)) { nav.open(Routes.GUIDE) } },
            ),
        )
    }
}

/** Big red "power went out" action, or the running timer while an outage is logged. */
@Composable
private fun OutageActionCard(running: Boolean, elapsed: String?, onClick: () -> Unit) {
    AppCard(color = AppTheme.colors.outage, contentColor = AppTheme.colors.onOutage, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(30.dp))
            Column(Modifier.weight(1f)) {
                if (running && elapsed != null) {
                    Text(stringResource(R.string.home_outage_running, elapsed), style = MaterialTheme.typography.titleMedium.merge(NumberStyle))
                    Text(stringResource(R.string.home_outage_running_sub), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onOutageMuted)
                } else {
                    Text(stringResource(R.string.home_power_out), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.home_power_out_sub), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onOutageMuted)
                }
            }
        }
    }
}
