package com.reewaaz.tonal.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tonal.core.M3Shapes
import com.reewaaz.tonal.data.WidgetCategory
import com.reewaaz.tonal.data.WidgetDefaults
import com.reewaaz.tonal.data.WidgetForm
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.widget.WidgetRenderer

private val DisplayOrder = listOf(
    WidgetType.CLOCK_DAYLIGHT,
    WidgetType.WEATHER_NOW,
    WidgetType.CLOCK_SPLIT,
    WidgetType.BATTERY_BLOOM,
    WidgetType.MONTH_GRID,
    WidgetType.HYDRATION,
    WidgetType.COUNTDOWN,
    WidgetType.DAILY_QUOTE,
    WidgetType.DAILY_NOTE,
)

private sealed interface FeedRow {
    val key: String

    data class Full(val type: WidgetType) : FeedRow {
        override val key: String get() = "full_${type.id}"
    }

    data class PairRow(val first: WidgetType, val second: WidgetType) : FeedRow {
        override val key: String get() = "pair_${first.id}_${second.id}"
    }

    data class Feature(val type: WidgetType) : FeedRow {
        override val key: String get() = "feature_${type.id}"
    }
}

private fun buildFeed(category: WidgetCategory?): List<FeedRow> {
    val ordered = DisplayOrder.filter { category == null || it.category == category }
    val rows = mutableListOf<FeedRow>()
    var i = 0
    while (i < ordered.size) {
        val type = ordered[i]
        if (type.form == WidgetForm.SQUARE) {
            val next = ordered.getOrNull(i + 1)
            if (next != null && next.form == WidgetForm.SQUARE) {
                rows.add(FeedRow.PairRow(type, next))
                i += 2
                continue
            }
            rows.add(FeedRow.Feature(type))
        } else {
            rows.add(FeedRow.Full(type))
        }
        i += 1
    }
    return rows
}

