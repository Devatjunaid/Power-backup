package com.powerbackup.app.domain

import com.powerbackup.app.data.Outage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class OutageStats(
    val count: Int,
    val totalMs: Long,
    val longestMs: Long,
    val covered: Int,
    val uncoveredMs: Long,
    val perDayHours: List<Pair<LocalDate, Double>>,
    val hourFrequency: IntArray,
) {
    val avgMs: Long get() = if (count == 0) 0 else totalMs / count
    val coveredFraction: Float get() = if (count == 0) 1f else covered / count.toFloat()
}

object OutageAnalytics {
    fun inRange(outages: List<Outage>, from: LocalDate, to: LocalDate): List<Outage> {
        val zone = ZoneId.systemDefault()
        val start = from.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = to.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return outages.filter { it.startMillis in start until end }
    }

    fun stats(all: List<Outage>, backupHours: Double, from: LocalDate, to: LocalDate, now: Long = System.currentTimeMillis()): OutageStats {
        val zone = ZoneId.systemDefault()
        val list = inRange(all, from, to)
        val backupMs = (backupHours * 3_600_000).toLong()
        val durations = list.map { it.durationMillis(now) }
        val days = generateSequence(from) { d -> d.plusDays(1).takeIf { !it.isAfter(to) } }.toList()
        val byDay = list.groupBy { Instant.ofEpochMilli(it.startMillis).atZone(zone).toLocalDate() }
        val hours = IntArray(24)
        list.forEach { o ->
            var t = o.startMillis
            val end = o.endMillis ?: now
            var guard = 0
            val seen = HashSet<Int>()
            while (t < end && guard < 48) {
                seen += Instant.ofEpochMilli(t).atZone(zone).hour
                t += 3_600_000
                guard++
            }
            if (seen.isEmpty()) seen += Instant.ofEpochMilli(o.startMillis).atZone(zone).hour
            seen.forEach { hours[it]++ }
        }
        return OutageStats(
            count = list.size,
            totalMs = durations.sum(),
            longestMs = durations.maxOrNull() ?: 0,
            covered = durations.count { it <= backupMs },
            uncoveredMs = durations.sumOf { (it - backupMs).coerceAtLeast(0) },
            perDayHours = days.map { d -> d to (byDay[d]?.sumOf { it.durationMillis(now) } ?: 0L) / 3_600_000.0 },
            hourFrequency = hours,
        )
    }
}
