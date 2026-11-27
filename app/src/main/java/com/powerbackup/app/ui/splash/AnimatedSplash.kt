package com.powerbackup.app.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerbackup.app.ui.theme.Brand
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val DURATION_MS = 2800

/**
 * Brand intro: a sun rises over a solar panel, energy flows through a lightning bolt into a battery
 * that charges cell by cell, then the wordmark settles in. Calls [onFinished] when done.
 */
@Composable
fun AnimatedSplash(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(DURATION_MS, easing = LinearEasing))
        onFinished()
    }
    val loop = rememberInfiniteTransition(label = "loop")
    val spin by loop.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "spin")
    val flow by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "flow")
    val glow by loop.animateFloat(0.55f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow")

    val p = progress.value
    fun phase(start: Float, end: Float) = ((p - start) / (end - start)).coerceIn(0f, 1f)
    val ease = FastOutSlowInEasing

    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1E3A5F), Brand.Navy, Brand.NavyDark))),
        contentAlignment = Alignment.Center,
    ) {
        // Faint power-grid backdrop
        Canvas(Modifier.fillMaxSize()) {
            val step = 48.dp.toPx()
            val a = 0.05f * phase(0f, 0.3f)
            var x = 0f
            while (x < size.width) { drawLine(Color.White.copy(alpha = a), Offset(x, 0f), Offset(x, size.height), 1f); x += step }
            var y = 0f
            while (y < size.height) { drawLine(Color.White.copy(alpha = a), Offset(0f, y), Offset(size.width, y), 1f); y += step }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(260.dp)) {
                val u = size.minDimension / 260f
                drawSun(u, ease.transform(phase(0f, 0.35f)), spin, glow)
                drawPanel(u, ease.transform(phase(0.12f, 0.42f)), flow)
                drawBattery(u, ease.transform(phase(0.3f, 0.5f)), phase(0.55f, 0.92f))
                drawEnergyFlow(u, phase(0.42f, 0.6f), flow, p > 0.5f)
                drawBolt(u, phase(0.42f, 0.62f), glow)
                drawPulses(u, phase(0.6f, 1f))
            }
            Spacer(Modifier.height(12.dp))
            val t = ease.transform(phase(0.58f, 0.82f))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White)) { append("Power") }
                    withStyle(SpanStyle(color = Brand.Amber)) { append("Backup") }
                },
                fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp,
                modifier = Modifier.graphicsLayer { alpha = t; translationY = (1 - t) * 40f },
            )
            val t2 = ease.transform(phase(0.68f, 0.9f))
            Text(
                "Inverter  •  Solar  •  Outage log",
                fontSize = 14.sp, color = Brand.OnNavyMuted, letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 6.dp).graphicsLayer { alpha = t2; translationY = (1 - t2) * 24f },
            )
        }

        // Loading track
        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.width(140.dp).height(3.dp).background(Brand.NavyLine)) {
                Box(Modifier.fillMaxWidth(p).height(3.dp).background(Brand.Amber))
            }
            Text("Know your backup. Beat the outage.", fontSize = 12.sp, color = Brand.OnNavyMuted.copy(alpha = 0.8f))
        }
    }
}

private fun DrawScope.drawSun(u: Float, t: Float, spin: Float, glow: Float) {
    if (t <= 0f) return
    val center = Offset(130 * u, (78 + (1 - t) * 60) * u)
    val r = 26 * u * (0.6f + 0.4f * t)
    drawCircle(
        Brush.radialGradient(listOf(Brand.Amber.copy(alpha = 0.45f * glow * t), Color.Transparent), center, r * 3.2f),
        radius = r * 3.2f, center = center,
    )
    rotate(spin, center) {
        for (i in 0 until 12) {
            val ang = (i * 30.0) * PI / 180
            val inner = r + 8 * u
            val outer = r + (if (i % 2 == 0) 22 else 15) * u
            drawLine(
                Brand.Amber.copy(alpha = t),
                Offset(center.x + cos(ang).toFloat() * inner, center.y + sin(ang).toFloat() * inner),
                Offset(center.x + cos(ang).toFloat() * outer, center.y + sin(ang).toFloat() * outer),
                strokeWidth = 4 * u, cap = StrokeCap.Round,
            )
        }
    }
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD75E), Brand.Amber), center, r), radius = r, center = center, alpha = t)
}