@Composable
fun ExploreScreen(
    state: TonalAppState,
    scheme: ColorScheme,
    dark: Boolean,
    contentPadding: PaddingValues,
) {
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = category?.let { name -> WidgetCategory.entries.firstOrNull { it.name == name } }
    val feed = remember(selectedCategory) { buildFeed(selectedCategory) }
    val drafts = remember {
        WidgetType.entries.associateWith { WidgetDefaults.create(it, style = it.defaultStyle, fromBuiltIn = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 6.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "brand") { BrandRow() }
        item(key = "hero") {
            HeroCard(
                scheme = scheme,
                dark = dark,
                placed = state.boundConfigs().sumOf { it.second.size },
                paletteLabel = com.reewaaz.tonal.core.paletteOption(state.paletteId).let {
                    if (state.paletteId == "wallpaper") "Wallpaper colours" else "${it.label} palette"
                },
                onOpenStudio = { state.tab = Tab.STUDIO },
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        item(key = "section") {
            SectionTitle(
                title = "Pick a widget",
                supporting = "Tap one to make it yours, or + to pin it right away.",
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        item(key = "chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectionChip(label = "All", selected = selectedCategory == null, onClick = { category = null })
                WidgetCategory.entries.forEach { item ->
                    SelectionChip(
                        label = item.label,
                        selected = selectedCategory == item,
                        onClick = { category = item.name },
                    )
                }
            }
        }
        items(feed, key = { it.key }) { row ->
            when (row) {
                is FeedRow.Full -> FullWidgetCard(
                    type = row.type,
                    draft = drafts.getValue(row.type),
                    scheme = scheme,
                    onOpen = { state.openBuiltInStudio(row.type) },
                    onAdd = { state.quickAdd(row.type) },
                )
                is FeedRow.PairRow -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SmallWidgetCard(
                        type = row.first,
                        draft = drafts.getValue(row.first),
                        scheme = scheme,
                        onOpen = { state.openBuiltInStudio(row.first) },
                        onAdd = { state.quickAdd(row.first) },
                        modifier = Modifier.weight(1f),
                    )
                    SmallWidgetCard(
                        type = row.second,
                        draft = drafts.getValue(row.second),
                        scheme = scheme,
                        onOpen = { state.openBuiltInStudio(row.second) },
                        onAdd = { state.quickAdd(row.second) },
                        modifier = Modifier.weight(1f),
                    )
                }
                is FeedRow.Feature -> FeatureWidgetCard(
                    type = row.type,
                    draft = drafts.getValue(row.type),
                    scheme = scheme,
                    onOpen = { state.openBuiltInStudio(row.type) },
                    onAdd = { state.quickAdd(row.type) },
                )
            }
        }
        item(key = "footer") {
            Text(
                text = "Every pixel is drawn on your phone. Nine designs, live Material You colour, no account and no tracking.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp, start = 4.dp, end = 4.dp),
            )
        }
    }
}

@Composable
private fun BrandRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark(42.dp)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("Tonal", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text(
                androidx.compose.ui.res.stringResource(com.reewaaz.tonal.R.string.app_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HeroCard(
    scheme: ColorScheme,
    dark: Boolean,
    placed: Int,
    paletteLabel: String,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(196.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(scheme.primaryContainer),
    ) {
        // Expressive M3 shapes on the right.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val big = w * 0.48f
            val outer = M3Shapes.composePath(M3Shapes.Cookie12Sided, Size(big, big))
            translate(w - big * 0.72f, -big * 0.16f) { drawPath(outer, scheme.tertiaryContainer) }
            val inner = w * 0.31f
            val cookie = M3Shapes.composePath(M3Shapes.Cookie9Sided, Size(inner, inner))
            translate(w - inner * 0.72f, h * 0.34f) { drawPath(cookie, scheme.primary) }
            val sunny = w * 0.14f
            val sunnyPath = M3Shapes.composePath(M3Shapes.Sunny, Size(sunny, sunny))
            translate(w - sunny * 1.3f, h * 0.12f) { drawPath(sunnyPath, scheme.secondaryContainer) }
        }
        // Four-point sparkle inside the primary cookie so the shapes read as playful widgets.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val sunny = w * 0.14f
            val cx = w - sunny * 0.6f
            val cy = h * 0.57f
            val sw = w * 0.015f
            drawLine(scheme.onPrimary, androidx.compose.ui.geometry.Offset(cx - w * 0.04f, cy), androidx.compose.ui.geometry.Offset(cx + w * 0.04f, cy), strokeWidth = sw * 2f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(scheme.onPrimary, androidx.compose.ui.geometry.Offset(cx, cy - w * 0.04f), androidx.compose.ui.geometry.Offset(cx, cy + w * 0.04f), strokeWidth = sw * 2f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(scheme.onPrimary, androidx.compose.ui.geometry.Offset(cx - w * 0.026f, cy - w * 0.026f), androidx.compose.ui.geometry.Offset(cx + w * 0.026f, cy + w * 0.026f), strokeWidth = sw * 1.4f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(scheme.onPrimary, androidx.compose.ui.geometry.Offset(cx + w * 0.026f, cy - w * 0.026f), androidx.compose.ui.geometry.Offset(cx - w * 0.026f, cy + w * 0.026f), strokeWidth = sw * 1.4f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
        ) {
            Pill(
                text = "MATERIAL 3 EXPRESSIVE",
                container = scheme.primary,
                content = scheme.onPrimary,
            )
            Spacer(Modifier.height(9.dp))
            Text(
                text = "Make it yours.",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 29.sp, lineHeight = 33.sp),
                color = scheme.onPrimaryContainer,
                maxLines = 1,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "Material 3 tiles that follow your wallpaper.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onPrimaryContainer.copy(alpha = 0.82f),
                maxLines = 2,
                modifier = Modifier.width(196.dp),
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onOpenStudio,
                    shape = CircleShape,
                    color = scheme.primary,
                    contentColor = scheme.onPrimary,
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Start in Studio", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (placed > 0) "$placed on your home screen" else paletteLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onPrimaryContainer.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FullWidgetCard(
    type: WidgetType,
    draft: com.reewaaz.tonal.data.WidgetConfig,
    scheme: ColorScheme,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
) {
    val data = remember(draft, scheme) { WidgetRenderer.previewData(draft) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(bottom = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(scheme.surfaceContainerLow)
                .padding(10.dp),
        ) {
            WidgetPreview(config = draft, scheme = scheme, data = data, modifier = Modifier.fillMaxWidth())
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 2.dp, top = 10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(type.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp))
                Text(
                    type.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Pill(type.category.label, scheme.surfaceContainerHigh, scheme.onSurfaceVariant, bold = false)
                    Pill("${type.form.label} widget", scheme.surfaceContainerHigh, scheme.onSurfaceVariant, bold = false)
                }
            }
            Spacer(Modifier.width(8.dp))
            AddButton(type.title, onAdd)
        }
    }
}

@Composable
private fun SmallWidgetCard(
    type: WidgetType,
    draft: com.reewaaz.tonal.data.WidgetConfig,
    scheme: ColorScheme,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val data = remember(draft, scheme) { WidgetRenderer.previewData(draft) }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(30.dp))
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(bottom = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(scheme.surfaceContainerLow)
                .padding(9.dp),
        ) {
            WidgetPreview(config = draft, scheme = scheme, data = data, modifier = Modifier.fillMaxWidth())
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 5.dp, end = 0.dp, top = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    type.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                    maxLines = 2,
                )
                Text(
                    type.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            AddButton(type.title, onAdd, size = 36.dp)
        }
    }
}

/** A full-width row for a single square widget: big preview on the left, copy and action on the right. */
@Composable
private fun FeatureWidgetCard(
    type: WidgetType,
    draft: com.reewaaz.tonal.data.WidgetConfig,
    scheme: ColorScheme,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
) {
    val data = remember(draft, scheme) { WidgetRenderer.previewData(draft) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(scheme.surfaceContainerLow)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WidgetPreview(
            config = draft,
            scheme = scheme,
            data = data,
            modifier = Modifier.width(150.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Pill(type.category.label, scheme.surfaceContainerHigh, scheme.onSurfaceVariant, bold = false)
            Text(
                type.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                type.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                onClick = onAdd,
                shape = CircleShape,
                color = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add to home", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AddButton(title: String, onAdd: () -> Unit, size: androidx.compose.ui.unit.Dp = 40.dp) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onAdd,
        shape = CircleShape,
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        modifier = Modifier.size(size),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = "Add $title to home screen",
                modifier = Modifier.size(if (size >= 40.dp) 22.dp else 19.dp),
            )
        }
    }
}
