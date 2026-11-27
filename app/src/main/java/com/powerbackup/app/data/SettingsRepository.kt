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
    /** 0 = follow system, 1 = light, 2 = dark (see ThemeMode). */
    val themeMode: Int = 0,
    /** Material You wallpaper colours on Android 12+. */
    val dynamicColor: Boolean = false,
    /** Ongoing notification with a live timer while an outage is running. */
    val outageAlerts: Boolean = true,
    /** Warn this many minutes before the backup is estimated to run out (0 = off). */
    val runOutWarnMinutes: Int = 15,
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
