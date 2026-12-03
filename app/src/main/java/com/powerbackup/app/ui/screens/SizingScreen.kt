package com.powerbackup.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.R
import com.powerbackup.app.ads.AdManager
import com.powerbackup.app.ads.findActivity
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.BatteryType
import com.powerbackup.app.data.SystemKind
import com.powerbackup.app.domain.Describe
import com.powerbackup.app.domain.Fmt
import com.powerbackup.app.domain.LoadSummary
import com.powerbackup.app.domain.PowerCalc
import com.powerbackup.app.domain.Units
import com.powerbackup.app.export.ReportExporter
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.Banner
import com.powerbackup.app.ui.components.BodyMuted
import com.powerbackup.app.ui.components.CardTitle
import com.powerbackup.app.ui.components.HeroCard
import com.powerbackup.app.ui.components.HeroStat
import com.powerbackup.app.ui.components.IconBadge
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.PrimaryButton
import com.powerbackup.app.ui.components.RewardGateDialog
import com.powerbackup.app.ui.components.SecondaryButton
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.components.Tone
import com.powerbackup.app.ui.theme.AppTheme
import com.powerbackup.app.ui.theme.NumberStyle

@Composable
fun SizingScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val load by vm.loadSummary.collectAsState()
    val hourOptions = listOf(2.0, 4.0, 6.0, 8.0, 12.0, 24.0)
    var hoursIdx by rememberSaveable { mutableStateOf(1) }
    var kind by rememberSaveable { mutableStateOf(s.systemKind) }
    var saved by remember(kind, hoursIdx) { mutableStateOf(false) }
    val hours = hourOptions[hoursIdx]

    AppScreen(title = stringResource(R.string.tab_calculate)) {
        CalcTabs(1, nav)

        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BodyMuted(stringResource(R.string.size_load_from))
                    Text("${load.backupWatts} W", style = NumberStyle.copy(fontSize = 22.sp))
                }
                TextButton(onClick = { nav.switchTo(Routes.LOADS) }) { Text(stringResource(R.string.size_edit_loads)) }
            }
            CardTitle(stringResource(R.string.size_system_type))
            Pills(SystemKind.entries.map { stringResource(it.label) }, kind.ordinal) { kind = SystemKind.entries[it] }
            CardTitle(stringResource(R.string.size_hours_wanted))
            Pills(hourOptions.map { "${it.toInt()} h" }, hoursIdx) { hoursIdx = it }
        }

        when (kind) {
            SystemKind.INVERTER -> InverterSizing(vm, s, load, hours, saved) { saved = true }
            SystemKind.POWER_STATION, SystemKind.HOME_BATTERY -> StorageSizing(vm, s, load, hours, kind == SystemKind.HOME_BATTERY, saved) { saved = true }
            SystemKind.GENERATOR -> GeneratorSizing(vm, s, load, hours, saved) { saved = true }
        }
    }
}

