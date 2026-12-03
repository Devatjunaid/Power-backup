package com.powerbackup.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.Outage
import com.powerbackup.app.data.OutageType
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.SizingResult
import java.io.File

/** Builds shareable PDF / CSV files in the cache directory and hands them to the share sheet. */
object ReportExporter {

    private class PdfWriter(private val title: String) {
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
            c.drawText("PowerBackup · page $pageNo", margin, pageH - 24f, mutedPaint)
        }

        private fun ensure(space: Float) { if (y + space > pageH - 48) newPage() }

        fun heading(text: String) { ensure(30f); y += 6; page!!.canvas.drawText(text, margin, y, headPaint); y += 18 }
        /** Draws [text], wrapping on word boundaries so long notes never run off the page. */
        fun line(text: String, muted: Boolean = false) {
            val paint = if (muted) mutedPaint else bodyPaint
            wrap(text, paint, pageW - 2 * margin).forEach { part ->
                ensure(16f)
                page!!.canvas.drawText(part, margin, y, paint)
                y += 16
            }
        }

        private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
            if (paint.measureText(text) <= maxWidth) return listOf(text)
            val indent = text.takeWhile { it == ' ' }
            val out = mutableListOf<String>()
            var cur = StringBuilder()
            for (word in text.trim().split(' ')) {
                val candidate = if (cur.isEmpty()) indent + word else "$cur $word"
                if (paint.measureText(candidate) <= maxWidth || cur.isEmpty()) {
                    cur = StringBuilder(candidate)
                } else {
                    out += cur.toString()
                    cur = StringBuilder(indent + word)
                }
            }
            if (cur.isNotEmpty()) out += cur.toString()
            return out
        }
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
        val closed = outages.filter { it.endMillis != null }.sortedBy { it.startMillis }
        val w = PdfWriter("Power outage report")
        w.line("Generated ${Fmt.full(System.currentTimeMillis())}", muted = true)
        if (area.isNotBlank()) w.line("Location / feeder: $area")
        val total = closed.sumOf { it.durationMillis() }
        w.heading("Summary")
        w.line("Outages recorded: ${closed.size}")
        w.line("Total time without grid power: ${Fmt.millis(total)}")
        if (closed.isNotEmpty()) {
            w.line("Average outage: ${Fmt.millis(total / closed.size)}")
            w.line("Longest outage: ${Fmt.millis(closed.maxOf { it.durationMillis() })}")
            w.line("Period: ${Fmt.full(closed.first().startMillis)} to ${Fmt.full(closed.maxOf { it.endMillis!! })}")
        }
        w.line("Home backup: ${settings.inverterVa} VA inverter, ${settings.batteryCount} × ${settings.batteryAh} Ah ${settings.batteryType.label} (~${Fmt.hours(backupHours)} at typical load)", muted = true)
        w.heading("Outage log")
        val widths = listOf(170f, 170f, 80f, 80f)
        w.row(listOf("Started", "Ended", "Duration", "Type"), widths, bold = true)
        closed.forEach { o ->
            w.row(listOf(Fmt.full(o.startMillis), Fmt.full(o.endMillis!!), Fmt.millis(o.durationMillis()), OutageType.label(o.type)), widths)
            if (o.note.isNotBlank()) w.line("    Note: ${o.note}", muted = true)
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
                val end = o.endMillis?.let { Fmt.full(it) } ?: "ongoing"
                val note = o.note.replace("\"", "\"\"")
                out.write("\"${Fmt.full(o.startMillis)}\",\"$end\",${o.durationMillis() / 60000},${OutageType.label(o.type)},\"$note\"\n")
            }
        }
        return uriFor(context, file)
    }

    fun sizingPlanPdf(context: Context, loadWatts: Int, hours: Double, chemistry: String, r: SizingResult, s: AppSettings): Uri {
        val w = PdfWriter("Inverter & battery plan")
        w.line("Generated ${Fmt.full(System.currentTimeMillis())}", muted = true)
        w.heading("Requirement")
        w.line("Backup load: $loadWatts W")
        w.line("Backup wanted: ${Fmt.hours(hours)}")
        w.line("Battery chemistry: $chemistry")
        w.heading("Recommended system")
        w.line("Inverter: ${r.inverterVa} VA pure sine (minimum ${r.minVa} VA)")
        w.line("Battery: ${r.battery.count} × ${r.battery.ah} Ah at ${r.battery.systemVoltage} V system (${r.battery.storedWh} Wh stored)")
        w.line("DC current: ${Fmt.num(r.dcAmps)} A · battery cable ${r.cableMm2} mm² · DC fuse ${r.fuseAmps} A")
        w.heading("How it was calculated")
        w.line("Inverter VA = load ÷ power factor ${s.powerFactor} × (1 + ${s.headroomPercent}% headroom)")
        w.line("Energy = $loadWatts W × ${Fmt.num(hours)} h = ${r.energyWh} Wh")
        w.line("Battery Wh = energy ÷ (usable depth × inverter efficiency ${s.inverterEfficiency}%) = ${r.battery.requiredWh} Wh")
        w.line("Battery sizes are rounded up to the nearest standard rating.", muted = true)
        w.line("Have a qualified electrician confirm wiring and protection before installation.", muted = true)
        val file = File(reportsDir(context), "backup-plan.pdf")
        w.finish(file)
        return uriFor(context, file)
    }
}
