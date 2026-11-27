package com.powerbackup.app.domain

import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.Appliance
import com.powerbackup.app.data.BatteryType
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

data class LoadSummary(
    val backupWatts: Int,
    val allWatts: Int,
    val peakWatts: Int,
    val dailyWh: Double,
    val onBackupCount: Int,
    val totalCount: Int,
)

data class BatteryPlan(
    val count: Int,
    val ah: Int,
    val systemVoltage: Int,
    val requiredWh: Int,
    val storedWh: Int,
    /** Batteries wired in series in each string. */
    val series: Int = count,
    /** Number of series strings wired in parallel. */
    val strings: Int = 1,
) {
    val wiring: String
        get() = when {
            count <= 1 -> "single battery"
            strings <= 1 -> "$series in series"
            else -> "$strings parallel strings of $series in series"
        }
}

data class SizingResult(
    val minVa: Int,
    val inverterVa: Int,
    val energyWh: Int,
    val battery: BatteryPlan,
    val dcAmps: Double,
    val cableMm2: Int,
    val fuseAmps: Int,
    /** Parallel cable runs needed when one cable can't carry the current. */
    val cableRuns: Int = 1,
) {
    /** DC current too high for a sensible single run: a higher system voltage is the real fix. */
    val highCurrent: Boolean get() = cableRuns > 1
}

data class SolarResult(
    val minArrayWatts: Int,
    val panels: Int,
    val arrayWatts: Int,
    val dailyGenKwh: Double,
    val roofAreaM2: Double,
    val systemVoltage: Int,
    val mpptAmps: Int,
    val monthlyUnits: Int,
)

data class BatteryHealth(
    val percent: Int,
    val ageMonths: Int,
    val cycles: Int,
    val calibrated: Boolean,
)

object PowerCalc {
    val INVERTER_SIZES = listOf(600, 900, 1100, 1500, 2000, 2500, 3000, 3500, 5000, 7500, 10000)
    private val LEAD_SIZES = listOf(100, 120, 150, 180, 200, 220, 250)
    private val LITHIUM_SIZES = listOf(100, 150, 200, 280, 314)
    private const val SOLAR_DERATE = 0.75
    private const val PANEL_AREA_M2 = 2.6

    fun summarize(appliances: List<Appliance>): LoadSummary {
        val onBackup = appliances.filter { it.onBackup }
        val backup = onBackup.sumOf { it.totalWatts }
        val surgeExtra = onBackup.maxOfOrNull { (it.totalWatts * (it.surgeFactor - 1)).roundToInt() } ?: 0
        return LoadSummary(
            backupWatts = backup,
            allWatts = appliances.sumOf { it.totalWatts },
            peakWatts = backup + max(0, surgeExtra),
            dailyWh = appliances.sumOf { it.dailyWh },
            onBackupCount = onBackup.size,
            totalCount = appliances.size,
        )
    }

    /** Nominal stored energy of the battery bank in Wh. */
    fun storedWh(s: AppSettings): Double = s.batteryAh.toDouble() * s.batteryVoltage * s.batteryCount

    /** Energy that actually reaches the appliances: depth of discharge and inverter losses applied. */
    fun usableWh(s: AppSettings): Double = storedWh(s) * s.dodPercent / 100.0 * s.inverterEfficiency / 100.0

    /** DC bus voltage of the bank: batteries are wired in series up to 48 V, then in parallel strings. */
    fun systemVoltage(s: AppSettings): Int = (s.batteryVoltage * s.batteryCount).coerceIn(12, 48)

    fun inverterWattCapacity(s: AppSettings): Int = (s.inverterVa * s.powerFactor).roundToInt()

    fun backupHours(s: AppSettings, loadWatts: Int): Double =
        if (loadWatts <= 0) 0.0 else usableWh(s) / loadWatts

