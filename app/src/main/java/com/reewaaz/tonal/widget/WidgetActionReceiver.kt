package com.reewaaz.tonal.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.reewaaz.tonal.data.QuoteDeck
import com.reewaaz.tonal.data.WidgetConfig
import com.reewaaz.tonal.data.WidgetStore
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.data.quoteForToday
import java.time.LocalDate
import kotlin.random.Random

/** Handles tap actions sent by home-screen widgets (increment, reset, shuffle, refresh). */
class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != WidgetUpdateManager.ACTION_WIDGET_ACTION) return
        val appWidgetId = intent.getIntExtra(WidgetUpdateManager.EXTRA_APPWIDGET_ID, -1)
        val action = intent.getStringExtra(WidgetUpdateManager.EXTRA_WIDGET_ACTION) ?: return
        if (appWidgetId <= 0) return

        val pendingResult = goAsync()
        WidgetUpdateManager.runAsync(context) { app ->
            try {
                WidgetActionHandler.handle(app, appWidgetId, action)
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }
}

/** Pure(ish) action logic, kept separate from BroadcastReceiver lifecycle so it can be unit tested. */
object WidgetActionHandler {
    fun handle(context: Context, appWidgetId: Int, action: String) {
        val config = WidgetStore.configForWidget(context, appWidgetId) ?: return
        val today = LocalDate.now()
        when (action) {
            WidgetUpdateManager.ACTION_INCREMENT -> {
                if (config.type != WidgetType.HYDRATION) return
                WidgetStore.updateConfig(context, config.id) { c: WidgetConfig ->
                    val base = if (c.countDate == today.toString()) c.count else 0
                    c.copy(count = (base + 1).coerceAtMost(c.goal.coerceAtLeast(1)), countDate = today.toString())
                }
            }
            WidgetUpdateManager.ACTION_RESET -> {
                if (config.type != WidgetType.HYDRATION) return
                WidgetStore.updateConfig(context, config.id) { c ->
                    c.copy(count = 0, countDate = today.toString())
                }
            }
            WidgetUpdateManager.ACTION_SHUFFLE -> {
                if (config.type != WidgetType.DAILY_QUOTE) return
                WidgetStore.updateConfig(context, config.id) { c ->
                    val current = if (c.quoteIndex >= 0) Math.floorMod(c.quoteIndex, QuoteDeck.size) else quoteForToday(today)
                    val step = if (QuoteDeck.size > 1) 1 + Random.nextInt(QuoteDeck.size - 1) else 1
                    c.copy(quoteIndex = Math.floorMod(current + step, QuoteDeck.size))
                }
            }
            WidgetUpdateManager.ACTION_REFRESH -> {
                // Re-render below with freshly read battery/system state.
            }
            WidgetUpdateManager.ACTION_REFRESH_WEATHER -> {
                WidgetUpdateManager.updateWidget(context, appWidgetId)
                WeatherRefreshWorker.enqueueNow(context)
                return
            }
        }
        WidgetUpdateManager.updateWidget(context, appWidgetId)
    }
}
