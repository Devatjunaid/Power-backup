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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PowerOff
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.FeatureCard
import com.powerbackup.app.ui.components.StatStrip
import com.powerbackup.app.ui.components.HeaderIconButton
import com.powerbackup.app.ui.components.HeroChip
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NavyCard
import com.powerbackup.app.ui.components.RingGauge
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.StatTile
import com.powerbackup.app.ui.components.TextLink
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.components.ToolTile
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.theme.PB
import java.time.LocalDate
import java.time.LocalTime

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
    val loadFrac = if (capacity > 0) load.backupWatts / capacity.toFloat() else 0f
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }

    ScreenColumn {
        // ---- Header: greeting, date, grid status ----
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${Fmt.day(today)}".uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                Text(greeting, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                GridStatus(online = open == null)
            }
            HeaderIconButton(Icons.Outlined.Tune, "My system") { nav.open(Routes.SETUP) }
        }

        // ---- Hero: backup gauge ----
        NavyCard(Modifier.clickable(role = Role.Button) { nav.open(Routes.BACKUP) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                RingGauge(
                    fraction = (backupH / 8.0).toFloat(),
                    fill = if (loadFrac > 1f) Color(0xFFFF8A65) else PB.Amber,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (backupH > 0) Fmt.hours(backupH).replace(" ", " ") else "—",
                            style = NumberStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), color = Color.White,
                        )
                        Text("backup", fontSize = 12.sp, color = PB.OnNavyMuted)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Estimated backup at your typical load", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted)
                    Text("${load.backupWatts} W", style = NumberStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold), color = PB.Amber)
                    Text("on ${load.onBackupCount} of ${load.totalCount} appliances", fontSize = 12.sp, color = PB.OnNavyMuted)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip("${s.inverterVa} VA")
                HeroChip("${s.batteryCount}×${s.batteryAh} Ah")
                HeroChip(s.batteryType.label.substringBefore(" ("))
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row {
                    Text("Inverter load", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted, modifier = Modifier.weight(1f))
                    Text("${load.backupWatts} / $capacity W · ${(loadFrac * 100).toInt()}%", style = NumberStyle.copy(fontSize = 12.sp), color = Color.White)
                }
                Meter(loadFrac, fill = if (loadFrac > 0.8f) Color(0xFFFF8A65) else PB.Amber)
            }
        }

        // ---- Primary action: outage timer ----
        OutageButton(
            running = open != null,
            elapsed = open?.let { Fmt.clock((now - it.startMillis) / 1000) },
        ) {
            if (open == null) vm.startOutage(OutageType.UNSCHEDULED)
            nav.go(Routes.OUTAGES) // urgent action: never interrupted by an ad
        }

        // ---- Next cut ----
        if (next != null) {
            val mins = ((next.startMillis - now) / 60000).toInt()
            val covered = backupH * 60 >= next.cut.lengthMinutes
            Banner(
                "Next cut ${Fmt.time(next.startMillis)} – ${Fmt.minuteOfDay(next.cut.endMinute)} · in ${Fmt.hours(mins / 60.0)} · " +
                    if (covered) "your backup covers it" else "backup may run out",
                if (covered) Tone.Warn else Tone.Bad, Icons.Outlined.Schedule,
            ) { nav.open(Routes.SCHEDULE) }
        } else {
            Banner("Add your area’s load-shedding schedule to get a reminder before each cut.", Tone.Info, Icons.Outlined.Schedule) { nav.open(Routes.SCHEDULE) }
        }

        // ---- Essentials setup nudge ----
        val context = LocalContext.current
        var tick by remember { mutableIntStateOf(0) }
        LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
        val setup = remember(s, cuts.isNotEmpty(), tick) { setupStatus(context, s, cuts.isNotEmpty()) }
        if (setup.done < setup.total) {
            Banner(
                "Finish setup (${setup.done} of ${setup.total}): detect cuts automatically, add the widget and make alerts reliable.",
                Tone.Good, Icons.Outlined.TaskAlt,
            ) { nav.switchTo(Routes.ESSENTIALS) }
        }

        // ---- Month stats ----
        SectionTitle("This month") { TextLink("Insights") { nav.open(Routes.INSIGHTS) } }
        StatStrip(
            listOf(
                Triple("${month.count}", "outages", PB.Ink),
                Triple(Fmt.millis(month.totalMs), "without grid", PB.Ink),
                Triple("${(month.coveredFraction * 100).toInt()}%", "backed up", PB.Good),
            )
        )

        // ---- Featured tools ----
        SectionTitle("Plan smarter")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureCard(
                Icons.Outlined.Bolt, "What can I run?", "Pick loads, see how long backup lasts",
                PB.OutageBrush, Modifier.weight(1f), cta = "Plan",
            ) { nav.open(Routes.PLANNER) }
            FeatureCard(
                Icons.AutoMirrored.Outlined.ReceiptLong, "Energy & bill", "${Fmt.int(load.dailyWh / 1000 * 30)} units a month by appliance",
                PB.GoodBrush, Modifier.weight(1f), cta = "See bill",
            ) { nav.open(Routes.ENERGY) }
        }

        NativeAdCard()

        // ---- Calculators ----
        SectionTitle("Calculators")
        ToolGrid(
            listOf(
                ToolItem(Icons.Outlined.Lightbulb, "Load builder", "${load.totalCount} appliances") { nav.open(Routes.LOADS) },
                ToolItem(Icons.Outlined.Calculate, "Inverter size", "VA, battery, cables") { nav.open(Routes.SIZING) },
                ToolItem(Icons.Outlined.BatteryChargingFull, "Backup time", "How long it lasts", PB.GoodInk, PB.GoodSoft) { nav.open(Routes.BACKUP) },
                ToolItem(Icons.Outlined.WbSunny, "Solar size", "Panels, MPPT, roof", PB.AmberInk, PB.AmberSoft) { nav.open(Routes.SOLAR) },
                ToolItem(Icons.Outlined.Insights, "Insights", "Patterns & reports") { nav.open(Routes.INSIGHTS) },
                ToolItem(Icons.AutoMirrored.Outlined.MenuBook, "Buying guide", "Battery & inverter tips") { nav.open(Routes.GUIDE) },
            )
        )

        Banner(
            if (s.batteryType.needsWater) "Battery care: check the distilled water level and your maintenance tasks." else "Battery care: see your health estimate and maintenance tasks.",
            Tone.Info, Icons.Outlined.WaterDrop,
        ) { nav.open(Routes.BATTERY) }
    }
}

