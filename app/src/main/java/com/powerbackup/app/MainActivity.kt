package com.powerbackup.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.powerbackup.app.ads.AdManager
import com.powerbackup.app.ui.AppRoot
import com.powerbackup.app.ui.MainViewModel

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    /** Screen a notification asked to open, consumed once the UI has navigated there. */
    private var deepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // The system splash stays until settings are read, so the first frame is already the right screen.
        installSplashScreen().setKeepOnScreenCondition { vm.settings.value == null }
        super.onCreate(savedInstanceState)
        // System bar icon colours follow the app theme (set in PowerBackupTheme).
        enableEdgeToEdge()
        AdManager.gatherConsentAndStart(this)
        if (savedInstanceState == null) deepLink = intent.getStringExtra(EXTRA_ROUTE)
        setContent { AppRoot(vm, deepLink) { deepLink = null } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_ROUTE)?.let { deepLink = it }
    }

    companion object {
        const val EXTRA_ROUTE = "route"
    }
}
