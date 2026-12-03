package com.powerbackup.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.AdManager
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.ads.findActivity
import com.powerbackup.app.data.BatteryType
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.export.ReportExporter
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.HeroStat
import com.powerbackup.app.ui.components.NavyCard
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.PrimaryButton
import com.powerbackup.app.ui.components.RewardGateDialog
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.theme.PB

@Composable
fun SizingScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val load by vm.loadSummary.collectAsState()
    val context = LocalContext.current
    val hourOptions = listOf(2.0, 4.0, 6.0, 8.0, 10.0)
    var hoursIdx by rememberSaveable { mutableStateOf(1) }
    var lithium by rememberSaveable { mutableStateOf(s.batteryType.isLithium) }
    var gate by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    val hours = hourOptions[hoursIdx]
    val type = if (lithium) BatteryType.LIFEPO4 else BatteryType.TUBULAR
    val loadW = load.backupWatts.coerceAtLeast(1)
    val r = PowerCalc.size(s, loadW, hours, type)
    val currentH = PowerCalc.backupHours(s, loadW)
    val gapWh = (r.battery.requiredWh - PowerCalc.storedWh(s)).toInt()

    ScreenColumn {
        ScreenHeader("Calculate")
        CalcTabs(1, nav)

        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Backup load (from Loads)", style = MaterialTheme.typography.bodySmall, color = PB.Muted)
                    Text("${load.backupWatts} W", style = NumberStyle.copy(fontSize = 20.sp))
                }
                Text("Edit loads", color = PB.Navy, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { nav.switchTo(Routes.LOADS) }.padding(8.dp))
            }
            Text("Backup I want", style = MaterialTheme.typography.bodySmall, color = PB.Muted)
            Pills(hourOptions.map { "${it.toInt()} h" }, hoursIdx) { hoursIdx = it }
            Text("Battery chemistry", style = MaterialTheme.typography.bodySmall, color = PB.Muted)
            Segmented(listOf("Tubular lead-acid", "Lithium LiFePO4"), if (lithium) 1 else 0, { lithium = it == 1 })
        }

        NavyCard {
            Text("RECOMMENDED SYSTEM", color = PB.Amber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            ResultLine(Icons.Outlined.ElectricBolt, "${r.inverterVa} VA pure sine inverter",
                "Needs ≥ ${r.minVa} VA · your ${s.inverterVa} VA is " + if (s.inverterVa >= r.minVa) "enough ✓" else "too small")
            ResultLine(Icons.Outlined.BatteryChargingFull, "${r.battery.count} × ${r.battery.ah} Ah ${if (lithium) "LiFePO4" else "tubular"}",
                "${r.battery.systemVoltage} V system · stores ${Fmt.int(r.battery.storedWh)} Wh" + if (r.battery.count > 1) " · wire in series" else "")
            Box(Modifier.fillMaxWidth().size(1.dp).background(PB.NavyLine))
            Row {
                HeroStat("DC current", "${Fmt.num(r.dcAmps)} A", Modifier.weight(1f))
                HeroStat("Battery cable", "${r.cableMm2} mm²", Modifier.weight(1f))
                HeroStat("DC fuse", "${r.fuseAmps} A", Modifier.weight(1f))
            }
        }

        if (r.minVa > PowerCalc.INVERTER_SIZES.last()) {
            Banner(
                "This load needs ${Fmt.int(r.minVa)} VA, more than the largest single inverter listed (${Fmt.int(PowerCalc.INVERTER_SIZES.last())} VA). " +
                    "Split the load across inverters or use a three-phase system, and have an installer size it.",
                Tone.Bad,
            )
        }

        Banner(
            "Your current battery gives about ${Fmt.hours(currentH)} at this load. " +
                if (gapWh > 0) "To reach ${hours.toInt()} h you need roughly ${Fmt.int(gapWh)} Wh more storage." else "That already meets your ${hours.toInt()} h target.",
            if (gapWh > 0) Tone.Warn else Tone.Good,
        )

        AppCard {
            Text("How we calculated this", style = MaterialTheme.typography.titleSmall)
            Step(1, "Inverter VA = $loadW W ÷ power factor ${s.powerFactor} × ${s.headroomPercent}% headroom = ${r.minVa} VA")
            Step(2, "Energy needed = $loadW W × ${hours.toInt()} h = ${Fmt.int(r.energyWh)} Wh")
            Step(3, "Battery = energy ÷ (usable depth ${type.defaultDod}% × efficiency ${s.inverterEfficiency}%) = ${Fmt.int(r.battery.requiredWh)} Wh")
            Step(4, "Rounded up to the nearest standard battery size.")
            Text("Change the assumptions in More → Calculation defaults.", fontSize = 12.sp, color = PB.Muted)
        }

        NativeAdCard()

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(if (saved) "Applied ✓" else "Use as my system", {
                vm.updateSettings {
                    it.copy(
                        inverterVa = r.inverterVa, batteryType = type, dodPercent = type.defaultDod,
                        batteryAh = r.battery.ah, batteryCount = r.battery.count, batteryVoltage = 12,
                    )
                }
                saved = true
            }, Modifier.weight(1f), icon = Icons.Outlined.Save)
            PrimaryButton("Share PDF", { gate = true }, Modifier.weight(1f), amber = true, icon = Icons.Outlined.Lock)
        }
    }

    if (gate) {
        RewardGateDialog(
            feature = "PDF plan",
            description = "Get a printable inverter & battery plan with cable and fuse sizes to show your installer.",
            onDismiss = { gate = false },
            onWatch = {
                gate = false
                AdManager.showRewarded(context.findActivity(), onReward = {
                    val uri = ReportExporter.sizingPlanPdf(context, loadW, hours, type.label, r, s)
                    ReportExporter.share(context, uri, "application/pdf", "Backup system plan")
                })
            },
        )
    }
}

@Composable
private fun ResultLine(icon: ImageVector, title: String, sub: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(PB.NavySoft), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = PB.Amber)
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(sub, color = PB.OnNavyMuted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Step(n: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$n.", style = NumberStyle.copy(fontSize = 13.sp), color = PB.Muted)
        Text(text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp))
    }
}
