package com.powerbackup.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.domain.BackupSources
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.HeroChip
import com.powerbackup.app.ui.components.HeroStat
import com.powerbackup.app.ui.components.KeyValue
import com.powerbackup.app.ui.components.NavyCard
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.ScreenColumn
import com.powerbackup.app.ui.components.ScreenHeader
import com.powerbackup.app.ui.components.SectionTitle
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.components.surface
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.theme.PB

/**
 * Generator and portable power station calculators, for homes that back up with fuel or a
 * battery box instead of (or as well as) an inverter. Both use the loads marked "on backup".
 */
@Composable
fun GeneratorScreen(vm: MainViewModel, nav: Navigator, initialTab: Int = 0) {
    val s = vm.settings.collectAsState().value ?: return
    val appliances by vm.appliances.collectAsState()
    val load by vm.loadSummary.collectAsState()
    val outages by vm.outages.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    ScreenColumn {
        ScreenHeader("Generator & power station", subtitle = "Size, runtime and running cost", onBack = { nav.back() })
        Segmented(listOf("Generator", "Power station"), tab, { tab = it })

        if (load.backupWatts == 0) {
            Banner("Mark the appliances you want to run in the load builder to see results.", Tone.Warn) { nav.switchTo(Routes.LOADS) }
        }

        if (tab == 0) {
            val g = BackupSources.generator(appliances, s.genTankLiters)
            val costPerHour = g.litresPerHour * s.fuelPrice
            val monthAgo = System.currentTimeMillis() - 30L * 86_400_000L
            val outageHours = outages.filter { it.startMillis >= monthAgo }.sumOf { it.durationMillis() } / 3_600_000.0
            NavyCard {
                Text("Recommended generator", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted)
                Text("${Fmt.int(g.recommendedWatts)} W", style = NumberStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.ExtraBold), color = PB.Amber)
                Row {
                    HeroStat("Running", "${Fmt.int(g.runningWatts)} W", Modifier.weight(1f))
                    HeroStat("Starting", "${Fmt.int(g.startingWatts)} W", Modifier.weight(1f))
                    HeroStat("Load", "${g.loadPercent}%", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroChip("${load.onBackupCount} appliances")
                    HeroChip("covers start-up surge")
                }
            }

            SectionTitle("Fuel and running cost")
            AppCard {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField("Fuel price / litre", s.fuelPrice, { v -> vm.updateSettings { it.copy(fuelPrice = v.coerceAtLeast(0.0)) } }, Modifier.weight(1f), decimals = true)
                    NumberField("Tank size", s.genTankLiters, { v -> vm.updateSettings { it.copy(genTankLiters = v.coerceIn(0.5, 500.0)) } }, Modifier.weight(1f), suffix = "L", decimals = true)
                }
                KeyValue("Fuel use", "${Fmt.num(g.litresPerHour, 2)} L per hour")
                KeyValue("Runs on one tank", Fmt.hours(g.hoursPerTank))
                if (s.fuelPrice > 0) {
                    KeyValue("Cost per hour", "${s.currency} ${Fmt.int(costPerHour)}")
                    KeyValue("Last 30 days of outages", "${Fmt.num(outageHours)} h · ${s.currency} ${Fmt.int(outageHours * costPerHour)}", PB.OutageInk)
                } else {
                    Text("Enter the fuel price to see what each hour of power costs you.", fontSize = 12.sp, color = PB.Muted)
                }
                Text("Estimates for a petrol generator. Diesel and inverter generators use roughly 20–30% less fuel.", fontSize = 12.sp, color = PB.Muted)
            }

            Banner(
                "Never run a generator indoors, in a garage or near open windows. Carbon monoxide has no smell and kills. Keep it at least 6 m (20 ft) from the house.",
                Tone.Bad, Icons.Outlined.WarningAmber,
            )
            Banner(
                "Starting watts matter: fridges, pumps and ACs need 2–3× their running power for a moment when they start. Start the biggest motor first.",
                Tone.Info, Icons.Outlined.Lightbulb,
            )
        } else {
            val output = BackupSources.stationOutput(s.stationWh)
            val r = BackupSources.station(s.stationWh, load.backupWatts, load.peakWatts)
            SectionTitle("Power station size")
            AppCard {
                Pills(BackupSources.STATION_SIZES.map { "${Fmt.int(it)} Wh" }, BackupSources.STATION_SIZES.indexOf(s.stationWh)) { i ->
                    vm.updateSettings { it.copy(stationWh = BackupSources.STATION_SIZES[i]) }
                }
                NumberField("Capacity", s.stationWh.toDouble(), { v -> vm.updateSettings { it.copy(stationWh = v.toInt().coerceIn(50, 50000)) } }, Modifier.fillMaxWidth(), suffix = "Wh")
            }

            NavyCard {
                Text("Runs your backup loads for", style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted)
                Text(Fmt.hours(r.hours), style = NumberStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.ExtraBold), color = PB.Amber)
                Row {
                    HeroStat("Load", "${Fmt.int(load.backupWatts)} W", Modifier.weight(1f))
                    HeroStat("Usable", "${Fmt.int(r.usableWh)} Wh", Modifier.weight(1f))
                    HeroStat("Output", "~${Fmt.int(output)} W", Modifier.weight(1f))
                }
            }
            if (load.backupWatts > 0 && !r.outputOk) {
                Banner(
                    "Your loads (${Fmt.int(load.backupWatts)} W running, ${Fmt.int(load.peakWatts)} W at start-up) are too much for a typical ${Fmt.int(s.stationWh)} Wh station (~${Fmt.int(output)} W output). Pick a bigger one or run fewer things.",
                    Tone.Bad,
                )
            }

            val onBackup = appliances.filter { it.onBackup && it.totalWatts > 0 }.sortedByDescending { it.totalWatts }
            if (onBackup.isNotEmpty()) {
                SectionTitle("Each appliance on its own")
                Column(Modifier.fillMaxWidth().surface()) {
                    onBackup.forEachIndexed { i, a ->
                        if (i > 0) Hairline()
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (a.quantity > 1) "${a.name} × ${a.quantity}" else a.name, style = MaterialTheme.typography.titleSmall, color = PB.Ink)
                                Text("${a.totalWatts} W", fontSize = 12.sp, color = PB.Muted)
                            }
                            Text(Fmt.hours(r.usableWh / a.totalWatts), style = NumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = PB.Ink)
                        }
                    }
                }
            }
            val solarWh = 200 * s.peakSunHours * 0.75
            Banner(
                "A 200 W solar panel adds about ${Fmt.int(solarWh)} Wh a day at ${Fmt.num(s.peakSunHours)} sun hours, enough to refill ${(solarWh * 100 / s.stationWh).toInt().coerceAtMost(100)}% of this station.",
                Tone.Good, Icons.Outlined.WbSunny,
            )
            Text("Assumes 85% efficiency for the built-in inverter. CPAP machines run far longer on DC power without the humidifier.", fontSize = 12.sp, color = PB.Muted, modifier = Modifier.padding(start = 6.dp))
        }

        NativeAdCard()
    }
}
