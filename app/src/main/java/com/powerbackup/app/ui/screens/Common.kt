package com.powerbackup.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.powerbackup.app.R
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.service.Notifications
import kotlinx.coroutines.delay

@Composable
fun CalcTabs(selected: Int, nav: Navigator) {
    val routes = listOf(Routes.LOADS, Routes.SIZING, Routes.BACKUP, Routes.COSTS)
    Segmented(
        listOf(stringResource(R.string.calc_loads), stringResource(R.string.calc_size), stringResource(R.string.calc_runtime), stringResource(R.string.calc_costs)),
        selected, { i -> if (i != selected) nav.switchTo(routes[i]) },
    )
}

/** Current time, refreshed every second, for live timers. */
@Composable
fun rememberNow(): State<Long> = produceState(System.currentTimeMillis()) {
    while (true) {
        delay(1000)
        value = System.currentTimeMillis()
    }
}

/**
 * Returns a function that asks for notification permission on Android 13+ (if not yet granted)
 * and then runs the given callback with the result.
 */
@Composable
fun rememberNotificationPermission(onResult: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onResult(it) }
    return {
        if (Build.VERSION.SDK_INT >= 33 && !Notifications.canPost(context)) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else onResult(true)
    }
}
