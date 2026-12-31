package com.vlsm.planner.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The glass recipe — the five light layers + border alphas, calibrated on
 * real devices. Two recipes: dark and light. Do not tweak the ratios.
 */
@Immutable
data class GlassStyle(
    /** Diagonal fill, top corner. */
    val fillTop: Color,
    /** Diagonal fill, bottom corner. */
    val fillBottom: Color,
    /** Border, top edge. */
    val borderTop: Color,
    /** Border, bottom edge. */
    val borderBottom: Color,
    /** Specular shine strength (top band, light pool, bottom refraction). */
    val shine: Float,
    /** Baked depth strength (transparent -> black toward the bottom). */
    val depth: Float
) {
    companion object {
        /** Dark recipe: fill white 14% -> 5%, border white 38% -> 10%, shine 0.18, depth 0.30. */
        val Dark = GlassStyle(
            fillTop = Color.White.copy(alpha = 0.14f),
            fillBottom = Color.White.copy(alpha = 0.05f),
            borderTop = Color.White.copy(alpha = 0.38f),
            borderBottom = Color.White.copy(alpha = 0.10f),
            shine = 0.18f,
            depth = 0.30f
        )

        /** Light recipe: fill white 72% -> 36%, border white 95% -> 50%, shine 0.42, depth 0.09. */
        val Light = GlassStyle(
            fillTop = Color.White.copy(alpha = 0.72f),
            fillBottom = Color.White.copy(alpha = 0.36f),
            borderTop = Color.White.copy(alpha = 0.95f),
            borderBottom = Color.White.copy(alpha = 0.50f),
            shine = 0.42f,
            depth = 0.09f
        )
    }
}

/** Recipe active for the current theme (dark / light). */
val LocalGlassStyle = staticCompositionLocalOf { GlassStyle.Dark }

/**
 * User setting « force de l'effet verre », 0..1. Multiplies ONLY the fill
 * alphas and the shine layers; borders and accents stay untouched.
 */
val LocalGlassIntensity = compositionLocalOf { 1f }

/** The recipe resolved at the current intensity (fill + shine only). */
@Immutable
data class EffectiveGlass(
    val fillTop: Color,
    val fillBottom: Color,
    val borderTop: Color,
    val borderBottom: Color,
    val shine: Float,
    val depth: Float
)

@Composable
fun rememberEffectiveGlass(style: GlassStyle = LocalGlassStyle.current): EffectiveGlass {
    val intensity = LocalGlassIntensity.current
    val fillTop = style.fillTop.copy(alpha = (style.fillTop.alpha * intensity).coerceIn(0f, 1f))
    val fillBottom = style.fillBottom.copy(alpha = (style.fillBottom.alpha * intensity).coerceIn(0f, 1f))
    val shine = (style.shine * intensity).coerceIn(0f, 1f)
    return EffectiveGlass(
        fillTop = fillTop,
        fillBottom = fillBottom,
        borderTop = style.borderTop,
        borderBottom = style.borderBottom,
        shine = shine,
        depth = style.depth
    )
}