private fun DrawScope.drawPanel(u: Float, t: Float, shimmer: Float) {
    if (t <= 0f) return
    val dx = (1 - t) * -120 * u
    translate(left = dx) {
        // Tilted panel as a parallelogram: 3 x 2 cells.
        val origin = Offset(22 * u, 168 * u)
        val w = 96 * u
        val h = 52 * u
        val skew = 18 * u
        fun pt(fx: Float, fy: Float) = Offset(origin.x + fx * w + (1 - fy) * skew, origin.y + fy * h)
        val outline = Path().apply {
            moveTo(pt(0f, 0f).x, pt(0f, 0f).y); lineTo(pt(1f, 0f).x, pt(1f, 0f).y)
            lineTo(pt(1f, 1f).x, pt(1f, 1f).y); lineTo(pt(0f, 1f).x, pt(0f, 1f).y); close()
        }
        drawPath(outline, Brush.linearGradient(listOf(Color(0xFF3B6FB8), Brand.Panel, Color(0xFF1F3F72)), pt(0f, 0f), pt(1f, 1f)), alpha = t)
        // Moving reflection
        val sx = shimmer * 1.6f - 0.3f
        val shine = Path().apply {
            moveTo(pt((sx).coerceIn(0f, 1f), 0f).x, pt(0f, 0f).y)
            lineTo(pt((sx + 0.12f).coerceIn(0f, 1f), 0f).x, pt(0f, 0f).y)
            lineTo(pt((sx + 0.02f).coerceIn(0f, 1f), 1f).x, pt(0f, 1f).y)
            lineTo(pt((sx - 0.1f).coerceIn(0f, 1f), 1f).x, pt(0f, 1f).y)
            close()
        }
        drawPath(shine, Color.White.copy(alpha = 0.18f * t))
        val grid = Color(0xFF9EC1F0).copy(alpha = 0.8f * t)
        for (i in 1..2) drawLine(grid, pt(i / 3f, 0f), pt(i / 3f, 1f), 1.5f * u)
        drawLine(grid, pt(0f, 0.5f), pt(1f, 0.5f), 1.5f * u)
        drawPath(outline, Color(0xFFCFE0F7).copy(alpha = t), style = Stroke(2.5f * u, join = StrokeJoin.Round))
        // Stand
        drawLine(Color(0xFF8AA0C0).copy(alpha = t), pt(0.35f, 1f), Offset(pt(0.35f, 1f).x, 232 * u), 3 * u, StrokeCap.Round)
        drawLine(Color(0xFF8AA0C0).copy(alpha = t), pt(0.75f, 1f), Offset(pt(0.75f, 1f).x, 232 * u), 3 * u, StrokeCap.Round)
    }
}

private fun DrawScope.drawBattery(u: Float, appear: Float, charge: Float) {
    if (appear <= 0f) return
    val dx = (1 - appear) * 120 * u
    translate(left = dx) {
        val topLeft = Offset(160 * u, 164 * u)
        val bw = 76 * u
        val bh = 44 * u
        drawRoundRect(Color.White.copy(alpha = 0.08f * appear), topLeft, Size(bw, bh), CornerRadius(9 * u))
        drawRoundRect(Color.White.copy(alpha = appear), topLeft, Size(bw, bh), CornerRadius(9 * u), style = Stroke(3 * u))
        drawRoundRect(Color.White.copy(alpha = appear), Offset(topLeft.x + bw, topLeft.y + bh * 0.3f), Size(6 * u, bh * 0.4f), CornerRadius(2 * u))
        val cells = 4
        val gap = 4 * u
        val inner = 6 * u
        val cw = (bw - inner * 2 - gap * (cells - 1)) / cells
        for (i in 0 until cells) {
            val level = (charge * cells - i).coerceIn(0f, 1f)
            if (level <= 0f) continue
            val color = if (charge >= 1f) Color(0xFF34C26A) else Brand.Amber
            drawRoundRect(
                color.copy(alpha = level),
                Offset(topLeft.x + inner + i * (cw + gap), topLeft.y + inner),
                Size(cw, bh - inner * 2), CornerRadius(3 * u),
            )
        }
    }
}

private fun boltPath(u: Float) = Path().apply {
    moveTo(142 * u, 118 * u)
    lineTo(114 * u, 160 * u)
    lineTo(132 * u, 160 * u)
    lineTo(122 * u, 202 * u)
    lineTo(154 * u, 152 * u)
    lineTo(135 * u, 152 * u)
    close()
}

private fun DrawScope.drawBolt(u: Float, t: Float, glow: Float) {
    if (t <= 0f) return
    val path = boltPath(u)
    val measure = PathMeasure().apply { setPath(path, false) }
    val partial = Path()
    measure.getSegment(0f, measure.length * (t / 0.6f).coerceAtMost(1f), partial, true)
    drawPath(partial, Brand.Amber, style = Stroke(3.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val fill = ((t - 0.6f) / 0.4f).coerceIn(0f, 1f)
    if (fill > 0f) {
        drawCircle(
            Brush.radialGradient(listOf(Brand.Amber.copy(alpha = 0.35f * glow * fill), Color.Transparent), Offset(134 * u, 160 * u), 60 * u),
            radius = 60 * u, center = Offset(134 * u, 160 * u),
        )
        drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFE07A), Brand.Amber), 118 * u, 202 * u), alpha = fill)
        drawPath(path, Brand.NavyDark.copy(alpha = fill), style = Stroke(2f * u, join = StrokeJoin.Round))
    }
}

/** Glowing particles travelling from the panel, through the bolt, into the battery. */
private fun DrawScope.drawEnergyFlow(u: Float, t: Float, flow: Float, running: Boolean) {
    if (t <= 0f) return
    val wire = Path().apply {
        moveTo(118 * u, 194 * u)
        cubicTo(128 * u, 214 * u, 146 * u, 214 * u, 160 * u, 186 * u)
    }
    drawPath(wire, Color.White.copy(alpha = 0.25f * t), style = Stroke(2f * u, cap = StrokeCap.Round))
    if (!running) return
    val m = PathMeasure().apply { setPath(wire, false) }
    for (i in 0 until 4) {
        val d = ((flow + i / 4f) % 1f) * m.length
        val pos = m.getPosition(d)
        drawCircle(Brand.Amber.copy(alpha = 0.35f), radius = 6 * u, center = pos)
        drawCircle(Color(0xFFFFE07A), radius = 2.6f * u, center = pos)
    }
}

private fun DrawScope.drawPulses(u: Float, t: Float) {
    if (t <= 0f) return
    val c = Offset(134 * u, 160 * u)
    for (i in 0 until 2) {
        val k = ((t * 1.4f) - i * 0.35f).coerceIn(0f, 1f)
        if (k <= 0f || k >= 1f) continue
        drawCircle(Brand.Amber.copy(alpha = (1 - k) * 0.5f), radius = (30 + k * 100) * u, center = c, style = Stroke(2f * u))
    }
}
