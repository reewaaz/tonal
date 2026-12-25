package com.reewaaz.tonal.core

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import com.materialkolor.dynamiccolor.DynamicColor
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeTonalSpot
import com.reewaaz.tonal.data.ToneStyle

data class PaletteOption(
    val id: String,
    val label: String,
    val seed: Long,
    val blurb: String,
)

/** Fixed Material 3 Expressive seed palettes, plus live wallpaper colour on Android 12+. */
val PaletteOptions: List<PaletteOption> = listOf(
    PaletteOption("wallpaper", "Wallpaper", 0xFF3F7D5A, "Follows your Material You colours"),
    PaletteOption("jade", "Jade", 0xFF3E7C59, "Garden greens with a zesty lime"),
    PaletteOption("coral", "Coral", 0xFFD35F4A, "Warm clay with sun-baked peach"),
    PaletteOption("iris", "Iris", 0xFF6750A4, "Classic Material violet and lilac"),
    PaletteOption("amber", "Amber", 0xFFB8730A, "Golden hour and soft olive"),
    PaletteOption("ocean", "Ocean", 0xFF1E6FA8, "Clear sky blues and sea-glass teal"),
    PaletteOption("rose", "Rose", 0xFFB83E6C, "Berry pinks with a plum finish"),
)

fun paletteOption(id: String): PaletteOption =
    PaletteOptions.firstOrNull { it.id == id } ?: PaletteOptions.first()

/**
 * Builds the full Material 3 [ColorScheme] used by both the app and the widgets.
 *
 * On Android 12+ the Wallpaper choice delegates to the real system Material You roles. Fixed
 * palettes are generated with Material Color Utilities' Expressive scheme, so every role —
 * including surfaces and fixed accents — stays tonal and contrast-safe.
 */
fun tonalColorScheme(context: Context, paletteId: String, dark: Boolean): ColorScheme {
    val option = paletteOption(paletteId)
    if (option.id == "wallpaper" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return runCatching {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }.getOrElse { fixedScheme(option.seed, dark) }
    }
    return fixedScheme(option.seed, dark)
}

fun fixedScheme(seedArgb: Long, dark: Boolean): ColorScheme {
    val seed = seedArgb.toInt()
    // Tonal Spot is Material 3's classic wallpaper-derived scheme: the seed hue leads, with a
    // harmonious tertiary accent. That keeps named palettes true to their labels (Jade is green).
    val dynamic = SchemeTonalSpot(
        sourceColorHct = Hct.fromInt(seed),
        isDark = dark,
        contrastLevel = 0.0,
    )
    val mdc = MaterialDynamicColors()
    fun color(role: DynamicColor): Color = Color(role.getArgb(dynamic))

    val primary = color(mdc.primary())
    val onPrimary = color(mdc.onPrimary())
    val primaryContainer = color(mdc.primaryContainer())
    val onPrimaryContainer = color(mdc.onPrimaryContainer())
    val inversePrimary = color(mdc.inversePrimary())
    val secondary = color(mdc.secondary())
    val onSecondary = color(mdc.onSecondary())
    val secondaryContainer = color(mdc.secondaryContainer())
    val onSecondaryContainer = color(mdc.onSecondaryContainer())
    val tertiary = color(mdc.tertiary())
    val onTertiary = color(mdc.onTertiary())
    val tertiaryContainer = color(mdc.tertiaryContainer())
    val onTertiaryContainer = color(mdc.onTertiaryContainer())
    val background = color(mdc.background())
    val onBackground = color(mdc.onBackground())
    val surface = color(mdc.surface())
    val onSurface = color(mdc.onSurface())
    val surfaceVariant = color(mdc.surfaceVariant())
    val onSurfaceVariant = color(mdc.onSurfaceVariant())
    val inverseSurface = color(mdc.inverseSurface())
    val inverseOnSurface = color(mdc.inverseOnSurface())
    val error = color(mdc.error())
    val onError = color(mdc.onError())
    val errorContainer = color(mdc.errorContainer())
    val onErrorContainer = color(mdc.onErrorContainer())
    val outline = color(mdc.outline())
    val outlineVariant = color(mdc.outlineVariant())
    val scrim = color(mdc.scrim())
    val surfaceBright = color(mdc.surfaceBright())
    val surfaceDim = color(mdc.surfaceDim())
    val surfaceContainer = color(mdc.surfaceContainer())
    val surfaceContainerHigh = color(mdc.surfaceContainerHigh())
    val surfaceContainerHighest = color(mdc.surfaceContainerHighest())
    val surfaceContainerLow = color(mdc.surfaceContainerLow())
    val surfaceContainerLowest = color(mdc.surfaceContainerLowest())
    val primaryFixed = color(mdc.primaryFixed())
    val primaryFixedDim = color(mdc.primaryFixedDim())
    val onPrimaryFixed = color(mdc.onPrimaryFixed())
    val onPrimaryFixedVariant = color(mdc.onPrimaryFixedVariant())
    val secondaryFixed = color(mdc.secondaryFixed())
    val secondaryFixedDim = color(mdc.secondaryFixedDim())
    val onSecondaryFixed = color(mdc.onSecondaryFixed())
    val onSecondaryFixedVariant = color(mdc.onSecondaryFixedVariant())
    val tertiaryFixed = color(mdc.tertiaryFixed())
    val tertiaryFixedDim = color(mdc.tertiaryFixedDim())
    val onTertiaryFixed = color(mdc.onTertiaryFixed())
    val onTertiaryFixedVariant = color(mdc.onTertiaryFixedVariant())

    return ColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = scrim,
        surfaceBright = surfaceBright,
        surfaceDim = surfaceDim,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainerLowest = surfaceContainerLowest,
        primaryFixed = primaryFixed,
        primaryFixedDim = primaryFixedDim,
        onPrimaryFixed = onPrimaryFixed,
        onPrimaryFixedVariant = onPrimaryFixedVariant,
        secondaryFixed = secondaryFixed,
        secondaryFixedDim = secondaryFixedDim,
        onSecondaryFixed = onSecondaryFixed,
        onSecondaryFixedVariant = onSecondaryFixedVariant,
        tertiaryFixed = tertiaryFixed,
        tertiaryFixedDim = tertiaryFixedDim,
        onTertiaryFixed = onTertiaryFixed,
        onTertiaryFixedVariant = onTertiaryFixedVariant,
    )
}

