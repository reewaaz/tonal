package com.reewaaz.tonal.ui

import android.app.Activity
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.reewaaz.tonal.core.TonalTheme
import com.reewaaz.tonal.core.tonalColorScheme
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.update.UpdateChecker
import com.reewaaz.tonal.update.UpdateInfo

@Composable
fun TonalAppRoot(
    state: TonalAppState,
    pendingEditWidgetId: Int?,
    onEditConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val dark = state.effectiveDark(systemDark)
    val scheme = remember(state.paletteId, dark) { tonalColorScheme(context, state.paletteId, dark) }

    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    TonalTheme(colorScheme = scheme) {
        val scope = rememberCoroutineScope()
        val snackbar = remember { SnackbarHostState() }
        val uriHandler = LocalUriHandler.current

        LaunchedEffect(state.message) {
            val text = state.message
            if (text != null) {
                snackbar.showSnackbar(text)
                state.message = null
            }
        }

        // Opening a widget's edit chip in the app (from a home-screen tap).
        LaunchedEffect(pendingEditWidgetId) {
            val widgetId = pendingEditWidgetId
            if (widgetId != null) {
                state.openWidgetEditor(widgetId)
                onEditConsumed()
            }
        }

        // Silent update check on launch, at most every ten minutes.
        LaunchedEffect(Unit) {
            if (UpdateChecker.shouldAutoCheck(context)) {
                state.checkForUpdates(scope, silent = true)
            }
        }

        when (val route = state.route) {
            is Route.Home -> HomeScaffold(state, scheme, dark, snackbar)
            is Route.Editor -> EditorScreen(state = state, route = route, scheme = scheme)
        }

        state.pinHelpType?.let { type ->
            PinHelpDialog(
                type = type,
                scheme = scheme,
                onDismiss = {
                    state.pinHelpType = null
                },
            )
        }

        state.updateInfo?.let { info ->
            UpdateDialog(
                info = info,
                scheme = scheme,
                onDownload = {
                    uriHandler.openUri(info.apkUrl ?: info.releaseUrl)
                    state.updateInfo = null
                },
                onLater = { state.dismissUpdate(info) },
            )
        }
    }
}

@Composable
private fun HomeScaffold(
    state: TonalAppState,
    scheme: androidx.compose.material3.ColorScheme,
    dark: Boolean,
    snackbar: SnackbarHostState,
) {
    Scaffold(
        containerColor = scheme.surface,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(
                containerColor = scheme.surfaceContainer,
                tonalElevation = 0.dp,
            ) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = state.tab == tab,
                        onClick = { state.tab = tab },
                        icon = { Icon(tabIcon(tab), contentDescription = null) },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = scheme.onSecondaryContainer,
                            selectedTextColor = scheme.onSurface,
                            indicatorColor = scheme.secondaryContainer,
                            unselectedIconColor = scheme.onSurfaceVariant,
                            unselectedTextColor = scheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Crossfade(targetState = state.tab, animationSpec = tween(180), label = "tab") { tab ->
            when (tab) {
                Tab.EXPLORE -> ExploreScreen(state, scheme, dark, padding)
                Tab.STUDIO -> StudioScreen(state, scheme, padding)
                Tab.MINE -> MineScreen(state, scheme, dark, padding)
            }
        }
    }
}

private fun tabIcon(tab: Tab): ImageVector = when (tab) {
    Tab.EXPLORE -> Icons.Rounded.Home
    Tab.STUDIO -> Icons.Rounded.Add
    Tab.MINE -> Icons.Rounded.Star
}

@Composable
private fun PinHelpDialog(
    type: WidgetType,
    scheme: androidx.compose.material3.ColorScheme,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { BrandMark(40.dp) },
        title = { Text("Add ${type.title} from your home screen", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                Text(
                    "Your launcher doesn't offer in-app pinning, but your widget is saved in My widgets.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                Text("1. Long-press an empty spot on your home screen.", style = MaterialTheme.typography.bodyMedium)
                Text("2. Tap Widgets, then Tonal.", style = MaterialTheme.typography.bodyMedium)
                Text("3. Pick “${type.title}” and drag it where you like.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Launcher-added widgets start with the default look. You can restyle them afterwards from My.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = CircleShape) { Text("Got it") }
        },
        shape = RoundedCornerShape(32.dp),
        containerColor = scheme.surfaceContainerHigh,
    )
}

@Composable
private fun UpdateDialog(
    info: UpdateInfo,
    scheme: androidx.compose.material3.ColorScheme,
    onDownload: () -> Unit,
    onLater: () -> Unit,
) {
    val notes = info.notes.takeIf { it.isNotBlank() } ?: "A fresh Tonal update is ready with fixes and polish."
    AlertDialog(
        onDismissRequest = onLater,
        icon = { BrandMark(40.dp) },
        title = { Text("Tonal ${info.version} is ready", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                Text(
                    "You're on ${UpdateChecker.installedVersion()}. Install this update over Tonal — your widgets, text and settings stay put.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp).verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        notes.take(1400),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (info.apkUrl != null) "Downloads the signed APK from GitHub Releases." else "Opens the GitHub release page.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = onDownload, shape = CircleShape) {
                Text(if (info.apkUrl != null) "Download APK" else "Open release")
            }
        },
        dismissButton = {
            TextButton(onClick = onLater) { Text("Later") }
        },
        shape = RoundedCornerShape(32.dp),
        containerColor = scheme.surfaceContainerHigh,
    )
}
