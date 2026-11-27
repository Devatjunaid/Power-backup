package com.powerbackup.app.ui.screens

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.components.TipBanner
import com.powerbackup.app.ui.theme.AppTheme

private val COMPARISON = listOf(
    Triple("Usable depth", "~50–80%", "~90%+"),
    Triple("Typical life", "~1,200 cycles", "3,000+ cycles"),
    Triple("Weight (150 Ah)", "Heavy, ~50–60 kg", "Light, ~15–20 kg"),
    Triple("Maintenance", "Water top-ups", "None"),
    Triple("Charge efficiency", "~80%", "~95%"),
    Triple("Recharge time", "Slow, 8–10 h", "Fast, 3–5 h"),
    Triple("Upfront price", "Lower", "Higher"),
    Triple("Works with", "Any inverter", "Lithium-ready only"),
)

private val INVERTER_TOPICS = listOf(
    "Inverter vs UPS" to "A UPS switches over in under about 10 ms, so desktop PCs and routers don’t restart. A home inverter is slower to switch but runs bigger loads for hours. Many inverters have a “UPS mode” — enable it if your PC reboots during cuts.",
    "Pure sine vs modified sine" to "Pure sine is safer for fridges, fan motors, laptops and medical devices — they run cooler and quieter. Modified sine is cheaper and fine for lights and simple chargers.",
    "VA vs watts" to "Inverters are rated in VA. Real power in watts is roughly VA × 0.8. A 1100 VA inverter comfortably runs about 880 W.",
    "Hybrid / solar-ready" to "A hybrid inverter has a built-in MPPT solar charger, so you can add panels later without a separate controller.",
    "12 V, 24 V or 48 V?" to "Higher system voltage means lower current, thinner cables and less heat. Up to ~1 kVA is usually 12 V, 1.5–2.5 kVA 24 V, and bigger systems 48 V.",
)

private val CHECKLIST = listOf(
    "Choose pure sine if you run a fridge, fans or a computer.",
    "Pick an inverter at least 25% above your running load.",
    "Check the inverter’s charging current suits your battery size (about 10–15% of Ah for lead-acid).",
    "Ask how many months of full-replacement warranty you get, not only “pro-rata”.",
    "Use the cable size and DC fuse from the sizing calculator.",
    "Keep batteries in a ventilated place, off the floor and away from the kitchen.",
    "Have a qualified electrician install changeover and earthing.",
)

@Composable
fun GuideScreen(nav: Navigator) {
    var tab by rememberSaveable { mutableStateOf(0) }
    AppScreen(title = "Buying guide", onBack = { nav.back() }) {
        Segmented(listOf("Batteries", "Inverters", "Checklist"), tab, { tab = it })

        when (tab) {
            0 -> {
                SectionTitle("Tubular lead-acid vs lithium (LiFePO4)")
                Card(
                    modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Row(Modifier.fillMaxWidth().background(AppTheme.colors.hero).padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("", Modifier.weight(1.1f))
                        Text("Tubular", Modifier.weight(1f), color = AppTheme.colors.onHero, style = MaterialTheme.typography.titleSmall)
                        Text("LiFePO4", Modifier.weight(1f), color = AppTheme.colors.heroAccent, style = MaterialTheme.typography.titleSmall)
                    }
                    COMPARISON.forEachIndexed { i, (k, a, b) ->
                        if (i > 0) Hairline(Modifier.padding(horizontal = 16.dp))
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(k, Modifier.weight(1.1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(a, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(b, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                TipBanner("Lithium costs more up front but often less per year when outages are daily, because it lasts several times as many cycles. Use the Inverter tab under Calculate to compare the sizes you need.")
            }
            1 -> INVERTER_TOPICS.forEach { (title, body) ->
                AppCard {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            else -> Card(
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                CHECKLIST.forEachIndexed { i, item ->
                    if (i > 0) Hairline(Modifier.padding(horizontal = 16.dp))
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = AppTheme.colors.good, modifier = Modifier.size(20.dp))
                        Text(item, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        NativeAdCard(large = true)
    }
}
