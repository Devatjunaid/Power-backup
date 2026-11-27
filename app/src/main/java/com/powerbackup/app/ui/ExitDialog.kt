package com.powerbackup.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.ui.components.PrimaryButton
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.theme.PB

@Composable
fun ExitDialog(onStay: () -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onStay, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(PB.Ground)
                .verticalScroll(rememberScrollState()).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(PB.Navy), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Bolt, contentDescription = null, tint = PB.Amber, modifier = Modifier.size(32.dp))
            }
            Text("Leaving already?", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Your outage log and backup plans are saved on this phone, ready when you come back.",
                style = MaterialTheme.typography.bodyMedium, color = PB.Muted, textAlign = TextAlign.Center,
            )
            NativeAdCard(large = true)
            TextButton(onClick = { openStore(context) }) {
                Icon(Icons.Outlined.Star, contentDescription = null, tint = PB.Amber)
                Text("  Rate PowerBackup", color = PB.Navy)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Exit", onExit, Modifier.weight(1f))
                PrimaryButton("Stay", onStay, Modifier.weight(1f))
            }
        }
    }
}

fun openStore(context: Context) {
    val pkg = context.packageName
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
