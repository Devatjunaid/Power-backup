package com.powerbackup.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.annotation.StringRes
import com.powerbackup.app.R
import com.powerbackup.app.domain.Region
import com.powerbackup.app.domain.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class BatteryType(@StringRes val label: Int, val defaultDod: Int, val cellVoltage: Double, val ratedCycles: Int, val lifeYears: Int, val needsWater: Boolean) {
    TUBULAR(R.string.battery_tubular, 80, 12.0, 1200, 5, true),
    FLAT_PLATE(R.string.battery_flat_plate, 50, 12.0, 500, 3, true),
    SMF(R.string.battery_agm, 50, 12.0, 600, 4, false),
    LIFEPO4(R.string.battery_lifepo4, 90, 12.8, 3500, 10, false);

    val isLithium: Boolean get() = this == LIFEPO4
}

/** What the household uses for backup power. */
enum class SystemKind(@StringRes val label: Int) {
    INVERTER(R.string.kind_inverter),
    POWER_STATION(R.string.kind_power_station),
    HOME_BATTERY(R.string.kind_home_battery),
    GENERATOR(R.string.kind_generator);

    val usesBattery: Boolean get() = this != GENERATOR
}

/**
 * Generator fuels. [litersPerKwh] is the fuel burnt per kWh at full load, used when the user
 * has not entered the figure from the spec sheet.
 */
enum class FuelType(@StringRes val label: Int, val litersPerKwh: Double) {
    PETROL(R.string.fuel_petrol, 0.75),
    DIESEL(R.string.fuel_diesel, 0.38),
    PROPANE(R.string.fuel_propane, 0.85),
}

data class AppSettings(
    val onboardingDone: Boolean = false,
    val hasInverter: Boolean = true,
    val inverterVa: Int = 1100,
    val pureSine: Boolean = true,
    val batteryType: BatteryType = BatteryType.TUBULAR,
    val batteryAh: Int = 150,
    val batteryVoltage: Int = 12,
    val batteryCount: Int = 1,
    val installedMillis: Long = 0L,
    val dodPercent: Int = 80,
    val inverterEfficiency: Int = 85,
    val powerFactor: Double = 0.8,
    val headroomPercent: Int = 25,
    val gridVoltage: Int = Region.guess().volts,
    val chargerAmps: Int = 15,
    val peakSunHours: Double = Region.guess().sunHours,
    val panelWatts: Int = 550,
    val tariff: Double = 0.0,
    val currency: String = Region.guess().currency,
    val autoDetect: Boolean = false,
    val notifications: Boolean = true,
    val reminderMinutes: Int = 15,
    val warnBackupShort: Boolean = true,
    /** Measured backup-test result used to calibrate battery health (0 = none). */
    val testMinutes: Int = 0,
    val testLoadWatts: Int = 0,
    val maintenanceDone: Map<String, Long> = emptyMap(),
    /** 0 = follow system, 1 = light, 2 = dark (see ThemeMode). */
    val themeMode: Int = 0,
    /** Material You wallpaper colours on Android 12+. */
    val dynamicColor: Boolean = false,
    /** Ongoing notification with a live timer while an outage is running. */
    val outageAlerts: Boolean = true,
    /** Warn this many minutes before the backup is estimated to run out (0 = off). */
    val runOutWarnMinutes: Int = 15,
    val region: Region = Region.guess(),
    /** False until the user has confirmed a region, so the guess can still be replaced. */
    val regionChosen: Boolean = false,
    val units: UnitSystem = Region.guess().units,
    val systemKind: SystemKind = SystemKind.INVERTER,
    /** Power station capacity, or the usable capacity of a home battery, in Wh. */
    val storageWh: Int = 2000,
    /** Continuous AC output of a power station or home battery. */
    val outputW: Int = 2000,
    val surgeW: Int = 4000,
    /** AC charging input of a power station or home battery. */
    val acChargeW: Int = 800,
    val genRatedW: Int = 3500,
    val genSurgeW: Int = 4000,
    val genFuel: FuelType = FuelType.PETROL,
    val genTankLiters: Double = 15.0,
    /** Fuel use at full load from the spec sheet, litres per hour. 0 = estimate from the fuel type. */
    val genFullLoadLph: Double = 0.0,
    /** Fuel price per litre (shown per gallon in US units). */
    val fuelPrice: Double = 0.0,
    val touEnabled: Boolean = false,
    val peakTariff: Double = 0.0,
    val offPeakTariff: Double = 0.0,
    /** Share of daily use that falls in peak hours. */
    val peakSharePercent: Int = 40,
    /** Battery kept back for outages when shifting use to off-peak hours. */
    val reservePercent: Int = 30,
    val solarCost: Double = 0.0,
    val batterySystemCost: Double = 0.0,
    val generatorCost: Double = 0.0,
    /** Ticked items on the outage preparation checklist, with the time they were ticked. */
    val prepDone: Map<String, Long> = emptyMap(),
    val medicalMarginPercent: Int = 20,
)

