package com.powerbackup.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.AdManager
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.ads.findActivity
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.OutageAnalytics
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.export.ReportExporter
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.PrimaryButton
import com.powerbackup.app.ui.components.RewardGateDialog
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.components.StatTile
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.theme.PB
import java.time.LocalDate
import kotlin.math.ceil

private enum class Export { PDF, CSV }

@Composable
fun InsightsScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val outages by vm.outages.collectAsState()
    val load by vm.loadSummary.collectAsState()
    val context = LocalContext.current
    var period by rememberSaveable { mutableStateOf(1) }
    var gate by remember { mutableStateOf<Export?>(null) }

    val today = LocalDate.now()
    val from = when (period) {
        0 -> today.minusDays(6)
        1 -> today.withDayOfMonth(1)
        else -> today.minusDays(89)
    }
    val backupH = PowerCalc.backupHours(s, load.backupWatts)
    val st = OutageAnalytics.stats(outages, backupH, from, today)

    ScreenColumn {
        ScreenHeader("Insights", subtitle = "${Fmt.day(from)} – ${Fmt.day(today)}", onBack = { nav.back() })
        Segmented(listOf("7 days", Fmt.month(today).substringBefore(' '), "90 days"), period, { period = it })

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatTile("${st.count}", "outages", Modifier.weight(1f))
            StatTile(Fmt.num(st.totalMs / 3_600_000.0) + "h", "total off", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatTile(Fmt.millis(st.avgMs), "average", Modifier.weight(1f))
            StatTile(Fmt.millis(st.longestMs), "longest", Modifier.weight(1f))
        }

        AppCard {
            Text("Hours without grid per day", style = MaterialTheme.typography.titleSmall)
            val days = st.perDayHours
            val maxH = ceil((days.maxOfOrNull { it.second } ?: 0.0).coerceAtLeast(1.0)).toFloat()
            val worst = days.maxByOrNull { it.second }
            Row(verticalAlignment = Alignment.Top) {
                Text("${maxH.toInt()}h", style = NumberStyle.copy(fontSize = 10.sp), color = PB.Muted)
                Canvas(
                    Modifier.weight(1f).height(140.dp).semantics { contentDescription = "Bar chart of daily hours without grid power" }
                ) {
                    val n = days.size.coerceAtLeast(1)
                    val gap = if (n > 40) 1.dp.toPx() else 4.dp.toPx()
                    val bw = (size.width - gap * (n - 1)) / n
                    drawLine(PB.LineSoft, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1f)
                    drawLine(Color(0xFFC4C8C0), Offset(0f, size.height), Offset(size.width, size.height), 1.5f)
                    days.forEachIndexed { i, (_, h) ->
                        val bh = (h / maxH * size.height).toFloat()
                        if (bh > 0) drawRoundRect(
                            if (worst != null && h == worst.second && h > 0) Color(0xFFE46A2E) else PB.Navy,
                            topLeft = Offset(i * (bw + gap), size.height - bh),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(minOf(3.dp.toPx(), bw / 2)),
                        )
                    }
                }
            }
            if (worst != null && worst.second > 0) {
                Text("Worst day: ${Fmt.day(worst.first)} — ${Fmt.hours(worst.second)}", fontSize = 12.sp, color = PB.Muted)
            }
        }

        AppCard {
            Text("When outages happen", style = MaterialTheme.typography.titleSmall)
            val freq = st.hourFrequency
            val maxF = (freq.maxOrNull() ?: 0).coerceAtLeast(1)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                freq.forEach { f ->
                    Box(
                        Modifier.weight(1f).height(28.dp).clip(RoundedCornerShape(3.dp))
                            .background(if (f == 0) PB.LineSoft else lerp(Color(0xFFC9D3E0), PB.Navy, f / maxF.toFloat()))
                    )
                }
            }
            Row {
                listOf("12 AM", "6 AM", "12 PM", "6 PM", "11 PM").forEachIndexed { i, l ->
                    Text(l, style = NumberStyle.copy(fontSize = 10.sp), color = PB.Muted, modifier = Modifier.weight(1f))
                }
            }
            val top = freq.withIndex().filter { it.value > 0 }.sortedByDescending { it.value }.take(2).map { it.index }.sorted()
            Text(
                if (top.isEmpty()) "Log a few outages to see your peak hours."
                else "Most often around " + top.joinToString(" and ") { Fmt.minuteOfDay(it * 60) } + ". Charge devices and fill water before then.",
                fontSize = 12.sp, color = PB.Muted,
            )
        }

        AppCard {
            Row {
                Text("Did my backup last?", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("${st.covered} / ${st.count}", style = NumberStyle.copy(fontSize = 15.sp), color = PB.Good)
            }
            Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (st.count == 0) Box(Modifier.weight(1f).height(12.dp).background(PB.LineSoft))
                if (st.covered > 0) Box(Modifier.weight(st.covered.toFloat()).height(12.dp).background(PB.Good))
                if (st.count - st.covered > 0) Box(Modifier.weight((st.count - st.covered).toFloat()).height(12.dp).background(Color(0xFFE46A2E)))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Legend(PB.Good, "Fully covered")
                Legend(Color(0xFFE46A2E), "Ran out · ${Fmt.millis(st.uncoveredMs)}")
            }
            if (st.count > st.covered && load.backupWatts > 0) {
                val ah = PowerCalc.batteryToCover(s, load.backupWatts, st.longestMs / 3_600_000.0)
                Banner("A ${s.batteryCount} × $ah Ah battery bank would have covered every outage in this period.", Tone.Warn) { nav.open(Routes.SIZING) }
            }
        }

        NativeAdCard(large = true)

        Text("Reports", style = MaterialTheme.typography.titleSmall)
        Text("Share a dated outage report with your electricity company, landlord or society.", fontSize = 13.sp, color = PB.Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Report PDF", { gate = Export.PDF }, Modifier.weight(1.3f), icon = Icons.Outlined.Lock)
            SecondaryButton("CSV", { gate = Export.CSV }, Modifier.weight(1f), icon = Icons.Outlined.TableChart)
        }
    }

    gate?.let { kind ->
        RewardGateDialog(
            feature = if (kind == Export.PDF) "outage report" else "CSV export",
            description = if (kind == Export.PDF) "A complaint-ready PDF with every outage’s date, time and duration, plus totals."
            else "A spreadsheet of your full outage log for Excel or Google Sheets.",
            onDismiss = { gate = null },
            onWatch = {
                gate = null
                AdManager.showRewarded(context.findActivity(), onReward = {
                    val inRange = OutageAnalytics.inRange(outages, from, today)
                    if (kind == Export.PDF) {
                        val uri = ReportExporter.outageReportPdf(context, inRange, s, backupH, "")
                        ReportExporter.share(context, uri, "application/pdf", "Power outage report")
                    } else {
                        val uri = ReportExporter.outageCsv(context, inRange)
                        ReportExporter.share(context, uri, "text/csv", "Outage log")
                    }
                })
            },
        )
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(label, fontSize = 12.sp, color = Color(0xFF4A515B), fontWeight = FontWeight.Normal)
    }
}
