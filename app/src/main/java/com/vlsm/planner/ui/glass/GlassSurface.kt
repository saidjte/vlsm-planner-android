package com.vlsm.planner.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * THE glass primitive. Every glass element of the app goes through it.
 *
 * Draws — clipped to [shape] — the five calibrated light layers:
 *  1. diagonal fill  fillTop -> fillBottom, origin to (width, 60% height)
 *  2. light pool     radial white x shine x 0.45, centre (12% w, -8% h), r = 85% w
 *  3. specular band  vertical white x shine, top -> 50% height
 *  4. baked depth    vertical transparent -> black x depth, 52% -> 100% height
 *  5. refraction     vertical transparent -> white x shine x 0.5, 86% -> 100%
 * plus a 1dp vertical gradient border (borderTop -> borderBottom) and an
 * optional hero glow (accent bleeding from the top/bottom inner edges).
 *
 * NO system elevation shadow is ever applied on glass: through a translucent
 * panel the system shadow renders as a hard dark rectangle on some GPUs.
 * Depth is painted by layer 4 instead.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    heroGlow: Color? = null,
    glowIntensity: Float = 0.55f,
    glass: EffectiveGlass = rememberEffectiveGlass(),
    contentPadding: Dp? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val base = modifier
        .clip(shape)
        .drawBehind {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@drawBehind

            // 1 — diagonal fill
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(glass.fillTop, glass.fillBottom),
                    start = Offset.Zero,
                    end = Offset(w, h * 0.60f)
                )
            )
            // 2 — light pool (a lamp above the leading top corner)
            val poolRadius = w * 0.85f
            if (poolRadius > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = glass.shine * 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.12f, -h * 0.08f),
                        radius = poolRadius
                    )
                )
            }
            // 3 — specular band
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = glass.shine), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.50f
                )
            )
            // 4 — baked depth (replaces elevation shadow)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = glass.depth)),
                    startY = h * 0.52f,
                    endY = h
                )
            )
            // 5 — bottom refraction (light leaving the glass)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = glass.shine * 0.5f)
                    ),
                    startY = h * 0.86f,
                    endY = h
                )
            )
            // Hero glow — accent bleeding from the top and bottom inner edges
            if (heroGlow != null) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            heroGlow.copy(alpha = 0.30f * glowIntensity),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.30f
                    )
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            heroGlow.copy(alpha = 0.16f * glowIntensity)
                        ),
                        startY = h * 0.70f,
                        endY = h
                    )
                )
            }
        }
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(listOf(glass.borderTop, glass.borderBottom)),
            shape = shape
        )

    Box(
        modifier = if (contentPadding != null) base.padding(contentPadding) else base,
        contentAlignment = contentAlignment,
        content = content
    )
}
