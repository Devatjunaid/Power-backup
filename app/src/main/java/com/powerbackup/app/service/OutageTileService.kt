package com.powerbackup.app.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.powerbackup.app.PowerBackupApp
import com.powerbackup.app.domain.Fmt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Quick Settings tile: one tap from the notification shade starts or stops the outage timer. */
class OutageTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val app get() = applicationContext as PowerBackupApp

    override fun onTileAdded() {
        scope.launch(Dispatchers.IO) { app.settings.update { it.copy(tileAdded = true) } }
    }

    override fun onTileRemoved() {
        scope.launch(Dispatchers.IO) { app.settings.update { it.copy(tileAdded = false) } }
    }

    override fun onStartListening() = refresh()

    override fun onClick() {
        scope.launch {
            withContext(Dispatchers.IO) {
                if (app.database.outageDao().findOpen() == null) OutageCompanion.start(app)
                else OutageCompanion.stop(app)
            }
            refresh()
        }
    }

    private fun refresh() {
        scope.launch {
            val open = withContext(Dispatchers.IO) { app.database.outageDao().findOpen() }
            val tile = qsTile ?: return@launch
            tile.state = if (open != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.label = if (open != null) "Power is out" else "Power cut"
            if (Build.VERSION.SDK_INT >= 29) {
                tile.subtitle = if (open != null) "Since ${Fmt.time(open.startMillis)} · tap to stop" else "Tap to start timer"
            }
            tile.updateTile()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
