@file:OptIn(ExperimentalLayoutApi::class)

package com.powerbackup.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.ripple
import androidx.compose.ui.composed
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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

val CardShape = RoundedCornerShape(22.dp)
val TileShape = RoundedCornerShape(18.dp)
val FieldShape = RoundedCornerShape(14.dp)

/** Soft elevated surface: a light shadow in light mode, a hairline border in dark mode. */
fun Modifier.surface(shape: Shape = CardShape, color: Color = PB.Card, elevated: Boolean = true): Modifier {
    var m = this
    if (elevated && !PB.isDark) m = m.shadow(6.dp, shape, ambientColor = Color(0x140F172A), spotColor = Color(0x1F0F172A))
    m = m.clip(shape).background(color)
    if (PB.isDark || !elevated) m = m.border(1.dp, PB.CardBorder, shape)
    return m
}

/** Height of the gradient header band drawn behind the top of every screen. */
private val BandHeight = 210.dp

/**
 * Scrolling screen body. A deep gradient band with a rounded bottom sits behind the header and the
 * top of the first card, so every screen opens with a bold coloured section instead of a blank top.
 * The band extends under the status bar; a fixed strip keeps the status bar readable while scrolling.
 */
private val LocalHeaderBottom = compositionLocalOf<((Float) -> Unit)?> { null }

@Composable
fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    // The band ends a fixed distance below the screen header, so it always frames the header and the
    // top of the first control, whatever the header's height. Home (custom header) uses the default.
    var headerBottomPx by remember { mutableStateOf<Float?>(null) }
    var bandTopPx by remember { mutableStateOf(0f) }
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bandHeight = headerBottomPx?.let { with(density) { (it - bandTopPx).toDp() } + 64.dp } ?: (BandHeight + statusTop)
    Box(Modifier.fillMaxSize().background(PB.Ground)) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        ) {
            Box {
                Box(
                    Modifier.fillMaxWidth()
                        .onGloballyPositioned { bandTopPx = it.positionInRoot().y }
                        .height(bandHeight)
                        .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                        .background(PB.BandBrush)
                ) { BandDecor() }
                CompositionLocalProvider(LocalHeaderBottom provides { headerBottomPx = it }) {
                    Column(
                        Modifier.fillMaxWidth().statusBarsPadding()
                            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        content = content,
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(PB.BandStart))
    }
}

/** Soft glowing circles in the header band. */
@Composable
private fun BandDecor() {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(
            Brush.radialGradient(listOf(Color(0x55FFB31A), Color.Transparent), center = Offset(size.width * 0.92f, size.height * 0.18f), radius = size.width * 0.45f),
            radius = size.width * 0.45f, center = Offset(size.width * 0.92f, size.height * 0.18f),
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0x406B3FD8), Color.Transparent), center = Offset(size.width * 0.05f, size.height * 0.95f), radius = size.width * 0.55f),
            radius = size.width * 0.55f, center = Offset(size.width * 0.05f, size.height * 0.95f),
        )
        drawCircle(Color.White.copy(alpha = 0.05f), radius = size.width * 0.28f, center = Offset(size.width * 0.86f, size.height * 0.05f), style = Stroke(1.5.dp.toPx()))
        drawCircle(Color.White.copy(alpha = 0.04f), radius = size.width * 0.40f, center = Offset(size.width * 0.86f, size.height * 0.05f), style = Stroke(1.dp.toPx()))
    }
}

/** Screen title sitting on the header band (white text). */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val report = LocalHeaderBottom.current
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp)
            .onGloballyPositioned { c -> report?.invoke(c.positionInRoot().y + c.size.height) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) HeaderIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
        Column(Modifier.weight(1f)) {
            if (subtitle != null && onBack == null) {
                Text(subtitle.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
            }
            Text(
                title,
                style = if (onBack == null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null && onBack != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
        }
        trailing()
    }
}

/** Round glass icon button used on the header band. */
@Composable
fun HeaderIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).tap(CircleShape, onClick = onClick).background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(22.dp)) }
}

/**
 * Clickable that clips to [shape], shows a ripple and shrinks slightly while pressed, so every
 * tappable surface feels physical. Put background/border modifiers after it.
 */
fun Modifier.tap(shape: Shape, role: Role = Role.Button, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.965f else 1f, tween(120), label = "press")
    this.graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(shape)
        .clickable(interactionSource = source, indication = ripple(), role = role, onClick = onClick)
}

