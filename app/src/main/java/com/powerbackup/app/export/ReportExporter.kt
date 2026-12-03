package com.powerbackup.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.powerbackup.app.R
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.BatteryType
import com.powerbackup.app.domain.Describe
import com.powerbackup.app.domain.Units
import com.powerbackup.app.data.Outage
import com.powerbackup.app.data.OutageType
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.SizingResult
import java.io.File

/** Builds shareable PDF / CSV files in the cache directory and hands them to the share sheet. */
object ReportExporter {

    private class PdfWriter(private val title: String, private val pageLabel: String) {
        val doc = PdfDocument()
        private var page: PdfDocument.Page? = null
        private var y = 0f
        private var pageNo = 0
        private val pageW = 595
        private val pageH = 842
        private val margin = 48f

        private val titlePaint = Paint().apply { textSize = 20f; typeface = Typeface.DEFAULT_BOLD; color = Color.rgb(20, 35, 58) }
        private val headPaint = Paint().apply { textSize = 13f; typeface = Typeface.DEFAULT_BOLD; color = Color.rgb(20, 35, 58) }
        private val bodyPaint = Paint().apply { textSize = 11f; color = Color.rgb(18, 22, 28) }
        private val mutedPaint = Paint().apply { textSize = 9f; color = Color.rgb(90, 97, 107) }
        private val rulePaint = Paint().apply { color = Color.rgb(245, 179, 1); strokeWidth = 3f }

        init { newPage() }

        private fun newPage() {
            page?.let { doc.finishPage(it) }
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
            y = margin
            val c = page!!.canvas
            c.drawText(title, margin, y + 14, titlePaint)
            y += 26
            c.drawLine(margin, y, pageW - margin, y, rulePaint)
            y += 22
            c.drawText("PowerBackup · " + pageLabel.format(pageNo), margin, pageH - 24f, mutedPaint)
        }

        private fun ensure(space: Float) { if (y + space > pageH - 48) newPage() }

        fun heading(text: String) { ensure(30f); y += 6; page!!.canvas.drawText(text, margin, y, headPaint); y += 18 }
        fun line(text: String, muted: Boolean = false) { ensure(16f); page!!.canvas.drawText(text, margin, y, if (muted) mutedPaint else bodyPaint); y += 16 }
        fun row(cols: List<String>, widths: List<Float>, bold: Boolean = false) {
            ensure(16f)
            var x = margin
            val p = if (bold) headPaint else bodyPaint
            cols.forEachIndexed { i, t -> page!!.canvas.drawText(t, x, y, p); x += widths[i] }
            y += 16
        }

        fun finish(file: File) {
            page?.let { doc.finishPage(it) }
            page = null
            file.outputStream().use { doc.writeTo(it) }
            doc.close()
        }
    }

    private fun reportsDir(context: Context) = File(context.cacheDir, "reports").apply { mkdirs() }

