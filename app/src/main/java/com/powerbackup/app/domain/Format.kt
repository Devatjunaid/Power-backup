package com.powerbackup.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object Fmt {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
    private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val fullFmt = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.getDefault())

    fun hours(h: Double): String {
        if (h.isNaN() || h.isInfinite() || h <= 0) return "—"
        val m = (h * 60).roundToLong()
        return "${m / 60}h ${(m % 60).toString().padStart(2, '0')}m"
    }

    fun millis(ms: Long): String {
        val m = (ms / 60000.0).roundToLong()
        return if (m < 60) "${m}m" else "${m / 60}h ${(m % 60).toString().padStart(2, '0')}m"
    }

    fun clock(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        return "%02d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60)
    }

    fun time(ms: Long): String = timeFmt.format(Instant.ofEpochMilli(ms).atZone(zone))
    fun day(date: LocalDate): String = dayFmt.format(date)
    fun month(date: LocalDate): String = monthFmt.format(date)
    fun full(ms: Long): String = fullFmt.format(Instant.ofEpochMilli(ms).atZone(zone))
    fun dateOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    fun minuteOfDay(minutes: Int): String {
        val m = ((minutes % 1440) + 1440) % 1440
        val h = m / 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "$h12:${(m % 60).toString().padStart(2, '0')} ${if (h < 12) "AM" else "PM"}"
    }

    fun num(v: Double, decimals: Int = 1): String = "%.${decimals}f".format(v)
    fun int(v: Number): String = "%,d".format(v.toDouble().roundToInt())
}
