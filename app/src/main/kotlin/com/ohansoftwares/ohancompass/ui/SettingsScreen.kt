package com.ohansoftwares.ohancompass.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.ohansoftwares.ohancompass.AppName
import com.ohansoftwares.ohancompass.HomeActivity
import kotlin.math.abs
import com.ohansoftwares.ohancompass.core.Field as CoreField

private const val NORTH = "M12 3.500 17 19.500 12 16 7 19.500z"
private const val GRID = "M4 9h16M4 15h16M9 4v16M15 4v16"
private const val EIGHT = "M12 12c-2.500-2.500-6.500-4-6.500-1s4 1.500 6.500-1c2.500-2.500 6.500-4 6.500-1s-4 1.500-6.500 1z"

@Composable
fun SettingsScreen(app: HomeActivity, onNote: (String) -> Unit, onCalibrate: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val name = remember { NameState(context) }
    SettingsPage(onBack, panels = {
        Panel(name.open, onClose = { name.open = false }, title = "App name") {
            NamePanel(name.current) { n -> AppName.choose(context, n); name.current = n; name.open = false; onNote("${n.label} when you leave the app") }
        }
    }) {
        Group("General") {
            NameSetting(name.current) { name.open = true }
        }
        Group("Compass") {
            val d = app.where.declination
            Setting(NORTH, "North", when {
                d == null -> "Magnetic · tap to use true north, which needs your location"
                app.usingTrue -> "True · declination %.1f° %s".format(abs(d), if (d >= 0) "E" else "W")
                else -> "Magnetic · tap for true north"
            }, onClick = { app.toggleNorth() }) { Say(if (app.usingTrue) "TRUE" else "MAG", size = 12.sp, color = Grey, weight = 500) }
            Rule()
            Setting(GRID, "Coordinates", if (app.dms) "Degrees, minutes and seconds" else "Decimal degrees", onClick = { app.toggleDms() }) {
                Say(if (app.dms) "DMS" else "DEC", size = 12.sp, color = Grey, weight = 500)
            }
            Rule()
            Setting(EIGHT, "Calibrate", "Accuracy: " + CoreField.describe(app.compass.trust).lowercase(), onClick = onCalibrate)
        }
        About("OhanCompass", "https://github.com/Nyakito/ohancompass",
            "No internet, no accounts, no ads. Your location stays on this phone, for true north, coordinates and the sun and moon.", onNote)
    }
}
