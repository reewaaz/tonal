package com.reewaaz.tonal.widget

import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import com.reewaaz.tonal.R
import com.reewaaz.tonal.data.WidgetForm
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.widget.providers.BatteryBloomProvider
import com.reewaaz.tonal.widget.providers.CountdownProvider
import com.reewaaz.tonal.widget.providers.DailyNoteProvider
import com.reewaaz.tonal.widget.providers.DailyQuoteProvider
import com.reewaaz.tonal.widget.providers.DaylightClockProvider
import com.reewaaz.tonal.widget.providers.HydrationProvider
import com.reewaaz.tonal.widget.providers.MonthGridProvider
import com.reewaaz.tonal.widget.providers.SplitClockProvider
import com.reewaaz.tonal.widget.providers.WeatherNowProvider

data class WidgetSpec(
    val type: WidgetType,
    val providerClass: Class<out AppWidgetProvider>,
    val layoutRes: Int,
    val providerInfoRes: Int,
    val previewRes: Int,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val targetCellsW: Int,
    val targetCellsH: Int,
    /** True when the time digits are rendered by native TextClock views instead of the bitmap. */
    val nativeClockDigits: Boolean = false,
)

object WidgetSpecs {
    private val specs: Map<WidgetType, WidgetSpec> = listOf(
        WidgetSpec(
            type = WidgetType.CLOCK_DAYLIGHT,
            providerClass = DaylightClockProvider::class.java,
            layoutRes = R.layout.widget_clock_daylight,
            providerInfoRes = R.xml.widget_info_clock_daylight,
            previewRes = R.drawable.widget_preview_clock_daylight,
            minWidthDp = 250, minHeightDp = 110, targetCellsW = 4, targetCellsH = 2,
            nativeClockDigits = true,
        ),
        WidgetSpec(
            type = WidgetType.CLOCK_SPLIT,
            providerClass = SplitClockProvider::class.java,
            layoutRes = R.layout.widget_clock_split,
            providerInfoRes = R.xml.widget_info_clock_split,
            previewRes = R.drawable.widget_preview_clock_split,
            minWidthDp = 110, minHeightDp = 110, targetCellsW = 2, targetCellsH = 2,
            nativeClockDigits = true,
        ),
        WidgetSpec(
            type = WidgetType.BATTERY_BLOOM,
            providerClass = BatteryBloomProvider::class.java,
            layoutRes = R.layout.widget_surface,
            providerInfoRes = R.xml.widget_info_battery_bloom,
            previewRes = R.drawable.widget_preview_battery_bloom,
            minWidthDp = 110, minHeightDp = 110, targetCellsW = 2, targetCellsH = 2,
        ),
        WidgetSpec(
            type = WidgetType.WEATHER_NOW,
            providerClass = WeatherNowProvider::class.java,
            layoutRes = R.layout.widget_surface,
            providerInfoRes = R.xml.widget_info_weather_now,
            previewRes = R.drawable.widget_preview_weather_now,
            minWidthDp = 250, minHeightDp = 110, targetCellsW = 4, targetCellsH = 2,
        ),
        WidgetSpec(
            type = WidgetType.MONTH_GRID,
            providerClass = MonthGridProvider::class.java,
            layoutRes = R.layout.widget_surface,
            providerInfoRes = R.xml.widget_info_month_grid,
            previewRes = R.drawable.widget_preview_month_grid,
            minWidthDp = 250, minHeightDp = 180, targetCellsW = 4, targetCellsH = 3,
        ),
        WidgetSpec(
            type = WidgetType.HYDRATION,
            providerClass = HydrationProvider::class.java,
            layoutRes = R.layout.widget_surface,
            providerInfoRes = R.xml.widget_info_hydration,
            previewRes = R.drawable.widget_preview_hydration,
            minWidthDp = 110, minHeightDp = 110, targetCellsW = 2, targetCellsH = 2,
        ),
        WidgetSpec(
            type = WidgetType.DAILY_QUOTE,
            providerClass = DailyQuoteProvider::class.java,
            layoutRes = R.layout.widget_surface,
            providerInfoRes = R.xml.widget_info_daily_quote,
            previewRes = R.drawable.widget_preview_daily_quote,
            minWidthDp = 250, minHeightDp = 110, targetCellsW = 4, targetCellsH = 2,
        ),
        WidgetSpec(
            type = WidgetType.DAILY_NOTE,
            providerClass = DailyNoteProvider::class.java,
            layoutRes = R.layout.widget_surface,
            providerInfoRes = R.xml.widget_info_daily_note,
            previewRes = R.drawable.widget_preview_daily_note,
            minWidthDp = 250, minHeightDp = 110, targetCellsW = 4, targetCellsH = 2,
        ),
        WidgetSpec(
            type = WidgetType.COUNTDOWN,
            providerClass = CountdownProvider::class.java,
            layoutRes = R.layout.widget_surface,
            providerInfoRes = R.xml.widget_info_countdown,
            previewRes = R.drawable.widget_preview_countdown,
            minWidthDp = 110, minHeightDp = 110, targetCellsW = 2, targetCellsH = 2,
        ),
    ).associateBy { it.type }

    fun forType(type: WidgetType): WidgetSpec = specs.getValue(type)

    fun componentName(context: Context, type: WidgetType): ComponentName =
        ComponentName(context.packageName, forType(type).providerClass.name)

    fun supportsNativeClock(type: WidgetType): Boolean = forType(type).nativeClockDigits

    fun targetCellsLabel(type: WidgetType): String = when (type.form) {
        WidgetForm.WIDE -> "4 × 2"
        WidgetForm.SQUARE -> "2 × 2"
        WidgetForm.TALL -> "4 × 3"
    }
}
