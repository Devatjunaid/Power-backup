package com.powerbackup.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.powerbackup.app.ads.AdManager
import com.powerbackup.app.ui.AppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // System bar icon colours follow the app theme (set in PowerBackupTheme).
        enableEdgeToEdge()
        AdManager.gatherConsentAndStart(this)
        // AppRoot applies the theme itself, because the theme choice is stored in settings.
        setContent { AppRoot() }
    }
}
