package com.powerbackup.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ApplianceDao {
    @Query("SELECT * FROM appliances ORDER BY id")
    fun observeAll(): Flow<List<Appliance>>

    @Query("SELECT COUNT(*) FROM appliances")
    suspend fun count(): Int

    @Insert
    suspend fun insert(appliance: Appliance): Long

    @Insert
    suspend fun insertAll(appliances: List<Appliance>)

    @Update
    suspend fun update(appliance: Appliance)

    @Delete
    suspend fun delete(appliance: Appliance)

    @Query("SELECT * FROM appliances ORDER BY id")
    suspend fun getAll(): List<Appliance>

    @Query("DELETE FROM appliances")
    suspend fun clear()
}

@Dao
interface OutageDao {
    @Query("SELECT * FROM outages ORDER BY startMillis DESC")
    fun observeAll(): Flow<List<Outage>>

    @Query("SELECT * FROM outages WHERE endMillis IS NULL ORDER BY startMillis DESC LIMIT 1")
    suspend fun findOpen(): Outage?

    @Query("SELECT * FROM outages ORDER BY startMillis DESC")
    suspend fun getAll(): List<Outage>

    @Insert
    suspend fun insert(outage: Outage): Long

    @Update
    suspend fun update(outage: Outage)

    @Delete
    suspend fun delete(outage: Outage)

    @Query("DELETE FROM outages")
    suspend fun clear()

    @Insert
    suspend fun insertAll(outages: List<Outage>)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM scheduled_cuts ORDER BY dayOfWeek, startMinute")
    fun observeAll(): Flow<List<ScheduledCut>>

    @Query("SELECT * FROM scheduled_cuts")
    suspend fun getAll(): List<ScheduledCut>

    @Insert
    suspend fun insert(cut: ScheduledCut): Long

    @Delete
    suspend fun delete(cut: ScheduledCut)

    @Insert
    suspend fun insertAll(cuts: List<ScheduledCut>)

    @Query("DELETE FROM scheduled_cuts")
    suspend fun clear()
}
