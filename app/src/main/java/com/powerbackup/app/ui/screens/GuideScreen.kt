package com.powerbackup.app.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.powerbackup.app.R
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.theme.AppTheme

private data class Row3(@StringRes val label: Int, @StringRes val lead: Int, @StringRes val lithium: Int)

private val COMPARISON = listOf(
    Row3(R.string.guide_cmp_depth, R.string.guide_cmp_depth_lead, R.string.guide_cmp_depth_li),
    Row3(R.string.guide_cmp_life, R.string.guide_cmp_life_lead, R.string.guide_cmp_life_li),
    Row3(R.string.guide_cmp_weight, R.string.guide_cmp_weight_lead, R.string.guide_cmp_weight_li),
    Row3(R.string.guide_cmp_maint, R.string.guide_cmp_maint_lead, R.string.guide_cmp_maint_li),
    Row3(R.string.guide_cmp_eff, R.string.guide_cmp_eff_lead, R.string.guide_cmp_eff_li),
    Row3(R.string.guide_cmp_recharge, R.string.guide_cmp_recharge_lead, R.string.guide_cmp_recharge_li),
    Row3(R.string.guide_cmp_price, R.string.guide_cmp_price_lead, R.string.guide_cmp_price_li),
)

private val SYSTEM_TOPICS = listOf(
    R.string.kind_inverter to R.string.guide_sys_inverter,
    R.string.kind_power_station to R.string.guide_sys_station,
    R.string.kind_home_battery to R.string.guide_sys_home,
    R.string.kind_generator to R.string.guide_sys_generator,
    R.string.guide_sys_mix_title to R.string.guide_sys_mix,
)

private val INVERTER_TOPICS = listOf(
    R.string.guide_ups_title to R.string.guide_ups,
    R.string.guide_sine_title to R.string.guide_sine,
    R.string.guide_va_title to R.string.guide_va,
    R.string.guide_hybrid_title to R.string.guide_hybrid,
    R.string.guide_voltage_title to R.string.guide_voltage,
    R.string.guide_gen_type_title to R.string.guide_gen_type,
    R.string.guide_transfer_title to R.string.guide_transfer,
)

private val CHECKLIST = listOf(
    R.string.guide_check_sine, R.string.guide_check_headroom, R.string.guide_check_surge, R.string.guide_check_charger,
    R.string.guide_check_warranty, R.string.guide_check_cable, R.string.guide_check_place, R.string.guide_check_gen,
    R.string.guide_check_electrician,
)

@Composable
fun GuideScreen(nav: Navigator) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    AppScreen(title = stringResource(R.string.guide_title), onBack = { nav.back() }) {
        Segmented(
            listOf(stringResource(R.string.guide_tab_systems), stringResource(R.string.guide_tab_batteries), stringResource(R.string.guide_tab_inverters), stringResource(R.string.guide_tab_checklist)),
            tab, { tab = it },
        )

        when (tab) {
            0 -> Topics(SYSTEM_TOPICS)
            1 -> {
                SectionTitle(stringResource(R.string.guide_cmp_title))
                Card(
                    modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Row(Modifier.fillMaxWidth().background(AppTheme.colors.hero).padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("", Modifier.weight(1.1f))
                        Text(stringResource(R.string.guide_lead_acid), Modifier.weight(1f), color = AppTheme.colors.onHero, style = MaterialTheme.typography.titleSmall)
                        Text("LiFePO4", Modifier.weight(1f), color = AppTheme.colors.heroAccent, style = MaterialTheme.typography.titleSmall)
                    }
                    COMPARISON.forEachIndexed { i, r ->
                        if (i > 0) Hairline(Modifier.padding(horizontal = 16.dp))
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(stringResource(r.label), Modifier.weight(1.1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(r.lead), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(stringResource(r.lithium), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                BodyMuted(stringResource(R.string.guide_cmp_note))
            }
            2 -> Topics(INVERTER_TOPICS)
            else -> Card(
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                CHECKLIST.forEachIndexed { i, item ->
                    if (i > 0) Hairline(Modifier.padding(horizontal = 16.dp))
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = AppTheme.colors.good, modifier = Modifier.size(20.dp))
                        Text(stringResource(item), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        NativeAdCard(large = true)
    }
}

@Composable
private fun Topics(topics: List<Pair<Int, Int>>) {
    topics.forEach { (title, body) ->
        AppCard {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
