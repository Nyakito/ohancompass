package com.ohansoftwares.ohancompass

import android.content.Context
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ohansoftwares.ohancompass.core.Lock
import com.ohansoftwares.ohancompass.ui.CompassScreen

class MainActivity : ComponentActivity() {
    lateinit var compass: Compass
    private val prefs by lazy { getSharedPreferences("compass", Context.MODE_PRIVATE) }

    var lock by mutableStateOf<Lock?>(null)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        compass = Compass(this) { window.decorView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        lock = prefs.getFloat("lock", -1f).takeIf { it >= 0 }?.let(::Lock)
        setContent { CompassScreen(this) }
    }

    fun toggleLock() {
        lock = if (lock == null) Lock(compass.heading) else null
        prefs.edit().putFloat("lock", lock?.bearing ?: -1f).apply()
        window.decorView.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }

    override fun onResume() { super.onResume(); compass.start() }
    override fun onPause() { super.onPause(); compass.stop() }
}
