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
import com.powerbackup.app.domain.Preset
import com.powerbackup.app.domain.Presets
import com.powerbackup.app.domain.Region
import com.powerbackup.app.domain.UnitSystem
import com.powerbackup.app.service.OutageController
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
                db.applianceDao().insertAll(Presets.starter(s.region.market, app.resources))
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repo.update(transform)
            OutageController.refresh(app)
        }
    }

    fun completeOnboarding() = updateSettings { it.copy(onboardingDone = true) }

    /**
     * Applies a region's grid voltage, currency, units and sun hours. During onboarding the starter
     * appliances are swapped for that region's typical household.
     */
    fun applyRegion(region: Region, units: UnitSystem = region.units, replaceStarter: Boolean = false) = viewModelScope.launch {
        val before = repo.current()
        repo.update {
            it.copy(
                region = region, regionChosen = true, units = units, gridVoltage = region.volts,
                currency = region.currency.ifBlank { it.currency }, peakSunHours = region.sunHours,
            )
        }
        if (replaceStarter && (!before.regionChosen || before.region != region)) {
            val dao = db.applianceDao()
            dao.getAll().forEach { dao.delete(it) }
            dao.insertAll(Presets.starter(region.market, app.resources))
        }
        OutageController.refresh(app)
    }

    /** Adds medical devices to the load list, running on backup. */
    fun addPresets(presets: List<Pair<Preset, Int>>) = changeAndRefresh {
        presets.forEach { (p, watts) ->
            db.applianceDao().insert(Appliance(name = app.getString(p.name), watts = watts, hoursPerDay = p.hours, surgeFactor = p.surge, onBackup = true))
        }
    }

    fun togglePrep(id: String, done: Boolean) = updateSettings {
        val m = it.prepDone.toMutableMap()
        if (done) m[id] = System.currentTimeMillis() else m.remove(id)
        it.copy(prepDone = m)
    }

    fun resetPrep() = updateSettings { it.copy(prepDone = emptyMap()) }

    // ----- appliances -----
    /** Runs a database change, then re-draws the widget, live notification and run-out alarm. */
    private fun changeAndRefresh(block: suspend () -> Unit) = viewModelScope.launch {
        block()
        OutageController.refresh(app)
    }

    fun addAppliance(a: Appliance) = changeAndRefresh { db.applianceDao().insert(a) }
    fun updateAppliance(a: Appliance) = changeAndRefresh { db.applianceDao().update(a) }
    fun deleteAppliance(a: Appliance) = changeAndRefresh { db.applianceDao().delete(a) }

    /** Saves the planner's on/off choices as the appliances' "runs on backup" switches. */
    fun applyBackupPlan(onBackupIds: Set<Long>) = changeAndRefresh {
        val changed = db.applianceDao().getAll()
            .filter { (it.id in onBackupIds) != it.onBackup }
            .map { it.copy(onBackup = it.id in onBackupIds) }
        if (changed.isNotEmpty()) db.applianceDao().updateAll(changed)
    }

    // ----- outages -----
    fun startOutage(type: Int) = viewModelScope.launch { OutageController.start(app, type) }
    fun stopOutage() = viewModelScope.launch { OutageController.stop(app) }

    fun addOutage(o: Outage) = changeAndRefresh { db.outageDao().insert(o) }
    fun updateOutage(o: Outage) = changeAndRefresh { db.outageDao().update(o) }
    fun deleteOutage(o: Outage) = changeAndRefresh { db.outageDao().delete(o) }
    fun clearOutages() = changeAndRefresh { db.outageDao().clear() }

    // ----- schedule -----
    fun addCut(c: ScheduledCut) = viewModelScope.launch {
        db.scheduleDao().insert(c)
        ReminderScheduler.reschedule(app)
    }

    fun deleteCut(c: ScheduledCut) = viewModelScope.launch {
        db.scheduleDao().delete(c)
        ReminderScheduler.reschedule(app)
    }

    fun setOutageAlerts(enabled: Boolean) = updateSettings { it.copy(outageAlerts = enabled) }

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
