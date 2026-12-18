package com.powerbackup.app.domain

import com.powerbackup.app.data.Appliance
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Food-safety guidance for outages (USDA / FoodSafety.gov): a closed fridge keeps food safe for
 * about 4 hours; a full closed freezer about 48 hours, a half-full one about 24 hours.
 */
object FoodSafety {
    const val FRIDGE_SAFE_MS = 4 * 3_600_000L
    const val FREEZER_FULL_MS = 48 * 3_600_000L
    const val FREEZER_HALF_MS = 24 * 3_600_000L
}

data class GeneratorResult(
    val runningWatts: Int,
    val startingWatts: Int,
    val recommendedWatts: Int,
    val loadPercent: Int,
    val litresPerHour: Double,
    val hoursPerTank: Double,
)

data class StationResult(
    val usableWh: Double,
    val hours: Double,
    val outputOk: Boolean,
)

object BackupSources {
    /** Common portable / home standby generator ratings (running watts). */
    val GENERATOR_SIZES = listOf(1000, 2000, 3000, 3500, 4500, 5500, 7500, 9500, 12000, 15000, 20000)
    /** Typical portable power station capacities in Wh. */
    val STATION_SIZES = listOf(256, 512, 1024, 2048, 3600)
    private const val STATION_EFFICIENCY = 0.85

    /**
     * Running watts = everything switched on together; starting watts = running + the biggest single
     * start-up surge (motors start one at a time). Recommended size keeps the generator at or below
     * 80% load while running and covers the surge.
     */
    fun generator(appliances: List<Appliance>, tankLitres: Double): GeneratorResult {
        val on = appliances.filter { it.onBackup }
        val running = on.sumOf { it.totalWatts }
        val surge = on.maxOfOrNull { (it.totalWatts * (it.surgeFactor - 1)).roundToInt() } ?: 0
        val starting = running + max(0, surge)
        val need = max(ceil(running / 0.8).toInt(), starting)
        val rec = GENERATOR_SIZES.firstOrNull { it >= need } ?: GENERATOR_SIZES.last()
        // Petrol generators: roughly 0.12 L/h per rated kW at idle plus ~0.45 L per kWh delivered.
        val lph = if (running == 0) 0.0 else rec / 1000.0 * 0.12 + running / 1000.0 * 0.45
        return GeneratorResult(
            runningWatts = running,
            startingWatts = starting,
            recommendedWatts = rec,
            loadPercent = if (rec > 0) (running * 100 / rec) else 0,
            litresPerHour = lph,
            hoursPerTank = if (lph > 0) tankLitres / lph else 0.0,
        )
    }

    /** Portable power station runtime: usable energy after the built-in inverter's losses. */
    fun station(capacityWh: Int, loadWatts: Int, peakWatts: Int): StationResult {
        val usable = capacityWh * STATION_EFFICIENCY
        val output = stationOutput(capacityWh)
        return StationResult(
            usableWh = usable,
            hours = if (loadWatts > 0) usable / loadWatts else 0.0,
            outputOk = loadWatts <= output && peakWatts <= output * 2,
        )
    }

    /** Typical AC output rating for a power station of this size (most are rated ~1 W per Wh up to 3.6 kWh). */
    fun stationOutput(capacityWh: Int): Int = when {
        capacityWh <= 300 -> 300
        capacityWh <= 600 -> 600
        capacityWh <= 1100 -> 1800
        capacityWh <= 2100 -> 2400
        else -> 3600
    }
}
