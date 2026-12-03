package com.powerbackup.app.domain

import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.Appliance
import com.powerbackup.app.data.SystemKind
import kotlin.math.max
import kotlin.math.min

data class ApplianceCost(val appliance: Appliance, val kwhPerMonth: Double, val costPerMonth: Double)

/** Running cost of covering a month of outages with each kind of backup. */
data class BackupCosts(
    val outageHours: Double,
    val loadWatts: Int,
    val generatorLiters: Double,
    val generatorCost: Double,
    /** Battery recharged from the grid after each outage. */
    val gridChargeCost: Double,
    /** Months for the extra price of a battery system over a generator to be paid back by lower running costs. */
    val breakEvenMonths: Double?,
)

data class ShiftSaving(val kwhPerDay: Double, val savingPerMonth: Double)

object Costs {
    private const val DAYS = 30.0
    private const val CHARGE_EFFICIENCY = 0.85

    /** Average price per kWh: a single tariff, or peak and off-peak rates weighted by peak share. */
    fun averageTariff(s: AppSettings): Double =
        if (s.touEnabled) s.peakTariff * s.peakSharePercent / 100.0 + s.offPeakTariff * (100 - s.peakSharePercent) / 100.0
        else s.tariff

    /** Price paid to recharge a battery: off-peak if time-of-use rates are set, since that's when you'd charge. */
    fun chargingTariff(s: AppSettings): Double = if (s.touEnabled) s.offPeakTariff else s.tariff

    fun hasTariff(s: AppSettings): Boolean = averageTariff(s) > 0

    fun perAppliance(s: AppSettings, appliances: List<Appliance>): List<ApplianceCost> {
        val price = averageTariff(s)
        return appliances.map {
            val kwh = it.dailyWh * DAYS / 1000.0
            ApplianceCost(it, kwh, kwh * price)
        }.sortedByDescending { it.kwhPerMonth }
    }

    fun backupCosts(s: AppSettings, loadWatts: Int, outageHours: Double): BackupCosts {
        val genRated = if (s.systemKind == SystemKind.GENERATOR) s.genRatedW else PowerCalc.sizeGenerator(s, loadWatts, loadWatts, 1.0).ratedW
        val lph = if (s.systemKind == SystemKind.GENERATOR) PowerCalc.fuelLph(s, loadWatts) else PowerCalc.fuelLph(s.copy(genFullLoadLph = 0.0), loadWatts, genRated)
        val liters = lph * outageHours
        val genCost = liters * s.fuelPrice
        val gridCost = loadWatts * outageHours / 1000.0 / CHARGE_EFFICIENCY * chargingTariff(s)
        val extraPrice = s.batterySystemCost - s.generatorCost
        val monthlySaving = genCost - gridCost
        val breakEven = if (s.batterySystemCost > 0 && s.generatorCost > 0 && extraPrice > 0 && monthlySaving > 0) extraPrice / monthlySaving else null
        return BackupCosts(outageHours, loadWatts, liters, genCost, gridCost, breakEven)
    }

    /**
     * Saving from charging the battery off-peak and running the house from it at peak times,
     * keeping [AppSettings.reservePercent] of the battery for outages.
     */
    fun shiftSaving(s: AppSettings, dailyWh: Double): ShiftSaving? {
        if (!s.touEnabled || !s.systemKind.usesBattery || s.peakTariff <= s.offPeakTariff) return null
        val shiftable = PowerCalc.usableWh(s) * (100 - s.reservePercent) / 100.0 / 1000.0
        val peakUse = dailyWh / 1000.0 * s.peakSharePercent / 100.0
        val kwh = max(0.0, min(shiftable, peakUse))
        val perKwh = s.peakTariff - s.offPeakTariff / CHARGE_EFFICIENCY
        return ShiftSaving(kwh, max(0.0, kwh * perKwh * DAYS))
    }

    /** Years for a solar system to pay for itself from bill savings, or null when the inputs are missing. */
    fun solarPaybackYears(cost: Double, yearlySaving: Double): Double? =
        if (cost > 0 && yearlySaving > 0) cost / yearlySaving else null
}
