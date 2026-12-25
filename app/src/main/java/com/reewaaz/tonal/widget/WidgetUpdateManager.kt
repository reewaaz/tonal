package com.reewaaz.tonal.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.reewaaz.tonal.MainActivity
import com.reewaaz.tonal.R
import com.reewaaz.tonal.core.widgetPalette
import com.reewaaz.tonal.data.WidgetConfig
import com.reewaaz.tonal.data.WidgetStore
import com.reewaaz.tonal.data.WidgetType
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Renders widgets, wires their tap actions and pushes RemoteViews to the launcher.
 * All methods are safe to call from background threads.
 */
object WidgetUpdateManager {
    private const val TAG = "TonalWidgets"
    private val executor = Executors.newSingleThreadExecutor()

    const val ACTION_WIDGET_ACTION = "com.reewaaz.tonal.action.WIDGET_ACTION"
    const val EXTRA_APPWIDGET_ID = "tonal.appWidgetId"
    const val EXTRA_WIDGET_ACTION = "tonal.widgetAction"

    const val ACTION_INCREMENT = "increment"
    const val ACTION_RESET = "reset"
    const val ACTION_SHUFFLE = "shuffle"
    const val ACTION_REFRESH = "refresh"
    const val ACTION_REFRESH_WEATHER = "refresh_weather"

    private const val SLOT_ROOT = 1
    private const val SLOT_PRIMARY = 2
    private const val SLOT_SECONDARY = 3

    fun updateAllAsync(context: Context) {
        val app = context.applicationContext
        executor.execute {
            runCatching { updateAll(app) }.onFailure { Log.w(TAG, "updateAll failed", it) }
        }
    }

    fun runAsync(context: Context, block: (Context) -> Unit) {
        val app = context.applicationContext
        executor.execute {
            runCatching { block(app) }.onFailure { Log.w(TAG, "widget task failed", it) }
        }
    }

    /** Provider onUpdate path: binds a pending in-app pin or a default config, then renders. */
    fun onWidgetUpdate(context: Context, appWidgetId: Int, type: WidgetType) {
        val config = WidgetStore.bindNewWidget(context, appWidgetId, type)
        renderAndPush(context, appWidgetId, config)
        if (type == WidgetType.WEATHER_NOW) {
            WeatherRefreshWorker.enqueueIfNeeded(context)
        }
    }

    fun updateWidget(context: Context, appWidgetId: Int): Boolean {
        val config = WidgetStore.configForWidget(context, appWidgetId) ?: return false
        return runCatching {
            renderAndPush(context, appWidgetId, config)
            true
        }.getOrElse {
            // E.g. the widget was removed from the home screen a moment ago.
            Log.w(TAG, "Could not update widget $appWidgetId", it)
            false
        }
    }

    fun updateWidgetsForConfig(context: Context, configId: String) {
        val ids = WidgetStore.appWidgetIdsForConfig(context, configId)
        if (ids.isEmpty()) return
        val config = WidgetStore.config(context, configId) ?: return
        ids.forEach { renderAndPush(context, it, config) }
    }

