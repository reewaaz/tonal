package com.reewaaz.tonal.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local-only persistence for widgets, home-screen bindings and appearance settings.
 *
 * Everything lives in one SharedPreferences file so the app, widget providers and background
 * workers always agree on the same state. Writes are serialized on the store's monitor because
 * broadcasts (taps, battery changes) can arrive from several binder threads.
 */
object WidgetStore {
    private const val PREFS = "tonal_store"
    private const val KEY_CONFIGS = "configs"
    private const val KEY_BINDINGS = "bindings"
    private const val KEY_PENDING = "pending_pins"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_PALETTE = "palette_id"
    private const val KEY_DISMISSED_UPDATE = "dismissed_update"
    private const val KEY_LAST_UPDATE_CHECK = "last_update_check"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ---------------------------------------------------------------- configs

    @Synchronized
    fun configs(context: Context): List<WidgetConfig> {
        val raw = prefs(context).getString(KEY_CONFIGS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    array.optJSONObject(i)?.toConfig()?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun config(context: Context, id: String?): WidgetConfig? =
        if (id == null) null else configs(context).firstOrNull { it.id == id }

    @Synchronized
    fun saveConfig(context: Context, config: WidgetConfig): WidgetConfig {
        val stamped = config.copy(updatedAt = System.currentTimeMillis())
        val list = configs(context).toMutableList()
        val index = list.indexOfFirst { it.id == stamped.id }
        if (index >= 0) list[index] = stamped else list.add(stamped)
        writeConfigs(context, list)
        return stamped
    }

    @Synchronized
    fun updateConfig(context: Context, id: String, transform: (WidgetConfig) -> WidgetConfig): WidgetConfig? {
        val list = configs(context).toMutableList()
        val index = list.indexOfFirst { it.id == id }
        if (index < 0) return null
        val updated = transform(list[index]).copy(id = id, updatedAt = System.currentTimeMillis())
        list[index] = updated
        writeConfigs(context, list)
        return updated
    }

    @Synchronized
    fun deleteConfig(context: Context, id: String): Boolean {
        if (bindings(context).containsValue(id)) return false
        val list = configs(context).filterNot { it.id == id }
        writeConfigs(context, list)
        removePendingForConfig(context, id)
        return true
    }

    @Synchronized
    fun duplicateConfig(context: Context, id: String): WidgetConfig? {
        val original = config(context, id) ?: return null
        val copy = original.copy(
            id = java.util.UUID.randomUUID().toString(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
        )
        return saveConfig(context, copy)
    }

    private fun writeConfigs(context: Context, list: List<WidgetConfig>) {
        val array = JSONArray()
        list.forEach { array.put(it.toJson()) }
        prefs(context).edit().putString(KEY_CONFIGS, array.toString()).apply()
    }

    // --------------------------------------------------------------- bindings

    @Synchronized
    fun bindings(context: Context): Map<Int, String> {
        val raw = prefs(context).getString(KEY_BINDINGS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    key.toIntOrNull()?.let { id -> put(id, obj.optString(key)) }
                }
            }
        }.getOrDefault(emptyMap())
    }

    @Synchronized
    fun appWidgetIdsForConfig(context: Context, configId: String): List<Int> =
        bindings(context).filterValues { it == configId }.keys.toList()

    @Synchronized
    fun appWidgetIdForConfig(context: Context, configId: String): Int? =
        appWidgetIdsForConfig(context, configId).firstOrNull()

    @Synchronized
    fun configForWidget(context: Context, appWidgetId: Int): WidgetConfig? {
        val configId = bindings(context)[appWidgetId] ?: return null
        return config(context, configId)
    }

    @Synchronized
    fun bind(context: Context, appWidgetId: Int, configId: String) {
        if (config(context, configId) == null) return
        val map = bindings(context).toMutableMap()
        map[appWidgetId] = configId
        writeBindings(context, map)
    }

    @Synchronized
    fun unbind(context: Context, appWidgetId: Int) {
        val map = bindings(context).toMutableMap()
        if (map.remove(appWidgetId) != null) writeBindings(context, map)
    }

    private fun writeBindings(context: Context, map: Map<Int, String>) {
        val obj = JSONObject()
        map.forEach { (id, configId) -> obj.put(id.toString(), configId) }
        prefs(context).edit().putString(KEY_BINDINGS, obj.toString()).apply()
    }

    /**
     * Called by a widget provider when Android asks it to update a widget instance. Binds a
     * queued in-app pin if one exists, otherwise creates a default built-in instance.
     */
    @Synchronized
    fun bindNewWidget(context: Context, appWidgetId: Int, type: WidgetType): WidgetConfig {
        bindings(context)[appWidgetId]?.let { configId ->
            config(context, configId)?.let { return it }
        }
        val pendingConfigId = consumePendingPin(context, type.id)
        val config = pendingConfigId?.let { config(context, it) }
            ?: saveConfig(context, WidgetDefaults.create(type).copy(keepInLibrary = false))
        bind(context, appWidgetId, config.id)
        return config
    }

    // ----------------------------------------------------------- pending pins

    /**
     * Queues [configId] for the next widget of this type created by the launcher's pin prompt.
     * A newer request replaces any earlier one for the same type, and entries expire after two
     * minutes: launchers neither guarantee callback order nor notify the app when the user
     * declines a pin, so an old request must never capture a later, unrelated widget.
     */
    @Synchronized
    fun enqueuePendingPin(context: Context, type: WidgetType, token: String, configId: String) {
        val root = pendingRoot(context)
        val queue = JSONArray()
        queue.put(
            JSONObject()
                .put("token", token)
                .put("configId", configId)
                .put("createdAt", System.currentTimeMillis())
        )
        root.put(type.id, queue)
        prefs(context).edit().putString(KEY_PENDING, root.toString()).apply()
    }

    private fun consumePendingPin(context: Context, typeId: String): String? {
        val root = pendingRoot(context)
        val queue = root.optJSONArray(typeId) ?: return null
        if (queue.length() == 0) return null
        val now = System.currentTimeMillis()
        var result: String? = null
        val rest = JSONArray()
        for (i in 0 until queue.length()) {
            val item = queue.optJSONObject(i) ?: continue
            val createdAt = item.optLong("createdAt", 0L)
            val stale = now - createdAt > PENDING_PIN_TTL_MS
            if (result == null && !stale) {
                result = item.optString("configId")
            } else if (!stale) {
                rest.put(item)
            }
        }
        if (rest.length() == 0) root.remove(typeId) else root.put(typeId, rest)
        prefs(context).edit().putString(KEY_PENDING, root.toString()).apply()
        return result
    }

    private const val PENDING_PIN_TTL_MS = 2 * 60 * 1000L

    /** Called by the pin-result receiver. A cancelled pin drops its waiting entry. */
    @Synchronized
    fun cancelPendingPin(context: Context, type: WidgetType, token: String, success: Boolean) {
        if (success) return
        val root = pendingRoot(context)
        val queue = root.optJSONArray(type.id) ?: return
        val rest = JSONArray()
        for (i in 0 until queue.length()) {
            val item = queue.optJSONObject(i) ?: continue
            if (item.optString("token") != token) rest.put(item)
        }
        if (rest.length() == 0) root.remove(type.id) else root.put(type.id, rest)
        prefs(context).edit().putString(KEY_PENDING, root.toString()).apply()
    }

    /**
     * Removes the pending entry for [token] (if it is still queued) and returns its config id.
     * Used when the launcher reports that a pin succeeded.
     */
    @Synchronized
    fun takePendingPinByToken(context: Context, type: WidgetType, token: String): String? {
        val root = pendingRoot(context)
        val queue = root.optJSONArray(type.id) ?: return null
        var found: String? = null
        val rest = JSONArray()
        for (i in 0 until queue.length()) {
            val item = queue.optJSONObject(i) ?: continue
            if (item.optString("token") == token) {
                found = item.optString("configId")
            } else {
                rest.put(item)
            }
        }
        if (rest.length() == 0) root.remove(type.id) else root.put(type.id, rest)
        prefs(context).edit().putString(KEY_PENDING, root.toString()).apply()
        return found
    }

    @Synchronized
    fun hasPendingPin(context: Context, type: WidgetType): Boolean =
        (pendingRoot(context).optJSONArray(type.id)?.length() ?: 0) > 0

    private fun removePendingForConfig(context: Context, configId: String) {
        val root = pendingRoot(context)
        val keys = root.keys().asSequence().toList()
        for (key in keys) {
            val queue = root.optJSONArray(key) ?: continue
            val rest = JSONArray()
            for (i in 0 until queue.length()) {
                val item = queue.optJSONObject(i) ?: continue
                if (item.optString("configId") != configId) rest.put(item)
            }
            if (rest.length() == 0) root.remove(key) else root.put(key, rest)
        }
        prefs(context).edit().putString(KEY_PENDING, root.toString()).apply()
    }

    private fun pendingRoot(context: Context): JSONObject {
        val raw = prefs(context).getString(KEY_PENDING, null) ?: return JSONObject()
        return runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
    }

    // ---------------------------------------------------------------- settings

    fun themeMode(context: Context): String = prefs(context).getString(KEY_THEME_MODE, "system") ?: "system"
    fun setThemeMode(context: Context, value: String) {
        prefs(context).edit().putString(KEY_THEME_MODE, value).apply()
    }

    /** "wallpaper" follows Material You dynamic colour (Android 12+); anything else is a fixed seed. */
    fun paletteId(context: Context): String = prefs(context).getString(KEY_PALETTE, "wallpaper") ?: "wallpaper"
    fun setPaletteId(context: Context, value: String) {
        prefs(context).edit().putString(KEY_PALETTE, value).apply()
    }

    fun dismissedUpdate(context: Context): String = prefs(context).getString(KEY_DISMISSED_UPDATE, "") ?: ""
    fun setDismissedUpdate(context: Context, version: String) {
        prefs(context).edit().putString(KEY_DISMISSED_UPDATE, version).apply()
    }

    fun lastUpdateCheck(context: Context): Long = prefs(context).getLong(KEY_LAST_UPDATE_CHECK, 0L)
    fun setLastUpdateCheck(context: Context, millis: Long) {
        prefs(context).edit().putLong(KEY_LAST_UPDATE_CHECK, millis).apply()
    }
}

// --------------------------------------------------------------- JSON codecs

private fun WeatherSnapshot.toJson(): JSONObject = JSONObject()
    .put("tempC", tempC)
    .put("feelsLikeC", feelsLikeC)
    .put("highC", highC)
    .put("lowC", lowC)
    .put("code", code)
    .put("isDay", isDay)
    .put("windKmh", windKmh)
    .put("humidity", humidity)
    .put("fetchedAt", fetchedAt)
    .put("cityLabel", cityLabel)

private fun JSONObject.toWeather(): WeatherSnapshot? {
    if (!has("tempC")) return null
    return WeatherSnapshot(
        tempC = optDouble("tempC"),
        feelsLikeC = optDouble("feelsLikeC"),
        highC = optDouble("highC"),
        lowC = optDouble("lowC"),
        code = optInt("code"),
        isDay = optBoolean("isDay", true),
        windKmh = optDouble("windKmh"),
        humidity = optInt("humidity"),
        fetchedAt = optLong("fetchedAt"),
        cityLabel = optString("cityLabel"),
    )
}

fun WidgetConfig.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("type", type.id)
    .put("style", style.name)
    .put("title", title)
    .put("body", body)
    .put("author", author)
    .put("textStyle", textStyle)
    .put("targetDate", targetDate)
    .put("goal", goal)
    .put("count", count)
    .put("countDate", countDate)
    .put("quoteIndex", quoteIndex)
    .put("cityName", cityName)
    .put("cityCountry", cityCountry)
    .put("latitude", latitude)
    .put("longitude", longitude)
    .put("units", units.name)
    .put("fromBuiltIn", fromBuiltIn)
    .put("keepInLibrary", keepInLibrary)
    .put("createdAt", createdAt)
    .put("updatedAt", updatedAt)
    .apply { weather?.let { put("weather", it.toJson()) } }

fun JSONObject.toConfig(): WidgetConfig? {
    val widgetType = WidgetType.fromId(optString("type")) ?: return null
    val style = runCatching { ToneStyle.valueOf(optString("style")) }.getOrDefault(widgetType.defaultStyle)
    val units = runCatching { TempUnits.valueOf(optString("units")) }.getOrDefault(TempUnits.CELSIUS)
    return WidgetConfig(
        id = optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
        type = widgetType,
        style = style,
        title = optString("title"),
        body = optString("body"),
        author = optString("author"),
        textStyle = optString("textStyle"),
        targetDate = optString("targetDate"),
        goal = optInt("goal", 8).coerceIn(1, 16),
        count = optInt("count", 0).coerceAtLeast(0),
        countDate = optString("countDate"),
        quoteIndex = optInt("quoteIndex", -1),
        cityName = optString("cityName", "Kathmandu").ifBlank { "Kathmandu" },
        cityCountry = optString("cityCountry", "NP"),
        latitude = optDouble("latitude", 27.7172),
        longitude = optDouble("longitude", 85.3240),
        units = units,
        weather = optJSONObject("weather")?.toWeather(),
        fromBuiltIn = optBoolean("fromBuiltIn", true),
        keepInLibrary = optBoolean("keepInLibrary", true),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
        updatedAt = optLong("updatedAt", System.currentTimeMillis()),
    )
}
