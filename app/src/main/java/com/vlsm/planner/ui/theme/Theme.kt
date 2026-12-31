package com.vlsm.planner.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.vlsm.planner.ui.glass.GlassStyle
import com.vlsm.planner.ui.glass.LocalGlassIntensity
import com.vlsm.planner.ui.glass.LocalGlassStyle

// Dark scheme: night background, violet accent, glass surfaces.
private val DarkScheme = darkColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3B2A6B),
    onPrimaryContainer = Color(0xFFE9DFFE),
    secondary = Blue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E3A6E),
    onSecondaryContainer = Color(0xFFD6E4FF),
    tertiary = Cyan,
    onTertiary = Color(0xFF00363D),
    tertiaryContainer = Color(0xFF0E5A66),
    onTertiaryContainer = Color(0xFFD4F7FC),
    background = BgDarkBottom,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderDark,
    outlineVariant = BorderDark.copy(alpha = 0.5f),
    error = Error,
    onError = Color(0xFF4A0512),
    errorContainer = Color(0xFF5C1A26),
    onErrorContainer = Color(0xFFFFDADE),
    surfaceTint = Violet
)

// Light scheme: deepened accents for contrast on pastel glass.
private val LightScheme = lightColorScheme(
    primary = VioletDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF2A0A63),
    secondary = BlueDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6E4FF),
    onSecondaryContainer = Color(0xFF0B2A5B),
    tertiary = CyanDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFBDEEF6),
    onTertiaryContainer = Color(0xFF00363D),
    background = BgLightBottom,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderLight,
    outlineVariant = BorderLight.copy(alpha = 0.6f),
    error = ErrorDeep,
    onError = Color.White,
    errorContainer = Color(0xFFFFDADE),
    onErrorContainer = Color(0xFF4A0512),
    surfaceTint = VioletDeep
)

/**
 * Root theme. [glassIntensity] (0..1) scales ONLY the glass fill alphas and
 * the shine layers — never the borders nor the accents — and applies live to
 * every GlassSurface in the tree (user setting « force de l'effet verre »).
 */
@Composable
fun VlsmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // the glass identity keeps its own palette
    glassIntensity: Float = 1f,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkScheme
        else -> LightScheme
    }
    val glass = if (darkTheme) GlassStyle.Dark else GlassStyle.Light

    CompositionLocalProvider(
        LocalGlassStyle provides glass,
        LocalGlassIntensity provides glassIntensity.coerceIn(0f, 1f)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GlassTypography,
            content = content
        )
    }
}

/** Perceived luminance (Rec. 601), to pick readable accents on any surface. */
fun Color.luminance(): Float =
    (0.299f * red + 0.587f * green + 0.114f * blue)
