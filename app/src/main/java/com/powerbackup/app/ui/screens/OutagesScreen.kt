@file:OptIn(ExperimentalMaterial3Api::class)

package com.powerbackup.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Power
import androidx.compose.material.icons.outlined.PowerOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.text.format.DateFormat
import androidx.compose.material.icons.outlined.Checklist
import com.powerbackup.app.R
import com.powerbackup.app.data.Outage
import com.powerbackup.app.data.OutageType
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.components.StatusBadge
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.AppTheme
import com.powerbackup.app.ui.theme.NumberStyle
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@Composable
fun OutagesScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val outages by vm.outages.collectAsState()
    val load by vm.loadSummary.collectAsState()
    val now by rememberNow()
    var filter by rememberSaveable { mutableStateOf(0) }
    var newType by rememberSaveable { mutableStateOf(OutageType.UNSCHEDULED) }
    var editing by remember { mutableStateOf<Outage?>(null) }
    var adding by remember { mutableStateOf(false) }
    val startOutage = rememberNotificationPermission { vm.startOutage(newType) }

    val backupH = PowerCalc.backupHours(s, load.backupWatts)
    val backupMs = (backupH * 3_600_000).toLong()
    val realMs = (PowerCalc.realisticHours(s, load.backupWatts) * 3_600_000).toLong()
    val open = outages.firstOrNull { it.endMillis == null }

    AppScreen(
        title = stringResource(R.string.outages_title),
        actions = {
            IconButton(onClick = { nav.open(Routes.SCHEDULE) }) { Icon(Icons.Outlined.CalendarMonth, contentDescription = stringResource(R.string.schedule_title)) }
            IconButton(onClick = { nav.open(Routes.INSIGHTS) }) { Icon(Icons.Outlined.Insights, contentDescription = stringResource(R.string.insights_title)) }
        },
    ) {
        AnimatedContent(open, contentKey = { it?.id }, label = "outageCard") { current ->
            if (current != null) {
                val elapsed = now - current.startMillis
                val leftMs = (realMs - elapsed).coerceAtLeast(0)
                AppCard(color = AppTheme.colors.outage, contentColor = AppTheme.colors.onOutage, padding = 18.dp) {
                    Text(stringResource(R.string.outages_since, Fmt.time(current.startMillis)), style = MaterialTheme.typography.labelLarge)
                    Text(Fmt.clock(elapsed / 1000), style = NumberStyle.copy(fontSize = 46.sp))
                    Row {
                        Text(stringResource(R.string.outages_backup_left, load.backupWatts), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onOutageMuted, modifier = Modifier.weight(1f))
                        Text(
                            when {
                                load.backupWatts <= 0 -> stringResource(R.string.no_loads_on)
                                leftMs > 0 -> Fmt.millis(leftMs)
                                else -> stringResource(R.string.ran_out)
                            },
                            style = NumberStyle.copy(fontSize = 13.sp),
                        )
                    }
                    Meter(if (realMs > 0) leftMs / realMs.toFloat() else 0f, track = Color.White.copy(alpha = 0.25f), fill = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.stopOutage() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AppTheme.colors.outage),
                        ) { Text(stringResource(R.string.outages_power_back)) }
                        OutlinedButton(
                            onClick = { editing = current }, modifier = Modifier.heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        ) { Text(stringResource(R.string.outages_add_note)) }
                    }
                    Row {
                        TextButton(onClick = { nav.open(Routes.PLANNER) }, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                            Icon(Icons.Outlined.PowerOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.planner_title), Modifier.padding(start = 8.dp))
                        }
                        TextButton(onClick = { nav.open(Routes.PREP) }, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                            Icon(Icons.Outlined.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.prep_title), Modifier.padding(start = 8.dp))
                        }
                    }
                }
            } else {
                AppCard {
                    StatusBadge(stringResource(R.string.status_grid_on), Tone.Good)
                    Segmented(listOf(stringResource(R.string.outage_unplanned), stringResource(R.string.outage_planned)), newType, { newType = it })
                    Button(
                        onClick = { startOutage() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppTheme.colors.outage, contentColor = AppTheme.colors.onOutage),
                    ) {
                        Icon(Icons.Outlined.Power, contentDescription = null)
                        Text(stringResource(R.string.outages_start), Modifier.padding(start = 8.dp))
                    }
                    BodyMuted(stringResource(R.string.outages_widget_hint))
                }
            }
        }

        Pills(listOf(stringResource(R.string.outages_all), stringResource(R.string.outage_planned), stringResource(R.string.outage_unplanned), stringResource(R.string.outages_not_covered)), filter) { filter = it }

        val shown = outages.filter { o ->
            when (filter) {
                1 -> o.type == OutageType.SCHEDULED
                2 -> o.type == OutageType.UNSCHEDULED
                3 -> o.durationMillis(now) > backupMs
                else -> true
            }
        }
        if (shown.isEmpty()) {
            AppCard {
                Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(if (outages.isEmpty()) R.string.outages_empty else R.string.outages_no_match), style = MaterialTheme.typography.titleSmall)
                BodyMuted(stringResource(R.string.outages_empty_hint))
            }
        }
        val zone = ZoneId.systemDefault()
        shown.groupBy { Instant.ofEpochMilli(it.startMillis).atZone(zone).toLocalDate() }.forEach { (day, list) ->
            Row(Modifier.padding(top = 4.dp)) {
                val label = if (day == LocalDate.now()) stringResource(R.string.outages_today, Fmt.day(day)) else Fmt.day(day)
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Text(Fmt.millis(list.sumOf { it.durationMillis(now) }), style = NumberStyle.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Card(
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                list.forEachIndexed { i, o ->
                    if (i > 0) Hairline(Modifier.padding(horizontal = 16.dp))
                    val dur = o.durationMillis(now)
                    ListItem(
                        headlineContent = { Text(Fmt.time(o.startMillis) + " – " + (o.endMillis?.let { Fmt.time(it) } ?: stringResource(R.string.outages_ongoing))) },
                        supportingContent = {
                            Text(stringResource(OutageType.label(o.type)) + (if (o.note.isNotBlank()) " · “${o.note}”" else ""), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        trailingContent = {
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(Fmt.millis(dur), style = NumberStyle.copy(fontSize = 14.sp))
                                when {
                                    o.endMillis == null -> StatusBadge(stringResource(R.string.outages_running), Tone.Warn)
                                    dur <= backupMs -> StatusBadge(stringResource(R.string.outages_covered), Tone.Good)
                                    else -> StatusBadge(stringResource(R.string.outages_short, Fmt.millis(dur - backupMs)), Tone.Bad)
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable(role = Role.Button) { editing = o },
                    )
                }
            }
        }

        SecondaryButton(stringResource(R.string.outages_add_past), { adding = true }, Modifier.fillMaxWidth(), icon = Icons.Outlined.Add)
    }

    editing?.let { o ->
        EditOutageDialog(
            outage = o,
            onDismiss = { editing = null },
            onSave = { vm.updateOutage(it); editing = null },
            onDelete = { vm.deleteOutage(o); editing = null },
        )
    }
    if (adding) {
        AddOutageDialog(onDismiss = { adding = false }, onAdd = { vm.addOutage(it); adding = false })
    }
}

@Composable
private fun EditOutageDialog(outage: Outage, onDismiss: () -> Unit, onSave: (Outage) -> Unit, onDelete: () -> Unit) {
    var type by remember { mutableStateOf(outage.type) }
    var note by remember { mutableStateOf(outage.note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.outages_edit_title, Fmt.full(outage.startMillis))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Segmented(listOf(stringResource(R.string.outage_unplanned), stringResource(R.string.outage_planned)), type, { type = it })
                OutlinedTextField(note, { note = it.take(80) }, label = { Text(stringResource(R.string.outages_note)) }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium)
                TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Icon(Icons.Outlined.Delete, contentDescription = null)
                    Text(stringResource(R.string.outages_delete), Modifier.padding(start = 8.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(outage.copy(type = type, note = note.trim())) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun AddOutageDialog(onDismiss: () -> Unit, onAdd: (Outage) -> Unit) {
    var date by remember { mutableStateOf(LocalDate.now()) }
    var pickDate by remember { mutableStateOf(false) }
    val time = rememberTimePickerState(initialHour = LocalTime.now().hour, initialMinute = 0, is24Hour = DateFormat.is24HourFormat(LocalContext.current))
    var minutes by remember { mutableStateOf(60.0) }
    var type by remember { mutableStateOf(OutageType.UNSCHEDULED) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.outages_add_past)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(Fmt.day(date), Modifier.padding(start = 8.dp))
                }
                Text(stringResource(R.string.outages_started_at), style = MaterialTheme.typography.titleSmall)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimeInput(state = time) }
                NumberField(stringResource(R.string.outages_lasted), minutes, { minutes = it }, Modifier.fillMaxWidth(), suffix = "min")
                Segmented(listOf(stringResource(R.string.outage_unplanned), stringResource(R.string.outage_planned)), type, { type = it })
            }
        },
        confirmButton = {
            TextButton(enabled = minutes >= 1, onClick = {
                val start = LocalDateTime.of(date, LocalTime.of(time.hour, time.minute))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                onAdd(Outage(startMillis = start, endMillis = start + (minutes * 60_000).toLong(), type = type))
            }) { Text(stringResource(R.string.add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )

    if (pickDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    pickDate = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = state) }
    }
}
