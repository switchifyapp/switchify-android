package com.enaboapps.switchify.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp

private val TrackWidth = 52.dp
private val TrackHeight = 32.dp
private val TrackPadding = 3.dp
private val ThumbSize = 26.dp
private val OffThumbSize = 18.dp

@Composable
fun SwitchifyToggle(
    checked: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    val motion = spring<Dp>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) TrackWidth - ThumbSize - TrackPadding * 2 else (TrackHeight - TrackPadding * 2 - OffThumbSize) / 2,
        animationSpec = motion,
        label = "toggleThumbOffset"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) ThumbSize else OffThumbSize,
        animationSpec = motion,
        label = "toggleThumbSize"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) scheme.primary else scheme.surfaceContainerHighest,
        label = "toggleTrack"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) scheme.onPrimary else scheme.onSurfaceVariant,
        label = "toggleThumb"
    )

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.38f)
            .size(TrackWidth, TrackHeight)
            .background(trackColor, CircleShape)
            .border(1.dp, if (checked) trackColor else scheme.outline, CircleShape)
            .padding(TrackPadding),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(thumbSize)
                .background(thumbColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
