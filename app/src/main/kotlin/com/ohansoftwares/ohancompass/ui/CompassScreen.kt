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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.produceState
import androidx.compose.ui.draw.clip
import com.ohansoftwares.ohancompass.HomeActivity
import com.ohansoftwares.ohancompass.Page
import com.ohansoftwares.ohancompass.core.Coords
import com.ohansoftwares.ohancompass.core.MoonPoint
import com.ohansoftwares.ohancompass.core.Sky
import com.ohansoftwares.ohancompass.core.SkyPoint
import com.ohansoftwares.ohancompass.core.SunTimes
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs
import com.ohansoftwares.ohancompass.core.Angles
import com.ohansoftwares.ohancompass.core.Field
import com.ohansoftwares.ohancompass.core.Lock
import com.ohansoftwares.ohancompass.core.Trust
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompassScreen(app: HomeActivity) {
    val c = app.compass
    var calibrate by remember { mutableStateOf(false) }
    var asked by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var goTo by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    LaunchedEffect(note) { if (note != null) { delay(1400); note = null } }
    // The sun and moon move slowly: work them out twice a minute, for where you are.
    val now by produceState(System.currentTimeMillis()) { while (true) { delay(30_000); value = System.currentTimeMillis() } }
    val fix = app.where.fix
    val sky = remember(now, fix?.lat?.let { Math.round(it * 100) }, fix?.lon?.let { Math.round(it * 100) }) {
        fix?.let { SkyNow(Sky.sun(now, it.lat, it.lon), Sky.moon(now, it.lat, it.lon), Sky.sunTimes(now, it.lat, it.lon)) }
    }
    // Ask once per visit, when the sensor first says it is unsure.
    LaunchedEffect(c.trust, c.ready) {
        if (c.ready && !asked && (c.trust == Trust.LOW || c.trust == Trust.UNRELIABLE)) { calibrate = true; asked = true }
    }

    Box(Modifier.fillMaxSize().background(Black)) {
        if (!c.available) {
            Empty("NO COMPASS", "This phone has no compass sensor.", Modifier.align(Alignment.Center))
            return@Box
        }
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Choice(Page.entries, app.page, { it.label }, Modifier.weight(1f)) { app.show(it) }
                Spacer(Modifier.width(10.dp))
                RoundButton(Icons.SETTINGS, "Settings", size = 44.dp) { settings = true }
            }
            if (app.page == Page.COMPASS) {
                Column(Modifier.weight(1f).padding(horizontal = 20.dp)) {
                    Readout(app)
                    Spacer(Modifier.weight(0.4f))
                    Dial(app, sky, Modifier.fillMaxWidth().aspectRatio(1f))
                    Spacer(Modifier.weight(0.6f))
                }
                Cards(app, sky, onCalibrate = { calibrate = true }, onNote = { note = it }, onLocation = { location = true })
                Spacer(Modifier.height(14.dp))
                val lock = app.lock
                val t = app.target
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill(
                        when { t != null -> "Stop"; lock == null -> "Lock bearing"; else -> "Unlock ${Angles.three(lock.bearing)}°" },
                        Modifier.weight(1f), dark = lock != null || t != null,
                    ) { app.toggleLock() }
                    Pill(t?.name ?: "Go to", Modifier.weight(1f), dark = t == null) { goTo = true }
                }
                Spacer(Modifier.height(16.dp))
            } else if (app.page == Page.LEVEL) {
                LevelPage(app, Modifier.weight(1f).padding(horizontal = 20.dp))
            } else {
                SlopePage(app, Modifier.weight(1f).padding(horizontal = 20.dp))
            }
        }
        AnimatedVisibility(settings, enter = slideInHorizontally { it / 3 } + fadeIn(), exit = slideOutHorizontally { it / 3 } + fadeOut()) {
            SettingsScreen(app, onNote = { note = it }, onCalibrate = { settings = false; calibrate = true }) { settings = false }
        }
        AnimatedVisibility(
            note != null, Modifier.align(Alignment.TopCenter).systemBarsPadding().padding(top = 12.dp),
            enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it },
        ) {
            Box(Modifier.clip(CircleShape).background(Raised).padding(horizontal = 18.dp, vertical = 10.dp)) { Say(note ?: "", size = 14.sp, weight = 500) }
        }
        GoToPanel(app, goTo, onClose = { goTo = false }, onNote = { note = it })
        LocationPanel(app, location, onClose = { location = false }, onNote = { note = it })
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
private fun Readout(app: HomeActivity) {
    val deg by remember { derivedStateOf { Angles.whole(app.heading) } }
    val lock = app.activeLock
    val target = app.target
    Column(Modifier.fillMaxWidth().semantics { contentDescription = "Heading $deg degrees, ${Angles.pointWord(deg.toFloat())}" }) {
        Row(verticalAlignment = Alignment.Bottom) {
            DotText(deg.toString().padStart(3, '0'), size = 96.sp)
            Say("°", size = 56.sp, color = Grey, modifier = Modifier.padding(bottom = 30.dp))
            Spacer(Modifier.weight(1f))
            DotText(Angles.point(deg.toFloat()), size = 48.sp, color = Grey, modifier = Modifier.padding(bottom = 10.dp))
        }
        val advice = lock?.advice(deg.toFloat())
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(40.dp)) {
            when {
                target != null && advice != null -> {
                    LiveDot(); Spacer(Modifier.size(8.dp))
                    val d = app.distance?.let { " · " + com.ohansoftwares.ohancompass.core.Earth.words(it) } ?: ""
                    Say("${target.name}$d · $advice", Modifier.weight(1f, fill = false), size = 15.sp, weight = 500, lines = 1)
                }
                target != null -> Say("${target.name} · finding you", size = 15.sp, color = Grey)
                advice != null -> {
                    LiveDot(); Spacer(Modifier.size(8.dp))
                    Say("Locked ${Angles.three(lock.bearing)}° · $advice", size = 15.sp, weight = 500)
                }
                else -> Say(Angles.pointWord(deg.toFloat()), size = 15.sp, color = Grey)
            }
            if (advice == null && target == null) { Spacer(Modifier.weight(1f)); North(app) }
        }
    }
}

