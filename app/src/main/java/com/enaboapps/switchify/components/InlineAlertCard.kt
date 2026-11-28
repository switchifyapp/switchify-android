package com.enaboapps.switchify.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.enaboapps.switchify.activities.ui.theme.SwitchifyTheme
import com.enaboapps.switchify.theme.Dimens

enum class AlertSeverity { ERROR, WARNING, INFO }

private data class AlertColors(val accent: Color, val tile: Color, val title: Color)

@Composable
private fun colorsFor(severity: AlertSeverity): AlertColors {
    val scheme = MaterialTheme.colorScheme
    return when (severity) {
        AlertSeverity.ERROR -> AlertColors(scheme.error, scheme.errorContainer, scheme.error)
        AlertSeverity.WARNING -> AlertColors(
            SwitchifyTheme.semanticColors.warning,
            scheme.surfaceContainerHigh,
            scheme.onSurface
        )
        AlertSeverity.INFO -> AlertColors(scheme.onSurfaceVariant, scheme.surfaceContainerHigh, scheme.onSurface)
    }
}

@Composable
fun InlineAlertCard(
    severity: AlertSeverity,
    titleResId: Int,
    descriptionResId: Int,
    leadingIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    descriptionArgs: Array<Any>? = null,
    shape: Shape = MaterialTheme.shapes.small
) {
    val colors = colorsFor(severity)
    Panel(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = Dimens.spaceM, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreferenceRowLeadingIcon(
                imageVector = leadingIcon,
                containerColor = colors.tile,
                iconTint = colors.accent
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(titleResId),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.title
                )
                Text(
                    text = if (descriptionArgs != null) {
                        stringResource(descriptionResId, *descriptionArgs)
                    } else {
                        stringResource(descriptionResId)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DefaultChevron()
        }
    }
}