@Composable
private fun InverterSizing(vm: MainViewModel, s: AppSettings, load: LoadSummary, hours: Double, saved: Boolean, onSaved: () -> Unit) {
    val context = LocalContext.current
    val res = LocalResources.current
    var lithium by rememberSaveable { mutableStateOf(s.batteryType.isLithium) }
    var gate by remember { mutableStateOf(false) }
    val type = if (lithium) BatteryType.LIFEPO4 else BatteryType.TUBULAR
    val loadW = load.backupWatts.coerceAtLeast(1)
    val r = PowerCalc.size(s, loadW, hours, type)
    val mine = s.hasInverter && s.systemKind == SystemKind.INVERTER

    AppCard {
        CardTitle(stringResource(R.string.size_chemistry))
        Segmented(listOf(stringResource(R.string.battery_tubular), stringResource(R.string.battery_lifepo4)), if (lithium) 1 else 0, { lithium = it == 1 })
    }

    HeroCard {
        Text(stringResource(R.string.size_recommended), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.heroAccent)
        ResultLine(
            Icons.Outlined.ElectricBolt, stringResource(R.string.size_inverter_line, r.inverterVa),
            stringResource(R.string.size_inverter_min, r.minVa) +
                if (mine) " · " + stringResource(if (s.inverterVa >= r.minVa) R.string.size_yours_enough else R.string.size_yours_small, s.inverterVa) else "",
        )
        ResultLine(
            Icons.Outlined.BatteryChargingFull,
            stringResource(R.string.size_battery_line, r.battery.count, r.battery.ah, stringResource(type.label)),
            stringResource(R.string.size_battery_sub, r.battery.systemVoltage, Fmt.int(r.battery.storedWh), Describe.wiring(res, r.battery)),
        )
        HorizontalDivider(color = AppTheme.colors.heroTrack)
        Row {
            HeroStat(stringResource(R.string.size_dc_current), "${Fmt.num(r.dcAmps)} A", Modifier.weight(1f))
            HeroStat(stringResource(R.string.size_cable), (if (r.cableRuns > 1) "${r.cableRuns}× " else "") + Units.cable(r.cableMm2, s.units), Modifier.weight(1f))
            HeroStat(stringResource(R.string.size_fuse), "${r.fuseAmps} A", Modifier.weight(1f))
        }
    }

    if (r.highCurrent) {
        Banner(stringResource(R.string.size_high_current, Fmt.num(r.dcAmps, 0), r.cableRuns), Tone.Bad)
    }
    if (mine) {
        val currentH = PowerCalc.backupHours(s, loadW)
        val gapWh = (r.battery.requiredWh - PowerCalc.storedWh(s)).toInt()
        Banner(
            stringResource(R.string.size_current_gives, Fmt.hours(currentH)) + " " +
                if (gapWh > 0) stringResource(R.string.size_gap, hours.toInt(), Fmt.int(gapWh)) else stringResource(R.string.size_meets, hours.toInt()),
            if (gapWh > 0) Tone.Warn else Tone.Good,
        )
    }

    AppCard {
        CardTitle(stringResource(R.string.size_how))
        Step(1, stringResource(R.string.size_step1, loadW, s.powerFactor.toString(), s.headroomPercent, r.minVa))
        Step(2, stringResource(R.string.size_step2, loadW, hours.toInt(), Fmt.int(r.energyWh)))
        Step(3, stringResource(R.string.size_step3, type.defaultDod, s.inverterEfficiency, Fmt.int(r.battery.requiredWh)))
        Step(4, stringResource(R.string.size_step4))
        BodyMuted(stringResource(R.string.size_defaults_hint))
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SecondaryButton(stringResource(if (saved) R.string.saved else R.string.use_as_my_system), {
            vm.updateSettings {
                it.copy(
                    hasInverter = true, systemKind = SystemKind.INVERTER,
                    inverterVa = r.inverterVa, batteryType = type, dodPercent = type.defaultDod,
                    batteryAh = r.battery.ah, batteryCount = r.battery.count, batteryVoltage = 12,
                )
            }
            onSaved()
        }, Modifier.weight(1f), icon = if (saved) Icons.Outlined.Check else Icons.Outlined.Save)
        PrimaryButton(stringResource(R.string.size_share_pdf), { gate = true }, Modifier.weight(1f), amber = true, icon = Icons.Outlined.Lock)
    }

    if (gate) {
        RewardGateDialog(
            feature = stringResource(R.string.size_pdf_feature),
            description = stringResource(R.string.size_pdf_desc),
            onDismiss = { gate = false },
            onWatch = {
                gate = false
                AdManager.showRewarded(context.findActivity(), onReward = {
                    val uri = ReportExporter.sizingPlanPdf(context, loadW, hours, type, r, s)
                    ReportExporter.share(context, uri, "application/pdf", res.getString(R.string.pdf_plan_title))
                })
            },
        )
    }
}

