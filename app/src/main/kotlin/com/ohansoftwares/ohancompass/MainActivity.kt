package com.ohansoftwares.ohancompass

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ohansoftwares.ohancompass.core.Angles
import com.ohansoftwares.ohancompass.core.Lock
import com.ohansoftwares.ohancompass.ui.CompassScreen

enum class Page { COMPASS, LEVEL }

class MainActivity : ComponentActivity() {
    lateinit var compass: Compass
    lateinit var where: Where
    lateinit var gravity: Gravity
    private val prefs by lazy { getSharedPreferences("compass", Context.MODE_PRIVATE) }

    var lock by mutableStateOf<Lock?>(null)
        private set
    var page by mutableStateOf(Page.COMPASS)
        private set
    /** Bearings from true north once the declination is known; magnetic until then. */
    var trueNorth by mutableStateOf(true)
        private set
    var dms by mutableStateOf(false)
        private set

    private val ask = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { where.start() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // A made-up place for screenshots, in debug builds only, so they never show where you are.
        val demo = BuildConfig.DEBUG && intent.getBooleanExtra("demo", false)
        compass = Compass(this) { tick(HapticFeedbackConstants.CLOCK_TICK) }
        where = Where(this, demo)
        gravity = Gravity(this) { tick(HapticFeedbackConstants.CONFIRM) }
        lock = prefs.getFloat("lock", -1f).takeIf { it >= 0 }?.let(::Lock)
        trueNorth = prefs.getBoolean("trueNorth", true)
        dms = prefs.getBoolean("dms", false)
        page = if (prefs.getString("page", "COMPASS") == "LEVEL") Page.LEVEL else Page.COMPASS
        setContent { CompassScreen(this) }
    }

    private fun tick(kind: Int) { window.decorView.performHapticFeedback(kind) }

    /** What the dial shows: degrees from true north when we can, otherwise from magnetic north. */
    val usingTrue get() = trueNorth && where.declination != null
    val heading: Float get() = if (usingTrue) Angles.norm(compass.heading + where.declination!!) else compass.heading

    fun toggleLock() {
        lock = if (lock == null) Lock(heading) else null
        prefs.edit().putFloat("lock", lock?.bearing ?: -1f).apply()
        tick(HapticFeedbackConstants.CONFIRM)
    }

    fun toggleNorth() {
        if (where.declination == null) { askLocation(); return }
        // Keep a locked bearing pointing at the same place on the ground.
        val d = where.declination!!
        lock = lock?.let { Lock(Angles.norm(if (trueNorth) it.bearing - d else it.bearing + d)) }
        trueNorth = !trueNorth
        prefs.edit().putBoolean("trueNorth", trueNorth).putFloat("lock", lock?.bearing ?: -1f).apply()
    }

    fun toggleDms() { dms = !dms; prefs.edit().putBoolean("dms", dms).apply() }

    fun show(p: Page) {
        if (p == page) return
        page = p
        prefs.edit().putString("page", p.name).apply()
        if (p == Page.LEVEL) gravity.start() else gravity.stop()
    }

    fun askLocation() = ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))

    fun copy(label: String, text: String) {
        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(label, text))
    }

    override fun onResume() {
        super.onResume()
        compass.start(); where.start()
        if (page == Page.LEVEL) gravity.start()
    }

    override fun onPause() {
        super.onPause()
        compass.stop(); where.stop(); gravity.stop()
    }
}
