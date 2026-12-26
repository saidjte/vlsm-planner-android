package com.vlsm.planner.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Typographie : titres resserrés, adresses IP en monospace via le composant IpText.
private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = 0.15.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        letterSpacing = 0.5.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        letterSpacing = 0.25.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.5.sp
    )
)

/** Style monospace réutilisable pour toutes les adresses IP. */
val MonoAddressStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    letterSpacing = 0.sp
)

// Schéma clair : surfaces aérées, accent cyan sur bleu nuit.
private val LightScheme = lightColorScheme(
    primary = Cyan40,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC2EDF5),
    onPrimaryContainer = Navy10,
    secondary = Color(0xFF35577D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC9E6F5),
    onSecondaryContainer = Navy10,
    tertiary = Coral40,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBCE),
    onTertiaryContainer = Coral30,
    background = BlueGrey95,
    onBackground = Color(0xFF17202E),
    surface = Color.White,
    onSurface = Color(0xFF17202E),
    surfaceVariant = Color(0xFFDDE6EC),
    onSurfaceVariant = Color(0xFF41505E),
    surfaceTint = Cyan40,
    outline = Color(0xFF7C8B98),
    error = AlertRed,
    errorContainer = Color(0xFFFFDAD6),
    onError = Color.White,
    onErrorContainer = Color(0xFF410002)
)

// Schéma sombre : bleu nuit profond, cyan lumineux en accent.
private val DarkScheme = darkColorScheme(
    primary = Cyan80,
    onPrimary = Navy10,
    primaryContainer = Color(0xFF00505F),
    onPrimaryContainer = Color(0xFFB8F1FB),
    secondary = Color(0xFFA9C4E0),
    onSecondary = Navy10,
    secondaryContainer = Navy40,
    onSecondaryContainer = Color(0xFFC9E6F5),
    tertiary = Coral80,
    onTertiary = Color(0xFF571F00),
    tertiaryContainer = Color(0xFF7C2E0F),
    onTertiaryContainer = Coral80,
    background = Navy10,
    onBackground = Color(0xFFE2E8F0),
    surface = Navy20,
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Navy30,
    onSurfaceVariant = Color(0xFFBCC7D4),
    surfaceTint = Cyan80,
    outline = Color(0xFF6E7D8C),
    error = AlertRedDark,
    errorContainer = Color(0xFF93000A),
    onError = Color(0xFF3B0909),
    onErrorContainer = Color(0xFFFFDAD6)
)

/**
 * Thème racine : bascule clair/sombre selon le système.
 *
 * Material You : sur Android 12+, [dynamicColor] adopte la palette extraite
 * du fond d'écran de l'utilisateur ; sinon la palette signature
 * « bleu nuit / cyan » est utilisée.
 */
@Composable
fun VlsmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

/** Luminance perçue approximative (Rec. 601), pour basculer les accents. */
fun Color.luminance(): Float =
    (0.299f * red + 0.587f * green + 0.114f * blue)

/** Dégradé de la barre héro (selon le thème réellement actif). */
fun heroGradient(dark: Boolean): List<Color> =
    if (dark) HeroGradientDark else HeroGradientLight

/** Dégradé du bouton Calculer (FAB). */
fun fabGradient(dark: Boolean): List<Color> =
    if (dark) listOf(Cyan80, Color(0xFF4FB3C7)) else FabGradient

/** Dégradé de la jauge d'efficacité. */
fun gaugeGradient(): List<Color> = GaugeGradient
