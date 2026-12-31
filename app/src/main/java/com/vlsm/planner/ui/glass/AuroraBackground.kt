package com.vlsm.planner.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.vlsm.planner.ui.theme.AuroraBlue
import com.vlsm.planner.ui.theme.AuroraBluePastel
import com.vlsm.planner.ui.theme.AuroraCyan
import com.vlsm.planner.ui.theme.AuroraCyanPastel
import com.vlsm.planner.ui.theme.AuroraTeal
import com.vlsm.planner.ui.theme.AuroraTealPastel
import com.vlsm.planner.ui.theme.AuroraViolet
import com.vlsm.planner.ui.theme.AuroraVioletAlt
import com.vlsm.planner.ui.theme.AuroraVioletAltPastel
import com.vlsm.planner.ui.theme.AuroraVioletPastel
import com.vlsm.planner.ui.theme.BgDarkBottom
import com.vlsm.planner.ui.theme.BgDarkTop
import com.vlsm.planner.ui.theme.BgLightBottom
import com.vlsm.planner.ui.theme.BgLightTop
import com.vlsm.planner.ui.theme.luminance
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Aurora background — four layers, in order:
 *  1. base vertical gradient (dark #0B1020->#151B32 / light #EEF2FB->#E3EAF8)
 *  2. five large radial light blobs drifting slowly on sinusoidal orbits —
 *     ONE seamless 36s linear loop (integer multiples of 2PI => no jump).
 *     The blobs live in a single Canvas whose phase is the only animated
 *     read: redraw only, never recomposition per frame.
 *  3. frosted glass grain: 96x96 tile baked ONCE with fixed seed 42
 *     (~2600 specks), tiled at 2.75x, overall alpha 0.05 dark / 0.035 light
 *  4. vignette: radial transparent -> black 16% (dark) / 5% (light),
 *     radius 78% of the largest dimension.
 *
 * Layers 3+4 live in a static layer that is never re-drawn.
 * [animate] = false freezes the blobs in a fixed balanced arrangement
 * (reduced motion / battery saver); grain and vignette always remain.
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val baseGradient = if (dark) {
        listOf(BgDarkTop, BgDarkBottom)
    } else {
        listOf(BgLightTop, BgLightBottom)
    }
    val blobs = if (dark) {
        listOf(
            Blob(AuroraViolet, 0.20f, 0.18f, 0.45f, 0.32f),
            Blob(AuroraBlue, 0.85f, 0.12f, 0.52f, 0.28f),
            Blob(AuroraCyan, 0.50f, 0.55f, 0.60f, 0.22f),
            Blob(AuroraVioletAlt, 0.15f, 0.85f, 0.55f, 0.24f),
            Blob(AuroraTeal, 0.80f, 0.80f, 0.48f, 0.20f)
        )
    } else {
        listOf(
            Blob(AuroraVioletPastel, 0.20f, 0.18f, 0.45f, 0.55f),
            Blob(AuroraBluePastel, 0.85f, 0.12f, 0.52f, 0.50f),
            Blob(AuroraCyanPastel, 0.50f, 0.55f, 0.60f, 0.45f),
            Blob(AuroraVioletAltPastel, 0.15f, 0.85f, 0.55f, 0.50f),
            Blob(AuroraTealPastel, 0.80f, 0.80f, 0.48f, 0.45f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(baseGradient))
    ) {
        // Layer 2 — drifting blobs. Phase is read ONLY inside the draw scope:
        // animation invalidates the draw, never the composition.
        if (animate) {
            val infinite = rememberInfiniteTransition(label = "aurora")
            val phase by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 36_000, easing = LinearEasing)
                ),
                label = "auroraPhase"
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawBlobs(blobs, phase)
            }
        } else {
            // Frozen, balanced arrangement.
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawBlobs(blobs, 0.35f)
            }
        }

        // Layers 3 + 4 — grain & vignette, static layer, drawn once.
        val grain = rememberGrainTile(dark)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val tile = grain
                    val tileW = (tile.width * 2.75f).toInt()
                    val tileH = (tile.height * 2.75f).toInt()
                    val alpha = if (dark) 0.05f else 0.035f
                    val vignette = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = if (dark) 0.16f else 0.05f)
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = max(size.width, size.height) * 0.78f
                    )
                    onDrawBehind {
                        var y = 0
                        while (y < size.height) {
                            var x = 0
                            while (x < size.width) {
                                drawImage(
                                    image = tile,
                                    dstOffset = IntOffset(x, y),
                                    dstSize = IntSize(tileW, tileH),
                                    alpha = alpha
                                )
                                x += tileW
                            }
                            y += tileH
                        }
                        drawRect(brush = vignette)
                    }
                }
        )

        content()
    }
}

/** Draws the five blobs at loop phase [p] in [0..1). */
private fun DrawScope.drawBlobs(blobs: List<Blob>, p: Float) {
    blobs.forEachIndexed { index, blob ->
        // Integer frequency multiples keep the 36s loop seamless.
        val k = (index + 1).toFloat()
        val angle = 2f * Math.PI.toFloat() * p * k + index * 1.3f
        val ampX = size.width * (0.05f + 0.01f * index)
        val ampY = size.height * (0.05f + 0.01f * index)
        val cx = size.width * blob.x + sin(angle) * ampX
        val cy = size.height * blob.y + cos(angle * 2f) * ampY
        val radius = minOf(size.width, size.height) * blob.radiusFraction
        if (radius <= 0f) return@forEachIndexed
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(blob.color.copy(alpha = blob.alpha), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius
            ),
            radius = radius,
            center = Offset(cx, cy)
        )
    }
}

private data class Blob(
    val color: Color,
    val x: Float,
    val y: Float,
    val radiusFraction: Float,
    val alpha: Float
)

/**
 * Bakes the frosted-grain tile once: 96x96px, fixed seed 42, ~2600 point
 * specks (white on dark / black on light, alpha 0.25..0.8).
 */
@Composable
private fun rememberGrainTile(dark: Boolean): ImageBitmap {
    return remember(dark) {
        val size = 96
        val bitmap = ImageBitmap(size, size)
        val canvas = androidx.compose.ui.graphics.Canvas(bitmap)
        val random = Random(42)
        val speckColor = if (dark) Color.White else Color.Black
        val paint = androidx.compose.ui.graphics.Paint()
        repeat(2600) {
            paint.color = speckColor.copy(alpha = 0.25f + random.nextFloat() * 0.55f)
            canvas.drawCircle(
                paint = paint,
                radius = 0.9f,
                center = Offset(random.nextFloat() * size, random.nextFloat() * size)
            )
        }
        bitmap
    }
}
