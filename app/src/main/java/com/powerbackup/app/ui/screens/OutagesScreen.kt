@file:OptIn(ExperimentalMaterial3Api::class)

package com.powerbackup.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Power
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.data.Outage
import com.powerbackup.app.data.OutageType
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.HeaderIconButton
import com.powerbackup.app.ui.components.RingGauge
import com.powerbackup.app.ui.components.CardShape
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.Meter
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.components.StatusBadge
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.components.surface
import com.powerbackup.app.ui.theme.PB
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

    val backupH = PowerCalc.backupHours(s, load.backupWatts)
    val backupMs = (backupH * 3_600_000).toLong()
    val open = outages.firstOrNull { it.endMillis == null }

    ScreenColumn {
        ScreenHeader("Outage log") {
            HeaderIconButton(Icons.Outlined.Insights, "Insights") { nav.open(Routes.INSIGHTS) }
        }

        if (open != null) {
            val elapsed = now - open.startMillis
            val leftMs = (backupMs - elapsed).coerceAtLeast(0)
            Column(
                Modifier.fillMaxWidth().clip(CardShape).background(PB.OutageBrush).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                    Text("  OUTAGE IN PROGRESS · SINCE ${Fmt.time(open.startMillis).uppercase()}", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    Text(
                        OutageType.label(open.type), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.2f)).padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    RingGauge(
                        fraction = if (backupMs > 0) leftMs / backupMs.toFloat() else 0f,
                        size = 112.dp, stroke = 10.dp,
                        track = Color.White.copy(alpha = 0.22f), fill = Color.White,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (leftMs > 0) Fmt.millis(leftMs) else "0m", style = NumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold), color = Color.White)
                            Text("left", fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Elapsed", fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                        Text(Fmt.clock(elapsed / 1000), style = NumberStyle.copy(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
                        Text(
                            if (leftMs > 0) "Backup est. until ${Fmt.time(open.startMillis + backupMs)} at ${load.backupWatts} W" else "Estimated backup has run out",
                            fontSize = 12.sp, color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { vm.stopOutage() }, // no interstitial on this urgent action
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp), shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = PB.palette.Outage),
                    ) { Text("Power is back", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { editing = open }, modifier = Modifier.heightIn(min = 50.dp), shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                    ) { Text("Add note", color = Color.White) }
                }
            }
            Banner("What can I keep running? Plan your loads for the time that's left.", Tone.Warn, Icons.Outlined.Bolt) { nav.go(Routes.PLANNER) }
            val fridgeLeft = open.startMillis + com.powerbackup.app.domain.FoodSafety.FRIDGE_SAFE_MS - now
            Banner(
                if (fridgeLeft > 0) "Fridge food stays safe for about ${Fmt.millis(fridgeLeft)} more. Keep the doors closed."
                else "4+ hours without power: throw out fridge meat, milk and leftovers that feel warm.",
                if (fridgeLeft > 0) Tone.Info else Tone.Bad, Icons.Outlined.Kitchen,
            ) { nav.switchTo(Routes.ESSENTIALS) }
        } else {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(PB.Good))
                    Text("  Grid ON", color = PB.Good, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text("Backup ${Fmt.hours(backupH)}", style = NumberStyle.copy(fontSize = 13.sp), color = PB.Muted)
                }
                Text("What kind of outage?", style = MaterialTheme.typography.titleSmall, color = PB.Ink)
                Segmented(listOf("Unscheduled", "Scheduled"), newType, { newType = it })
                Button(
                    onClick = { vm.startOutage(newType) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PB.Outage, contentColor = Color.White),
                ) {
                    Icon(Icons.Outlined.Power, contentDescription = null)
                    Text("  Power went out — start timer", fontWeight = FontWeight.Bold)
                }
                Text("You'll get a live timer in your notifications with a Power is back button.", fontSize = 12.sp, color = PB.Muted)
            }
        }

        NativeAdCard()

        Pills(listOf("All", "Scheduled", "Unscheduled", "Not covered"), filter) { filter = it }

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
                Text("No outages here yet", style = MaterialTheme.typography.titleSmall, color = PB.Ink)
                Text("Tap the red button when the power goes out. Every logged outage is checked against your backup.", color = PB.Muted, fontSize = 13.sp)
            }
        }
        val zone = ZoneId.systemDefault()
        shown.groupBy { Instant.ofEpochMilli(it.startMillis).atZone(zone).toLocalDate() }.forEach { (day, list) ->
            Row {
                val label = if (day == LocalDate.now()) "Today · ${Fmt.day(day)}" else Fmt.day(day)
                Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = PB.Muted, modifier = Modifier.weight(1f).padding(start = 6.dp))
                Text(Fmt.millis(list.sumOf { it.durationMillis(now) }), style = NumberStyle.copy(fontSize = 12.sp), color = PB.Muted)
            }
            Column(Modifier.fillMaxWidth().surface()) {
                list.forEachIndexed { i, o ->
                    if (i > 0) Hairline()
                    val dur = o.durationMillis(now)
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { editing = o }.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                Fmt.time(o.startMillis) + " – " + (o.endMillis?.let { Fmt.time(it) } ?: "ongoing"),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                OutageType.label(o.type) + (if (o.note.isNotBlank()) " · “${o.note}”" else ""),
                                fontSize = 12.sp, color = PB.Muted, maxLines = 1,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(Fmt.millis(dur), style = NumberStyle.copy(fontSize = 14.sp))
                            when {
                                o.endMillis == null -> StatusBadge("Running", Tone.Warn)
                                dur <= backupMs -> StatusBadge("Covered", Tone.Good)
                                else -> StatusBadge("${Fmt.millis(dur - backupMs)} unprotected", Tone.Bad)
                            }
                        }
                    }
                }
            }
        }

        SecondaryButton("Add a past outage", { adding = true }, Modifier.fillMaxWidth(), icon = Icons.Outlined.Add)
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
        title = { Text("Outage ${Fmt.full(outage.startMillis)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Segmented(listOf("Unscheduled", "Scheduled"), type, { type = it })
                OutlinedTextField(note, { note = it.take(80) }, label = { Text("Note (e.g. low voltage, fridge off)") }, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = PB.Outage)
                    Text("  Delete this outage", color = PB.Outage)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(outage.copy(type = type, note = note.trim())) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddOutageDialog(onDismiss: () -> Unit, onAdd: (Outage) -> Unit) {
    var date by remember { mutableStateOf(LocalDate.now()) }
    var pickDate by remember { mutableStateOf(false) }
    val time = rememberTimePickerState(initialHour = LocalTime.now().hour, initialMinute = 0, is24Hour = false)
    var minutes by remember { mutableStateOf(60.0) }
    var type by remember { mutableStateOf(OutageType.UNSCHEDULED) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a past outage") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) { Text("Date: ${Fmt.day(date)}", color = PB.Ink) }
                Text("Started at", style = MaterialTheme.typography.titleSmall)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimeInput(state = time) }
                NumberField("Lasted", minutes, { minutes = it }, Modifier.fillMaxWidth(), suffix = "minutes")
                Segmented(listOf("Unscheduled", "Scheduled"), type, { type = it })
            }
        },
        confirmButton = {
            TextButton(enabled = minutes >= 1, onClick = {
                val start = LocalDateTime.of(date, LocalTime.of(time.hour, time.minute))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                onAdd(Outage(startMillis = start, endMillis = start + (minutes * 60_000).toLong(), type = type))
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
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
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }
}
