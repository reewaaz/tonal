package com.reewaaz.tonal.widget

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.reewaaz.tonal.data.WeatherRepository
import com.reewaaz.tonal.data.WidgetStore
import com.reewaaz.tonal.data.WidgetType
import java.util.concurrent.TimeUnit

/** Keeps the cheap local refreshes (battery, calendar day, hydration rollover) ticking. */
object PeriodicScheduler {
    private const val WORK_REFRESH = "tonal_periodic_refresh"
    private const val WORK_WEATHER = "tonal_periodic_weather"

    fun ensureScheduled(context: Context) {
        val app = context.applicationContext
        runCatching {
            val manager = WorkManager.getInstance(app)
            manager.enqueueUniquePeriodicWork(
                WORK_REFRESH,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES).build(),
            )
            val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            manager.enqueueUniquePeriodicWork(
                WORK_WEATHER,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WeatherRefreshWorker>(45, TimeUnit.MINUTES)
                    .setConstraints(network)
                    .build(),
            )
        }.onFailure { Log.w("TonalWork", "Could not schedule periodic work", it) }
    }
}

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : Worker(appContext, params) {
    override fun doWork(): Result {
        return runCatching {
            WidgetUpdateManager.updateAll(applicationContext)
            Result.success()
        }.getOrElse {
            Log.w("TonalWork", "Refresh failed", it)
            Result.retry()
        }
    }
}

class WeatherRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val force = inputData.getBoolean(KEY_FORCE, false)
        val now = System.currentTimeMillis()
        val configs = WidgetStore.configs(applicationContext)
            .filter { it.type == WidgetType.WEATHER_NOW && WidgetStore.appWidgetIdsForConfig(applicationContext, it.id).isNotEmpty() }

        for (config in configs) {
            val current = config.weather
            val fresh = current != null && now - current.fetchedAt < STALE_MS
            if (!force && fresh) continue
            runCatching {
                WeatherRepository.fetchWeather(config.latitude, config.longitude, config.cityName)
            }.onSuccess { snapshot ->
                WidgetStore.updateConfig(applicationContext, config.id) { latest ->
                    // Preserve the latest city choice even if it changed while the request was in flight.
                    if (latest.latitude == config.latitude && latest.longitude == config.longitude) {
                        latest.copy(weather = snapshot)
                    } else {
                        latest
                    }
                }
            }.onFailure {
                Log.w("TonalWeather", "Weather refresh failed for ${config.cityName}: ${it.message}")
            }
        }

        // Push the fresh snapshots to any placed weather widget. Other widgets are untouched.
        WidgetUpdateManager.runAsync(applicationContext) { app ->
            WidgetStore.configs(app)
                .filter { it.type == WidgetType.WEATHER_NOW }
                .forEach { WidgetUpdateManager.updateWidgetsForConfig(app, it.id) }
        }
        return Result.success()
    }

    companion object {
        private const val KEY_FORCE = "force"
        private const val UNIQUE_NOW = "tonal_weather_now"
        const val STALE_MS = 30 * 60 * 1000L

        private fun networkConstraints(): Constraints =
            Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** User tapped the weather widget: refresh as soon as the network allows. */
        fun enqueueNow(context: Context) {
            runCatching {
                val request = OneTimeWorkRequestBuilder<WeatherRefreshWorker>()
                    .setInputData(workDataOf(KEY_FORCE to true))
                    .setConstraints(networkConstraints())
                    .build()
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork(UNIQUE_NOW, ExistingWorkPolicy.REPLACE, request)
            }.onFailure { Log.w("TonalWeather", "Could not enqueue weather refresh", it) }
        }

        /** Called when a weather widget is added or the app opens; no-op when the cache is fresh. */
        fun enqueueIfNeeded(context: Context) {
            val app = context.applicationContext
            runCatching {
                val now = System.currentTimeMillis()
                val stale = WidgetStore.configs(app).any { cfg ->
                    cfg.type == WidgetType.WEATHER_NOW &&
                        WidgetStore.appWidgetIdsForConfig(app, cfg.id).isNotEmpty() &&
                        (cfg.weather == null || now - cfg.weather.fetchedAt > STALE_MS)
                }
                if (!stale) return
                val request = OneTimeWorkRequestBuilder<WeatherRefreshWorker>()
                    .setConstraints(networkConstraints())
                    .build()
                WorkManager.getInstance(app).enqueueUniqueWork(UNIQUE_NOW, ExistingWorkPolicy.KEEP, request)
            }.onFailure { Log.w("TonalWeather", "Could not check weather freshness", it) }
        }
    }
}
