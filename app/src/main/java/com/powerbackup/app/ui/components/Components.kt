@file:OptIn(ExperimentalLayoutApi::class)

package com.powerbackup.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ui.theme.NumberStyle
import com.powerbackup.app.ui.theme.PB

val CardShape = RoundedCornerShape(16.dp)

/** Scrolling screen body with the app's standard padding and spacing. */
@Composable
fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PB.Ground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onBack != null) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(PB.Card)
                    .border(1.dp, PB.Line, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            }
        }
        Column(Modifier.weight(1f)) {
            if (subtitle != null && onBack == null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PB.Muted)
            Text(title, style = MaterialTheme.typography.headlineMedium)
            if (subtitle != null && onBack != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PB.Muted)
        }
        trailing()
    }
}

@Composable
fun SectionTitle(text: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    color: Color = PB.Card,
    border: Color? = PB.Line,
    padding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    var m = modifier.fillMaxWidth().clip(CardShape).background(color)
    if (border != null) m = m.border(1.dp, border, CardShape)
    if (onClick != null) m = m.clickable(role = Role.Button, onClick = onClick)
    Column(m.padding(padding), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
fun NavyCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    AppCard(modifier = modifier, color = PB.Navy, border = null, padding = 16.dp, content = content)

@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, valueColor: Color = PB.Ink) {
    AppCard(modifier = modifier, padding = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = NumberStyle.copy(fontSize = 18.sp), color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, style = MaterialTheme.typography.bodySmall, color = PB.Muted)
        }
    }
}

/** Label / value pair for dark hero cards. */
@Composable
fun HeroStat(label: String, value: String, modifier: Modifier = Modifier, big: Boolean = false, valueColor: Color = Color.White) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted)
        Text(value, style = NumberStyle.copy(fontSize = if (big) 26.sp else 16.sp), color = valueColor)
    }
}

@Composable
fun Meter(fraction: Float, modifier: Modifier = Modifier, track: Color = PB.NavyLine, fill: Color = PB.Amber, height: Dp = 8.dp) {
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(height / 2)).background(track)) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(height / 2)).background(fill)
        )
    }
}

/** Equal-width segmented control. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFE8EAE5)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).heightIn(min = 40.dp).clip(RoundedCornerShape(9.dp))
                    .background(if (sel) PB.Card else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                    color = if (sel) PB.Ink else Color(0xFF4A515B),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

/** Wrapping pill selector. */
@Composable
fun Pills(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, label -> Pill(label, i == selected) { onSelect(i) } }
    }
}

@Composable
fun Pill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(50))
            .background(if (selected) PB.Navy else PB.Card)
            .border(1.dp, if (selected) PB.Navy else Color(0xFFD5D8D1), RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 13.sp, color = if (selected) Color.White else PB.Ink, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

/** Numeric input that keeps the user's raw text while typing and reports parsed values. */
@Composable
fun NumberField(
    label: String,
    value: Double,
    onValue: (Double) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    decimals: Boolean = false,
) {
    fun show(v: Double) = if (decimals) v.toString().removeSuffix(".0") else v.toLong().toString()
    var text by remember { mutableStateOf(show(value)) }
    LaunchedEffect(value) { if (text.toDoubleOrNull() != value) text = show(value) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val clean = raw.filter { it.isDigit() || (decimals && it == '.') }.take(7)
            text = clean
            clean.toDoubleOrNull()?.let(onValue)
        },
        label = { Text(label, maxLines = 1) },
        suffix = if (suffix != null) { { Text(suffix, color = PB.Muted) } } else null,
        singleLine = true,
        textStyle = NumberStyle.copy(fontSize = 16.sp),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimals) KeyboardType.Decimal else KeyboardType.Number),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = PB.Card, unfocusedContainerColor = PB.Card),
        modifier = modifier,
    )
}

@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Switch) { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PB.Muted)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = PB.Navy, checkedThumbColor = Color.White),
        )
    }
}

@Composable
fun ValueRow(title: String, subtitle: String?, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PB.Muted)
        }
        Text(value, style = NumberStyle.copy(fontSize = 13.sp), color = Color(0xFF4A515B))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF8C929A))
    }
}

@Composable
fun Hairline() = Box(Modifier.fillMaxWidth().height(1.dp).background(PB.LineSoft))

/** White card holding a list of rows separated by hairlines. */
@Composable
fun ListCard(title: String? = null, rows: List<@Composable () -> Unit>) {
    Column(Modifier.fillMaxWidth().clip(CardShape).background(PB.Card).border(1.dp, PB.Line, CardShape)) {
        if (title != null) Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 4.dp))
        rows.forEachIndexed { i, row ->
            if (i > 0) Hairline()
            row()
        }
    }
}

enum class Tone { Info, Warn, Good, Bad }

@Composable
fun Banner(text: String, tone: Tone = Tone.Info, icon: ImageVector? = null, onClick: (() -> Unit)? = null) {
    val (bg, fg, line) = when (tone) {
        Tone.Info -> Triple(PB.Info, PB.InfoInk, null)
        Tone.Warn -> Triple(PB.AmberSoft, PB.AmberInk, PB.AmberLine)
        Tone.Good -> Triple(PB.GoodSoft, PB.GoodInk, null)
        Tone.Bad -> Triple(PB.OutageSoft, PB.OutageInk, null)
    }
    val defaultIcon = when (tone) {
        Tone.Info -> Icons.Outlined.Info
        Tone.Warn -> Icons.Outlined.WarningAmber
        Tone.Good -> Icons.Outlined.CheckCircle
        Tone.Bad -> Icons.Outlined.WarningAmber
    }
    var m = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg)
    if (line != null) m = m.border(1.dp, line, RoundedCornerShape(12.dp))
    if (onClick != null) m = m.clickable(onClick = onClick)
    Row(m.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon ?: defaultIcon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = fg, modifier = Modifier.weight(1f))
        if (onClick != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = fg)
    }
}

@Composable
fun TipBanner(text: String) = Banner(text, Tone.Warn, Icons.Outlined.Lightbulb)

@Composable
fun StatusBadge(text: String, tone: Tone) {
    val (bg, fg) = when (tone) {
        Tone.Good -> PB.GoodSoft to PB.GoodInk
        Tone.Bad -> PB.OutageSoft to PB.OutageInk
        Tone.Warn -> Color(0xFFFFF1C2) to Color(0xFF6B4700)
        Tone.Info -> PB.Info to PB.InfoInk
    }
    Text(
        text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, amber: Boolean = false, icon: ImageVector? = null, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (amber) PB.Amber else PB.Navy,
            contentColor = if (amber) PB.Ink else Color.White,
        ),
    ) {
        if (icon != null) { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = PB.Card, contentColor = PB.Ink),
    ) {
        if (icon != null) { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

/** Explains a rewarded unlock before the ad is shown. */
@Composable
fun RewardGateDialog(feature: String, description: String, onWatch: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.PlayCircle, contentDescription = null, tint = PB.Navy) },
        title = { Text("Unlock $feature") },
        text = { Text("$description\n\nWatch a short video ad to unlock it now.") },
        confirmButton = {
            Button(onClick = onWatch, colors = ButtonDefaults.buttonColors(containerColor = PB.Navy)) { Text("Watch ad") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not now") } },
    )
}

@Composable
fun KeyValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = PB.Muted, modifier = Modifier.weight(1f))
        Text(value, style = NumberStyle.copy(fontSize = 13.sp))
    }
}