@Composable
private fun StorageSizing(vm: MainViewModel, s: AppSettings, load: LoadSummary, hours: Double, home: Boolean, saved: Boolean, onSaved: () -> Unit) {
    val loadW = load.backupWatts.coerceAtLeast(1)
    val p = if (home) PowerCalc.sizeHomeBattery(loadW, load.peakWatts, hours) else PowerCalc.sizePowerStation(loadW, load.peakWatts, hours)
    val kind = if (home) SystemKind.HOME_BATTERY else SystemKind.POWER_STATION
    val capacityText = if (home) "${Fmt.num(p.capacityWh / 1000.0)} kWh" else Fmt.energy(p.capacityWh.toDouble())

    HeroCard {
        Text(stringResource(R.string.size_recommended), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.heroAccent)
        ResultLine(
            Icons.Outlined.BatteryChargingFull,
            stringResource(if (home) R.string.size_home_line else R.string.size_station_line, capacityText),
            stringResource(R.string.size_storage_need, Fmt.int(p.requiredWh)),
        )
        HorizontalDivider(color = AppTheme.colors.heroTrack)
        Row {
            HeroStat(stringResource(R.string.size_min_output), "${Fmt.int(p.outputW)} W", Modifier.weight(1f))
            HeroStat(stringResource(R.string.size_min_surge), "${Fmt.int(p.surgeW)} W", Modifier.weight(1f))
        }
    }

    if (s.hasInverter && s.systemKind == kind) {
        val currentH = PowerCalc.backupHours(s, loadW)
        Banner(
            stringResource(R.string.size_current_gives, Fmt.hours(currentH)) + " " +
                if (currentH >= hours) stringResource(R.string.size_meets, hours.toInt()) else stringResource(R.string.size_gap, hours.toInt(), Fmt.int(p.requiredWh - PowerCalc.storedWh(s))),
            if (currentH >= hours) Tone.Good else Tone.Warn,
        )
    }
    if (load.peakWatts > p.outputW) Banner(stringResource(R.string.size_surge_note, Fmt.int(load.peakWatts)), Tone.Warn)

    AppCard {
        CardTitle(stringResource(R.string.size_how))
        Step(1, stringResource(R.string.size_step2, loadW, hours.toInt(), Fmt.int(loadW * hours)))
        Step(2, stringResource(if (home) R.string.size_step_home else R.string.size_step_station, Fmt.int(p.requiredWh)))
        Step(3, stringResource(R.string.size_step_output))
        BodyMuted(stringResource(if (home) R.string.size_home_tip else R.string.size_station_tip))
    }

    SecondaryButton(stringResource(if (saved) R.string.saved else R.string.use_as_my_system), {
        vm.updateSettings { it.copy(hasInverter = true, systemKind = kind, storageWh = p.capacityWh, outputW = p.outputW, surgeW = p.surgeW) }
        onSaved()
    }, Modifier.fillMaxWidth(), icon = if (saved) Icons.Outlined.Check else Icons.Outlined.Save)
}

@Composable
private fun GeneratorSizing(vm: MainViewModel, s: AppSettings, load: LoadSummary, hours: Double, saved: Boolean, onSaved: () -> Unit) {
    val loadW = load.backupWatts.coerceAtLeast(1)
    val g = PowerCalc.sizeGenerator(s, loadW, load.peakWatts, hours)
    val fuelName = stringResource(s.genFuel.label)

    HeroCard {
        Text(stringResource(R.string.size_recommended), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.heroAccent)
        ResultLine(
            Icons.Outlined.ElectricBolt, stringResource(R.string.size_gen_line, Fmt.int(g.ratedW)),
            stringResource(R.string.size_gen_sub, Fmt.int(g.surgeW), fuelName),
        )
        ResultLine(
            Icons.Outlined.LocalGasStation, stringResource(R.string.size_gen_fuel, Describe.fuel(g.litersNeeded, s.units), hours.toInt()),
            stringResource(R.string.size_gen_rate, Describe.fuel(g.litersPerHour, s.units)),
        )
        if (s.fuelPrice > 0) {
            HorizontalDivider(color = AppTheme.colors.heroTrack)
            Row {
                HeroStat(stringResource(R.string.size_gen_cost_period, hours.toInt()), Fmt.money(s.currency, g.litersNeeded * s.fuelPrice), Modifier.weight(1f))
                HeroStat(stringResource(R.string.size_gen_cost_hour), Fmt.money(s.currency, g.litersPerHour * s.fuelPrice), Modifier.weight(1f))
            }
        }
    }

    Banner(stringResource(R.string.size_gen_safety), Tone.Bad)

    AppCard {
        CardTitle(stringResource(R.string.size_how))
        Step(1, stringResource(R.string.size_step_gen1, loadW, Fmt.int(load.peakWatts)))
        Step(2, stringResource(R.string.size_step_gen2))
        Step(3, stringResource(R.string.size_step_gen3, fuelName))
        BodyMuted(stringResource(R.string.size_gen_tip))
    }

    SecondaryButton(stringResource(if (saved) R.string.saved else R.string.use_as_my_system), {
        vm.updateSettings { it.copy(hasInverter = true, systemKind = SystemKind.GENERATOR, genRatedW = g.ratedW, genSurgeW = g.surgeW, genFullLoadLph = 0.0) }
        onSaved()
    }, Modifier.fillMaxWidth(), icon = if (saved) Icons.Outlined.Check else Icons.Outlined.Save)
}

@Composable
private fun ResultLine(icon: ImageVector, title: String, sub: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconBadge(icon, container = AppTheme.colors.heroSoft, tint = AppTheme.colors.heroAccent)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.onHeroMuted)
        }
    }
}

@Composable
private fun Step(n: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$n.", style = NumberStyle.copy(fontSize = 13.sp), color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