@Composable
fun SectionTitle(text: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 4.dp, height = 16.dp).clip(RoundedCornerShape(2.dp)).background(PB.Amber))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PB.Ink, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Small accent link used next to section titles. */
@Composable
fun TextLink(text: String, onClick: () -> Unit) {
    Text(
        text, color = PB.Navy, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    color: Color = PB.Card,
    border: Color? = PB.Line,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // A custom background (tinted card) is drawn flat; the default white card gets the soft elevation.
    var m = modifier.fillMaxWidth()
    m = if (color == PB.Card) m.surface(CardShape, color) else m.clip(CardShape).background(color)
    if (color != PB.Card && border != null && border != PB.Line) m = m.border(1.dp, border, CardShape)
    if (onClick != null) m = m.clickable(role = Role.Button, onClick = onClick)
    Column(m.padding(padding), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

/** Dark gradient hero card used for headline results. */
@Composable
fun NavyCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier.fillMaxWidth()
            .shadow(if (PB.isDark) 0.dp else 16.dp, CardShape, ambientColor = Color(0x553D3FD8), spotColor = Color(0x663D3FD8))
            .clip(CardShape).background(PB.HeroBrush)
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha = 0.07f), radius = size.height * 0.75f, center = Offset(size.width * 1.02f, -size.height * 0.1f))
            drawCircle(Color.White.copy(alpha = 0.05f), radius = size.height * 0.5f, center = Offset(size.width * 0.95f, size.height * 1.05f))
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

/** Chip shown on hero cards. */
@Composable
fun HeroChip(text: String) {
    Text(
        text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(PB.NavySoft).padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, valueColor: Color = PB.Ink, icon: ImageVector? = null) {
    Column(modifier.surface(TileShape).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (icon != null) Icon(icon, contentDescription = null, tint = valueColor.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
        Text(value, style = NumberStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold), color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.bodySmall, color = PB.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Label / value pair for dark hero cards. */
@Composable
fun HeroStat(label: String, value: String, modifier: Modifier = Modifier, big: Boolean = false, valueColor: Color = Color.White) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = PB.OnNavyMuted)
        Text(value, style = NumberStyle.copy(fontSize = if (big) 28.sp else 17.sp, fontWeight = FontWeight.Bold), color = valueColor)
    }
}

/** Animated progress bar. On hero cards pass a translucent [track]. */
@Composable
fun Meter(fraction: Float, modifier: Modifier = Modifier, track: Color = PB.NavyLine, fill: Color = PB.Amber, height: Dp = 10.dp) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(600), label = "meter")
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(height / 2)).background(track)) {
        if (f > 0f) Box(
            Modifier.fillMaxHeight().fillMaxWidth(f).clip(RoundedCornerShape(height / 2))
                .background(Brush.horizontalGradient(listOf(fill.copy(alpha = 0.75f), fill)))
        )
    }
}

/** Circular gauge: [fraction] of the ring is filled, [content] sits in the centre. */
@Composable
fun RingGauge(
    fraction: Float,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    stroke: Dp = 12.dp,
    track: Color = PB.NavyLine,
    fill: Color = PB.Amber,
    content: @Composable BoxScope.() -> Unit,
) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(800), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val d = this.size.minDimension - w
            val tl = Offset(w / 2, w / 2)
            drawArc(track, 135f, 270f, false, tl, Size(d, d), style = Stroke(w, cap = StrokeCap.Round))
            if (f > 0f) drawArc(fill, 135f, 270f * f, false, tl, Size(d, d), style = Stroke(w, cap = StrokeCap.Round))
        }
        content()
    }
}

