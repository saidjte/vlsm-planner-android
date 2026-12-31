package com.vlsm.planner.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The two button flavours of the glass language. */
enum class GlassButtonStyle { Primary, Secondary }

/**
 * Glass button — full width, 56dp tall, 20dp corners (never below 48dp).
 *
 * Primary: accent fill (top 38% / bottom 14%), white/accent borders
 * (45% / 30%), shine 0.22, accent hero glow that strengthens on press
 * (0.55 -> 0.78), white label.
 * Secondary: the default neutral glass, content-coloured label.
 *
 * Optional 22dp icon before the label with a 10dp gap. Press = 0.97 spring,
 * no ripple. Disabled = 60% alpha.
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassButtonStyle = GlassButtonStyle.Secondary,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "glassButtonPress"
    )

    val accent = MaterialTheme.colorScheme.primary
    val contentColor = when (style) {
        GlassButtonStyle.Primary -> Color.White
        GlassButtonStyle.Secondary -> MaterialTheme.colorScheme.onSurface
    }

    val glass = when (style) {
        GlassButtonStyle.Primary -> EffectiveGlass(
            fillTop = accent.copy(alpha = 0.38f),
            fillBottom = accent.copy(alpha = 0.14f),
            borderTop = Color.White.copy(alpha = 0.45f),
            borderBottom = accent.copy(alpha = 0.30f),
            shine = 0.22f,
            depth = 0.10f
        )
        GlassButtonStyle.Secondary -> rememberEffectiveGlass()
    }

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.6f
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        heroGlow = if (style == GlassButtonStyle.Primary) accent else null,
        glowIntensity = if (pressed) 0.78f else 0.55f,
        glass = glass
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            if (icon != null) {
                androidx.compose.material3.Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                textAlign = TextAlign.Center
            )
        }
    }
}
