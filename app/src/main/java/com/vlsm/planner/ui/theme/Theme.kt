package com.vlsm.planner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Typographie : titres resserrés, adresses IP en monospace via le composant IpText.
private val AppTypography = Typography(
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
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFC2EDF5),
    onPrimaryContainer = Navy10,
    secondary = androidx.compose.ui.graphics.Color(0xFF35577D),
    onSecondary = androidx.compose.ui.graphics.Color.White,
    background = BlueGrey95,
    onBackground = androidx.compose.ui.graphics.Color(0xFF17202E),
    surface = androidx.compose.ui.graphics.Color.White,
    onSurface = androidx.compose.ui.graphics.Color(0xFF17202E),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFDDE6EC),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF41505E),
    error = AlertRed,
    onError = androidx.compose.ui.graphics.Color.White
)

// Schéma sombre : bleu nuit profond, cyan lumineux en accent.
private val DarkScheme = darkColorScheme(
    primary = Cyan80,
    onPrimary = Navy10,
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF00505F),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFB8F1FB),
    secondary = androidx.compose.ui.graphics.Color(0xFFA9C4E0),
    onSecondary = Navy10,
    background = Navy10,
    onBackground = androidx.compose.ui.graphics.Color(0xFFE2E8F0),
    surface = Navy20,
    onSurface = androidx.compose.ui.graphics.Color(0xFFE2E8F0),
    surfaceVariant = Navy30,
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFBCC7D4),
    error = AlertRedDark,
    onError = androidx.compose.ui.graphics.Color(0xFF3B0909)
)

/**
 * Thème racine de l'application : bascule automatiquement clair/sombre
 * selon les préférences système, avec la palette VLSM Planner.
 */
@Composable
fun VlsmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = AppTypography,
        content = content
    )
}
