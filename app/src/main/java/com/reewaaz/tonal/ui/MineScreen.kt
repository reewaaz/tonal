package com.reewaaz.tonal.ui

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tonal.BuildConfig
import com.reewaaz.tonal.core.M3Shapes
import com.reewaaz.tonal.core.PaletteOptions
import com.reewaaz.tonal.core.paletteOption
import com.reewaaz.tonal.core.tonalColorScheme
import com.reewaaz.tonal.data.WidgetConfig
import com.reewaaz.tonal.data.WidgetForm
import com.reewaaz.tonal.update.UpdateChecker
import com.reewaaz.tonal.widget.WidgetRenderer

@Composable
fun MineScreen(
    state: TonalAppState,
    scheme: ColorScheme,
    dark: Boolean,
    contentPadding: PaddingValues,
) {
    val placed = state.boundConfigs()
    val library = state.libraryConfigs()
    var deleteTarget by remember { mutableStateOf<WidgetConfig?>(null) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(32.dp)
                    Spacer(Modifier.width(9.dp))
                    Text(
                        "YOUR SPACE",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp, fontWeight = FontWeight.ExtraBold),
                        color = scheme.primary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("Mine", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "What's on your home screen, what you've saved, and the palette that ties it together.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        item(key = "placed-title") {
            SectionTitle(
                title = "On your home screen",
                supporting = if (placed.isEmpty()) null else "${placed.sumOf { it.second.size }} placed · tap one to edit",
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        if (placed.isEmpty()) {
            item(key = "placed-empty") {
                EmptyPlacedCard(scheme) { state.tab = Tab.EXPLORE }
            }
        } else {
            placed.forEach { (config, ids) ->
                item(key = "placed_${config.id}") {
                    PlacedWidgetCard(config, ids.size, scheme, onEdit = { state.openConfigEditor(config.id) })
                }
            }
        }

        item(key = "library-title") {
            SectionTitle(
                title = "My widgets",
                supporting = if (library.isEmpty()) "Saved designs live here until you add them to your home screen." else "${library.size} saved · ready to add or tweak",
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        if (library.isEmpty()) {
            item(key = "library-empty") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = scheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text(
                            "Nothing saved yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            "Make a note, quote, countdown, habit or weather card in Studio — or restyle a built-in — and it will wait for you here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = { state.tab = Tab.STUDIO },
                            shape = CircleShape,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Studio")
                        }
                    }
                }
            }
        } else {
            library.forEach { config ->
                item(key = "lib_${config.id}") {
                    LibraryWidgetCard(
                        config = config,
                        scheme = scheme,
                        onEdit = { state.openConfigEditor(config.id) },
                        onAdd = { state.addLibraryConfigToHome(config) },
                        onDelete = { deleteTarget = config },
                    )
                }
            }
        }

        item(key = "appearance-title") {
            SectionTitle(
                title = "Appearance",
                supporting = "One look for the app and every widget. Placed widgets update instantly.",
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        item(key = "appearance") {
            AppearanceCard(state, scheme, dark)
        }

        item(key = "about-title") {
            SectionTitle(title = "About & updates", modifier = Modifier.padding(top = 12.dp))
        }
        item(key = "about") {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = scheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(46.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Tonal", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                            Text(
                                "Version ${BuildConfig.VERSION_NAME} · open-source Material 3 widget studio",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = { state.checkForUpdates(scope, silent = false) },
                            enabled = !state.checkingUpdate,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.checkingUpdate) "Checking…" else "Check for updates", maxLines = 1)
                        }
                        TextButton(
                            onClick = { uriHandler.openUri(UpdateChecker.RELEASES_URL) },
                            shape = CircleShape,
                        ) {
                            Text("GitHub")
                        }
                    }
                    Text(
                        "Updates ship as GitHub releases. When a new version is out, tap Download and install it over this app — your widgets, text and settings stay put.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    ThinDivider()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Quick tips",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        "Tap a Sip Counter to add a glass, tap a Daily Quote to shuffle it, tap the edit chip to rewrite a note or change the weather city. To resize or remove a widget, long-press it on your home screen. Widgets refresh in the background about every 15 minutes, and weather about every 45 minutes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Remove from My widgets?") },
            text = { Text("“${target.displayName}” will be deleted from your saved widgets. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    state.deleteLibraryConfig(target.id)
                    deleteTarget = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Keep") }
            },
            shape = RoundedCornerShape(32.dp),
        )
    }
}

