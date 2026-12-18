package com.powerbackup.app.data

import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject

/**
 * Whole-app backup as a small JSON document: appliances, outage log, weekly schedule and settings.
 * Everything in PowerBackup lives only on the phone, so this is the way to move to a new phone or
 * keep a copy before a factory reset.
 */
object DataBackup {
    private const val FORMAT = "powerbackup-backup"
    private const val VERSION = 1

    data class Summary(val appliances: Int, val outages: Int, val cuts: Int)

    suspend fun export(db: AppDatabase, settings: AppSettings): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("appliances", JSONArray().apply {
            db.applianceDao().getAll().forEach { a ->
                put(JSONObject().apply {
                    put("name", a.name); put("watts", a.watts); put("quantity", a.quantity)
                    put("hoursPerDay", a.hoursPerDay); put("surgeFactor", a.surgeFactor); put("onBackup", a.onBackup)
                })
            }
        })
        root.put("outages", JSONArray().apply {
            db.outageDao().getAll().forEach { o ->
                put(JSONObject().apply {
                    put("start", o.startMillis); put("end", o.endMillis ?: JSONObject.NULL)
                    put("type", o.type); put("note", o.note); put("auto", o.autoDetected)
                })
            }
        })
        root.put("schedule", JSONArray().apply {
            db.scheduleDao().getAll().forEach { c ->
                put(JSONObject().apply { put("day", c.dayOfWeek); put("start", c.startMinute); put("end", c.endMinute) })
            }
        })
        root.put("settings", settingsToJson(settings))
        return root.toString(2)
    }

    /** Parses first, then replaces everything in one transaction, so a bad file changes nothing. */
    suspend fun restore(db: AppDatabase, repo: SettingsRepository, json: String): Summary {
        val root = JSONObject(json)
        require(root.optString("format") == FORMAT) { "This file is not a PowerBackup backup." }

        val appliances = root.optJSONArray("appliances").objects().map {
            Appliance(
                name = it.getString("name").take(40),
                watts = it.getInt("watts").coerceIn(1, 20000),
                quantity = it.optInt("quantity", 1).coerceIn(1, 99),
                hoursPerDay = it.optDouble("hoursPerDay", 4.0).coerceIn(0.0, 24.0),
                surgeFactor = it.optDouble("surgeFactor", 1.0).coerceIn(1.0, 8.0),
                onBackup = it.optBoolean("onBackup", true),
            )
        }
        val outages = root.optJSONArray("outages").objects().map {
            Outage(
                startMillis = it.getLong("start"),
                endMillis = if (it.isNull("end")) null else it.getLong("end"),
                type = it.optInt("type", OutageType.UNSCHEDULED),
                note = it.optString("note", "").take(80),
                autoDetected = it.optBoolean("auto", false),
            )
        }
        val cuts = root.optJSONArray("schedule").objects().map {
            ScheduledCut(dayOfWeek = it.getInt("day").coerceIn(1, 7), startMinute = it.getInt("start"), endMinute = it.getInt("end"))
        }
        val s = root.optJSONObject("settings")

        db.withTransaction {
            db.applianceDao().clear(); db.applianceDao().insertAll(appliances)
            db.outageDao().clear(); db.outageDao().insertAll(outages)
            db.scheduleDao().clear(); db.scheduleDao().insertAll(cuts)
        }
        if (s != null) repo.update { cur -> settingsFromJson(s, cur) }
        return Summary(appliances.size, outages.size, cuts.size)
    }

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

    private fun settingsToJson(s: AppSettings) = JSONObject().apply {
        put("hasInverter", s.hasInverter); put("inverterVa", s.inverterVa); put("pureSine", s.pureSine)
        put("batteryType", s.batteryType.name); put("batteryAh", s.batteryAh); put("batteryVoltage", s.batteryVoltage)
        put("batteryCount", s.batteryCount); put("installedMillis", s.installedMillis); put("dodPercent", s.dodPercent)
        put("inverterEfficiency", s.inverterEfficiency); put("powerFactor", s.powerFactor); put("headroomPercent", s.headroomPercent)
        put("gridVoltage", s.gridVoltage); put("chargerAmps", s.chargerAmps); put("peakSunHours", s.peakSunHours)
        put("panelWatts", s.panelWatts); put("tariff", s.tariff); put("currency", s.currency)
        put("notifications", s.notifications); put("reminderMinutes", s.reminderMinutes); put("warnBackupShort", s.warnBackupShort)
        put("testMinutes", s.testMinutes); put("testLoadWatts", s.testLoadWatts)
        put("themeMode", s.themeMode); put("outageNotify", s.outageNotify)
        put("lowBackupAlert", s.lowBackupAlert); put("lowBackupMinutes", s.lowBackupMinutes)
        put("autoStart", s.autoStart); put("foodAlert", s.foodAlert); put("fuelPrice", s.fuelPrice)
        put("genTankLiters", s.genTankLiters); put("stationWh", s.stationWh)
    }

    private fun settingsFromJson(j: JSONObject, d: AppSettings) = d.copy(
        onboardingDone = true,
        hasInverter = j.optBoolean("hasInverter", d.hasInverter),
        inverterVa = j.optInt("inverterVa", d.inverterVa).coerceIn(100, 20000),
        pureSine = j.optBoolean("pureSine", d.pureSine),
        batteryType = runCatching { BatteryType.valueOf(j.optString("batteryType")) }.getOrDefault(d.batteryType),
        batteryAh = j.optInt("batteryAh", d.batteryAh).coerceIn(7, 2000),
        batteryVoltage = j.optInt("batteryVoltage", d.batteryVoltage).coerceIn(2, 48),
        batteryCount = j.optInt("batteryCount", d.batteryCount).coerceIn(1, 16),
        installedMillis = j.optLong("installedMillis", d.installedMillis),
        dodPercent = j.optInt("dodPercent", d.dodPercent).coerceIn(10, 100),
        inverterEfficiency = j.optInt("inverterEfficiency", d.inverterEfficiency).coerceIn(50, 99),
        powerFactor = j.optDouble("powerFactor", d.powerFactor).coerceIn(0.5, 1.0),
        headroomPercent = j.optInt("headroomPercent", d.headroomPercent).coerceIn(0, 100),
        gridVoltage = j.optInt("gridVoltage", d.gridVoltage).coerceIn(100, 260),
        chargerAmps = j.optInt("chargerAmps", d.chargerAmps).coerceIn(1, 200),
        peakSunHours = j.optDouble("peakSunHours", d.peakSunHours).coerceIn(1.0, 9.0),
        panelWatts = j.optInt("panelWatts", d.panelWatts).coerceIn(50, 1000),
        tariff = j.optDouble("tariff", d.tariff).coerceAtLeast(0.0),
        currency = j.optString("currency", d.currency).take(4),
        notifications = j.optBoolean("notifications", d.notifications),
        reminderMinutes = j.optInt("reminderMinutes", d.reminderMinutes).coerceIn(5, 120),
        warnBackupShort = j.optBoolean("warnBackupShort", d.warnBackupShort),
        testMinutes = j.optInt("testMinutes", d.testMinutes).coerceAtLeast(0),
        testLoadWatts = j.optInt("testLoadWatts", d.testLoadWatts).coerceAtLeast(0),
        themeMode = j.optInt("themeMode", d.themeMode).coerceIn(0, 2),
        outageNotify = j.optBoolean("outageNotify", d.outageNotify),
        lowBackupAlert = j.optBoolean("lowBackupAlert", d.lowBackupAlert),
        lowBackupMinutes = j.optInt("lowBackupMinutes", d.lowBackupMinutes).coerceIn(5, 60),
        autoStart = j.optBoolean("autoStart", d.autoStart),
        foodAlert = j.optBoolean("foodAlert", d.foodAlert),
        fuelPrice = j.optDouble("fuelPrice", d.fuelPrice).coerceAtLeast(0.0),
        genTankLiters = j.optDouble("genTankLiters", d.genTankLiters).coerceIn(0.5, 500.0),
        stationWh = j.optInt("stationWh", d.stationWh).coerceIn(50, 50000),
    )
}
