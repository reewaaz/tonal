package com.reewaaz.tonal.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Refreshes widgets after boot, package updates, clock/timezone changes and power events. */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in ALLOWED_ACTIONS) return
        val pendingResult = goAsync()
        WidgetUpdateManager.runAsync(context) { app ->
            try {
                PeriodicScheduler.ensureScheduled(app)
                WidgetUpdateManager.updateAll(app)
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }

    companion object {
        private val ALLOWED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
        )
    }
}
