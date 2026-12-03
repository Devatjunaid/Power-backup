package com.powerbackup.app.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.powerbackup.app.R
import com.powerbackup.app.data.SystemKind
import com.powerbackup.app.domain.Prep
import com.powerbackup.app.domain.PrepPhase
import com.powerbackup.app.domain.Presets
import com.powerbackup.app.domain.Units
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.Segmented

/** Outage checklist: before, during and after. Opens on "during" while an outage is running. */
@Composable
fun PrepScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val outages by vm.outages.collectAsState()
    val appliances by vm.appliances.collectAsState()
    val running = outages.any { it.endMillis == null }
    val medicalNames = Presets.medical.map { stringResource(it.name) }.toSet()
    val hasMedical = appliances.any { it.name in medicalNames }
    var phase by rememberSaveable { mutableIntStateOf(if (running) PrepPhase.DURING.ordinal else PrepPhase.BEFORE.ordinal) }

    val items = Prep.visible(if (s.hasInverter) s.systemKind else SystemKind.POWER_STATION, hasMedical)
        .filter { it.phase.ordinal == phase }
    val done = items.count { it.id in s.prepDone }

    AppScreen(
        title = stringResource(R.string.prep_title),
        subtitle = stringResource(R.string.prep_sub),
        onBack = { nav.back() },
        actions = { IconButton(onClick = { vm.resetPrep() }) { Icon(Icons.Outlined.Restore, contentDescription = stringResource(R.string.prep_reset)) } },
    ) {
        Segmented(PrepPhase.entries.map { stringResource(it.label) }, phase, { phase = it })
        SectionTitle(stringResource(R.string.prep_progress, done, items.size))
        Card(
            modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            items.forEachIndexed { i, item ->
                if (i > 0) Hairline(Modifier.padding(horizontal = 16.dp))
                val checked = item.id in s.prepDone
                val text = if (item.tempC != null) stringResource(item.text, Units.temp(item.tempC, s.units)) else stringResource(item.text)
                ListItem(
                    leadingContent = { Checkbox(checked = checked, onCheckedChange = null) },
                    headlineContent = {
                        Text(
                            text,
                            style = MaterialTheme.typography.bodyLarge,
                            textDecoration = if (checked) TextDecoration.LineThrough else null,
                            color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.toggleable(value = checked, role = Role.Checkbox) { vm.togglePrep(item.id, it) },
                )
            }
        }
    }
}