    /** Re-renders every placed Tonal widget across all nine providers. */
    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        for (type in WidgetType.entries) {
            val component = WidgetSpecs.componentName(context, type)
            val ids = runCatching { manager.getAppWidgetIds(component) }.getOrDefault(IntArray(0))
            for (appWidgetId in ids) {
                val config = WidgetStore.configForWidget(context, appWidgetId)
                if (config == null) {
                    onWidgetUpdate(context, appWidgetId, type)
                } else {
                    renderAndPush(context, appWidgetId, config)
                }
            }
        }
        WeatherRefreshWorker.enqueueIfNeeded(context)
    }

    fun placedCount(context: Context): Int = WidgetStore.bindings(context).size

    fun isPlaced(context: Context, configId: String): Boolean =
        WidgetStore.appWidgetIdsForConfig(context, configId).isNotEmpty()

    fun placedWidgetIds(context: Context, configId: String): List<Int> =
        WidgetStore.appWidgetIdsForConfig(context, configId)

    // ------------------------------------------------------------- rendering

    fun widgetSizeDp(context: Context, appWidgetId: Int, type: WidgetType): Pair<Float, Float> {
        val manager = AppWidgetManager.getInstance(context)
        val options = runCatching { manager.getAppWidgetOptions(appWidgetId) }.getOrNull()
        val info = runCatching { manager.getAppWidgetInfo(appWidgetId) }.getOrNull()
        val portrait = context.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE

        fun opt(key: String): Int = options?.getInt(key, 0) ?: 0
        // Launchers report the smaller width/larger height pair for portrait and the other pair
        // for landscape. Fall back through the alternatives when a launcher omits one of them.
        val widthCandidate = if (portrait) {
            opt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 }
                ?: opt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).takeIf { it > 0 }
        } else {
            opt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).takeIf { it > 0 }
                ?: opt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 }
        }
        val heightCandidate = if (portrait) {
            opt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 }
                ?: opt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).takeIf { it > 0 }
        } else {
            opt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).takeIf { it > 0 }
                ?: opt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 }
        }
        val width = (widthCandidate ?: info?.minWidth ?: type.previewWidthDp).coerceIn(90, 640).toFloat()
        val height = (heightCandidate ?: info?.minHeight ?: type.previewHeightDp).coerceIn(90, 640).toFloat()
        return width to height
    }

    private fun renderAndPush(context: Context, appWidgetId: Int, config: WidgetConfig) {
        val (widthDp, heightDp) = widgetSizeDp(context, appWidgetId, config.type)
        val density = context.resources.displayMetrics.density.takeIf { it > 0f } ?: 2f
        val bitmap: Bitmap = WidgetRenderer.renderForWidget(context, config, widthDp, heightDp, density)
        val remoteViews = buildRemoteViews(context, appWidgetId, config, bitmap, widthDp, heightDp)
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, remoteViews)
    }

    fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: WidgetConfig,
        bitmap: Bitmap,
        widthDp: Float = config.type.previewWidthDp.toFloat(),
        heightDp: Float = config.type.previewHeightDp.toFloat(),
    ): RemoteViews {
        val spec = WidgetSpecs.forType(config.type)
        val scheme = WidgetRenderer.homeScheme(context)
        val palette = widgetPalette(scheme, config.style)
        val rv = RemoteViews(context.packageName, spec.layoutRes)
        rv.setImageViewBitmap(R.id.widget_image, bitmap)

        if (spec.nativeClockDigits) {
            when (config.type) {
                WidgetType.CLOCK_DAYLIGHT -> {
                    rv.setTextColor(R.id.clock_time, palette.onBg.toArgb())
                    rv.setContentDescription(R.id.widget_image, "Live clock. Tap to open the clock app.")
                }
                WidgetType.CLOCK_SPLIT -> {
                    rv.setTextColor(R.id.clock_hours, palette.onBg.toArgb())
                    rv.setTextColor(R.id.clock_minutes, palette.onBg.toArgb())
                    rv.setContentDescription(R.id.widget_image, "Split clock. Tap to open the clock app.")
                }
                else -> Unit
            }
            scaleClockOverlay(context, rv, config.type, widthDp, heightDp)
            rv.setOnClickPendingIntent(R.id.widget_image, openClockPendingIntent(context, appWidgetId))
            return rv
        }

        // Root tap target.
        val rootDescription: String
        val rootPending: PendingIntent
        when (config.type) {
            WidgetType.BATTERY_BLOOM -> {
                rootDescription = "Battery level. Tap to refresh."
                rootPending = broadcastAction(context, appWidgetId, ACTION_REFRESH, SLOT_ROOT)
            }
            WidgetType.WEATHER_NOW -> {
                rootDescription = "Weather for ${config.cityName}. Tap to refresh."
                rootPending = broadcastAction(context, appWidgetId, ACTION_REFRESH_WEATHER, SLOT_ROOT)
            }
            WidgetType.HYDRATION -> {
                rootDescription = "Hydration. Tap to add a glass."
                rootPending = broadcastAction(context, appWidgetId, ACTION_INCREMENT, SLOT_ROOT)
            }
            WidgetType.DAILY_QUOTE -> {
                if (config.body.isBlank()) {
                    rootDescription = "Daily quote. Tap to shuffle."
                    rootPending = broadcastAction(context, appWidgetId, ACTION_SHUFFLE, SLOT_ROOT)
                } else {
                    rootDescription = "Quote card. Tap to edit."
                    rootPending = editPendingIntent(context, appWidgetId, SLOT_ROOT)
                }
            }
            WidgetType.DAILY_NOTE -> {
                rootDescription = "Note. Tap to edit."
                rootPending = editPendingIntent(context, appWidgetId, SLOT_ROOT)
            }
            WidgetType.COUNTDOWN -> {
                rootDescription = "Countdown. Tap to edit."
                rootPending = editPendingIntent(context, appWidgetId, SLOT_ROOT)
            }
            WidgetType.MONTH_GRID -> {
                rootDescription = "Month calendar. Tap to open your calendar."
                rootPending = openCalendarPendingIntent(context, appWidgetId)
            }
            else -> {
                rootDescription = "Tonal widget. Tap to open Tonal."
                rootPending = mainPendingIntent(context)
            }
        }
        rv.setOnClickPendingIntent(R.id.widget_image, rootPending)
        rv.setContentDescription(R.id.widget_image, rootDescription)

        // Corner chip actions. Painters draw matching chips at the same anchored corners.
        val secondary: PendingIntent?
        val secondaryDescription: String
        when (config.type) {
            WidgetType.HYDRATION -> {
                secondary = broadcastAction(context, appWidgetId, ACTION_RESET, SLOT_SECONDARY)
                secondaryDescription = "Reset today's glasses"
            }
            WidgetType.WEATHER_NOW, WidgetType.DAILY_QUOTE, WidgetType.DAILY_NOTE -> {
                secondary = editPendingIntent(context, appWidgetId, SLOT_SECONDARY)
                secondaryDescription = "Edit this widget"
            }
            else -> {
                secondary = null
                secondaryDescription = ""
            }
        }
        rv.setViewVisibility(R.id.widget_action_primary, View.GONE)
        if (secondary != null) {
            rv.setViewVisibility(R.id.widget_action_secondary, View.VISIBLE)
            rv.setOnClickPendingIntent(R.id.widget_action_secondary, secondary)
            rv.setContentDescription(R.id.widget_action_secondary, secondaryDescription)
        } else {
            rv.setViewVisibility(R.id.widget_action_secondary, View.GONE)
        }
        return rv
    }

    /**
     * Matches the native TextClock digits to the canvas painter's layout math: the painter draws
     * content inside a 300x140 (wide) or 140x140 (square) virtual canvas, uniformly scaled and
     * centred inside the real widget. Padding and pixel text size apply the same transform to the
     * TextClock views so compact launcher sizes stay pixel-aligned.
     */
    private fun scaleClockOverlay(context: Context, rv: RemoteViews, type: WidgetType, widthDp: Float, heightDp: Float) {
        val density = context.resources.displayMetrics.density.takeIf { it > 0f } ?: 2f
        fun px(dp: Float): Int = (dp * density).toInt().coerceAtLeast(0)
        when (type) {
            WidgetType.CLOCK_DAYLIGHT -> {
                val scale = minOf(widthDp / 300f, heightDp / 140f)
                val ox = (widthDp - 300f * scale) / 2f
                val oy = (heightDp - 140f * scale) / 2f
                rv.setViewPadding(R.id.clock_time, px(ox + 18f * scale), px(oy + 40f * scale), 0, 0)
                rv.setTextViewTextSize(R.id.clock_time, TypedValue.COMPLEX_UNIT_PX, 70f * scale * density)
            }
            WidgetType.CLOCK_SPLIT -> {
                val scale = minOf(widthDp, heightDp) / 140f
                val ox = (widthDp - 140f * scale) / 2f
                val oy = (heightDp - 140f * scale) / 2f
                rv.setViewPadding(R.id.clock_hours, px(ox + 15f * scale), px(oy + 27f * scale), 0, 0)
                rv.setViewPadding(R.id.clock_minutes, px(ox + 15f * scale), px(oy + 61f * scale), 0, 0)
                val textPx = 44f * scale * density
                rv.setTextViewTextSize(R.id.clock_hours, TypedValue.COMPLEX_UNIT_PX, textPx)
                rv.setTextViewTextSize(R.id.clock_minutes, TypedValue.COMPLEX_UNIT_PX, textPx)
            }
            else -> Unit
        }
    }

    // ---------------------------------------------------------- pending intents

    fun broadcastAction(context: Context, appWidgetId: Int, action: String, slot: Int): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            setAction(ACTION_WIDGET_ACTION)
            data = Uri.parse("tonal://action/$appWidgetId/$action/$slot")
            putExtra(EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(EXTRA_WIDGET_ACTION, action)
        }
        return PendingIntent.getBroadcast(
            context, slot, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun editPendingIntent(context: Context, appWidgetId: Int, slot: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_EDIT_WIDGET
            data = Uri.parse("tonal://edit/$appWidgetId/$slot")
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context, slot, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun mainPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openClockPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent("android.intent.action.SHOW_ALARMS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val resolves = runCatching { intent.resolveActivity(context.packageManager) != null }.getOrDefault(false)
        if (!resolves) return mainPendingIntent(context)
        return PendingIntent.getActivity(
            context, SLOT_ROOT, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openCalendarPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val resolves = runCatching { intent.resolveActivity(context.packageManager) != null }.getOrDefault(false)
        if (!resolves) return mainPendingIntent(context)
        return PendingIntent.getActivity(
            context, SLOT_ROOT, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    // ----------------------------------------------------------------- pinning

    /**
     * Asks the launcher to pin [config]. A unique pending entry binds the future appWidgetId to
     * this exact config, so in-app "Add to home" keeps the style and text chosen in Studio.
     */
    fun requestPin(context: Context, config: WidgetConfig): PinRequestResult {
        val type = config.type
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return PinRequestResult.Unsupported
        val token = UUID.randomUUID().toString()
        WidgetStore.enqueuePendingPin(context, type, token, config.id)

        val callbackIntent = Intent(context, PinResultReceiver::class.java).apply {
            action = PinResultReceiver.ACTION_PIN_RESULT
            data = Uri.parse("tonal://pin-result/$token")
            putExtra(PinResultReceiver.EXTRA_TOKEN, token)
            putExtra(PinResultReceiver.EXTRA_WIDGET_TYPE, type.id)
        }
        // Mutable so the launcher can attach EXTRA_APPWIDGET_ID to the success callback.
        val successCallback = PendingIntent.getBroadcast(
            context, 0, callbackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        val extras = Bundle().apply {
            putString("tonal.configId", config.id)
            // Give the launcher a pixel-accurate preview of this exact style/content for its prompt.
            runCatching {
                val previewBitmap = WidgetRenderer.renderPreview(
                    context = context,
                    config = config,
                    scheme = WidgetRenderer.homeScheme(context),
                    data = WidgetRenderer.previewData(config),
                    scale = 1.5f,
                )
                val previewViews = RemoteViews(context.packageName, R.layout.widget_pin_preview)
                previewViews.setImageViewBitmap(R.id.pin_preview_image, previewBitmap)
                putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, previewViews)
            }
        }
        val requested = runCatching {
            manager.requestPinAppWidget(WidgetSpecs.componentName(context, type), extras, successCallback)
        }.getOrDefault(false)
        if (!requested) {
            WidgetStore.cancelPendingPin(context, type, token, success = false)
            return PinRequestResult.Unsupported
        }
        return PinRequestResult.Requested
    }
}

enum class PinRequestResult { Requested, Unsupported }
