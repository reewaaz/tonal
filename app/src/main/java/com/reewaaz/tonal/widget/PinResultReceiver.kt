package com.reewaaz.tonal.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.reewaaz.tonal.data.WidgetStore
import com.reewaaz.tonal.data.WidgetType

/** Receives the launcher's response to requestPinAppWidget and binds the new widget instance. */
class PinResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val token = intent.getStringExtra(EXTRA_TOKEN) ?: return
        val type = WidgetType.fromId(intent.getStringExtra(EXTRA_WIDGET_TYPE)) ?: return
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)

        val pendingResult = goAsync()
        WidgetUpdateManager.runAsync(context) { app ->
            try {
                if (appWidgetId > 0) {
                    val configId = WidgetStore.takePendingPinByToken(app, type, token)
                    if (configId != null && WidgetStore.configForWidget(app, appWidgetId) == null) {
                        WidgetStore.bind(app, appWidgetId, configId)
                    }
                    WidgetUpdateManager.onWidgetUpdate(app, appWidgetId, type)
                } else {
                    WidgetStore.cancelPendingPin(app, type, token, success = false)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_PIN_RESULT = "com.reewaaz.tonal.action.PIN_RESULT"
        const val EXTRA_TOKEN = "tonal.pinToken"
        const val EXTRA_WIDGET_TYPE = "tonal.widgetType"
    }
}