class SettingsRepository(private val context: Context) {

    private object K {
        val onboarding = booleanPreferencesKey("onboarding_done")
        val hasInverter = booleanPreferencesKey("has_inverter")
        val inverterVa = intPreferencesKey("inverter_va")
        val pureSine = booleanPreferencesKey("pure_sine")
        val batteryType = stringPreferencesKey("battery_type")
        val batteryAh = intPreferencesKey("battery_ah")
        val batteryVoltage = intPreferencesKey("battery_voltage")
        val batteryCount = intPreferencesKey("battery_count")
        val installed = longPreferencesKey("installed_millis")
        val dod = intPreferencesKey("dod")
        val efficiency = intPreferencesKey("efficiency")
        val powerFactor = doublePreferencesKey("power_factor")
        val headroom = intPreferencesKey("headroom")
        val gridVoltage = intPreferencesKey("grid_voltage")
        val chargerAmps = intPreferencesKey("charger_amps")
        val psh = doublePreferencesKey("psh")
        val panelWatts = intPreferencesKey("panel_watts")
        val tariff = doublePreferencesKey("tariff")
        val currency = stringPreferencesKey("currency")
        val autoDetect = booleanPreferencesKey("auto_detect")
        val notifications = booleanPreferencesKey("notifications")
        val reminderMinutes = intPreferencesKey("reminder_minutes")
        val warnShort = booleanPreferencesKey("warn_short")
        val testMinutes = intPreferencesKey("test_minutes")
        val testLoad = intPreferencesKey("test_load")
        val maintenance = stringPreferencesKey("maintenance")
        val themeMode = intPreferencesKey("theme_mode")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val outageAlerts = booleanPreferencesKey("outage_alerts")
        val runOutWarn = intPreferencesKey("run_out_warn")
        val region = stringPreferencesKey("region")
        val regionChosen = booleanPreferencesKey("region_chosen")
        val units = stringPreferencesKey("units")
        val systemKind = stringPreferencesKey("system_kind")
        val storageWh = intPreferencesKey("storage_wh")
        val outputW = intPreferencesKey("output_w")
        val surgeW = intPreferencesKey("surge_w")
        val acChargeW = intPreferencesKey("ac_charge_w")
        val genRatedW = intPreferencesKey("gen_rated_w")
        val genSurgeW = intPreferencesKey("gen_surge_w")
        val genFuel = stringPreferencesKey("gen_fuel")
        val genTank = doublePreferencesKey("gen_tank_l")
        val genLph = doublePreferencesKey("gen_full_lph")
        val fuelPrice = doublePreferencesKey("fuel_price")
        val touEnabled = booleanPreferencesKey("tou_enabled")
        val peakTariff = doublePreferencesKey("peak_tariff")
        val offPeakTariff = doublePreferencesKey("off_peak_tariff")
        val peakShare = intPreferencesKey("peak_share")
        val reserve = intPreferencesKey("reserve")
        val solarCost = doublePreferencesKey("solar_cost")
        val batteryCost = doublePreferencesKey("battery_cost")
        val generatorCost = doublePreferencesKey("generator_cost")
        val prepDone = stringPreferencesKey("prep_done")
        val medicalMargin = intPreferencesKey("medical_margin")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { read(it) }

