package com.reewaaz.tonal.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.core.content.ContextCompat

data class BatteryState(
    val percent: Int,
    val charging: Boolean,
    val full: Boolean,
)

fun readBattery(context: Context): BatteryState {
    // Sticky battery broadcast: a null receiver simply returns the latest sticky Intent.
    val intent: Intent? = runCatching {
        ContextCompat.registerReceiver(
            context,
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }.getOrNull()
    if (intent != null) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val percent = if (level >= 0 && scale > 0) (level * 100f / scale).toInt().coerceIn(0, 100) else 50
        val full = status == BatteryManager.BATTERY_STATUS_FULL
        val charging = full || status == BatteryManager.BATTERY_STATUS_CHARGING || plugged != 0
        return BatteryState(percent, charging, full)
    }
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    val percent = (bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 50).coerceIn(0, 100)
    return BatteryState(percent, charging = bm?.isCharging ?: false, full = percent >= 100)
}

fun is24Hour(context: Context): Boolean = DateFormat.is24HourFormat(context)