/** Equal-width segmented control. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(PB.Track).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            var m = Modifier.weight(1f).heightIn(min = 42.dp)
            m = if (sel) m.surface(RoundedCornerShape(12.dp)) else m.clip(RoundedCornerShape(12.dp))
            Box(m.clickable(role = Role.Tab) { onSelect(i) }, contentAlignment = Alignment.Center) {
                Text(
                    label, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    color = if (sel) PB.Ink else PB.Muted,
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
        Modifier.heightIn(min = 40.dp).tap(PillShape, onClick = onClick)
            .background(if (selected) PB.PrimaryBrush else Brush.linearGradient(listOf(PB.Card, PB.Card)))
            .border(1.dp, if (selected) Color.Transparent else PB.Line, PillShape)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 13.sp, color = if (selected) Color.White else PB.Ink, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

/**
 * Numeric input that keeps the user's raw text while typing and reports parsed values.
 * While the field has focus the text is never overwritten, so a caller that clamps the value
 * (e.g. 10..100 %) doesn't turn "8" into "10" mid-typing; the clamped value shows on blur.
 */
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
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value, focused) { if (!focused && text.toDoubleOrNull() != value) text = show(value) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            var seenDot = false
            val clean = raw.filter { c ->
                when {
                    c.isDigit() -> true
                    decimals && c == '.' && !seenDot -> { seenDot = true; true }
                    else -> false
                }
            }.take(7)
            text = clean
            clean.toDoubleOrNull()?.let(onValue)
        },
        label = { Text(label, maxLines = 1) },
        suffix = if (suffix != null) { { Text(suffix, color = PB.Muted) } } else null,
        singleLine = true,
        textStyle = NumberStyle.copy(fontSize = 16.sp, color = PB.Ink),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimals) KeyboardType.Decimal else KeyboardType.Number),
        shape = FieldShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = PB.Card, unfocusedContainerColor = PB.Card,
            focusedBorderColor = PB.Navy, unfocusedBorderColor = PB.Line,
            focusedLabelColor = PB.Navy, unfocusedLabelColor = PB.Muted, cursorColor = PB.Navy,
        ),
        modifier = modifier.onFocusChanged { focused = it.isFocused },
    )
}

@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, icon: ImageVector? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Switch) { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) IconBadge(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = PB.Ink)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PB.Muted)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = PB.Navy, checkedThumbColor = Color.White,
                uncheckedTrackColor = PB.Track, uncheckedBorderColor = PB.Line, uncheckedThumbColor = PB.Faint,
            ),
        )
    }
}

@Composable
fun ValueRow(title: String, subtitle: String?, value: String, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) IconBadge(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = PB.Ink)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PB.Muted)
        }
        Text(value, style = NumberStyle.copy(fontSize = 13.sp), color = PB.Muted)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = PB.Faint)
    }
}

/** Rounded square holding an icon, tinted with the accent. */
@Composable
fun IconBadge(icon: ImageVector, tint: Color = PB.Navy, background: Color = PB.Info, size: Dp = 38.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(background), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
fun Hairline() = Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(PB.LineSoft))

/** Card holding a list of rows separated by hairlines, with an optional section label above it. */
@Composable
fun ListCard(title: String? = null, rows: List<@Composable () -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = PB.Muted, modifier = Modifier.padding(start = 6.dp))
        Column(Modifier.fillMaxWidth().surface(CardShape)) {
            rows.forEachIndexed { i, row ->
                if (i > 0) Hairline()
                row()
            }
        }
    }
}

enum class Tone { Info, Warn, Good, Bad }

@Composable
fun Banner(text: String, tone: Tone = Tone.Info, icon: ImageVector? = null, onClick: (() -> Unit)? = null) {
    val (bg, fg) = when (tone) {
        Tone.Info -> PB.Info to PB.InfoInk
        Tone.Warn -> PB.AmberSoft to PB.AmberInk
        Tone.Good -> PB.GoodSoft to PB.GoodInk
        Tone.Bad -> PB.OutageSoft to PB.OutageInk
    }
    val defaultIcon = when (tone) {
        Tone.Info -> Icons.Outlined.Info
        Tone.Warn -> Icons.Outlined.WarningAmber
        Tone.Good -> Icons.Outlined.CheckCircle
        Tone.Bad -> Icons.Outlined.WarningAmber
    }
    var m = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Row(m.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(fg.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon ?: defaultIcon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        }
        Text(text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = fg, modifier = Modifier.weight(1f))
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
        Tone.Warn -> PB.AmberSoft to PB.AmberInk
        Tone.Info -> PB.Info to PB.InfoInk
    }
    Text(
        text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 9.dp, vertical = 4.dp),
    )
}

val PillShape = RoundedCornerShape(50)