    /** Peukert-adjusted runtime: batteries deliver less than rated Ah at high current. */
    fun realisticHours(s: AppSettings, loadWatts: Int): Double {
        if (loadWatts <= 0) return 0.0
        val ideal = backupHours(s, loadWatts)
        val sysV = systemVoltage(s).toDouble()
        val bankAh = storedWh(s) / sysV
        val amps = loadWatts / (s.inverterEfficiency / 100.0) / sysV
        val k = if (s.batteryType.isLithium) 1.05 else 1.2
        val hours = 20.0 * (bankAh / (amps * 20.0)).pow(k) * s.dodPercent / 100.0
        return min(hours, ideal)
    }

    fun rechargeHours(s: AppSettings): Double {
        val usedAh = storedWh(s) * s.dodPercent / 100.0 / systemVoltage(s)
        val lossFactor = if (s.batteryType.isLithium) 1.05 else 1.2
        return usedAh / s.chargerAmps.coerceAtLeast(1) * lossFactor
    }

    fun minInverterVa(s: AppSettings, loadWatts: Int): Int =
        (loadWatts / s.powerFactor * (1 + s.headroomPercent / 100.0)).roundToInt()

    fun recommendInverter(minVa: Int): Int = INVERTER_SIZES.firstOrNull { it >= minVa } ?: INVERTER_SIZES.last()

    fun size(s: AppSettings, loadWatts: Int, hours: Double, type: BatteryType): SizingResult {
        val minVa = minInverterVa(s, loadWatts)
        val energy = loadWatts * hours
        val dod = type.defaultDod / 100.0
        val required = energy / (dod * s.inverterEfficiency / 100.0)
        val sizes = if (type.isLithium) LITHIUM_SIZES else LEAD_SIZES
        val cellV = type.cellVoltage
        var count = 1
        var sysV = 12
        var ah = required / cellV
        if (ah > sizes.last()) { count = 2; sysV = 24; ah = required / (cellV * 2) }
        if (ah > sizes.last()) { count = 4; sysV = 48; ah = required / (cellV * 4) }
        // Still too big for one string: add parallel strings at 48 V.
        var strings = 1
        while (ah > sizes.last()) { strings++; ah = required / (cellV * 4 * strings) }
        val pick = sizes.firstOrNull { it >= ah } ?: sizes.last()
        val total = count * strings
        val amps = loadWatts / (s.inverterEfficiency / 100.0) / sysV
        val cable = cableRunsFor(amps)
        return SizingResult(
            minVa = minVa,
            inverterVa = recommendInverter(minVa),
            energyWh = energy.roundToInt(),
            battery = BatteryPlan(total, pick, sysV, required.roundToInt(), (pick * cellV * total).roundToInt(), series = count, strings = strings),
            dcAmps = amps,
            cableMm2 = cable.mm2,
            fuseAmps = fuseFor(amps),
            cableRuns = cable.runs,
        )
    }

    data class Cable(val mm2: Int, val runs: Int)

    /**
     * Copper battery cable sized for short (under ~2 m) DC runs, conservative continuous ratings.
     * Above the largest size the current is split over parallel runs instead of silently under-sizing.
     */
    private val CABLES = listOf(10 to 30.0, 16 to 50.0, 25 to 75.0, 35 to 100.0, 50 to 140.0, 70 to 180.0, 95 to 225.0, 120 to 265.0, 150 to 300.0, 185 to 345.0, 240 to 410.0)

    fun cableFor(amps: Double): Int = cableRunsFor(amps).mm2

    fun cableRunsFor(amps: Double): Cable {
        var runs = 1
        while (true) {
            val perRun = amps / runs
            CABLES.firstOrNull { perRun <= it.second }?.let { return Cable(it.first, runs) }
            runs++
        }
    }

    private val FUSES = listOf(32, 40, 50, 63, 80, 100, 125, 160, 200, 250, 300, 350, 400, 500, 630, 800)

    /** Fuse at 125% of continuous current. Never smaller than that: beyond the table it rounds up to the next 100 A. */
    fun fuseFor(amps: Double): Int {
        val need = amps * 1.25
        return FUSES.firstOrNull { it >= need } ?: (ceil(need / 100.0) * 100).toInt()
    }

