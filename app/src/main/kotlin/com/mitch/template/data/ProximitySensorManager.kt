package com.mitch.template.data

import android.content.Context
import android.os.PowerManager

class ProximitySensorManager(
    private val context: Context
) {
    private var wakeLock: PowerManager.WakeLock? = null

    fun enable() {
        if (wakeLock == null) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                "template:ProximityWakeLock"
            )
        }
        if (wakeLock?.isHeld == false) {
            wakeLock?.acquire(60 * 60 * 1000L) // 60 minutes timeout safety
        }
    }

    fun disable() {
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
    }
}