/** Gradient pill button with a soft coloured glow. [amber] = warm accent variant. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, amber: Boolean = false, icon: ImageVector? = null, enabled: Boolean = true) {
    val brush = when {
        !enabled -> Brush.horizontalGradient(listOf(PB.Track, PB.Track))
        amber -> PB.AmberBrush
        else -> PB.PrimaryBrush
    }
    val content = if (!enabled) PB.Faint else if (amber) Color(0xFF1A1200) else Color.White
    val glow = if (amber) Color(0x66FFB31A) else Color(0x664A3FD8)
    var m = modifier.heightIn(min = 56.dp)
    if (enabled && !PB.isDark) m = m.shadow(10.dp, PillShape, ambientColor = glow, spotColor = glow)
    m = if (enabled) m.tap(PillShape, onClick = onClick) else m.clip(PillShape)
    Row(
        m.background(brush).padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)) }
        Text(text, color = content, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Tonal pill button for secondary actions. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier.heightIn(min = 56.dp).tap(PillShape, onClick = onClick).background(PB.Info)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Icon(icon, contentDescription = null, tint = PB.InfoInk, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)) }
        Text(text, color = PB.InfoInk, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Explains a rewarded unlock before the ad is shown. */
@Composable
fun RewardGateDialog(feature: String, description: String, onWatch: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PB.Card,
        icon = { IconBadge(Icons.Outlined.PlayCircle, size = 48.dp) },
        title = { Text("Unlock $feature", color = PB.Ink) },
        text = { Text("$description\n\nWatch a short video ad to unlock it now.", color = PB.Muted) },
        confirmButton = {
            Button(onClick = onWatch, colors = ButtonDefaults.buttonColors(containerColor = PB.Navy, contentColor = Color.White)) { Text("Watch ad") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not now", color = PB.Muted) } },
    )
}

@Composable
fun KeyValue(label: String, value: String, valueColor: Color = PB.Ink) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = PB.Muted, modifier = Modifier.weight(1f))
        Text(value, style = NumberStyle.copy(fontSize = 14.sp), color = valueColor)
    }
}

/** Tool shortcut tile: tinted icon badge, title, one-line subtitle. */
@Composable
fun ToolTile(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier, tint: Color = PB.Navy, badge: Color = PB.Info, onClick: () -> Unit) {
    Column(
        modifier.pressScaleSurface(TileShape, onClick).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconBadge(icon, tint = tint, background = badge, size = 40.dp)
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = PB.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PB.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Simple themed dialog wrapper for screens that need a plain confirm. */
@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit, destructive: Boolean = false) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PB.Card,
        title = { Text(title, color = PB.Ink) },
        text = { Text(text, color = PB.Muted) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = if (destructive) PB.Outage else PB.Navy, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = PB.Muted) } },
    )
}

/** Elevated surface + press animation + ripple, for tappable cards. */
fun Modifier.pressScaleSurface(shape: Shape, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.965f else 1f, tween(120), label = "press")
    this.graphicsLayer { scaleX = scale; scaleY = scale }
        .surface(shape)
        .clickable(interactionSource = source, indication = ripple(), role = Role.Button, onClick = onClick)
}

/** Big colourful gradient card for featured tools, with an oversized faded icon as artwork. */
@Composable
fun FeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    brush: Brush,
    modifier: Modifier = Modifier,
    cta: String = "Open",
    onClick: () -> Unit,
) {
    Box(
        modifier.heightIn(min = 168.dp)
            .shadow(if (PB.isDark) 0.dp else 12.dp, CardShape, ambientColor = Color(0x33000000), spotColor = Color(0x44000000))
            .tap(CardShape, onClick = onClick).background(brush)
    ) {
        Icon(
            icon, contentDescription = null, tint = Color.White.copy(alpha = 0.16f),
            modifier = Modifier.size(120.dp).align(Alignment.BottomEnd).padding(end = 0.dp).graphicsLayer { translationX = 24.dp.toPx(); translationY = 18.dp.toPx() },
        )
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 2)
            Text(subtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2)
            Spacer(Modifier.height(2.dp))
            Text(
                "$cta  →", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                modifier = Modifier.clip(PillShape).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

/** One card holding several stats side by side, separated by thin dividers. */
@Composable
fun StatStrip(items: List<Triple<String, String, Color>>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().surface(CardShape).padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { i, (value, label, color) ->
            if (i > 0) Box(Modifier.width(1.dp).height(40.dp).background(PB.LineSoft))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(value, style = NumberStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), color = color, maxLines = 1)
                Text(label, style = MaterialTheme.typography.bodySmall, color = PB.Muted, maxLines = 1)
            }
        }
    }
}
