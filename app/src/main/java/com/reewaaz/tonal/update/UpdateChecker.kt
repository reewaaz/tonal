package com.reewaaz.tonal.update

import android.content.Context
import com.reewaaz.tonal.BuildConfig
import com.reewaaz.tonal.data.WidgetStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val notes: String,
    val apkUrl: String?,
    val releaseUrl: String,
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(val info: UpdateInfo) : UpdateCheckResult
    data class Failed(val message: String) : UpdateCheckResult
}

/** Checks GitHub Releases for a newer Tonal build. No account or token required. */
object UpdateChecker {
    const val REPO = "reewaaz/tonal"
    const val RELEASES_URL = "https://github.com/$REPO/releases/latest"
    private const val API_URL = "https://api.github.com/repos/$REPO/releases/latest"
    private const val CHECK_INTERVAL_MS = 10 * 60 * 1000L

    fun installedVersion(): String = BuildConfig.VERSION_NAME.substringBefore("-")

    suspend fun check(context: Context, silent: Boolean): UpdateCheckResult = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val current = installedVersion()
        WidgetStore.setLastUpdateCheck(app, System.currentTimeMillis())
        try {
            val body = httpGet(API_URL)
            val json = JSONObject(body)
            val tag = json.optString("tag_name").trim()
            val version = tag.removePrefix("v").removePrefix("V")
            if (version.isBlank()) return@withContext UpdateCheckResult.Failed("No release found yet.")
            val notes = json.optString("body").trim()
            val releaseUrl = json.optString("html_url").ifBlank { RELEASES_URL }
            var apkUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url").takeIf { it.isNotBlank() }
                        break
                    }
                }
            }
            if (!isNewer(version, current)) {
                return@withContext UpdateCheckResult.UpToDate
            }
            if (silent && WidgetStore.dismissedUpdate(app) == version) {
                return@withContext UpdateCheckResult.UpToDate
            }
            UpdateCheckResult.Available(UpdateInfo(version, notes, apkUrl, releaseUrl))
        } catch (e: Exception) {
            UpdateCheckResult.Failed(e.message ?: "Could not reach GitHub.")
        }
    }

    fun shouldAutoCheck(context: Context): Boolean =
        System.currentTimeMillis() - WidgetStore.lastUpdateCheck(context) > CHECK_INTERVAL_MS

    /** Compares dotted numeric versions ("1.2.0" > "1.1.9"). Non-numeric suffixes are ignored. */
    fun isNewer(candidate: String, current: String): Boolean {
        fun parts(v: String): List<Int> = v.trim().removePrefix("v").substringBefore("-")
            .split(".").map { it.toIntOrNull() ?: 0 }
        val a = parts(candidate)
        val b = parts(current)
        val length = maxOf(a.size, b.size)
        for (i in 0 until length) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av > bv
        }
        return false
    }

    private fun httpGet(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Tonal-Android/${installedVersion()}")
        }
        try {
            val code = connection.responseCode
            if (code == 404) throw IllegalStateException("No GitHub release has been published yet.")
            if (code !in 200..299) throw IllegalStateException("GitHub responded with HTTP $code.")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
