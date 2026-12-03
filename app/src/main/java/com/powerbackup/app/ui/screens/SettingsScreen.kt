package com.powerbackup.app.ui.screens

import android.app.LocaleManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.LocaleList
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.powerbackup.app.BuildConfig
import com.powerbackup.app.R
import com.powerbackup.app.ads.AdManager
import com.powerbackup.app.ads.NativeAdCard
import com.powerbackup.app.data.AppSettings
import com.powerbackup.app.data.SystemKind
import com.powerbackup.app.domain.Describe
import com.powerbackup.app.export.ReportExporter
import com.powerbackup.app.ui.MainViewModel
import com.powerbackup.app.ui.Navigator
import com.powerbackup.app.ui.Routes
import com.powerbackup.app.ui.components.AppCard
import com.powerbackup.app.ui.components.AppScreen
import com.powerbackup.app.ui.components.Hairline
import com.powerbackup.app.ui.components.ListCard
import com.powerbackup.app.ui.components.NavRow
import com.powerbackup.app.ui.components.NumberField
import com.powerbackup.app.ui.components.Pills
import com.powerbackup.app.ui.components.RewardGateDialog
import com.powerbackup.app.ui.components.Segmented
import com.powerbackup.app.ui.components.ToggleRow
import com.powerbackup.app.ui.components.ValueRow
import com.powerbackup.app.ads.findActivity
import com.powerbackup.app.ui.openStore
import com.powerbackup.app.widget.OutageWidgetProvider
import java.util.Locale

/** Hosted privacy policy (required by Play for apps with ads). */
private const val PRIVACY_POLICY_URL = "https://superdevlabs.blogspot.com/p/privacy-policy-powerbackup.html"

/** Languages the app ships. Empty tag = follow the phone. Names are shown in their own language. */
private val LANGUAGES = listOf("", "en", "es", "pt", "fr", "hi", "in")

private data class NumberEdit(
    val title: String,
    val value: Double,
    val suffix: String?,
    val decimals: Boolean,
    val apply: (AppSettings, Double) -> AppSettings,
)

