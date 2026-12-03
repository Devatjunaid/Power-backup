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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.AdManager
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.ads.findActivity
import com.powerbackup.app.R
import com.powerbackup.app.data.SystemKind
import com.powerbackup.app.domain.Describe
import androidx.compose.ui.res.stringResource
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
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.components.StatTile
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.theme.AppTheme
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

    val barColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val highlight = AppTheme.colors.chartHighlight
    val emptyCell = MaterialTheme.colorScheme.surfaceContainerHighest
    val heatLow = MaterialTheme.colorScheme.primaryContainer
    val good = AppTheme.colors.good
    val chartDesc = stringResource(R.string.insights_chart_desc)
    val pdfTitle = stringResource(R.string.pdf_report_title)
    val csvTitle = stringResource(R.string.outages_title)

    AppScreen(title = stringResource(R.string.insights_title), subtitle = "${Fmt.day(from)} – ${Fmt.day(today)}", onBack = { nav.back() }) {
        Segmented(listOf(stringResource(R.string.insights_7_days), Fmt.monthName(today), stringResource(R.string.insights_90_days)), period, { period = it })

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("${st.count}", stringResource(R.string.stat_outages), Modifier.weight(1f))
            StatTile(Fmt.num(st.totalMs / 3_600_000.0) + " h", stringResource(R.string.insights_total_off), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(Fmt.millis(st.avgMs), stringResource(R.string.insights_average), Modifier.weight(1f))
            StatTile(Fmt.millis(st.longestMs), stringResource(R.string.insights_longest), Modifier.weight(1f))
        }

        AppCard {
            Text(stringResource(R.string.insights_hours_per_day), style = MaterialTheme.typography.titleSmall)
            val days = st.perDayHours
            val maxH = ceil((days.maxOfOrNull { it.second } ?: 0.0).coerceAtLeast(1.0)).toFloat()
            val worst = days.maxByOrNull { it.second }
            Row(verticalAlignment = Alignment.Top) {
                Text("${maxH.toInt()} h", style = NumberStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Canvas(
                    Modifier.weight(1f).height(140.dp).semantics { contentDescription = chartDesc }
                ) {
                    val n = days.size.coerceAtLeast(1)
                    val gap = if (n > 40) 1.dp.toPx() else 4.dp.toPx()
                    val bw = (size.width - gap * (n - 1)) / n
                    drawLine(gridColor.copy(alpha = 0.5f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1f)
                    drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), 1.5f)
                    days.forEachIndexed { i, (_, h) ->
                        val bh = (h / maxH * size.height).toFloat()
                        if (bh > 0) drawRoundRect(
                            if (worst != null && h == worst.second && h > 0) highlight else barColor,
                            topLeft = Offset(i * (bw + gap), size.height - bh),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(minOf(4.dp.toPx(), bw / 2)),
                        )
                    }
                }
            }
            if (worst != null && worst.second > 0) {
                BodyMuted(stringResource(R.string.insights_worst_day, Fmt.day(worst.first), Fmt.hours(worst.second)))
            }
        }

        AppCard {
            Text(stringResource(R.string.insights_when), style = MaterialTheme.typography.titleSmall)
            val freq = st.hourFrequency
            val maxF = (freq.maxOrNull() ?: 0).coerceAtLeast(1)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                freq.forEach { f ->
                    Box(
                        Modifier.weight(1f).height(28.dp).clip(RoundedCornerShape(4.dp))
                            .background(if (f == 0) emptyCell else lerp(heatLow, barColor, f / maxF.toFloat()))
                    )
                }
            }
            Row {
                listOf(0, 6, 12, 18, 23).map { Fmt.hourLabel(it) }.forEach { l ->
                    Text(l, style = NumberStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                }
            }
            val top = freq.withIndex().filter { it.value > 0 }.sortedByDescending { it.value }.take(2).map { it.index }.sorted()
            BodyMuted(
                if (top.isEmpty()) stringResource(R.string.insights_peak_empty)
                else stringResource(R.string.insights_peak, top.joinToString(" · ") { Fmt.minuteOfDay(it * 60) })
            )
        }

        AppCard {
            Row {
                Text(stringResource(R.string.insights_did_it_last), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("${st.covered} / ${st.count}", style = NumberStyle.copy(fontSize = 15.sp), color = good)
            }
            Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (st.count == 0) Box(Modifier.weight(1f).height(12.dp).background(emptyCell))
                if (st.covered > 0) Box(Modifier.weight(st.covered.toFloat()).height(12.dp).background(good))
                if (st.count - st.covered > 0) Box(Modifier.weight((st.count - st.covered).toFloat()).height(12.dp).background(highlight))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Legend(good, stringResource(R.string.insights_covered))
                Legend(highlight, stringResource(R.string.insights_ran_out, Fmt.millis(st.uncoveredMs)))
            }
            if (st.count > st.covered && load.backupWatts > 0) {
                val longestH = st.longestMs / 3_600_000.0
                val msg = when (s.systemKind) {
                    SystemKind.INVERTER -> stringResource(R.string.insights_would_cover_bank, s.batteryCount, PowerCalc.batteryToCover(s, load.backupWatts, longestH))
                    SystemKind.GENERATOR -> stringResource(R.string.insights_would_cover_fuel, Describe.fuel(PowerCalc.fuelLph(s, load.backupWatts) * longestH, s.units))
                    else -> stringResource(R.string.insights_would_cover_storage, Fmt.energy(PowerCalc.storageToCover(s, load.backupWatts, longestH).toDouble()))
                }
                Banner(msg, Tone.Warn) { nav.switchTo(Routes.SIZING) }
            }
        }

        NativeAdCard(large = true)

        SectionTitle(stringResource(R.string.insights_reports))
        BodyMuted(stringResource(R.string.insights_reports_sub))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(stringResource(R.string.insights_report_pdf), { gate = Export.PDF }, Modifier.weight(1.3f), icon = Icons.Outlined.Lock)
            SecondaryButton("CSV", { gate = Export.CSV }, Modifier.weight(1f), icon = Icons.Outlined.TableChart)
        }
    }

    gate?.let { kind ->
        RewardGateDialog(
            feature = stringResource(if (kind == Export.PDF) R.string.insights_pdf_feature else R.string.insights_csv_feature),
            description = stringResource(if (kind == Export.PDF) R.string.insights_pdf_desc else R.string.insights_csv_desc),
            onDismiss = { gate = null },
            onWatch = {
                gate = null
                AdManager.showRewarded(context.findActivity(), onReward = {
                    val inRange = OutageAnalytics.inRange(outages, from, today)
                    if (kind == Export.PDF) {
                        val uri = ReportExporter.outageReportPdf(context, inRange, s, backupH, "")
                        ReportExporter.share(context, uri, "application/pdf", pdfTitle)
                    } else {
                        val uri = ReportExporter.outageCsv(context, inRange)
                        ReportExporter.share(context, uri, "text/csv", csvTitle)
                    }
                })
            },
        )
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