    /** Usable energy left after running [elapsedHours] at [loadWatts], as a 0..1 fraction of a full charge. */
    fun remainingFraction(s: AppSettings, loadWatts: Int, elapsedHours: Double): Double {
        val full = realisticHours(s, loadWatts.coerceAtLeast(1))
        if (full <= 0) return 0.0
        return (1 - elapsedHours / full).coerceIn(0.0, 1.0)
    }

    /** Realistic runtime for [loadWatts] when the battery only has [fraction] of its usable charge left. */
    fun hoursLeft(s: AppSettings, loadWatts: Int, fraction: Double): Double =
        if (loadWatts <= 0) 0.0 else realisticHours(s, loadWatts) * fraction.coerceIn(0.0, 1.0)

    /** Smallest standard battery (Ah, at the user's bank voltage) that would have covered [hours] at [loadWatts]. */
    fun batteryToCover(s: AppSettings, loadWatts: Int, hours: Double): Int {
        val wh = loadWatts * hours / (s.dodPercent / 100.0 * s.inverterEfficiency / 100.0)
        val ah = wh / (s.batteryVoltage * s.batteryCount)
        val sizes = if (s.batteryType.isLithium) LITHIUM_SIZES else LEAD_SIZES
        return sizes.firstOrNull { it >= ah } ?: (ceil(ah / 10) * 10).toInt()
    }

    fun solar(dailyWh: Double, peakSunHours: Double, panelWatts: Int): SolarResult {
        val minW = (dailyWh / (peakSunHours.coerceAtLeast(1.0) * SOLAR_DERATE)).roundToInt()
        val panels = max(1, ceil(minW / panelWatts.toDouble()).toInt())
        val arrayW = panels * panelWatts
        val sysV = when {
            arrayW <= 800 -> 12
            arrayW <= 2000 -> 24
            else -> 48
        }
        val mppt = listOf(20, 30, 40, 50, 60, 80, 100, 120).firstOrNull { it >= arrayW / sysV.toDouble() } ?: 120
        val gen = arrayW * peakSunHours * SOLAR_DERATE / 1000.0
        return SolarResult(
            minArrayWatts = minW,
            panels = panels,
            arrayWatts = arrayW,
            dailyGenKwh = gen,
            roofAreaM2 = panels * PANEL_AREA_M2,
            systemVoltage = sysV,
            mpptAmps = mppt,
            monthlyUnits = (min(dailyWh / 1000.0, gen) * 30).roundToInt(),
        )
    }

    /**
     * Estimated health from age and equivalent full cycles, or from a timed backup test when one was recorded.
     * [outageHoursOnBackup] is the total time the battery ran loads; [typicalLoad] converts that to energy.
     */
    fun batteryHealth(s: AppSettings, outageHoursOnBackup: Double, typicalLoad: Int, now: Long = System.currentTimeMillis()): BatteryHealth {
        val ageMonths = if (s.installedMillis <= 0) 0 else ((now - s.installedMillis) / (30.44 * 24 * 3600 * 1000)).toInt().coerceAtLeast(0)
        val usable = usableWh(s).coerceAtLeast(1.0)
        val cycles = (outageHoursOnBackup * typicalLoad / usable).roundToInt()
        if (s.testMinutes > 0 && s.testLoadWatts > 0) {
            val measured = s.testMinutes / 60.0 * s.testLoadWatts
            return BatteryHealth((measured / usable * 100).roundToInt().coerceIn(5, 100), ageMonths, cycles, true)
        }
        val t = s.batteryType
        val wear = 0.5 * ageMonths / (t.lifeYears * 12.0) + 0.5 * cycles / t.ratedCycles.toDouble()
        val pct = (100 - wear * 40).roundToInt().coerceIn(40, 100)
        return BatteryHealth(pct, ageMonths, cycles, false)
    }
}
