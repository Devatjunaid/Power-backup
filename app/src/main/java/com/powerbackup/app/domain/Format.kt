package com.powerbackup.app.domain

import android.content.res.Resources
import android.text.format.DateFormat
import com.powerbackup.app.R
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.SystemKind
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Number, time and date formatting. Formatters are built per call from the current locale, so
 * changing the app language takes effect without a restart, and times follow the 12/24-hour habit
 * of that locale.
 */
object Fmt {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val locale: Locale get() = Locale.getDefault()

    private fun best(skeleton: String) = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    private fun timeFmt() = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)

    fun hours(h: Double): String {
        if (h.isNaN() || h.isInfinite() || h <= 0) return "–"
        val m = (h * 60).roundToLong()
        return if (m < 60) "${m}m" else "${m / 60}h ${(m % 60).toString().padStart(2, '0')}m"
    }

    fun millis(ms: Long): String {
        val m = (ms / 60000.0).roundToLong()
        return if (m < 60) "${m}m" else "${m / 60}h ${(m % 60).toString().padStart(2, '0')}m"
    }

    fun clock(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        return "%02d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60)
    }

    fun time(ms: Long): String = timeFmt().format(Instant.ofEpochMilli(ms).atZone(zone))
    fun day(date: LocalDate): String = best("EEEdMMM").format(date)
    fun month(date: LocalDate): String = best("MMMMyyyy").format(date)
    fun monthName(date: LocalDate): String = best("LLLL").format(date).replaceFirstChar { it.titlecase(locale) }
    fun full(ms: Long): String = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
        .format(Instant.ofEpochMilli(ms).atZone(zone))
    fun dateOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    /** Short hour label for chart axes: "6 PM" or "18", following the locale. */
    fun hourLabel(hour: Int): String = best("j").format(java.time.LocalTime.of(hour % 24, 0))

    fun minuteOfDay(minutes: Int): String {
        val m = ((minutes % 1440) + 1440) % 1440
        return timeFmt().format(LocalTime.of(m / 60, m % 60))
    }

    fun num(v: Double, decimals: Int = 1): String = "%.${decimals}f".format(locale, v)
    fun int(v: Number): String = "%,d".format(locale, v.toDouble().roundToInt())
    fun money(currency: String, v: Double): String {
        val amount = if (v != 0.0 && kotlin.math.abs(v) < 10) num(v, 2) else int(v)
        return if (currency.isBlank()) amount else "$currency $amount"
    }

    fun energy(wh: Double): String = if (wh >= 10_000) "${num(wh / 1000)} kWh" else "${int(wh)} Wh"
}

/** Localised descriptions that are needed both in Compose and in notifications, widgets and PDFs. */
object Describe {
    fun wiring(res: Resources, plan: BatteryPlan): String = when {
        plan.count <= 1 -> res.getString(R.string.wiring_single)
        plan.strings <= 1 -> res.getString(R.string.wiring_series, plan.series)
        else -> res.getString(R.string.wiring_strings, plan.strings, plan.series)
    }

    /** One-line summary of the backup system, e.g. "1100 VA inverter · 2 × 150 Ah". */
    fun system(res: Resources, s: AppSettings): String = when {
        !s.hasInverter -> res.getString(R.string.system_none)
        s.systemKind == SystemKind.INVERTER -> res.getString(R.string.system_inverter, s.inverterVa, s.batteryCount, s.batteryAh)
        s.systemKind == SystemKind.POWER_STATION -> res.getString(R.string.system_station, Fmt.energy(s.storageWh.toDouble()), Fmt.int(s.outputW))
        s.systemKind == SystemKind.HOME_BATTERY -> res.getString(R.string.system_home_battery, Fmt.num(s.storageWh / 1000.0), Fmt.int(s.outputW))
        else -> res.getString(R.string.system_generator, Fmt.int(s.genRatedW), res.getString(s.genFuel.label))
    }

    fun fuel(liters: Double, units: UnitSystem): String =
        "${Fmt.num(Units.fuelVolume(liters, units))} ${Units.fuelUnit(units)}"
}
