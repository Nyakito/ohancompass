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
import android.content.Intent
import android.net.Uri
import com.ohansoftwares.ohancompass.core.Angles
import com.ohansoftwares.ohancompass.core.Coords
import com.ohansoftwares.ohancompass.core.Earth
import com.ohansoftwares.ohancompass.core.Lock
import com.ohansoftwares.ohancompass.core.Target
import com.ohansoftwares.ohancompass.ui.CompassScreen

enum class Page(val label: String) { COMPASS("Compass"), LEVEL("Level"), SLOPE("Slope") }

private const val WEATHER = "com.ohansoftwares.ohanweather"

class HomeActivity : ComponentActivity() {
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
    /** Places you saved to point to; the Qibla is always there. */
    var targets by mutableStateOf<List<Target>>(emptyList())
        private set
    /** The place the dial points to, or null. */
    var target by mutableStateOf<Target?>(null)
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
        page = runCatching { Page.valueOf(prefs.getString("page", null)!!) }.getOrDefault(Page.COMPASS)
        targets = Target.decodeAll(prefs.getString("targets", null))
        target = prefs.getString("target", null)?.let { if (it == "qibla") Target.QIBLA else Target.decode(it) }
        setContent { CompassScreen(this) }
    }

    private fun tick(kind: Int) { window.decorView.performHapticFeedback(kind) }

    /** What the dial shows: degrees from true north when we can, otherwise from magnetic north. */
    val usingTrue get() = trueNorth && where.declination != null
    val heading: Float get() = if (usingTrue) Angles.norm(compass.heading + where.declination!!) else compass.heading

    /** Where the dial points: the place you're going to, or the bearing you locked. */
    val activeLock: Lock?
        get() {
            val t = target ?: return lock
            val f = where.fix ?: return null
            val b = Earth.bearing(f.lat, f.lon, t.lat, t.lon)
            return Lock(if (usingTrue) b else Angles.norm(b - (where.declination ?: 0f)))
        }

    /** Metres to the target, when we know where you are. */
    val distance: Double? get() = target?.let { t -> where.fix?.let { Earth.distance(it.lat, it.lon, t.lat, t.lon) } }

    fun aim(t: Target?) {
        target = t
        prefs.edit().putString("target", t?.let { if (it.qibla) "qibla" else it.encode() }).apply()
        if (t != null && !where.allowed) askLocation()
        tick(HapticFeedbackConstants.CONFIRM)
    }

    private fun keepTargets(list: List<Target>) { targets = list; prefs.edit().putString("targets", Target.encodeAll(list)).apply() }

    /** Saves where you stand, to find your way back to it. */
    fun saveHere(name: String): Boolean {
        val f = where.fix ?: return false
        keepTargets(targets + Target(name.trim().ifEmpty { "Saved place" }, f.lat, f.lon))
        return true
    }

    /** Saves a place from typed coordinates; false when they don't read as a place. */
    fun saveTyped(name: String, text: String): Boolean {
        val (lat, lon) = Earth.parse(text) ?: return false
        keepTargets(targets + Target(name.trim().ifEmpty { Coords.plain(lat, lon) }, lat, lon))
        return true
    }

    fun forget(t: Target) {
        keepTargets(targets.filter { it != t })
        if (target == t) aim(null)
    }

    /** Your position as plain text and a map link, through the share sheet. */
    fun share() {
        val f = where.fix ?: return
        val text = "${Coords.plain(f.lat, f.lon)}\nhttps://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f#map=17/%.6f/%.6f".format(java.util.Locale.ROOT, f.lat, f.lon, f.lat, f.lon)
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        runCatching { startActivity(Intent.createChooser(send, "Share location")) }
    }

    /** OhanWeather, when it's on the phone. */
    val hasWeather get() = runCatching { packageManager.getPackageInfo(WEATHER, 0); true }.getOrDefault(false)

    /** Opens the forecast for where you stand in OhanWeather, which offers to save it. */
    fun openWeather() {
        val f = where.fix ?: return
        val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:%.5f,%.5f".format(java.util.Locale.ROOT, f.lat, f.lon))).setPackage(WEATHER)
        runCatching { startActivity(geo) }
    }

    fun toggleLock() {
        if (target != null) { aim(null); return }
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
        if (p != Page.COMPASS) gravity.start() else gravity.stop()
    }

    fun askLocation() = ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))

    fun copy(label: String, text: String) {
        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(label, text))
    }

    override fun onResume() {
        super.onResume()
        compass.start(); where.start()
        if (page != Page.COMPASS) gravity.start()
    }

    override fun onPause() {
        super.onPause()
        compass.stop(); where.stop(); gravity.stop()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) AppName.apply(this)
    }
}
