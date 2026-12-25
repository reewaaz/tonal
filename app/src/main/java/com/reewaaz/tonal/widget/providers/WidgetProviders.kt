package com.reewaaz.tonal.widget.providers

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.reewaaz.tonal.data.WidgetStore
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.widget.PeriodicScheduler
import com.reewaaz.tonal.widget.WidgetUpdateManager

/** Shared AppWidgetProvider plumbing. Each widget type only declares its identity. */
abstract class TonalWidgetProvider : AppWidgetProvider() {
    abstract val widgetType: WidgetType

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        PeriodicScheduler.ensureScheduled(context)
        for (appWidgetId in appWidgetIds) {
            WidgetUpdateManager.onWidgetUpdate(context, appWidgetId, widgetType)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        WidgetUpdateManager.updateWidget(context, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            val config = WidgetStore.configForWidget(context, appWidgetId)
            WidgetStore.unbind(context, appWidgetId)
            // Auto-created default widgets (usually added from the launcher's widget picker) should
            // not leave clutter behind. Configs saved or edited in Tonal stay in My widgets.
            if (config != null && !config.keepInLibrary &&
                WidgetStore.appWidgetIdForConfig(context, config.id) == null
            ) {
                WidgetStore.deleteConfig(context, config.id)
            }
        }
    }

    override fun onEnabled(context: Context) {
        PeriodicScheduler.ensureScheduled(context)
    }
}

class DaylightClockProvider : TonalWidgetProvider() {
    override val widgetType = WidgetType.CLOCK_DAYLIGHT
}

class SplitClockProvider : TonalWidgetProvider() {
    override val widgetType = WidgetType.CLOCK_SPLIT
}

class BatteryBloomProvider : TonalWidgetProvider() {
    override val widgetType = WidgetType.BATTERY_BLOOM
}

class WeatherNowProvider : TonalWidgetProvider() {
    override val widgetType = WidgetType.WEATHER_NOW
}

class MonthGridProvider : TonalWidgetProvider() {
    override val widgetType = WidgetType.MONTH_GRID
}

class HydrationProvider : TonalWidgetProvider() {
    override val widgetType = WidgetType.HYDRATION
}

class DailyQuoteProvider : TonalWidgetProvider() {
    override val widgetType = WidgetType.DAILY_QUOTE
}

class DailyNoteProvider : TonalWidgetProvider() {
    override val widgetType = WidgetType.DAILY_NOTE
}

class CountdownProvider : TonalWidgetProvider() {
    override val widgetType = WidgetType.COUNTDOWN
}
