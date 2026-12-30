package com.ohansoftwares.ohancompass.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ohansoftwares.ohancompass.HomeActivity
import com.ohansoftwares.ohancompass.core.Tilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** One decimal, without "−0.0". */
private fun deg(v: Double) = String.format(Locale.ROOT, "%.1f", if (abs(v) < 0.05) 0.0 else abs(v))

/**
 * Spirit level: lay the phone down for a bubble, stand it on an edge for a line level.
 * Within half a degree the target lights up and the phone gives one firm tick.
 */
@Composable
fun LevelPage(app: HomeActivity, modifier: Modifier) {
    val g = app.gravity
    val t = g.tilt
    Column(modifier) {
        if (t == null) { Empty("NO LEVEL", "This phone has no gravity sensor.", Modifier.padding(top = 80.dp)); return@Column }
        val color = if (t.level) White else Grey
        Row(Modifier.fillMaxWidth().semantics { contentDescription = if (t.level) "Level" else "Not level" }, verticalAlignment = Alignment.Bottom) {
            if (t.flat) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) { DotText(deg(t.x), size = 64.sp, color = color); Say("°", size = 36.sp, color = Grey, modifier = Modifier.padding(bottom = 18.dp)) }
                    Caption("Side to side")
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.Bottom) { DotText(deg(t.y), size = 64.sp, color = color); Say("°", size = 36.sp, color = Grey, modifier = Modifier.padding(bottom = 18.dp)) }
                    Caption("Front to back")
                }
            } else {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) { DotText(deg(t.edge), size = 96.sp, color = color); Say("°", size = 56.sp, color = Grey, modifier = Modifier.padding(bottom = 30.dp)) }
                    Caption("Edge")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.height(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Say(
                when {
                    t.level -> "Level"
                    t.flat -> "Bring the bubble into the ring"
                    else -> "Stand the phone on the edge to check"
                },
                size = 15.sp, weight = if (t.level) 500 else 400, color = if (t.level) White else Grey,
            )
        }
        Spacer(Modifier.weight(0.4f))
        if (t.flat) Bubble(t, Modifier.fillMaxWidth().aspectRatio(1f)) else Line(t, Modifier.fillMaxWidth().aspectRatio(1f))
        Spacer(Modifier.weight(0.6f))
        Say(
            if (g.zero != null) "Measuring from the surface you set as level." else "On an uneven bench? Set it as level, and the readings start from there.",
            size = 13.sp, color = Faint,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (g.zero != null) Pill("Clear", Modifier.weight(1f), dark = true) { g.setZero(false) }
            Pill(if (g.zero != null) "Set again" else "Set as level", Modifier.weight(1f), dark = true) { g.setZero(true) }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun polar(c: Offset, r: Float, deg: Float): Offset {
    val a = (deg - 90f) * PI.toFloat() / 180f
    return Offset(c.x + r * cos(a), c.y + r * sin(a))
}

/** The bubble runs to the high side; rings at 2° and 5°, the edge at 10°. */
@Composable
private fun Bubble(t: Tilt, modifier: Modifier) {
    val (bx, by) = t.bubble()
    val x by animateFloatAsState(bx.toFloat(), spring(dampingRatio = 0.8f, stiffness = 300f), label = "bx")
    val y by animateFloatAsState(by.toFloat(), spring(dampingRatio = 0.8f, stiffness = 300f), label = "by")
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val R = size.minDimension / 2 - 6.dp.toPx()
        for (i in 0 until 120) drawCircle(if (i % 10 == 0) Grey else Faint, if (i % 10 == 0) 2.2.dp.toPx() else 1.3.dp.toPx(), polar(c, R, i * 3f))
        for (ring in listOf(2f, 5f)) {
            val r = R * ring / Tilt.RANGE.toFloat()
            for (i in 0 until 48) drawCircle(Line, 1.1.dp.toPx(), polar(c, r, i * 7.5f))
        }
        val k = 12.dp.toPx()
        drawLine(Faint, Offset(c.x - R, c.y), Offset(c.x - R + k, c.y), 1.5.dp.toPx(), StrokeCap.Round)
        drawLine(Faint, Offset(c.x + R - k, c.y), Offset(c.x + R, c.y), 1.5.dp.toPx(), StrokeCap.Round)
        drawLine(Faint, Offset(c.x, c.y - R), Offset(c.x, c.y - R + k), 1.5.dp.toPx(), StrokeCap.Round)
        drawLine(Faint, Offset(c.x, c.y + R - k), Offset(c.x, c.y + R), 1.5.dp.toPx(), StrokeCap.Round)
        val br = 26.dp.toPx()
        // The target the bubble sits in when level.
        drawCircle(if (t.level) White else Faint, br + 6.dp.toPx(), c, style = Stroke(if (t.level) 3.dp.toPx() else 1.5.dp.toPx()))
        val p = Offset(c.x + x * (R - br - 8.dp.toPx()), c.y + y * (R - br - 8.dp.toPx()))
        drawCircle(White, br, p)
        drawCircle(Black, 3.dp.toPx(), p)
    }
}

/** Standing up: a dotted line that stays level with the world while the phone tips. */
@Composable
private fun Line(t: Tilt, modifier: Modifier) {
    val a by animateFloatAsState(t.edge.toFloat(), spring(dampingRatio = 0.8f, stiffness = 300f), label = "edge")
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val half = size.minDimension / 2 - 6.dp.toPx()
        // The phone's own edge: faint ticks across the middle.
        for (i in -20..20) drawCircle(Faint, 1.3.dp.toPx(), Offset(c.x + i * half / 20, c.y))
        rotate(a, c) {
            for (i in -24..24) drawCircle(if (t.level) White else Grey, 2.6.dp.toPx(), Offset(c.x + i * half / 24, c.y))
        }
        drawCircle(if (t.level) White else Faint, 30.dp.toPx(), c, style = Stroke(if (t.level) 3.dp.toPx() else 1.5.dp.toPx()))
    }
}