/**
 * The dial turns under a fixed red needle. Drawn on a canvas that reads the heading at
 * draw time, so it redraws with every sensor reading without recomposing the screen.
 */
@Composable
private fun Dial(app: HomeActivity, sky: SkyNow?, modifier: Modifier) {
    val measure = rememberTextMeasurer()
    val letter = TextStyle(fontFamily = Dots, fontWeight = FontWeight(900), fontSize = 26.sp, color = White, textAlign = TextAlign.Center)
    val number = TextStyle(fontFamily = Grotesk, fontSize = 12.sp, color = Grey)
    Canvas(modifier) {
        val h = app.heading
        // The sky is worked out from true north; on a magnetic dial it shifts by the declination.
        val shift = if (app.usingTrue) 0f else app.where.declination ?: 0f
        val lock = app.activeLock
        val aiming = app.target != null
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
                if (aiming) {
                    // A place: a ringed marker, bigger than a plain locked bearing.
                    drawCircle(Black, 11.dp.toPx(), p)
                    drawCircle(White, 9.dp.toPx(), p, style = Stroke(2.5.dp.toPx()))
                    drawCircle(White, 3.5.dp.toPx(), p)
                } else {
                    drawCircle(Black, 7.dp.toPx(), p)
                    drawCircle(White, 5.dp.toPx(), p)
                }
            }
            // Inner ring of 72 faint dots.
            for (i in 0 until 72) drawCircle(Line, 1.1.dp.toPx(), polar(center, R * 0.56f, i * 5f))
            if (sky != null) {
                // The moon: a grey disc with the unlit part cut away; faint when below the horizon.
                val mp = polar(center, R * 0.64f, sky.moon.at.azimuth.toFloat() + shift)
                val mr = 6.5.dp.toPx()
                if (sky.moon.at.up) {
                    drawCircle(Grey, mr, mp)
                    val cut = (sky.moon.lit * 2 * mr).toFloat()
                    val side = if (sky.moon.phase < 0.5) -1 else 1 // waxing: lit on the right
                    if (sky.moon.lit < 0.97) drawCircle(Black, mr * 1.02f, Offset(mp.x + side * cut, mp.y))
                } else drawCircle(Faint, mr, mp, style = Stroke(1.2.dp.toPx()))
                // The sun: a white disc with a ring of dots for rays.
                val sp = polar(center, R * 0.64f, sky.sun.azimuth.toFloat() + shift)
                if (sky.sun.up) {
                    drawCircle(White, 6.dp.toPx(), sp)
                    for (k in 0 until 8) drawCircle(White, 1.3.dp.toPx(), polar(sp, 11.dp.toPx(), k * 45f))
                } else {
                    drawCircle(Faint, 6.dp.toPx(), sp, style = Stroke(1.2.dp.toPx()))
                }
            }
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

/** "True north · 4.2° E" or "Magnetic north"; tap to switch, or to allow location. */
@Composable
private fun North(app: HomeActivity) {
    val d = app.where.declination
    val text = when {
        d == null -> "Magnetic north"
        app.usingTrue -> "True north"
        else -> "Magnetic north"
    }
    Column(Modifier.press(if (d == null) "Use true north" else "Switch north", sink = 0.95f) { app.toggleNorth() }.padding(vertical = 6.dp), horizontalAlignment = Alignment.End) {
        Caption(text, color = White)
        Say(if (d == null) "Tap for true north" else "Declination " + "%.1f° %s".format(abs(d), if (d >= 0) "E" else "W"), size = 12.sp, color = Faint)
    }
}

/** A strip of small cards you can swipe: place, sun, moon, field and accuracy. */
@Composable
private fun Cards(app: HomeActivity, sky: SkyNow?, onCalibrate: () -> Unit, onNote: (String) -> Unit, onLocation: () -> Unit) {
    val c = app.compass
    val w = app.where
    val time = remember { DateFormat.getTimeInstance(DateFormat.SHORT).apply { w.zone?.let { timeZone = it } } }
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            val f = w.fix
            Tile(
                Modifier.width(214.dp).press("Location", sink = 0.97f, onLongClick = { if (f != null) app.toggleDms() }) {
                    when {
                        !w.allowed -> app.askLocation()
                        f != null -> onLocation()
                    }
                },
            ) {
                Caption("Location")
                Spacer(Modifier.height(8.dp))
                when {
                    !w.allowed -> { Say("Tap to allow", size = 16.sp, weight = 500); Say("For true north, your coordinates and the sun", size = 12.sp, color = Grey) }
                    f == null -> { Row(verticalAlignment = Alignment.CenterVertically) { LiveDot(size = 6.dp); Spacer(Modifier.width(8.dp)); Say("Finding you", size = 16.sp, weight = 500) }; Say("Outdoors is quickest", size = 12.sp, color = Grey) }
                    else -> {
                        val text = if (app.dms) Coords.dms(f.lat, f.lon) else Coords.decimal(f.lat, f.lon)
                        text.split(", ").forEach { Say(it, size = 15.sp, weight = 500, lines = 1) }
                        Spacer(Modifier.height(2.dp))
                        val bits = listOfNotNull(f.accuracy?.let { "± " + Coords.metres(it) }, f.altitude?.let { "${Math.round(it)} m up" })
                        Say(bits.joinToString(" · ").ifEmpty { "Tap to copy or share" }, size = 12.sp, color = Grey, lines = 1)
                    }
                }
            }
        }
        if (sky != null) item {
            Tile(Modifier.width(168.dp)) {
                Caption("Sun")
                Spacer(Modifier.height(8.dp))
                val t = sky.times
                when {
                    t.alwaysUp -> Say("Up all day", size = 16.sp, weight = 500)
                    t.alwaysDown -> Say("Down all day", size = 16.sp, weight = 500)
                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.RISE, size = 16.dp, color = Grey); Spacer(Modifier.width(6.dp)); DotText(time.format(Date(t.rise!!)), size = 20.sp) }
                        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.SET, size = 16.dp, color = Grey); Spacer(Modifier.width(6.dp)); DotText(time.format(Date(t.set!!)), size = 20.sp) }
                    }
                }
                Say(Sky.length(t) + " of daylight", size = 12.sp, color = Grey, lines = 1)
            }
        }
        if (sky != null) item {
            Tile(Modifier.width(168.dp)) {
                Caption("Moon")
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    DotText("${Math.round(sky.moon.lit * 100)}", size = 30.sp)
                    Say(" % lit", color = Grey, size = 14.sp)
                }
                Say(Sky.phaseName(sky.moon.phase), size = 12.sp, color = Grey, lines = 1)
                Say(if (sky.moon.at.up) "Up, " + Angles.three(sky.moon.at.azimuth.toFloat()) + "°" else "Below the horizon", size = 12.sp, color = Faint, lines = 1)
            }
        }
        item {
            val f = c.field
            val off = f != null && Field.disturbed(f)
            Tile(Modifier.width(150.dp)) {
                Caption("Field")
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    DotText(f?.roundToInt()?.toString() ?: "--", size = 30.sp, color = if (off) Red else White)
                    Say(" µT", color = Grey, size = 14.sp)
                }
                Say(if (off) "Metal nearby" else "Normal", size = 12.sp, color = if (off) Red else Grey)
            }
        }
        item {
            Tile(Modifier.width(150.dp).press("Calibrate", sink = 0.97f, onClick = onCalibrate)) {
                Caption("Accuracy")
                Spacer(Modifier.height(8.dp))
                DotText(Field.describe(c.trust), size = 26.sp, color = if (c.trust == Trust.HIGH) White else Grey)
                Say("Tap to calibrate", size = 12.sp, color = Grey)
            }
        }
    }
}

@Composable
private fun Tile(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.height(124.dp).card(22.dp).padding(16.dp), content = content)

class SkyNow(val sun: SkyPoint, val moon: MoonPoint, val times: SunTimes)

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

