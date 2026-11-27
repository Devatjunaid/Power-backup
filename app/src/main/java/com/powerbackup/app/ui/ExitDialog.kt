package com.powerbackup.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Exit confirmation. It deliberately shows no ad: ads in exit dialogs count as unexpected
 * placements under AdMob policy and are easy to tap by accident.
 */
@Composable
fun ExitDialog(onStay: () -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onStay,
        icon = { Icon(Icons.Outlined.Bolt, contentDescription = null) },
        title = { Text("Leaving already?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your outage log and backup plans are saved on this phone, ready when you come back.")
                TextButton(onClick = { openStore(context) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Rate PowerBackup")
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onStay) { Text("Stay") } },
        dismissButton = { TextButton(onClick = onExit) { Text("Exit") } },
    )
}

fun openStore(context: Context) {
    val pkg = context.packageName
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
