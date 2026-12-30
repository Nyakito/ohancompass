package com.ohansoftwares.ohancompass.ui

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ohansoftwares.ohancompass.MainActivity
import com.ohansoftwares.ohancompass.core.Angles
import com.ohansoftwares.ohancompass.core.Field
import com.ohansoftwares.ohancompass.core.Lock
import com.ohansoftwares.ohancompass.core.Trust
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompassScreen(app: MainActivity) {
    val c = app.compass
    var calibrate by remember { mutableStateOf(false) }
    var asked by remember { mutableStateOf(false) }
    // Ask once per visit, when the sensor first says it is unsure.
    LaunchedEffect(c.trust, c.ready) {
        if (c.ready && !asked && (c.trust == Trust.LOW || c.trust == Trust.UNRELIABLE)) { calibrate = true; asked = true }
    }

    Box(Modifier.fillMaxSize().background(Black)) {
        if (!c.available) {
            Empty("NO COMPASS", "This phone has no compass sensor.", Modifier.align(Alignment.Center))
            return@Box
        }
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                Caption("Magnetic north", Modifier.weight(1f))
                if (c.tilt > 55f) Caption("Upright", color = Faint)
            }
            Readout(app)
            Spacer(Modifier.weight(0.4f))
            Dial(app, Modifier.fillMaxWidth().aspectRatio(1f))
            Spacer(Modifier.weight(0.6f))
            Cards(app, onCalibrate = { calibrate = true })
            Spacer(Modifier.height(14.dp))
            val lock = app.lock
            Pill(if (lock == null) "Lock this bearing" else "Unlock ${Angles.three(lock.bearing)}°", Modifier.fillMaxWidth(), dark = lock != null) { app.toggleLock() }
            Spacer(Modifier.height(16.dp))
        }
        Panel(calibrate, onClose = { calibrate = false }, title = "Calibrate") {
            FigureEight(Modifier.fillMaxWidth().height(150.dp))
            Spacer(Modifier.height(12.dp))
            Say("Hold the phone and draw a figure of eight in the air, three or four times, turning your wrist as you go.", color = Grey)
            Spacer(Modifier.height(6.dp))
            Say("Keep away from laptops, speakers, magnets and metal tables.", color = Grey)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Caption("Accuracy  ", color = Faint)
                Say(Field.describe(c.trust), weight = 500, color = if (c.trust == Trust.HIGH) White else Grey, modifier = Modifier.weight(1f))
                Pill("Done") { calibrate = false }
            }
        }
    }
}

/** The big number, and where it points in words. */
@Composable
private fun Readout(app: MainActivity) {
    val c = app.compass
    val deg by remember { derivedStateOf { Angles.whole(c.heading) } }
    val lock = app.lock
    Column(Modifier.fillMaxWidth().semantics { contentDescription = "Heading $deg degrees, ${Angles.pointWord(deg.toFloat())}" }) {
        Row(verticalAlignment = Alignment.Bottom) {
            DotText(deg.toString().padStart(3, '0'), size = 96.sp)
            Say("°", size = 56.sp, color = Grey, modifier = Modifier.padding(bottom = 30.dp))
            Spacer(Modifier.weight(1f))
            DotText(Angles.point(deg.toFloat()), size = 48.sp, color = Grey, modifier = Modifier.padding(bottom = 10.dp))
        }
        val advice = lock?.advice(deg.toFloat())
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(24.dp)) {
            if (advice != null) {
                LiveDot(); Spacer(Modifier.size(8.dp))
                Say("Locked ${Angles.three(lock.bearing)}° · $advice", size = 15.sp, weight = 500)
            } else Say(Angles.pointWord(deg.toFloat()), size = 15.sp, color = Grey)
        }
    }
}

/**
 * The dial turns under a fixed red needle. Drawn on a canvas that reads the heading at
 * draw time, so it redraws with every sensor reading without recomposing the screen.
 */