@Composable
private fun GridStatus(online: Boolean) {
    val (bg, fg, label) = if (online) Triple(Color(0x332FD39A), Color(0xFF7CF0C2), "Grid ON") else Triple(Color(0x40FF6B3D), Color(0xFFFFB59A), "Outage in progress")
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(fg))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}

@Composable
private fun OutageButton(running: Boolean, elapsed: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 76.dp)
            .shadow(if (PB.isDark) 0.dp else 8.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x40D1410C), spotColor = Color(0x55D1410C))
            .clip(RoundedCornerShape(22.dp)).background(PB.OutageBrush)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(if (running) Icons.Outlined.Timer else Icons.Outlined.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Column(Modifier.weight(1f)) {
            if (running && elapsed != null) {
                Text("Outage running · $elapsed", style = NumberStyle.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold), color = Color.White)
                Text("Tap to view, add a note or stop", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            } else {
                Text("Power went out?", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("One tap starts the outage timer", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White)
    }
}

private class ToolItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val tint: Color = PB.Navy,
    val badge: Color = PB.Info,
    val onClick: () -> Unit,
)

@Composable
private fun ToolGrid(items: List<ToolItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { t -> ToolTile(t.icon, t.title, t.subtitle, Modifier.weight(1f), tint = t.tint, badge = t.badge, onClick = t.onClick) }
                if (row.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}