    private fun read(p: Preferences): AppSettings {
        val d = AppSettings()
        return AppSettings(
            onboardingDone = p[K.onboarding] ?: d.onboardingDone,
            hasInverter = p[K.hasInverter] ?: d.hasInverter,
            inverterVa = p[K.inverterVa] ?: d.inverterVa,
            pureSine = p[K.pureSine] ?: d.pureSine,
            batteryType = p[K.batteryType]?.let { runCatching { BatteryType.valueOf(it) }.getOrNull() } ?: d.batteryType,
            batteryAh = p[K.batteryAh] ?: d.batteryAh,
            batteryVoltage = p[K.batteryVoltage] ?: d.batteryVoltage,
            batteryCount = p[K.batteryCount] ?: d.batteryCount,
            installedMillis = p[K.installed] ?: d.installedMillis,
            dodPercent = p[K.dod] ?: d.dodPercent,
            inverterEfficiency = p[K.efficiency] ?: d.inverterEfficiency,
            powerFactor = p[K.powerFactor] ?: d.powerFactor,
            headroomPercent = p[K.headroom] ?: d.headroomPercent,
            gridVoltage = p[K.gridVoltage] ?: d.gridVoltage,
            chargerAmps = p[K.chargerAmps] ?: d.chargerAmps,
            peakSunHours = p[K.psh] ?: d.peakSunHours,
            panelWatts = p[K.panelWatts] ?: d.panelWatts,
            tariff = p[K.tariff] ?: d.tariff,
            currency = p[K.currency] ?: d.currency,
            autoDetect = p[K.autoDetect] ?: d.autoDetect,
            notifications = p[K.notifications] ?: d.notifications,
            reminderMinutes = p[K.reminderMinutes] ?: d.reminderMinutes,
            warnBackupShort = p[K.warnShort] ?: d.warnBackupShort,
            testMinutes = p[K.testMinutes] ?: d.testMinutes,
            testLoadWatts = p[K.testLoad] ?: d.testLoadWatts,
            maintenanceDone = decodeMap(p[K.maintenance]),
            themeMode = p[K.themeMode] ?: d.themeMode,
            dynamicColor = p[K.dynamicColor] ?: d.dynamicColor,
            outageAlerts = p[K.outageAlerts] ?: d.outageAlerts,
            runOutWarnMinutes = p[K.runOutWarn] ?: d.runOutWarnMinutes,
            region = Region.fromName(p[K.region]) ?: d.region,
            regionChosen = p[K.regionChosen] ?: d.regionChosen,
            units = p[K.units]?.let { runCatching { UnitSystem.valueOf(it) }.getOrNull() } ?: (Region.fromName(p[K.region])?.units ?: d.units),
            systemKind = p[K.systemKind]?.let { runCatching { SystemKind.valueOf(it) }.getOrNull() } ?: d.systemKind,
            storageWh = p[K.storageWh] ?: d.storageWh,
            outputW = p[K.outputW] ?: d.outputW,
            surgeW = p[K.surgeW] ?: d.surgeW,
            acChargeW = p[K.acChargeW] ?: d.acChargeW,
            genRatedW = p[K.genRatedW] ?: d.genRatedW,
            genSurgeW = p[K.genSurgeW] ?: d.genSurgeW,
            genFuel = p[K.genFuel]?.let { runCatching { FuelType.valueOf(it) }.getOrNull() } ?: d.genFuel,
            genTankLiters = p[K.genTank] ?: d.genTankLiters,
            genFullLoadLph = p[K.genLph] ?: d.genFullLoadLph,
            fuelPrice = p[K.fuelPrice] ?: d.fuelPrice,
            touEnabled = p[K.touEnabled] ?: d.touEnabled,
            peakTariff = p[K.peakTariff] ?: d.peakTariff,
            offPeakTariff = p[K.offPeakTariff] ?: d.offPeakTariff,
            peakSharePercent = p[K.peakShare] ?: d.peakSharePercent,
            reservePercent = p[K.reserve] ?: d.reservePercent,
            solarCost = p[K.solarCost] ?: d.solarCost,
            batterySystemCost = p[K.batteryCost] ?: d.batterySystemCost,
            generatorCost = p[K.generatorCost] ?: d.generatorCost,
            prepDone = decodeMap(p[K.prepDone]),
            medicalMarginPercent = p[K.medicalMargin] ?: d.medicalMarginPercent,
        )
    }

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { p ->
            val cur = read(p)
            val n = transform(cur)
            p[K.onboarding] = n.onboardingDone
            p[K.hasInverter] = n.hasInverter
            p[K.inverterVa] = n.inverterVa
            p[K.pureSine] = n.pureSine
            p[K.batteryType] = n.batteryType.name
            p[K.batteryAh] = n.batteryAh
            p[K.batteryVoltage] = n.batteryVoltage
            p[K.batteryCount] = n.batteryCount
            p[K.installed] = n.installedMillis
            p[K.dod] = n.dodPercent
            p[K.efficiency] = n.inverterEfficiency
            p[K.powerFactor] = n.powerFactor
            p[K.headroom] = n.headroomPercent
            p[K.gridVoltage] = n.gridVoltage
            p[K.chargerAmps] = n.chargerAmps
            p[K.psh] = n.peakSunHours
            p[K.panelWatts] = n.panelWatts
            p[K.tariff] = n.tariff
            p[K.currency] = n.currency
            p[K.autoDetect] = n.autoDetect
            p[K.notifications] = n.notifications
            p[K.reminderMinutes] = n.reminderMinutes
            p[K.warnShort] = n.warnBackupShort
            p[K.testMinutes] = n.testMinutes
            p[K.testLoad] = n.testLoadWatts
            p[K.maintenance] = encodeMap(n.maintenanceDone)
            p[K.themeMode] = n.themeMode
            p[K.dynamicColor] = n.dynamicColor
            p[K.outageAlerts] = n.outageAlerts
            p[K.runOutWarn] = n.runOutWarnMinutes
            p[K.region] = n.region.name
            p[K.regionChosen] = n.regionChosen
            p[K.units] = n.units.name
            p[K.systemKind] = n.systemKind.name
            p[K.storageWh] = n.storageWh
            p[K.outputW] = n.outputW
            p[K.surgeW] = n.surgeW
            p[K.acChargeW] = n.acChargeW
            p[K.genRatedW] = n.genRatedW
            p[K.genSurgeW] = n.genSurgeW
            p[K.genFuel] = n.genFuel.name
            p[K.genTank] = n.genTankLiters
            p[K.genLph] = n.genFullLoadLph
            p[K.fuelPrice] = n.fuelPrice
            p[K.touEnabled] = n.touEnabled
            p[K.peakTariff] = n.peakTariff
            p[K.offPeakTariff] = n.offPeakTariff
            p[K.peakShare] = n.peakSharePercent
            p[K.reserve] = n.reservePercent
            p[K.solarCost] = n.solarCost
            p[K.batteryCost] = n.batterySystemCost
            p[K.generatorCost] = n.generatorCost
            p[K.prepDone] = encodeMap(n.prepDone)
            p[K.medicalMargin] = n.medicalMarginPercent
        }
    }

    private fun encodeMap(map: Map<String, Long>): String =
        map.entries.joinToString(";") { "${it.key}=${it.value}" }

    private fun decodeMap(raw: String?): Map<String, Long> =
        raw.orEmpty().split(';').mapNotNull { part ->
            val i = part.indexOf('=')
            if (i <= 0) null else part.substring(0, i) to (part.substring(i + 1).toLongOrNull() ?: return@mapNotNull null)
        }.toMap()
}
