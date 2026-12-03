package com.powerbackup.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "appliances")
data class Appliance(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val watts: Int,
    val quantity: Int = 1,
    val hoursPerDay: Double = 4.0,
    /** Start-up surge multiple, e.g. 3.0 for a fridge compressor. */
    val surgeFactor: Double = 1.0,
    val onBackup: Boolean = true,
) {
    val totalWatts: Int get() = watts * quantity
    val dailyWh: Double get() = totalWatts * hoursPerDay
}

object OutageType {
    const val UNSCHEDULED = 0
    const val SCHEDULED = 1
    @androidx.annotation.StringRes
    fun label(type: Int): Int = if (type == SCHEDULED) com.powerbackup.app.R.string.outage_planned else com.powerbackup.app.R.string.outage_unplanned
}

@Entity(tableName = "outages")
data class Outage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startMillis: Long,
    /** null while the outage is still running. */
    val endMillis: Long? = null,
    val type: Int = OutageType.UNSCHEDULED,
    val note: String = "",
    val autoDetected: Boolean = false,
) {
    fun durationMillis(now: Long = System.currentTimeMillis()): Long =
        ((endMillis ?: now) - startMillis).coerceAtLeast(0)
}

/** A recurring weekly planned outage. dayOfWeek uses java.time (1 = Monday .. 7 = Sunday). */
@Entity(tableName = "scheduled_cuts")
data class ScheduledCut(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int,
    val startMinute: Int,
    /** Minutes after midnight; may exceed 1440 for cuts that run past midnight. */
    val endMinute: Int,
) {
    val lengthMinutes: Int get() = (endMinute - startMinute).coerceAtLeast(0)
}
