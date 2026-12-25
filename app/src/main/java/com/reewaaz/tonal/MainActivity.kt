package com.reewaaz.tonal

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.reewaaz.tonal.ui.TonalAppRoot
import com.reewaaz.tonal.ui.TonalAppState
import com.reewaaz.tonal.widget.WeatherRefreshWorker
import com.reewaaz.tonal.widget.WidgetUpdateManager

class MainActivity : ComponentActivity() {
    private lateinit var appState: TonalAppState
    private var pendingEditWidgetId by mutableStateOf<Int?>(null)
    private val handler = Handler(Looper.getMainLooper())
    private val delayedRefresh = Runnable {
        appState.reload()
        WidgetUpdateManager.updateAllAsync(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        appState = TonalAppState(applicationContext)
        handleEditIntent(intent)
        setContent {
            TonalAppRoot(
                state = appState,
                pendingEditWidgetId = pendingEditWidgetId,
                onEditConsumed = { pendingEditWidgetId = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleEditIntent(intent)
    }

    private fun handleEditIntent(intent: Intent?) {
        if (intent?.action != ACTION_EDIT_WIDGET) return
        // tonal://edit/<appWidgetId>/<slot>
        val fromUri = intent.data?.pathSegments?.firstOrNull()?.toIntOrNull()
        val fromExtra = intent.getIntExtra(EXTRA_APPWIDGET_ID, -1).takeIf { it > 0 }
        val id = fromUri ?: fromExtra
        if (id != null && id > 0) pendingEditWidgetId = id
    }

    override fun onResume() {
        super.onResume()
        appState.reload()
        WidgetUpdateManager.updateAllAsync(this)
        WeatherRefreshWorker.enqueueIfNeeded(this)
        // The launcher's pin callback can arrive just after we resume; refresh again shortly after.
        handler.removeCallbacks(delayedRefresh)
        handler.postDelayed(delayedRefresh, 450)
        handler.postDelayed(delayedRefresh, 1500)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(delayedRefresh)
    }

    companion object {
        const val ACTION_EDIT_WIDGET = "com.reewaaz.tonal.action.EDIT_WIDGET"
        const val EXTRA_APPWIDGET_ID = "tonal.appWidgetId"
    }
}