/**
 * The tonal roles a widget painter needs, resolved from a [ColorScheme] and a [ToneStyle].
 * Only Material 3 colour roles are used, never free-form hex values.
 */
data class WidgetPalette(
    val bg: Color,
    val onBg: Color,
    val tint: Color,
    val block: Color,
    val onBlock: Color,
    val pill: Color,
    val onPill: Color,
) {
    val onBgMuted: Color get() = onBg.copy(alpha = 0.70f)
    val onBgFaint: Color get() = onBg.copy(alpha = 0.42f)
    val track: Color get() = onBg.copy(alpha = 0.14f)
    val outline: Color get() = onBg.copy(alpha = 0.22f)
    val inner: Color get() = onBg.copy(alpha = 0.08f)
}

fun widgetPalette(scheme: ColorScheme, style: ToneStyle): WidgetPalette = when (style) {
    ToneStyle.NIGHT -> WidgetPalette(
        bg = scheme.inverseSurface,
        onBg = scheme.inverseOnSurface,
        tint = scheme.inversePrimary,
        block = scheme.primaryContainer,
        onBlock = scheme.onPrimaryContainer,
        pill = scheme.tertiaryContainer,
        onPill = scheme.onTertiaryContainer,
    )
    ToneStyle.TONAL -> WidgetPalette(
        bg = scheme.primaryContainer,
        onBg = scheme.onPrimaryContainer,
        tint = scheme.primary,
        block = scheme.tertiaryContainer,
        onBlock = scheme.onTertiaryContainer,
        pill = scheme.secondaryContainer,
        onPill = scheme.onSecondaryContainer,
    )
    ToneStyle.BLOOM -> WidgetPalette(
        bg = scheme.tertiaryContainer,
        onBg = scheme.onTertiaryContainer,
        tint = scheme.tertiary,
        block = scheme.primaryContainer,
        onBlock = scheme.onPrimaryContainer,
        pill = scheme.secondaryContainer,
        onPill = scheme.onSecondaryContainer,
    )
    ToneStyle.VIVID -> WidgetPalette(
        bg = scheme.primary,
        onBg = scheme.onPrimary,
        tint = scheme.primaryContainer,
        block = scheme.primaryContainer,
        onBlock = scheme.onPrimaryContainer,
        pill = scheme.tertiaryContainer,
        onPill = scheme.onTertiaryContainer,
    )
    ToneStyle.SOFT -> WidgetPalette(
        bg = scheme.surfaceContainerHigh,
        onBg = scheme.onSurface,
        tint = scheme.primary,
        block = scheme.primaryContainer,
        onBlock = scheme.onPrimaryContainer,
        pill = scheme.tertiaryContainer,
        onPill = scheme.onTertiaryContainer,
    )
}
