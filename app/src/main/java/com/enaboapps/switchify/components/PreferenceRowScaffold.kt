package com.enaboapps.switchify.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.enaboapps.switchify.theme.Dimens

@Composable
fun PreferenceRowScaffold(
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    role: Role = Role.Button,
    leadingContent: (@Composable () -> Unit)? = null,
    belowContent: (@Composable () -> Unit)? = null,
    rowSemantics: (SemanticsPropertyReceiver.() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val backgroundColor = if (onClick != null) {
        animatedPressContainerColor(
            interactionSource = interactionSource,
            idleColor = scheme.surfaceColorAtElevation(1.dp),
            pressedColor = scheme.surfaceContainerHigh
        )
    } else {
        scheme.surfaceColorAtElevation(1.dp)
    }
    val rowModifier = modifier
        .fillMaxWidth()
        .heightIn(min = 60.dp)
        .background(backgroundColor)
        .let {
            if (rowSemantics != null) {
                it.semantics(mergeDescendants = true, properties = rowSemantics)
            } else {
                it
            }
        }
        .let {
            if (onClick != null) {
                it.pressFeedbackClickable(
                    interactionSource = interactionSource,
                    onClick = onClick,
                    enabled = enabled,
                    role = role
                )
            } else {
                it
            }
        }
        .padding(horizontal = Dimens.spaceM, vertical = 14.dp)

    if (belowContent == null) {
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreferenceRowText(
                title = title,
                summary = summary,
                modifier = Modifier.weight(1f),
                leadingContent = leadingContent
            )
            trailing()
        }
    } else {
        Column(
            modifier = rowModifier,
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spaceM),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PreferenceRowText(
                    title = title,
                    summary = summary,
                    modifier = Modifier.weight(1f),
                    leadingContent = leadingContent
                )
                trailing()
            }
            belowContent()
        }
    }
}

@Composable
private fun PreferenceRowText(
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null
) {
    leadingContent?.invoke()
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PreferenceRowLeadingIcon(
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    imageVector: ImageVector? = null,
    painter: Painter? = null,
    contentDescription: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    iconTint: Color = MaterialTheme.colorScheme.onSurface
) {
    val iconSize = 20.dp
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        if (imageVector != null) {
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = iconModifier.size(iconSize)
            )
        } else if (painter != null) {
            Icon(
                painter = painter,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = iconModifier.size(iconSize)
            )
        }
    }
}
