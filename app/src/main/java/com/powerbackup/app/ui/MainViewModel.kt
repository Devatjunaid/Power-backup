package com.powerbackup.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.powerbackup.app.PowerBackupApp
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.Appliance
import com.powerbackup.app.data.Outage
import com.powerbackup.app.data.ScheduledCut
import com.powerbackup.app.domain.LoadSummary
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.domain.Presets
import com.powerbackup.app.service.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PowerBackupApp
    private val db = app.database
    private val repo = app.settings

    /** null until DataStore has been read once. */
    val settings: StateFlow<AppSettings?> = repo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val appliances: StateFlow<List<Appliance>> = db.applianceDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val loadSummary: StateFlow<LoadSummary> = db.applianceDao().observeAll()
        .map { PowerCalc.summarize(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PowerCalc.summarize(emptyList()))

    val outages: StateFlow<List<Outage>> = db.outageDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cuts: StateFlow<List<ScheduledCut>> = db.scheduleDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            val s = repo.settings.first()
            if (!s.onboardingDone && db.applianceDao().count() == 0) {
                db.applianceDao().insertAll(Presets.starter)
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { repo.update(transform) }
    }

    fun completeOnboarding() = updateSettings { it.copy(onboardingDone = true) }

    // ----- appliances -----
    fun addAppliance(a: Appliance) = viewModelScope.launch { db.applianceDao().insert(a) }
    fun updateAppliance(a: Appliance) = viewModelScope.launch { db.applianceDao().update(a) }
    fun deleteAppliance(a: Appliance) = viewModelScope.launch { db.applianceDao().delete(a) }

    // ----- outages -----
    fun startOutage(type: Int) = viewModelScope.launch {
        if (db.outageDao().findOpen() == null) {
            db.outageDao().insert(Outage(startMillis = System.currentTimeMillis(), type = type))
        }
    }

    fun stopOutage() = viewModelScope.launch {
        db.outageDao().findOpen()?.let { db.outageDao().update(it.copy(endMillis = System.currentTimeMillis())) }
    }

    fun addOutage(o: Outage) = viewModelScope.launch { db.outageDao().insert(o) }
    fun updateOutage(o: Outage) = viewModelScope.launch { db.outageDao().update(o) }
    fun deleteOutage(o: Outage) = viewModelScope.launch { db.outageDao().delete(o) }
    fun clearOutages() = viewModelScope.launch { db.outageDao().clear() }

    // ----- schedule -----
    fun addCut(c: ScheduledCut) = viewModelScope.launch {
        db.scheduleDao().insert(c)
        ReminderScheduler.reschedule(app)
    }

    fun deleteCut(c: ScheduledCut) = viewModelScope.launch {
        db.scheduleDao().delete(c)
        ReminderScheduler.reschedule(app)
    }

    fun setNotifications(enabled: Boolean) = viewModelScope.launch {
        repo.update { it.copy(notifications = enabled) }
        ReminderScheduler.reschedule(app)
    }

    fun setReminderMinutes(minutes: Int) = viewModelScope.launch {
        repo.update { it.copy(reminderMinutes = minutes) }
        ReminderScheduler.reschedule(app)
    }

    fun markMaintenance(taskId: String, done: Boolean) = updateSettings {
        val m = it.maintenanceDone.toMutableMap()
        if (done) m[taskId] = System.currentTimeMillis() else m.remove(taskId)
        it.copy(maintenanceDone = m)
    }
}
