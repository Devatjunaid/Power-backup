@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.powerbackup.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.data.ScheduledCut
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.ListCard
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.StatusBadge
import com.powerbackup.app.ui.components.ToggleRow
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.AppTheme
import com.powerbackup.app.ui.theme.NumberStyle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

@Composable
fun ScheduleScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val cuts by vm.cuts.collectAsState()
    val load by vm.loadSummary.collectAsState()
    val week = remember { (0L..6L).map { LocalDate.now().plusDays(it) } }
    var selected by rememberSaveable { mutableStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    val askNotify = rememberNotificationPermission { granted -> vm.setNotifications(granted) }

    val day = week[selected]
    val dayCuts = cuts.filter { it.dayOfWeek == day.dayOfWeek.value }
    // Cuts from the previous day that run past midnight also darken the start of this day.
    val prevDay = day.minusDays(1).dayOfWeek.value
    val spill = cuts.filter { it.dayOfWeek == prevDay && it.endMinute > 1440 }
    val backupMin = PowerCalc.realisticHours(s, load.backupWatts) * 60
    val gridColor = AppTheme.colors.goodContainer
    val cutColor = MaterialTheme.colorScheme.primary

    AppScreen(title = "Schedule", subtitle = "Weekly load-shedding cuts for your area", onBack = { nav.back() }) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            week.forEachIndexed { i, d ->
                val sel = i == selected
                val hasCut = cuts.any { it.dayOfWeek == d.dayOfWeek.value }
                Surface(
                    onClick = { selected = i },
                    modifier = Modifier.weight(1f).heightIn(min = 64.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0]), style = MaterialTheme.typography.labelSmall)
                        Text("${d.dayOfMonth}", style = NumberStyle.copy(fontSize = 16.sp))
                        Box(
                            Modifier.padding(top = 3.dp).size(5.dp).clip(CircleShape)
                                .background(if (hasCut) (if (sel) MaterialTheme.colorScheme.onPrimary else cutColor) else Color.Transparent)
                        )
                    }
                }
            }
        }

        AppCard {
            Canvas(Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(8.dp))) {
                drawRect(gridColor)
                fun bar(from: Int, to: Int) {
                    val x0 = from.coerceIn(0, 1440) / 1440f * size.width
                    val x1 = to.coerceIn(0, 1440) / 1440f * size.width
                    drawRect(cutColor, Offset(x0, 0f), Size((x1 - x0).coerceAtLeast(2f), size.height))
                }
                dayCuts.forEach { bar(it.startMinute, it.endMinute) }
                spill.forEach { bar(0, it.endMinute - 1440) }
            }
            Row {
                listOf("12 AM", "6 AM", "12 PM", "6 PM", "12 AM").forEach {
                    Text(it, style = NumberStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(gridColor))
                    BodyMuted("  Grid expected")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(cutColor))
                    BodyMuted("  Scheduled cut")
                }
            }
        }

        if (dayCuts.isEmpty()) {
            AppCard { BodyMuted("No cuts start on ${Fmt.day(day)}.") }
        }
        if (dayCuts.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                dayCuts.forEachIndexed { i, c ->
                    if (i > 0) Hairline(Modifier.padding(horizontal = 16.dp))
                    val short = (c.lengthMinutes - backupMin).toInt()
                    ListItem(
                        headlineContent = { Text("${Fmt.minuteOfDay(c.startMinute)} – ${Fmt.minuteOfDay(c.endMinute)}") },
                        supportingContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${Fmt.hours(c.lengthMinutes / 60.0)} · every ${day.dayOfWeek.getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0])}")
                                if (short > 0) StatusBadge("Short by ${Fmt.hours(short / 60.0)}", Tone.Bad) else StatusBadge("Backup covers it", Tone.Good)
                            }
                        },
                        trailingContent = {
                            IconButton(onClick = { vm.deleteCut(c) }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete cut") }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }
        SecondaryButton("Add a scheduled cut", { adding = true }, Modifier.fillMaxWidth(), icon = Icons.Outlined.Add)

        NativeAdCard()

        ListCard(
            title = "Alerts",
            rows = listOf<@Composable () -> Unit>(
                { ToggleRow("Remind me before a cut", "Charge phones, fill water", s.notifications) { on -> if (on) askNotify() else vm.setNotifications(false) } },
                {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Remind me", style = MaterialTheme.typography.bodyLarge)
                        val opts = listOf(5, 15, 30, 60)
                        Pills(opts.map { "$it min before" }, opts.indexOf(s.reminderMinutes)) { vm.setReminderMinutes(opts[it]) }
                    }
                },
                { ToggleRow("Warn if backup won’t last", "Suggests switching off heavy loads", s.warnBackupShort) { on -> vm.updateSettings { it.copy(warnBackupShort = on) } } },
            ),
        )
    }

    if (adding) {
        AddCutDialog(
            defaultDay = day.dayOfWeek.value,
            onDismiss = { adding = false },
            onAdd = { list -> list.forEach { vm.addCut(it) }; adding = false },
        )
    }
}

@Composable
private fun AddCutDialog(defaultDay: Int, onDismiss: () -> Unit, onAdd: (List<ScheduledCut>) -> Unit) {
    val start = rememberTimePickerState(initialHour = 18, initialMinute = 0, is24Hour = false)
    val end = rememberTimePickerState(initialHour = 19, initialMinute = 0, is24Hour = false)
    var days by remember { mutableStateOf(setOf(defaultDay)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add scheduled cut") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Repeats on", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { d ->
                        FilterChip(
                            selected = d.value in days,
                            onClick = { days = if (d.value in days) days - d.value else days + d.value },
                            label = { Text(d.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0])) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { days = (1..7).toSet() }) { Text("Every day") }
                    TextButton(onClick = { days = (1..5).toSet() }) { Text("Weekdays") }
                }
                Text("Starts", style = MaterialTheme.typography.titleSmall)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimeInput(state = start) }
                Text("Ends", style = MaterialTheme.typography.titleSmall)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimeInput(state = end) }
                BodyMuted("If it ends after midnight, it is saved as running into the next day.")
            }
        },
        confirmButton = {
            TextButton(enabled = days.isNotEmpty(), onClick = {
                val s = start.hour * 60 + start.minute
                var e = end.hour * 60 + end.minute
                if (e <= s) e += 1440
                onAdd(days.sorted().map { ScheduledCut(dayOfWeek = it, startMinute = s, endMinute = e) })
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
