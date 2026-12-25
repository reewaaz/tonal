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
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tonal.core.M3Shapes
import com.reewaaz.tonal.data.StudioTemplate
import com.reewaaz.tonal.data.WidgetDefaults
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.widget.WidgetRenderer

@Composable
fun StudioScreen(
    state: TonalAppState,
    scheme: ColorScheme,
    contentPadding: PaddingValues,
) {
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
                        "STUDIO",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp, fontWeight = FontWeight.ExtraBold),
                        color = scheme.primary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("Start with an idea.", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Pick a template, type your idea and watch it turn into a real Material 3 widget.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        items(StudioTemplate.entries, key = { it.name }) { template ->
            TemplateCard(template = template, scheme = scheme, onClick = { state.openTemplate(template) })
        }

        item(key = "remix-title") {
            SectionTitle(
                title = "Remix a built-in",
                supporting = "Nine designs, five tone moods each. Restyle any of them.",
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        item(key = "remix-row") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WidgetType.entries.forEach { type ->
                    RemixCard(type = type, scheme = scheme, onClick = { state.openBuiltInStudio(type) })
                }
            }
        }

        item(key = "tips") {
            HowItWorksCard(scheme, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun TemplateCard(
    template: StudioTemplate,
    scheme: ColorScheme,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(30.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TemplateArt(template, scheme)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    template.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                )
                Text(
                    template.blurb,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 9.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Create", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateArt(template: StudioTemplate, scheme: ColorScheme) {
    val (bg, ink, accent) = when (template) {
        StudioTemplate.NOTE -> Triple(scheme.tertiaryContainer, scheme.onTertiaryContainer, scheme.primaryContainer)
        StudioTemplate.QUOTE -> Triple(scheme.inverseSurface, scheme.inverseOnSurface, scheme.inversePrimary)
        StudioTemplate.COUNTDOWN -> Triple(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.tertiaryContainer)
        StudioTemplate.HYDRATION -> Triple(scheme.secondaryContainer, scheme.onSecondaryContainer, scheme.primaryContainer)
        StudioTemplate.WEATHER -> Triple(scheme.primary, scheme.onPrimary, scheme.tertiaryContainer)
    }
    Box(
        modifier = Modifier
            .size(82.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val blob = M3Shapes.composePath(M3Shapes.Cookie9Sided, Size(w * 0.78f, w * 0.78f))
            translate(w * 0.11f, h * 0.11f) { drawPath(blob, accent.copy(alpha = 0.28f)) }
            when (template) {
                StudioTemplate.NOTE -> {
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(w * 0.3f, h * 0.24f),
                        size = Size(w * 0.42f, h * 0.5f),
                        cornerRadius = CornerRadius(w * 0.08f),
                    )
                    drawRoundRect(
                        color = bg,
                        topLeft = Offset(w * 0.37f, h * 0.38f),
                        size = Size(w * 0.28f, h * 0.045f),
                        cornerRadius = CornerRadius(w * 0.03f),
                    )
                    drawRoundRect(
                        color = bg.copy(alpha = 0.65f),
                        topLeft = Offset(w * 0.37f, h * 0.48f),
                        size = Size(w * 0.2f, h * 0.045f),
                        cornerRadius = CornerRadius(w * 0.03f),
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.37f, h * 0.58f),
                        size = Size(w * 0.24f, h * 0.045f),
                        cornerRadius = CornerRadius(w * 0.03f),
                    )
                }
                StudioTemplate.QUOTE -> {
                    val markColor = accent
                    drawCircle(markColor, radius = w * 0.1f, center = Offset(w * 0.37f, h * 0.46f))
                    drawCircle(markColor, radius = w * 0.1f, center = Offset(w * 0.6f, h * 0.46f))
                    // comma tails
                    val tail = Path().apply {
                        moveTo(w * 0.45f, h * 0.5f)
                        lineTo(w * 0.37f, h * 0.7f)
                        lineTo(w * 0.48f, h * 0.7f)
                        close()
                    }
                    drawPath(tail, markColor)
                    val tail2 = Path().apply {
                        moveTo(w * 0.68f, h * 0.5f)
                        lineTo(w * 0.6f, h * 0.7f)
                        lineTo(w * 0.71f, h * 0.7f)
                        close()
                    }
                    drawPath(tail2, markColor)
                }
                StudioTemplate.COUNTDOWN -> {
                    drawLine(ink, Offset(w * 0.36f, h * 0.28f), Offset(w * 0.36f, h * 0.74f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                    val flag = Path().apply {
                        moveTo(w * 0.39f, h * 0.3f)
                        lineTo(w * 0.7f, h * 0.4f)
                        lineTo(w * 0.39f, h * 0.52f)
                        close()
                    }
                    drawPath(flag, accent)
                    drawCircle(ink, radius = w * 0.045f, center = Offset(w * 0.62f, h * 0.68f))
                }
                StudioTemplate.HYDRATION -> {
                    val drop = Path().apply {
                        moveTo(w * 0.5f, h * 0.22f)
                        cubicTo(w * 0.42f, h * 0.36f, w * 0.29f, h * 0.48f, w * 0.29f, h * 0.61f)
                        cubicTo(w * 0.29f, h * 0.74f, w * 0.39f, h * 0.8f, w * 0.5f, h * 0.8f)
                        cubicTo(w * 0.61f, h * 0.8f, w * 0.71f, h * 0.74f, w * 0.71f, h * 0.61f)
                        cubicTo(w * 0.71f, h * 0.48f, w * 0.58f, h * 0.36f, w * 0.5f, h * 0.22f)
                        close()
                    }
                    drawPath(drop, accent)
                    drawCircle(ink, radius = w * 0.045f, center = Offset(w * 0.43f, h * 0.64f))
                }
                StudioTemplate.WEATHER -> {
                    // sun
                    drawCircle(accent, radius = w * 0.16f, center = Offset(w * 0.4f, h * 0.4f))
                    for (i in 0 until 8) {
                        val a = Math.toRadians((i * 45).toDouble())
                        val cx = w * 0.4f
                        val cy = h * 0.4f
                        drawLine(
                            accent,
                            Offset(cx + (w * 0.21f * Math.cos(a)).toFloat(), cy + (w * 0.21f * Math.sin(a)).toFloat()),
                            Offset(cx + (w * 0.27f * Math.cos(a)).toFloat(), cy + (w * 0.27f * Math.sin(a)).toFloat()),
                            strokeWidth = w * 0.045f,
                            cap = StrokeCap.Round,
                        )
                    }
                    // cloud
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(w * 0.3f, h * 0.56f),
                        size = Size(w * 0.46f, h * 0.15f),
                        cornerRadius = CornerRadius(w * 0.075f),
                    )
                    drawCircle(ink, radius = w * 0.1f, center = Offset(w * 0.45f, h * 0.56f))
                    drawCircle(ink, radius = w * 0.125f, center = Offset(w * 0.6f, h * 0.52f))
                }
            }
        }
    }
}

@Composable
private fun RemixCard(type: WidgetType, scheme: ColorScheme, onClick: () -> Unit) {
    val draft = remember(type) { WidgetDefaults.create(type, style = type.defaultStyle, fromBuiltIn = true) }
    val data = remember(draft, scheme) { WidgetRenderer.previewData(draft) }
    Column(
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(scheme.surfaceContainerLow),
            contentAlignment = Alignment.Center,
        ) {
            WidgetPreview(
                config = draft,
                scheme = scheme,
                data = data,
                scale = 2.0f,
                modifier = Modifier
                    .padding(9.dp)
                    .then(
                        if (type.previewWidthDp == 140) Modifier.width(116.dp) else Modifier.fillMaxWidth()
                    ),
            )
        }
        Text(
            type.title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp, top = 8.dp, end = 6.dp),
        )
        Text(
            "${type.form.label} · Restyle",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 2.dp),
        )
    }
}

@Composable
private fun HowItWorksCard(scheme: ColorScheme, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("How it works", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(10.dp))
            TipRow("1", "Pick a template or remix a built-in.")
            TipRow("2", "Type your idea and choose a tone. The preview is live.")
            TipRow("3", "Add it to your home screen — then long-press to resize and drag to move.")
            Spacer(Modifier.height(4.dp))
            Text(
                "Home-screen taps do the useful thing: shuffle a quote, add a glass of water, refresh weather or open the editor.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSecondaryContainer.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
private fun TipRow(number: String, text: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(scheme.secondary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                number,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = scheme.onSecondary,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