@Composable
private fun MiniPreview(
    config: WidgetConfig,
    scheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
    val data = remember(config, scheme) { WidgetRenderer.previewData(config) }
    Box(
        modifier = modifier
            .width(122.dp)
            .height(108.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(scheme.surfaceContainerLow),
        contentAlignment = Alignment.Center,
    ) {
        WidgetPreview(
            config = config,
            scheme = scheme,
            data = data,
            scale = 2.0f,
            modifier = Modifier
                .padding(8.dp)
                .then(if (config.type.form == WidgetForm.SQUARE) Modifier.width(88.dp) else Modifier.fillMaxWidth()),
        )
    }
}

@Composable
private fun EmptyPlacedCard(scheme: ColorScheme, onExplore: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(scheme.secondaryContainer),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val s = size.minDimension
            val clover = M3Shapes.composePath(M3Shapes.Clover4Leaf, Size(s * 0.52f, s * 0.52f))
            translate(size.width - s * 0.4f, -s * 0.1f) { drawPath(clover, scheme.primaryContainer.copy(alpha = 0.6f)) }
            val cookie = M3Shapes.composePath(M3Shapes.Cookie9Sided, Size(s * 0.34f, s * 0.34f))
            translate(-s * 0.08f, size.height - s * 0.3f) { drawPath(cookie, scheme.tertiaryContainer.copy(alpha = 0.7f)) }
        }
        Column(Modifier.padding(20.dp)) {
            Text(
                "Nothing pinned yet",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = scheme.onSecondaryContainer,
            )
            Text(
                "Pick a widget in Explore and tap +. Your launcher will ask where to place it.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSecondaryContainer.copy(alpha = 0.82f),
                modifier = Modifier.width(212.dp).padding(top = 4.dp),
            )
            Spacer(Modifier.height(14.dp))
            Surface(
                onClick = onExplore,
                shape = CircleShape,
                color = scheme.primary,
                contentColor = scheme.onPrimary,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Explore widgets", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PlacedWidgetCard(
    config: WidgetConfig,
    count: Int,
    scheme: ColorScheme,
    onEdit: () -> Unit,
) {
    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(30.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MiniPreview(config, scheme)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    config.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${config.type.title} · ${config.style.label} tone",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Pill("On home${if (count > 1) " ×$count" else ""}", scheme.primaryContainer, scheme.onPrimaryContainer)
                    Surface(
                        onClick = onEdit,
                        shape = CircleShape,
                        color = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurface,
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryWidgetCard(
    config: WidgetConfig,
    scheme: ColorScheme,
    onEdit: () -> Unit,
    onAdd: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(30.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MiniPreview(config, scheme)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    config.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${config.type.title} · ${config.style.label} tone",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Surface(
                        onClick = onAdd,
                        shape = CircleShape,
                        color = scheme.primary,
                        contentColor = scheme.onPrimary,
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Add to home", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Edit ${config.displayName}",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete ${config.displayName}",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceCard(state: TonalAppState, scheme: ColorScheme, dark: Boolean) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("Theme", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (id, label) ->
                    SelectionChip(
                        label = label,
                        selected = state.themeMode == id,
                        onClick = { state.changeThemeMode(id) },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Text("Palette", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(
                "Wallpaper follows your Material You colours on Android 12+. Fixed palettes work everywhere.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaletteOptions.forEach { option ->
                    val optionScheme = remember(option.id, dark) { tonalColorScheme(context, option.id, dark) }
                    PaletteSwatch(
                        label = option.label,
                        id = option.id,
                        optionScheme = optionScheme,
                        selected = state.paletteId == option.id,
                        onSelect = { state.changePalette(option.id) },
                    )
                }
            }
            val current = paletteOption(state.paletteId)
            val blurb = when {
                current.id == "wallpaper" && Build.VERSION.SDK_INT < Build.VERSION_CODES.S ->
                    "Wallpaper colours need Android 12+. This device is using the Jade palette instead."
                current.id == "wallpaper" -> "Using live wallpaper colours from Material You."
                else -> "${current.label}: ${current.blurb}."
            }
            Text(
                blurb,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun PaletteSwatch(
    label: String,
    id: String,
    optionScheme: ColorScheme,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(64.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(optionScheme.primaryContainer)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) optionScheme.primary else optionScheme.outlineVariant,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val s = size.minDimension
                if (id == "wallpaper") {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(optionScheme.primary, optionScheme.tertiary, optionScheme.secondary, optionScheme.primary),
                        ),
                        radius = s * 0.32f,
                    )
                    drawCircle(optionScheme.surface, radius = s * 0.13f)
                } else {
                    val clover = M3Shapes.composePath(M3Shapes.Clover4Leaf, Size(s * 0.54f, s * 0.54f))
                    translate(s * 0.23f, s * 0.23f) { drawPath(clover, optionScheme.primary) }
                    drawCircle(optionScheme.tertiaryContainer, radius = s * 0.09f, center = Offset(s * 0.68f, s * 0.62f))
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(1.dp)
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(optionScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = optionScheme.onPrimary,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) optionScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
