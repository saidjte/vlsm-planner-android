package com.vlsm.planner.ui.glass

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Glass chip — a full pill (50%) for stats and labels. Horizontal padding
 * 12dp / vertical 7dp, optional 14dp icon with a 5dp gap, single-line label
 * with ellipsis, optional accent tint. Screen readers get ONE merged
 * description (the label), replacing icon + text separately.
 */
@Composable
fun GlassChip(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val tint = accent ?: MaterialTheme.colorScheme.onSurface
    val neutral = rememberEffectiveGlass()
    val glass = if (accent != null) {
        // faint accent wash over the neutral glass (accents are never scaled)
        neutral.copy(fillTop = accent.copy(alpha = 0.22f), fillBottom = accent.copy(alpha = 0.08f))
    } else neutral

    val interaction = remember { MutableInteractionSource() }
    val click = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick
        )
    } else Modifier

    GlassSurface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .then(click),
        shape = RoundedCornerShape(50),
        glass = glass
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 7.dp)
                .clearAndSetSemantics { contentDescription = label }
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
