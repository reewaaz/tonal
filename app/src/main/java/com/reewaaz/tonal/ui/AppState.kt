package com.reewaaz.tonal.ui

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.reewaaz.tonal.data.StudioTemplate
import com.reewaaz.tonal.data.WidgetConfig
import com.reewaaz.tonal.data.WidgetDefaults
import com.reewaaz.tonal.data.WidgetStore
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.update.UpdateCheckResult
import com.reewaaz.tonal.update.UpdateChecker
import com.reewaaz.tonal.update.UpdateInfo
import com.reewaaz.tonal.widget.PinRequestResult
import com.reewaaz.tonal.widget.WeatherRefreshWorker
import com.reewaaz.tonal.widget.WidgetUpdateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class Tab(val label: String) {
    EXPLORE("Explore"),
    STUDIO("Studio"),
    MINE("Mine"),
}

sealed interface Route {
    data object Home : Route
    data class Editor(
        val draft: WidgetConfig,
        /** Non-null when the draft already exists in the local store. */
        val existingId: String?,
        val placed: Boolean,
        /** True for Studio creations (not built-in widgets). */
        val custom: Boolean,
        val template: StudioTemplate? = null,
    ) : Route
}

@Stable
class TonalAppState(val context: Context) {
    var themeMode by mutableStateOf(WidgetStore.themeMode(context))
        private set
    var paletteId by mutableStateOf(WidgetStore.paletteId(context))
        private set
    var configs by mutableStateOf(WidgetStore.configs(context))
        private set
    var bindings by mutableStateOf(WidgetStore.bindings(context))
        private set

    var tab by mutableStateOf(Tab.EXPLORE)
    var route by mutableStateOf<Route>(Route.Home)

    var pinHelpType by mutableStateOf<WidgetType?>(null)
    var updateInfo by mutableStateOf<UpdateInfo?>(null)
    var checkingUpdate by mutableStateOf(false)

    /** One-shot snackbar text consumed by the active Scaffold. */
    var message by mutableStateOf<String?>(null)

    fun say(text: String) {
        message = text
    }

    fun reload() {
        themeMode = WidgetStore.themeMode(context)
        paletteId = WidgetStore.paletteId(context)
        configs = WidgetStore.configs(context)
        bindings = WidgetStore.bindings(context)
    }

    fun effectiveDark(systemDark: Boolean): Boolean = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }

    fun boundConfigs(): List<Pair<WidgetConfig, List<Int>>> =
        bindings.entries.groupBy({ it.value }, { it.key }).mapNotNull { (configId, ids) ->
            WidgetStore.config(context, configId)?.let { it to ids.sorted() }
        }

    fun libraryConfigs(): List<WidgetConfig> {
        val bound = bindings.values.toSet()
        return configs.filter { it.id !in bound }.sortedByDescending { it.updatedAt }
    }

    fun placedCountForType(type: WidgetType): Int =
        bindings.values.count { id -> configs.firstOrNull { it.id == id }?.type == type }

    // ------------------------------------------------------------- appearance

    fun changeThemeMode(mode: String) {
        WidgetStore.setThemeMode(context, mode)
        reload()
        WidgetUpdateManager.updateAllAsync(context)
    }

    fun changePalette(id: String) {
        WidgetStore.setPaletteId(context, id)
        reload()
        WidgetUpdateManager.updateAllAsync(context)
    }

    // ------------------------------------------------------------- navigation

    fun openBuiltInStudio(type: WidgetType) {
        val draft = WidgetDefaults.create(type, style = type.defaultStyle, fromBuiltIn = true)
        route = Route.Editor(draft = draft, existingId = null, placed = false, custom = false)
    }

    fun openTemplate(template: StudioTemplate) {
        val draft = WidgetDefaults.create(template.type, style = template.type.defaultStyle, fromBuiltIn = false)
        route = Route.Editor(draft = draft, existingId = null, placed = false, custom = true, template = template)
    }

    fun openConfigEditor(configId: String) {
        val config = WidgetStore.config(context, configId) ?: return
        val placed = WidgetUpdateManager.isPlaced(context, configId)
        route = Route.Editor(
            draft = config,
            existingId = config.id,
            placed = placed,
            custom = !config.fromBuiltIn,
        )
    }

    fun openWidgetEditor(appWidgetId: Int) {
        val config = WidgetStore.configForWidget(context, appWidgetId) ?: return
        tab = Tab.MINE
        route = Route.Editor(draft = config, existingId = config.id, placed = true, custom = !config.fromBuiltIn)
    }

    fun closeEditor(tab: Tab? = null) {
        route = Route.Home
        if (tab != null) this.tab = tab
        reload()
    }

    // ----------------------------------------------------------------- actions

    /** Quick-add from a catalog card: saves a fresh built-in config and asks the launcher to pin it. */
    fun quickAdd(type: WidgetType) {
        val config = WidgetDefaults.create(type, style = type.defaultStyle, fromBuiltIn = true)
            .copy(keepInLibrary = true)
        val saved = WidgetStore.saveConfig(context, config)
        reload()
        requestPin(saved)
    }

    /**

     * Saves [config] and asks the launcher to pin it. Returns true when a launcher prompt was shown.
     */
    fun saveAndPin(config: WidgetConfig): Boolean {
        val saved = WidgetStore.saveConfig(context, config.copy(keepInLibrary = true))
        reload()
        return requestPin(saved)
    }

    private fun requestPin(config: WidgetConfig): Boolean {
        return when (WidgetUpdateManager.requestPin(context, config)) {
            PinRequestResult.Requested -> true
            PinRequestResult.Unsupported -> {
                pinHelpType = config.type
                false
            }
        }
    }

    /** Saves without pinning. */
    fun saveToLibrary(config: WidgetConfig) {
        WidgetStore.saveConfig(context, config.copy(keepInLibrary = true))
        reload()
    }

    /** Saves an edit to a placed widget and refreshes it on the home screen. */
    fun savePlaced(config: WidgetConfig) {
        val saved = WidgetStore.saveConfig(context, config.copy(keepInLibrary = true))
        reload()
        WidgetUpdateManager.runAsync(context) { app ->
            WidgetUpdateManager.updateWidgetsForConfig(app, saved.id)
            if (saved.type == WidgetType.WEATHER_NOW) WeatherRefreshWorker.enqueueIfNeeded(app)
        }
    }

    fun addLibraryConfigToHome(config: WidgetConfig) {
        requestPin(config)
    }

    fun deleteLibraryConfig(configId: String) {
        if (WidgetStore.deleteConfig(context, configId)) {
            reload()
            say("Widget removed from My widgets.")
        }
    }

    fun duplicateLibraryConfig(configId: String) {
        if (WidgetStore.duplicateConfig(context, configId) != null) {
            reload()
            say("Made a copy.")
        }
    }

    // ----------------------------------------------------------------- updates

    fun checkForUpdates(scope: CoroutineScope, silent: Boolean) {
        if (checkingUpdate) return
        checkingUpdate = true
        scope.launch {
            when (val result = UpdateChecker.check(context, silent)) {
                is UpdateCheckResult.Available -> updateInfo = result.info
                is UpdateCheckResult.UpToDate -> if (!silent) say("You're on the latest Tonal (${UpdateChecker.installedVersion()}).")
                is UpdateCheckResult.Failed -> if (!silent) say("Update check failed: ${result.message}")
            }
            checkingUpdate = false
        }
    }

    fun dismissUpdate(info: UpdateInfo) {
        WidgetStore.setDismissedUpdate(context, info.version)
        updateInfo = null
    }
}
