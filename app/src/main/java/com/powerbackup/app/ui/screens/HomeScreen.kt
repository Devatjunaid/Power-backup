package com.powerbackup.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.automirrored.outlined.MenuBook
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NavyCard
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.StatTile
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.theme.PB
import java.time.LocalDate

@Composable
fun HomeScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val load by vm.loadSummary.collectAsState()
    val outages by vm.outages.collectAsState()
    val cuts by vm.cuts.collectAsState()
    val now by rememberNow()

    val backupH = PowerCalc.backupHours(s, load.backupWatts)
    val open = outages.firstOrNull { it.endMillis == null }
    val today = LocalDate.now()
    val month = OutageAnalytics.stats(outages, backupH, today.withDayOfMonth(1), today, now)
    val next = ReminderScheduler.nextCut(cuts, now)
    val capacity = PowerCalc.inverterWattCapacity(s)

    ScreenColumn {
        ScreenHeader(
            title = "PowerBackup",
            subtitle = "${Fmt.day(today)} · " + if (open != null) "Outage in progress" else "Grid ON",
        ) {
            IconButton(onClick = { nav.open(Routes.SETUP) }) { Icon(Icons.Outlined.Tune, contentDescription = "My system") }
        }

        NavyCard {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("Estimated backup at your typical load", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted)
                    Text(Fmt.hours(backupH), fontSize = 42.sp, fontWeight = FontWeight.Bold, color = PB.Amber)
                }
                Text(
                    "Recalculate", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) { nav.open(Routes.BACKUP) }
                        .background(PB.NavySoft).padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("${load.backupWatts} W load")
                Chip("${s.inverterVa} VA")
                Chip("${s.batteryCount}×${s.batteryAh} Ah")
            }
            Row {
                Text("Inverter load", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted, modifier = Modifier.weight(1f))
                Text("${load.backupWatts} / $capacity W", style = NumberStyle.copy(fontSize = 12.sp), color = Color.White)
            }
            val frac = if (capacity > 0) load.backupWatts / capacity.toFloat() else 0f
            Meter(frac, fill = if (frac > 0.8f) Color(0xFFF28B5B) else PB.Amber)
        }

        // Main action: start / view outage log
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(16.dp)).background(PB.Outage)
                .clickable(role = Role.Button) {
                    if (open == null) vm.startOutage(OutageType.UNSCHEDULED)
                    nav.open(Routes.OUTAGES)
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            Column {
                if (open != null) {
                    Text("Outage running · ${Fmt.clock((now - open.startMillis) / 1000)}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Tap to view or stop the timer", color = Color(0xFFFFE4D6), fontSize = 12.sp)
                } else {
                    Text("Power went out — start logging", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("One tap starts the outage timer.", color = Color(0xFFFFE4D6), fontSize = 12.sp)
                }
            }
        }

        SectionTitle("This month") {
            Text("Insights", color = PB.Navy, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                modifier = Modifier.clickable { nav.open(Routes.INSIGHTS) }.padding(8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("${month.count}", "outages", Modifier.weight(1f))
            StatTile(Fmt.millis(month.totalMs), "without grid", Modifier.weight(1f))
            StatTile("${(month.coveredFraction * 100).toInt()}%", "backed up", Modifier.weight(1f), valueColor = PB.Good)
        }

        if (next != null) {
            val mins = ((next.startMillis - now) / 60000).toInt()
            val covered = backupH * 60 >= next.cut.lengthMinutes
            Banner(
                "Next scheduled cut ${Fmt.time(next.startMillis)} – ${Fmt.minuteOfDay(next.cut.endMinute)} · in ${Fmt.hours(mins / 60.0)} · " +
                    if (covered) "your backup covers it" else "backup may run out",
                if (covered) Tone.Warn else Tone.Bad, Icons.Outlined.Schedule,
            ) { nav.open(Routes.SCHEDULE) }
        } else {
            Banner("Add your area’s load-shedding schedule to get reminders before each cut.", Tone.Info, Icons.Outlined.Schedule) { nav.open(Routes.SCHEDULE) }
        }

        NativeAdCard()

        SectionTitle("Calculators")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolTile(Icons.Outlined.Lightbulb, "Load builder", "${load.totalCount} appliances · ${Fmt.num(load.dailyWh / 1000)} kWh/day", Modifier.weight(1f)) { nav.open(Routes.LOADS) }
            ToolTile(Icons.Outlined.Calculate, "Inverter / UPS size", "VA, battery, cables", Modifier.weight(1f)) { nav.open(Routes.SIZING) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolTile(Icons.Outlined.BatteryChargingFull, "Backup time", "How long will it last?", Modifier.weight(1f)) { nav.open(Routes.BACKUP) }
            ToolTile(Icons.Outlined.WbSunny, "Solar size", "Panels, MPPT, roof", Modifier.weight(1f)) { nav.open(Routes.SOLAR) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolTile(Icons.Outlined.Insights, "Outage insights", "Patterns & reports", Modifier.weight(1f)) { nav.open(Routes.INSIGHTS) }
            ToolTile(Icons.AutoMirrored.Outlined.MenuBook, "Buying guide", "Battery & inverter tips", Modifier.weight(1f)) { nav.open(Routes.GUIDE) }
        }
        Banner(
            if (s.batteryType.needsWater) "Battery care: check distilled water level and maintenance tasks." else "Battery care: see health estimate and maintenance tasks.",
            Tone.Info, Icons.Outlined.WaterDrop,
        ) { nav.open(Routes.BATTERY) }
    }
}

@Composable
private fun Chip(text: String) {
    Text(
        text, color = Color.White, fontSize = 12.sp,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(PB.NavySoft).padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
fun ToolTile(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    AppCard(modifier = modifier, onClick = onClick) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(PB.AmberSoft), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = PB.Navy, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PB.Muted, maxLines = 1)
        }
    }
}