@Composable
fun SettingsScreen(vm: MainViewModel, nav: Navigator) {
    val s = vm.settings.collectAsState().value ?: return
    val outages by vm.outages.collectAsState()
    val context = LocalContext.current
    val res = LocalResources.current
    val activity = context.findActivity()
    var edit by remember { mutableStateOf<NumberEdit?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var exportGate by remember { mutableStateOf(false) }
    var pickLanguage by remember { mutableStateOf(false) }
    val askForReminders = rememberNotificationPermission { granted -> vm.setNotifications(granted) }
    val askForOutageAlerts = rememberNotificationPermission { granted -> vm.setOutageAlerts(granted) }
    val widgetManager = remember { AppWidgetManager.getInstance(context) }
    val canPinWidget = remember { widgetManager.isRequestPinAppWidgetSupported }
    val csvTitle = stringResource(R.string.outages_title)

    AppScreen(title = stringResource(R.string.tab_more)) {
        AppCard(padding = 0.dp) {
            NavRow(Icons.Outlined.Tune, stringResource(R.string.my_system), Describe.system(res, s)) { nav.open(Routes.SETUP) }
            Hairline(Modifier.padding(horizontal = 16.dp))
            NavRow(
                Icons.Outlined.BatteryChargingFull,
                stringResource(if (s.systemKind == SystemKind.GENERATOR) R.string.care_title_generator else R.string.care_title_battery),
                stringResource(R.string.home_tool_care),
            ) { nav.open(Routes.BATTERY) }
            Hairline(Modifier.padding(horizontal = 16.dp))
            NavRow(Icons.Outlined.MedicalServices, stringResource(R.string.medical_title), stringResource(R.string.home_tool_medical)) { nav.open(Routes.MEDICAL) }
            Hairline(Modifier.padding(horizontal = 16.dp))
            NavRow(Icons.Outlined.Checklist, stringResource(R.string.prep_title), stringResource(R.string.home_tool_prep)) { nav.open(Routes.PREP) }
            Hairline(Modifier.padding(horizontal = 16.dp))
            NavRow(Icons.Outlined.CalendarMonth, stringResource(R.string.schedule_title), stringResource(R.string.home_tool_schedule)) { nav.open(Routes.SCHEDULE) }
            Hairline(Modifier.padding(horizontal = 16.dp))
            NavRow(Icons.AutoMirrored.Outlined.MenuBook, stringResource(R.string.guide_title), stringResource(R.string.home_tool_guide)) { nav.open(Routes.GUIDE) }
        }

        ListCard(
            title = stringResource(R.string.settings_region_language),
            rows = buildList<@Composable () -> Unit> {
                add {
                    ValueRow(stringResource(R.string.setup_region), stringResource(R.string.settings_region_sub), stringResource(s.region.label), Icons.Outlined.Public) {
                        nav.open(Routes.SETUP)
                    }
                }
                add {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.setup_units), style = MaterialTheme.typography.bodyLarge)
                        Segmented(
                            listOf(stringResource(R.string.units_metric), stringResource(R.string.units_us)), s.units.ordinal,
                            { i -> vm.updateSettings { it.copy(units = com.powerbackup.app.domain.UnitSystem.entries[i]) } },
                        )
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add {
                        ValueRow(stringResource(R.string.settings_language), null, currentLanguageName(context), Icons.Outlined.Language) { pickLanguage = true }
                    }
                }
            },
        )

        ListCard(
            title = stringResource(R.string.settings_appearance),
            rows = buildList<@Composable () -> Unit> {
                add {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.bodyLarge)
                        Segmented(
                            listOf(stringResource(R.string.settings_theme_system), stringResource(R.string.settings_theme_light), stringResource(R.string.settings_theme_dark)),
                            s.themeMode, { m -> vm.updateSettings { it.copy(themeMode = m) } },
                        )
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    add { ToggleRow(stringResource(R.string.settings_dynamic), stringResource(R.string.settings_dynamic_sub), s.dynamicColor) { on -> vm.updateSettings { it.copy(dynamicColor = on) } } }
                }
            },
        )

        ListCard(
            title = stringResource(R.string.settings_alerts),
            rows = buildList<@Composable () -> Unit> {
                add {
                    ToggleRow(stringResource(R.string.settings_live), stringResource(R.string.settings_live_sub), s.outageAlerts) { on ->
                        if (on) askForOutageAlerts() else vm.setOutageAlerts(false)
                    }
                }
                add {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.settings_run_out), style = MaterialTheme.typography.bodyLarge)
                        val opts = listOf(0, 10, 15, 30)
                        val off = stringResource(R.string.settings_off)
                        Pills(opts.map { if (it == 0) off else "$it min" }, opts.indexOf(s.runOutWarnMinutes)) { i ->
                            vm.updateSettings { it.copy(runOutWarnMinutes = opts[i]) }
                        }
                    }
                }
                add { ToggleRow(stringResource(R.string.settings_reminders), stringResource(R.string.settings_reminders_sub), s.notifications) { on -> if (on) askForReminders() else vm.setNotifications(false) } }
                if (canPinWidget) {
                    add {
                        ValueRow(stringResource(R.string.settings_widget), stringResource(R.string.settings_widget_sub), "", Icons.Outlined.Widgets) {
                            widgetManager.requestPinAppWidget(ComponentName(context, OutageWidgetProvider::class.java), null, null)
                        }
                    }
                }
            },
        )

        val pf = stringResource(R.string.settings_pf)
        val headroom = stringResource(R.string.settings_headroom)
        val eff = stringResource(R.string.settings_efficiency)
        val dod = stringResource(R.string.settings_dod)
        val volts = stringResource(R.string.setup_grid_voltage)
        ListCard(
            title = stringResource(R.string.settings_defaults),
            rows = listOf<@Composable () -> Unit>(
                { ValueRow(pf, stringResource(R.string.settings_pf_sub), s.powerFactor.toString()) { edit = NumberEdit(pf, s.powerFactor, null, true) { a, v -> a.copy(powerFactor = v.coerceIn(0.5, 1.0)) } } },
                { ValueRow(headroom, stringResource(R.string.settings_headroom_sub), "${s.headroomPercent}%") { edit = NumberEdit(headroom, s.headroomPercent.toDouble(), "%", false) { a, v -> a.copy(headroomPercent = v.toInt().coerceIn(0, 100)) } } },
                { ValueRow(eff, stringResource(R.string.settings_efficiency_sub), "${s.inverterEfficiency}%") { edit = NumberEdit(eff, s.inverterEfficiency.toDouble(), "%", false) { a, v -> a.copy(inverterEfficiency = v.toInt().coerceIn(50, 99)) } } },
                { ValueRow(dod, stringResource(R.string.settings_dod_sub), "${s.dodPercent}%") { edit = NumberEdit(dod, s.dodPercent.toDouble(), "%", false) { a, v -> a.copy(dodPercent = v.toInt().coerceIn(10, 100)) } } },
                { ValueRow(volts, stringResource(R.string.settings_volts_sub), "${s.gridVoltage} V") { edit = NumberEdit(volts, s.gridVoltage.toDouble(), "V", false) { a, v -> a.copy(gridVoltage = v.toInt().coerceIn(100, 260)) } } },
            ),
        )

        NativeAdCard()

        ListCard(
            title = stringResource(R.string.settings_data),
            rows = listOf<@Composable () -> Unit>(
                { ValueRow(stringResource(R.string.settings_export), stringResource(R.string.settings_export_sub), "${outages.size}", Icons.Outlined.FileDownload) { exportGate = true } },
                { ValueRow(stringResource(R.string.settings_clear), stringResource(R.string.settings_clear_sub), "", Icons.Outlined.DeleteSweep) { confirmClear = true } },
            ),
        )

        val aboutRows = mutableListOf<@Composable () -> Unit>(
            { ValueRow(stringResource(R.string.settings_rate), null, "", Icons.Outlined.StarRate) { openStore(context) } },
            { ValueRow(stringResource(R.string.settings_privacy), null, "", Icons.Outlined.PrivacyTip) { context.startActivity(Intent(Intent.ACTION_VIEW, PRIVACY_POLICY_URL.toUri())) } },
        )
        if (AdManager.privacyOptionsRequired && activity != null) {
            aboutRows += { ValueRow(stringResource(R.string.settings_ad_privacy), stringResource(R.string.settings_ad_privacy_sub), "", Icons.Outlined.Shield) { AdManager.showPrivacyOptions(activity) } }
        }
        aboutRows += { ValueRow(stringResource(R.string.settings_version), stringResource(R.string.settings_offline), BuildConfig.VERSION_NAME, Icons.Outlined.Info) { } }
        ListCard(title = stringResource(R.string.settings_about), rows = aboutRows)
    }

    edit?.let { e ->
        var value by remember(e) { mutableStateOf(e.value) }
        AlertDialog(
            onDismissRequest = { edit = null },
            title = { Text(e.title) },
            text = { NumberField(e.title, value, { value = it }, Modifier.fillMaxWidth(), suffix = e.suffix, decimals = e.decimals) },
            confirmButton = { TextButton(onClick = { vm.updateSettings { e.apply(it, value) }; edit = null }) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { edit = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            icon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null) },
            title = { Text(stringResource(R.string.settings_clear_title)) },
            text = { Text(stringResource(R.string.settings_clear_body, outages.size)) },
            confirmButton = {
                TextButton(
                    onClick = { vm.clearOutages(); confirmClear = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.settings_delete_all)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (exportGate) {
        RewardGateDialog(
            feature = stringResource(R.string.insights_csv_feature),
            description = stringResource(R.string.insights_csv_desc),
            onDismiss = { exportGate = false },
            onWatch = {
                exportGate = false
                AdManager.showRewarded(activity, onReward = {
                    val uri = ReportExporter.outageCsv(context, outages)
                    ReportExporter.share(context, uri, "text/csv", csvTitle)
                })
            },
        )
    }

    if (pickLanguage && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val lm = context.getSystemService(LocaleManager::class.java)
        val current = lm.applicationLocales.takeIf { !it.isEmpty }?.get(0)?.language ?: ""
        val system = stringResource(R.string.settings_language_system)
        AlertDialog(
            onDismissRequest = { pickLanguage = false },
            title = { Text(stringResource(R.string.settings_language)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    LANGUAGES.forEach { tag ->
                        val selected = tag == current || (tag == "in" && current == "id")
                        ListItem(
                            leadingContent = { RadioButton(selected = selected, onClick = null) },
                            headlineContent = { Text(if (tag.isEmpty()) system else languageName(tag)) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.selectable(selected = selected, role = Role.RadioButton) {
                                lm.applicationLocales = if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
                                pickLanguage = false
                            },
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickLanguage = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private fun languageName(tag: String): String {
    val l = Locale.forLanguageTag(tag)
    return l.getDisplayName(l).replaceFirstChar { it.titlecase(l) }
}

@Composable
private fun currentLanguageName(context: android.content.Context): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return ""
    val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
    return if (locales.isEmpty) stringResource(R.string.settings_language_system) else languageName(locales[0].toLanguageTag())
}
