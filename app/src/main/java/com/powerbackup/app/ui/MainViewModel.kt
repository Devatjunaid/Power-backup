package com.powerbackup.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.powerbackup.app.PowerBackupApp
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.Appliance
import com.powerbackup.app.data.DataBackup
import com.powerbackup.app.data.Outage
import com.powerbackup.app.data.ScheduledCut
import com.powerbackup.app.domain.LoadSummary
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.domain.Presets
import com.powerbackup.app.service.OutageCompanion
import com.powerbackup.app.service.PowerWatch
import com.powerbackup.app.service.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    /** One-off messages for a snackbar (backup saved, restore failed, ...). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun consumeMessage() { _message.value = null }

    init {
        viewModelScope.launch {
            val s = repo.settings.first()
            if (!s.onboardingDone && db.applianceDao().count() == 0) {
                db.applianceDao().insertAll(Presets.starter)
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repo.update(transform)
            // Backup estimates feed the outage notification and alarm: keep them current.
            OutageCompanion.sync(app)
        }
    }

    fun completeOnboarding() = updateSettings { it.copy(onboardingDone = true) }

    fun setThemeMode(mode: Int) = updateSettings { it.copy(themeMode = mode) }

    // ----- appliances -----
    fun addAppliance(a: Appliance) = viewModelScope.launch { db.applianceDao().insert(a); OutageCompanion.sync(app) }
    fun updateAppliance(a: Appliance) = viewModelScope.launch { db.applianceDao().update(a); OutageCompanion.sync(app) }
    fun deleteAppliance(a: Appliance) = viewModelScope.launch { db.applianceDao().delete(a); OutageCompanion.sync(app) }

    /** Backup planner: mark exactly [onIds] as the appliances that run on backup. */
    fun applyBackupSelection(onIds: Set<Long>) = viewModelScope.launch {
        db.applianceDao().getAll().forEach { a ->
            val want = a.id in onIds
            if (a.onBackup != want) db.applianceDao().update(a.copy(onBackup = want))
        }
        OutageCompanion.sync(app)
        _message.value = "Backup loads updated"
    }

    // ----- outages -----
    fun startOutage(type: Int) = viewModelScope.launch {
        if (db.outageDao().findOpen() == null) {
            db.outageDao().insert(Outage(startMillis = System.currentTimeMillis(), type = type))
        }
        OutageCompanion.sync(app)
    }

    fun stopOutage() = viewModelScope.launch { OutageCompanion.stop(app) }

    fun addOutage(o: Outage) = viewModelScope.launch { db.outageDao().insert(o) }
    fun updateOutage(o: Outage) = viewModelScope.launch { db.outageDao().update(o) }
    fun deleteOutage(o: Outage) = viewModelScope.launch { db.outageDao().delete(o); OutageCompanion.sync(app) }
    fun clearOutages() = viewModelScope.launch { db.outageDao().clear(); OutageCompanion.sync(app) }

    // ----- essentials -----
    fun setAutoDetect(enabled: Boolean) = viewModelScope.launch {
        repo.update { it.copy(autoDetect = enabled) }
        PowerWatch.apply(app, enabled)
    }

    fun togglePrep(id: String) = updateSettings {
        val m = it.prepDone.toMutableMap()
        if (m.remove(id) == null) m[id] = System.currentTimeMillis()
        it.copy(prepDone = m)
    }

    fun resetPrep() = updateSettings { it.copy(prepDone = emptyMap()) }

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

    // ----- backup & restore -----
    fun exportBackup(uri: Uri) = viewModelScope.launch {
        _message.value = runCatching {
            val json = DataBackup.export(db, repo.current())
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(json) }
            }
            "Backup saved"
        }.getOrElse { "Couldn't save the backup: ${it.message}" }
    }

    fun restoreBackup(uri: Uri) = viewModelScope.launch {
        _message.value = runCatching {
            val json = withContext(Dispatchers.IO) {
                app.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
            }
            val r = DataBackup.restore(db, repo, json)
            ReminderScheduler.reschedule(app)
            OutageCompanion.sync(app)
            "Restored ${r.appliances} appliances, ${r.outages} outages and ${r.cuts} scheduled cuts"
        }.getOrElse { "Restore failed: ${it.message ?: "unreadable file"}" }
    }
}