    private fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)

    fun share(context: Context, uri: Uri, mime: String, subject: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun outageReportPdf(context: Context, outages: List<Outage>, settings: AppSettings, backupHours: Double, area: String): Uri {
        val c = context
        val closed = outages.filter { it.endMillis != null }.sortedBy { it.startMillis }
        val w = PdfWriter(c.getString(R.string.pdf_report_title), c.getString(R.string.pdf_page))
        w.line(c.getString(R.string.pdf_generated, Fmt.full(System.currentTimeMillis())), muted = true)
        if (area.isNotBlank()) w.line(c.getString(R.string.pdf_location, area))
        val total = closed.sumOf { it.durationMillis() }
        w.heading(c.getString(R.string.pdf_summary))
        w.line(c.getString(R.string.pdf_count, closed.size))
        w.line(c.getString(R.string.pdf_total, Fmt.millis(total)))
        if (closed.isNotEmpty()) {
            w.line(c.getString(R.string.pdf_average, Fmt.millis(total / closed.size)))
            w.line(c.getString(R.string.pdf_longest, Fmt.millis(closed.maxOf { it.durationMillis() })))
            w.line(c.getString(R.string.pdf_period, Fmt.full(closed.first().startMillis), Fmt.full(closed.last().endMillis!!)))
        }
        if (settings.hasInverter) {
            w.line(c.getString(R.string.pdf_home_backup, Describe.system(c.resources, settings), Fmt.hours(backupHours)), muted = true)
        }
        w.heading(c.getString(R.string.pdf_log))
        val widths = listOf(170f, 170f, 80f, 80f)
        w.row(listOf(c.getString(R.string.pdf_started), c.getString(R.string.pdf_ended), c.getString(R.string.pdf_duration), c.getString(R.string.pdf_type)), widths, bold = true)
        closed.forEach { o ->
            w.row(listOf(Fmt.full(o.startMillis), Fmt.full(o.endMillis!!), Fmt.millis(o.durationMillis()), c.getString(OutageType.label(o.type))), widths)
            if (o.note.isNotBlank()) w.line("    " + c.getString(R.string.pdf_note, o.note), muted = true)
        }
        val file = File(reportsDir(context), "outage-report.pdf")
        w.finish(file)
        return uriFor(context, file)
    }

    fun outageCsv(context: Context, outages: List<Outage>): Uri {
        val file = File(reportsDir(context), "outages.csv")
        file.bufferedWriter().use { out ->
            out.write("start,end,duration_minutes,type,note\n")
            outages.sortedBy { it.startMillis }.forEach { o ->
                val end = o.endMillis?.let { Fmt.full(it) } ?: ""
                val cells = listOf(Fmt.full(o.startMillis), end, (o.durationMillis() / 60000).toString(), context.getString(OutageType.label(o.type)), o.note)
                out.write(cells.joinToString(",") { csvCell(it) } + "\n")
            }
        }
        return uriFor(context, file)
    }

    /**
     * Quotes a CSV cell and neutralises spreadsheet formulas: text starting with = + - @ (or a tab/CR)
     * would otherwise run as a formula when the file is opened in Excel or Sheets.
     */
    private fun csvCell(raw: String): String {
        val safe = if (raw.isNotEmpty() && raw[0] in "=+-@\t\r" && raw.toDoubleOrNull() == null) "'$raw" else raw
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }

    fun sizingPlanPdf(context: Context, loadWatts: Int, hours: Double, type: BatteryType, r: SizingResult, s: AppSettings): Uri {
        val c = context
        val w = PdfWriter(c.getString(R.string.pdf_plan_title), c.getString(R.string.pdf_page))
        w.line(c.getString(R.string.pdf_generated, Fmt.full(System.currentTimeMillis())), muted = true)
        w.heading(c.getString(R.string.pdf_requirement))
        w.line(c.getString(R.string.pdf_load, loadWatts))
        w.line(c.getString(R.string.pdf_hours, Fmt.hours(hours)))
        w.line(c.getString(R.string.pdf_chemistry, c.getString(type.label)))
        w.heading(c.getString(R.string.size_recommended))
        w.line(c.getString(R.string.pdf_inverter, r.inverterVa, r.minVa))
        w.line(c.getString(R.string.pdf_battery, r.battery.count, r.battery.ah, r.battery.systemVoltage, r.battery.storedWh))
        w.line(c.getString(R.string.pdf_wiring, Describe.wiring(c.resources, r.battery)))
        val cable = Units.cable(r.cableMm2, s.units)
        val cableText = if (r.cableRuns > 1) c.getString(R.string.pdf_cable_runs, r.cableRuns, cable) else cable
        w.line(c.getString(R.string.pdf_dc, Fmt.num(r.dcAmps), cableText, r.fuseAmps))
        if (r.highCurrent) w.line(c.getString(R.string.pdf_high_current), muted = true)
        w.heading(c.getString(R.string.size_how))
        w.line(c.getString(R.string.pdf_step_va, s.powerFactor.toString(), s.headroomPercent))
        w.line(c.getString(R.string.pdf_step_energy, loadWatts, Fmt.num(hours), r.energyWh))
        w.line(c.getString(R.string.pdf_step_battery, s.inverterEfficiency, r.battery.requiredWh))
        w.line(c.getString(R.string.pdf_rounded), muted = true)
        w.line(c.getString(R.string.pdf_electrician), muted = true)
        val file = File(reportsDir(context), "backup-plan.pdf")
        w.finish(file)
        return uriFor(context, file)
    }
}