@Composable
private fun Dial(app: MainActivity, modifier: Modifier) {
    val c = app.compass
    val measure = rememberTextMeasurer()
    val letter = TextStyle(fontFamily = Dots, fontWeight = FontWeight(900), fontSize = 26.sp, color = White, textAlign = TextAlign.Center)
    val number = TextStyle(fontFamily = Grotesk, fontSize = 12.sp, color = Grey)
    Canvas(modifier) {
        val h = c.heading
        val lock = app.lock
        val center = Offset(size.width / 2, size.height / 2)
        val R = size.minDimension / 2 - 6.dp.toPx()

        // Lock arc: from where you face to the locked bearing.
        if (lock != null) {
            val off = lock.offset(h)
            drawArc(White.copy(alpha = 0.22f), -90f, off, false, Offset(center.x - R, center.y - R), Size(2 * R, 2 * R),
                style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
        }

        rotate(-h, center) {
            // 180 dots, one every 2°; brighter every 10°, largest every 30°.
            for (i in 0 until 180) {
                val a = i * 2
                val (rad, col) = when {
                    a % 30 == 0 -> 3.2.dp.toPx() to White
                    a % 10 == 0 -> 2.2.dp.toPx() to Grey
                    else -> 1.3.dp.toPx() to Faint
                }
                drawCircle(col, rad, polar(center, R, a.toFloat()))
            }
            // Degree numbers, kept upright.
            for (a in 30 until 360 step 30) {
                if (a % 90 == 0) continue
                upright(center, R - 28.dp.toPx(), a.toFloat(), h) { p ->
                    val t = measure.measure(a.toString(), number)
                    drawText(t, topLeft = Offset(p.x - t.size.width / 2, p.y - t.size.height / 2))
                }
            }
            listOf("N" to 0f, "E" to 90f, "S" to 180f, "W" to 270f).forEach { (s, a) ->
                upright(center, R - 34.dp.toPx(), a, h) { p ->
                    val t = measure.measure(s, letter.copy(color = if (a == 0f) White else Grey))
                    drawText(t, topLeft = Offset(p.x - t.size.width / 2, p.y - t.size.height / 2))
                }
            }
            if (lock != null) {
                // The locked bearing, as a white marker outside the ring.
                val p = polar(center, R + 1.dp.toPx(), lock.bearing)
                drawCircle(Black, 7.dp.toPx(), p)
                drawCircle(White, 5.dp.toPx(), p)
            }
            // Inner ring of 72 faint dots.
            for (i in 0 until 72) drawCircle(Line, 1.1.dp.toPx(), polar(center, R * 0.56f, i * 5f))
        }

        // The needle: fixed, red, pointing up out of the dial.
        val top = center.y - R
        drawLine(Red, Offset(center.x, top - 4.dp.toPx()), Offset(center.x, top + 26.dp.toPx()), 4.dp.toPx(), StrokeCap.Round)
        val tri = Path().apply {
            moveTo(center.x, top + 44.dp.toPx()); lineTo(center.x - 7.dp.toPx(), top + 56.dp.toPx()); lineTo(center.x + 7.dp.toPx(), top + 56.dp.toPx()); close()
        }
        drawPath(tri, Red)
        // Centre cross, so the dial reads as an instrument.
        val k = 9.dp.toPx()
        drawLine(Grey, Offset(center.x - k, center.y), Offset(center.x + k, center.y), 1.5.dp.toPx(), StrokeCap.Round)
        drawLine(Grey, Offset(center.x, center.y - k), Offset(center.x, center.y + k), 1.5.dp.toPx(), StrokeCap.Round)
        drawCircle(Red, 3.dp.toPx(), center)
    }
}

/** A point on a circle, 0° at the top, clockwise. */
private fun polar(c: Offset, r: Float, deg: Float): Offset {
    val t = (deg - 90f) * PI.toFloat() / 180f
    return Offset(c.x + r * cos(t), c.y + r * sin(t))
}

/** Draws at a point on the turning dial while undoing the dial's turn, so text stays level. */
private inline fun DrawScope.upright(c: Offset, r: Float, deg: Float, heading: Float, block: DrawScope.(Offset) -> Unit) {
    val p = polar(c, r, deg)
    rotate(heading, p) { block(p) }
}

@Composable
private fun Cards(app: MainActivity, onCalibrate: () -> Unit) {
    val c = app.compass
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val f = c.field
        val off = f != null && Field.disturbed(f)
        Column(Modifier.weight(1f).card(22.dp).padding(18.dp)) {
            Caption("Field")
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                DotText(f?.roundToInt()?.toString() ?: "--", size = 30.sp, color = if (off) Red else White)
                Say(" µT", color = Grey, size = 14.sp)
            }
            Say(if (off) "Metal nearby" else "Normal", size = 13.sp, color = if (off) Red else Grey)
        }
        Column(Modifier.weight(1f).card(22.dp).press("Calibrate", sink = 0.97f, onClick = onCalibrate).padding(18.dp)) {
            Caption("Accuracy")
            Spacer(Modifier.height(6.dp))
            DotText(Field.describe(c.trust), size = 30.sp, color = if (c.trust == Trust.HIGH) White else Grey)
            Say("Tap to calibrate", size = 13.sp, color = Grey)
        }
    }
}

/** A dot running round a figure of eight, the gesture that calibrates a compass. */
@Composable
private fun FigureEight(modifier: Modifier) {
    val t by rememberInfiniteTransition(label = "eight").animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "t")
    Canvas(modifier) {
        val cx = size.width / 2; val cy = size.height / 2
        val ax = size.width * 0.32f; val ay = size.height * 0.36f
        fun at(u: Float): Offset { val a = u * 2 * PI.toFloat(); return Offset(cx + ax * sin(a), cy + ay * sin(a) * cos(a)) }
        for (i in 0 until 90) drawCircle(Faint, 1.6.dp.toPx(), at(i / 90f))
        for (k in 0 until 8) drawCircle(White.copy(alpha = 1f - k / 8f), (5 - k * 0.4f).dp.toPx(), at(t - k * 0.012f))
    }
}

