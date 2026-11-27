package com.powerbackup.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PowerOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.data.OutageType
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
import com.powerbackup.app.ui.components.IconBadge
import com.powerbackup.app.ui.components.Meter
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
    val startOutage = rememberNotificationPermission { vm.startOutage(OutageType.UNSCHEDULED) }

    val backupH = PowerCalc.backupHours(s, load.backupWatts)
    val realH = PowerCalc.realisticHours(s, load.backupWatts)
    val open = outages.firstOrNull { it.endMillis == null }
    val today = LocalDate.now()
    val month = OutageAnalytics.stats(outages, backupH, today.withDayOfMonth(1), today, now)
    val next = ReminderScheduler.nextCut(cuts, now)
    val capacity = PowerCalc.inverterWattCapacity(s)

    AppScreen(
        title = "PowerBackup",
        subtitle = "${Fmt.day(today)} · " + if (open != null) "Outage in progress" else "Grid ON",
        actions = { IconButton(onClick = { nav.open(Routes.SETUP) }) { Icon(Icons.Outlined.Tune, contentDescription = "My system") } },
    ) {
        HeroCard(onClick = { nav.switchTo(Routes.BACKUP) }) {
            AnimatedContent(open != null, label = "heroMode") { running ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (running && open != null) {
                        val leftH = (realH - (now - open.startMillis) / 3_600_000.0).coerceAtLeast(0.0)
                        Text("Backup left at ${load.backupWatts} W", style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.onHeroMuted)
                        Text(
                            when {
                                load.backupWatts <= 0 -> "No loads on"
                                leftH > 0 -> Fmt.hours(leftH)
                                else -> "Ran out"
                            },
                            style = NumberStyle.copy(fontSize = 44.sp), color = AppTheme.colors.heroAccent,
                        )
                    } else {
                        Text("Estimated backup at your load", style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.onHeroMuted)
                        Text(Fmt.hours(backupH), style = NumberStyle.copy(fontSize = 44.sp), color = AppTheme.colors.heroAccent)
                        Text("Realistic: ${Fmt.hours(realH)}", style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip("${load.backupWatts} W load")
                HeroChip("${s.inverterVa} VA")
                HeroChip("${s.batteryCount}×${s.batteryAh} Ah")
            }
            Row {
                Text("Inverter load", style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted, modifier = Modifier.weight(1f))
                Text("${load.backupWatts} / $capacity W", style = NumberStyle.copy(fontSize = 12.sp))
            }
            val frac = if (capacity > 0) load.backupWatts / capacity.toFloat() else 0f
            Meter(frac, fill = if (frac > 0.8f) AppTheme.colors.chartHighlight else AppTheme.colors.heroAccent)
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
            Banner("Stretch your backup: see which appliances to switch off to last until the grid is back.", Tone.Warn, Icons.Outlined.PowerOff) {
                nav.open(Routes.PLANNER)
            }
        }

        SectionTitle("This month", "Insights") { nav.open(Routes.INSIGHTS) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("${month.count}", "outages", Modifier.weight(1f))
            StatTile(Fmt.millis(month.totalMs), "without grid", Modifier.weight(1f))
            StatTile("${(month.coveredFraction * 100).toInt()}%", "backed up", Modifier.weight(1f), valueColor = AppTheme.colors.good)
        }

        if (next != null) {
            val mins = ((next.startMillis - now) / 60000).toInt()
            val covered = realH * 60 >= next.cut.lengthMinutes
            Banner(
                "Next cut ${Fmt.time(next.startMillis)} – ${Fmt.minuteOfDay(next.cut.endMinute)} · in ${Fmt.hours(mins / 60.0)} · " +
                    if (covered) "your backup covers it" else "backup may run out",
                if (covered) Tone.Good else Tone.Bad, Icons.Outlined.Schedule,
            ) { nav.open(Routes.SCHEDULE) }
        } else {
            Banner("Add your area’s load-shedding schedule to get reminders before each cut.", Tone.Info, Icons.Outlined.Schedule) { nav.open(Routes.SCHEDULE) }
        }

        NativeAdCard()

        SectionTitle("Tools")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolTile(Icons.Outlined.Lightbulb, "Load builder", "${load.totalCount} appliances", Modifier.weight(1f)) { nav.switchTo(Routes.LOADS) }
            ToolTile(Icons.Outlined.Calculate, "Inverter size", "VA, battery, cables", Modifier.weight(1f)) { nav.switchTo(Routes.SIZING) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolTile(Icons.Outlined.PowerOff, "Stretch backup", "What to switch off", Modifier.weight(1f)) { nav.open(Routes.PLANNER) }
            ToolTile(Icons.Outlined.WbSunny, "Solar size", "Panels, MPPT, roof", Modifier.weight(1f)) { nav.switchTo(Routes.SOLAR) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolTile(Icons.Outlined.Insights, "Insights", "Patterns & reports", Modifier.weight(1f)) { nav.open(Routes.INSIGHTS) }
            ToolTile(Icons.AutoMirrored.Outlined.MenuBook, "Buying guide", "Battery & inverter", Modifier.weight(1f)) { nav.open(Routes.GUIDE) }
        }
        Banner(
            if (s.batteryType.needsWater) "Battery care: check the distilled water level and maintenance tasks." else "Battery care: see the health estimate and maintenance tasks.",
            Tone.Info, if (s.batteryType.needsWater) Icons.Outlined.WaterDrop else Icons.Outlined.BatteryChargingFull,
        ) { nav.open(Routes.BATTERY) }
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
                    Text("Outage running · $elapsed", style = MaterialTheme.typography.titleMedium.merge(NumberStyle))
                    Text("Tap to view, add a note or stop the timer", style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onOutageMuted)
                } else {
                    Text("Power went out — start logging", style = MaterialTheme.typography.titleMedium)
                    Text("One tap starts the timer and a live notification.", style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onOutageMuted)
                }
            }
        }
    }
}

@Composable
fun ToolTile(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    AppCard(modifier = modifier, onClick = onClick, padding = 14.dp) {
        IconBadge(icon)
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
