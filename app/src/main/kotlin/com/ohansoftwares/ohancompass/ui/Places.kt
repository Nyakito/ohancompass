package com.ohansoftwares.ohancompass.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ohansoftwares.ohancompass.HomeActivity
import com.ohansoftwares.ohancompass.core.Angles
import com.ohansoftwares.ohancompass.core.Clino
import com.ohansoftwares.ohancompass.core.Coords
import com.ohansoftwares.ohancompass.core.Earth
import com.ohansoftwares.ohancompass.core.Target
import java.util.Locale
import kotlin.math.abs

/** Places to point to: the Qibla, places you saved, and a way to save more. */
@Composable
fun BoxScope.GoToPanel(app: HomeActivity, open: Boolean, onClose: () -> Unit, onNote: (String) -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var coords by remember { mutableStateOf("") }
    Panel(open, onClose = { adding = false; onClose() }, title = "Go to") {
        val fix = app.where.fix
        Column(Modifier.heightIn(max = 330.dp).verticalScroll(rememberScrollState())) {
            (listOf(Target.QIBLA) + app.targets).forEach { t ->
                val on = app.target == t
                val detail = when {
                    fix == null -> if (t.qibla) "The direction of the Kaaba in Mecca" else Coords.plain(t.lat, t.lon)
                    Earth.distance(fix.lat, fix.lon, t.lat, t.lon) < 20 -> "You're here"
                    else -> {
                        val d = Earth.words(Earth.distance(fix.lat, fix.lon, t.lat, t.lon))
                        val b = Angles.three(Earth.bearing(fix.lat, fix.lon, t.lat, t.lon))
                        if (t.qibla) "Mecca · $d · $b°" else "$d · $b°"
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clip(CircleShape).background(if (on) White else Card)
                        .press(t.name, sink = 0.98f) { app.aim(if (on) null else t); if (!on) onClose() }
                        .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Say(t.name, size = 16.sp, weight = 500, color = if (on) Black else White, lines = 1)
                        Say(detail, size = 13.sp, color = if (on) Faint else Grey, lines = 1)
                    }
                    if (!t.qibla) RoundButton(Icons.CLOSE, "Forget ${t.name}", size = 36.dp, on = on) { app.forget(t) }
                    else Spacer(Modifier.height(36.dp))
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        if (!adding) {
            Pill("New place", Modifier.fillMaxWidth(), dark = true) { adding = true; name = ""; coords = "" }
        } else {
            Field(name, { name = it }, "Name, like Car or Camp")
            Spacer(Modifier.height(8.dp))
            Field(coords, { coords = it }, "Coordinates, or empty for here", keyboard = KeyboardType.Text)
            Spacer(Modifier.height(10.dp))
            Pill("Save place", Modifier.fillMaxWidth()) {
                val ok = if (coords.isBlank()) app.saveHere(name.ifBlank { "Saved place" }) else app.saveTyped(name, coords)
                when {
                    ok -> { adding = false; onNote("Saved") }
                    coords.isBlank() -> onNote(if (app.where.allowed) "Still finding you" else "Allow location first")
                    else -> onNote("Those aren't coordinates")
                }
            }
        }
    }
}

/** Your position, to copy, share, or see the weather for. */
@Composable
fun BoxScope.LocationPanel(app: HomeActivity, open: Boolean, onClose: () -> Unit, onNote: (String) -> Unit) {
    Panel(open, onClose = onClose, title = "Location") {
        val f = app.where.fix
        if (f == null) { Say("Finding you…", color = Grey); return@Panel }
        Say(Coords.decimal(f.lat, f.lon), size = 18.sp, weight = 500)
        Say(Coords.dms(f.lat, f.lon), size = 14.sp, color = Grey)
        val bits = listOfNotNull(f.accuracy?.let { "Accurate to " + Coords.metres(it) }, f.altitude?.let { "${Math.round(it)} m above sea level" })
        if (bits.isNotEmpty()) Say(bits.joinToString(" · "), Modifier.padding(top = 6.dp), size = 13.sp, color = Faint)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Copy", Modifier.weight(1f), dark = true) { app.copy("Location", Coords.plain(f.lat, f.lon)); onNote("Copied"); onClose() }
            Pill("Share", Modifier.weight(1f), dark = true) { onClose(); app.share() }
        }
        if (app.hasWeather) {
            Spacer(Modifier.height(8.dp))
            Pill("Weather here", Modifier.fillMaxWidth()) { onClose(); app.openWeather() }
        }
    }
}

private fun one(v: Double) = String.format(Locale.ROOT, "%.1f", if (abs(v) < 0.05) 0.0 else abs(v))

/**
 * The clinometer. Lay the long edge on a slope to read it, or point the top edge at the top
 * of a tree or a building from a known distance to find its height.
 */
@Composable
fun SlopePage(app: HomeActivity, modifier: Modifier) {
    val live = app.gravity.pitch
    var held by remember { mutableStateOf<Double?>(null) }
    var distance by remember { mutableStateOf(10) }
    val p = held ?: live
    Column(modifier) {
        if (p == null) { Empty("NO SENSOR", "This phone can't tell its angle.", Modifier.padding(top = 80.dp)); return@Column }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            DotText(one(p), size = 96.sp)
            Say("°", size = 56.sp, color = Grey, modifier = Modifier.padding(bottom = 30.dp))
            Spacer(Modifier.weight(1f))
            val g = Clino.grade(abs(p))
            DotText(if (abs(p) < 80) "${Math.round(g)}%" else "--", size = 40.sp, color = Grey, modifier = Modifier.padding(bottom = 12.dp))
        }
        Row(Modifier.height(24.dp), verticalAlignment = Alignment.CenterVertically) {
            if (held != null) { LiveDot(); Spacer(Modifier.width(8.dp)) }
            val words = when {
                abs(p) < 0.3 -> "Level"
                else -> (if (p > 0) "Up" else "Down") + (Clino.oneIn(p)?.let { " · 1 in $it" } ?: "")
            }
            Say(if (held != null) "Held · $words" else words, size = 15.sp, color = if (held != null) White else Grey, weight = if (held != null) 500 else 400)
        }
        Spacer(Modifier.weight(0.3f))
        Horizon(p, Modifier.fillMaxWidth().aspectRatio(1.6f))
        Spacer(Modifier.weight(0.3f))
        Column(Modifier.fillMaxWidth().card(22.dp).padding(18.dp)) {
            Caption("Height")
            Spacer(Modifier.height(6.dp))
            Say("Stand back, point the top edge at the top, then Hold.", size = 13.sp, color = Grey)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundButton(Icons.MINUS, "Closer", size = 40.dp) { distance = (distance - 1).coerceAtLeast(1) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    DotText("$distance m", size = 22.sp)
                    Say("away", size = 11.sp, color = Faint)
                }
                RoundButton(Icons.PLUS, "Further", size = 40.dp) { distance = (distance + 1).coerceAtMost(500) }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1.2f), horizontalAlignment = Alignment.End) {
                    val h = if (p in 1.0..85.0) Clino.height(distance.toDouble(), p) else null
                    DotText(h?.let { if (it < 100) "%.1f m".format(Locale.ROOT, it) else "${Math.round(it)} m" } ?: "--", size = 28.sp)
                    Say("tall, eyes at 1.6 m", size = 11.sp, color = Faint)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Pill(if (held != null) "Let go" else "Hold", Modifier.fillMaxWidth(), dark = held != null) { held = if (held != null) null else live }
        Spacer(Modifier.height(16.dp))
    }
}

/** The world's level line, and the phone's edge tipped against it. */
@Composable
private fun Horizon(pitch: Double, modifier: Modifier) {
    val a by animateFloatAsState(-pitch.toFloat(), spring(dampingRatio = 0.8f, stiffness = 300f), label = "pitch")
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val half = size.width / 2 - 6.dp.toPx()
        for (i in -24..24) drawCircle(Faint, 1.3.dp.toPx(), Offset(c.x + i * half / 24, c.y))
        rotate(a, c) {
            for (i in -24..24) drawCircle(if (abs(pitch) < 0.3) White else Grey, 2.6.dp.toPx(), Offset(c.x + i * half / 24, c.y))
        }
        drawCircle(White, 4.dp.toPx(), c)
    }
}
