package com.reewaaz.tonal.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tonal.core.M3Shapes
import com.reewaaz.tonal.core.WidgetPalette
import com.reewaaz.tonal.core.widgetPalette
import com.reewaaz.tonal.data.ToneStyle
import com.reewaaz.tonal.data.WidgetConfig
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.widget.PaintData
import com.reewaaz.tonal.widget.WidgetRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

/**
 * Renders the real widget painter into a bitmap and shows it. The same code draws home-screen
 * widgets, so what you see here is what gets pinned (clock digits tick natively on the launcher).
 */
@Composable
fun WidgetPreview(
    config: WidgetConfig,
    scheme: ColorScheme,
    modifier: Modifier = Modifier,
    data: PaintData? = null,
    scale: Float = 2.5f,
) {
    val context = LocalContext.current
    val isClock = config.type == WidgetType.CLOCK_DAYLIGHT || config.type == WidgetType.CLOCK_SPLIT
    val tick by produceState(initialValue = LocalDateTime.now(), key1 = isClock) {
        if (isClock) {
            while (true) {
                delay(10_000)
                value = LocalDateTime.now()
            }
        }
    }
    val effectiveData = remember(data, config, tick, isClock) {
        if (isClock) {
            (data ?: WidgetRenderer.previewData(config, now = tick)).copy(now = tick)
        } else {
            data ?: WidgetRenderer.previewData(config)
        }
    }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, config, scheme, effectiveData, scale) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                WidgetRenderer.renderPreview(context, config, scheme, effectiveData, scale).asImageBitmap()
            }.getOrNull()
        }
    }
    val ratio = config.type.previewWidthDp.toFloat() / config.type.previewHeightDp.toFloat()
    Box(modifier.aspectRatio(ratio), contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = "${config.displayName} preview",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(widgetPalette(scheme, config.style).bg)
            )
        }
    }
}

/** Tonal stage that sits behind widget previews. */
@Composable
fun PreviewStage(
    scheme: ColorScheme,
    modifier: Modifier = Modifier,
    decorated: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(32.dp))
            .background(scheme.surfaceContainerLow),
        contentAlignment = Alignment.Center,
    ) {
        if (decorated) {
            Canvas(Modifier.fillMaxSize()) {
                val s = size.minDimension
                val clover = M3Shapes.composePath(M3Shapes.Clover4Leaf, Size(s * 0.5f, s * 0.5f))
                translate(size.width - s * 0.34f, -s * 0.14f) {
                    drawPath(clover, scheme.primaryContainer.copy(alpha = 0.75f))
                }
                val cookie = M3Shapes.composePath(M3Shapes.Cookie9Sided, Size(s * 0.44f, s * 0.44f))
                translate(-s * 0.14f, size.height - s * 0.3f) {
                    drawPath(cookie, scheme.tertiaryContainer.copy(alpha = 0.75f))
                }
                drawCircle(
                    color = scheme.secondaryContainer.copy(alpha = 0.8f),
                    radius = s * 0.07f,
                    center = Offset(size.width * 0.16f, size.height * 0.18f),
                )
            }
        }
        content()
    }
}

@Composable
fun BrandMark(size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(scheme.primary),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = this.size.minDimension
            val clover = M3Shapes.composePath(M3Shapes.Clover4Leaf, Size(s * 0.68f, s * 0.68f))
            translate(s * 0.16f, s * 0.16f) { drawPath(clover, scheme.onPrimary) }
            drawCircle(scheme.tertiaryContainer, radius = s * 0.085f, center = Offset(s * 0.74f, s * 0.24f))
        }
    }
}

@Composable
fun Pill(
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    bold: Boolean = true,
) {
    Surface(color = container, contentColor = content, shape = CircleShape, modifier = modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                letterSpacing = 0.2.sp,
            ),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ToneStylePicker(
    scheme: ColorScheme,
    selected: ToneStyle,
    onSelect: (ToneStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ToneStyle.entries.forEach { style ->
            ToneSwatch(
                palette = widgetPalette(scheme, style),
                label = style.label,
                selected = style == selected,
                primary = scheme.primary,
                outline = scheme.outlineVariant,
                scheme = scheme,
                onClick = { onSelect(style) },
            )
        }
    }
}

@Composable
private fun ToneSwatch(
    palette: WidgetPalette,
    label: String,
    selected: Boolean,
    primary: Color,
    outline: Color,
    scheme: ColorScheme,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(66.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "$label tone" },
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(palette.bg)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) primary else outline,
                    shape = RoundedCornerShape(22.dp),
                ),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val blob = M3Shapes.composePath(M3Shapes.Cookie9Sided, Size(w * 0.42f, w * 0.42f))
                translate(w * 0.1f, h * 0.1f) { drawPath(blob, palette.block) }
                drawRoundRect(
                    color = palette.onBlock,
                    topLeft = Offset(w * 0.19f, h * 0.25f),
                    size = Size(w * 0.14f, h * 0.055f),
                    cornerRadius = CornerRadius(w * 0.03f),
                )
                drawRoundRect(
                    color = palette.onBg.copy(alpha = 0.9f),
                    topLeft = Offset(w * 0.12f, h * 0.64f),
                    size = Size(w * 0.5f, h * 0.085f),
                    cornerRadius = CornerRadius(w * 0.045f),
                )
                drawRoundRect(
                    color = palette.onBg.copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.12f, h * 0.79f),
                    size = Size(w * 0.34f, h * 0.07f),
                    cornerRadius = CornerRadius(w * 0.04f),
                )
                drawRoundRect(
                    color = palette.pill,
                    topLeft = Offset(w * 0.6f, h * 0.6f),
                    size = Size(w * 0.27f, h * 0.16f),
                    cornerRadius = CornerRadius(w * 0.08f),
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun SelectionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh,
        contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (supporting != null) {
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
fun ThinDivider(color: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}
