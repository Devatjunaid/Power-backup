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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class BatteryType(val label: String, val defaultDod: Int, val cellVoltage: Double, val ratedCycles: Int, val lifeYears: Int, val needsWater: Boolean) {
    TUBULAR("Tubular lead-acid", 80, 12.0, 1200, 5, true),
    FLAT_PLATE("Flat plate", 50, 12.0, 500, 3, true),
    SMF("SMF / AGM / Gel", 50, 12.0, 600, 4, false),
    LIFEPO4("Lithium (LiFePO4)", 90, 12.8, 3500, 10, false);

    val isLithium: Boolean get() = this == LIFEPO4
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
    val gridVoltage: Int = 230,
    val chargerAmps: Int = 15,
    val peakSunHours: Double = 5.0,
    val panelWatts: Int = 550,
    val tariff: Double = 0.0,
    val currency: String = "Rs",
    val autoDetect: Boolean = false,
    val notifications: Boolean = true,
    val reminderMinutes: Int = 15,
    val warnBackupShort: Boolean = true,
    /** Measured backup-test result used to calibrate battery health (0 = none). */
    val testMinutes: Int = 0,
    val testLoadWatts: Int = 0,
    val maintenanceDone: Map<String, Long> = emptyMap(),
    /** 0 = follow system, 1 = light, 2 = dark. */
    val themeMode: Int = 0,
    /** Ongoing notification with a live timer while an outage is logged. */
    val outageNotify: Boolean = true,
    /** Alert shortly before the estimated backup runs out during an outage. */
    val lowBackupAlert: Boolean = true,
    val lowBackupMinutes: Int = 15,
    /** Auto-detect: start the outage timer by itself instead of asking first. */
    val autoStart: Boolean = false,
    /** Fridge / freezer food-safety alert during long outages. */
    val foodAlert: Boolean = true,
    val fuelPrice: Double = 0.0,
    val genTankLiters: Double = 5.0,
    val stationWh: Int = 1024,
    /** Set once the Quick Settings tile has been added. */
    val tileAdded: Boolean = false,
    /** "Before a cut" checklist: item id -> time it was ticked. */
    val prepDone: Map<String, Long> = emptyMap(),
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
        val outageNotify = booleanPreferencesKey("outage_notify")
        val lowBackupAlert = booleanPreferencesKey("low_backup_alert")
        val lowBackupMinutes = intPreferencesKey("low_backup_minutes")
        val autoStart = booleanPreferencesKey("auto_start")
        val foodAlert = booleanPreferencesKey("food_alert")
        val fuelPrice = doublePreferencesKey("fuel_price")
        val genTank = doublePreferencesKey("gen_tank")
        val stationWh = intPreferencesKey("station_wh")
        val tileAdded = booleanPreferencesKey("tile_added")
        val prep = stringPreferencesKey("prep_done")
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
            outageNotify = p[K.outageNotify] ?: d.outageNotify,
            lowBackupAlert = p[K.lowBackupAlert] ?: d.lowBackupAlert,
            lowBackupMinutes = p[K.lowBackupMinutes] ?: d.lowBackupMinutes,
            autoStart = p[K.autoStart] ?: d.autoStart,
            foodAlert = p[K.foodAlert] ?: d.foodAlert,
            fuelPrice = p[K.fuelPrice] ?: d.fuelPrice,
            genTankLiters = p[K.genTank] ?: d.genTankLiters,
            stationWh = p[K.stationWh] ?: d.stationWh,
            tileAdded = p[K.tileAdded] ?: d.tileAdded,
            prepDone = decodeMap(p[K.prep]),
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
            p[K.outageNotify] = n.outageNotify
            p[K.lowBackupAlert] = n.lowBackupAlert
            p[K.lowBackupMinutes] = n.lowBackupMinutes
            p[K.autoStart] = n.autoStart
            p[K.foodAlert] = n.foodAlert
            p[K.fuelPrice] = n.fuelPrice
            p[K.genTank] = n.genTankLiters
            p[K.stationWh] = n.stationWh
            p[K.tileAdded] = n.tileAdded
            p[K.prep] = encodeMap(n.prepDone)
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
