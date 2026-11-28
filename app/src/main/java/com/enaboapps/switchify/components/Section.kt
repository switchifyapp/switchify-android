package com.enaboapps.switchify.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.enaboapps.switchify.activities.ui.theme.EyebrowTextStyle
import com.enaboapps.switchify.activities.ui.theme.SwitchifyTheme
import com.enaboapps.switchify.theme.Dimens

@Composable
fun Section(
    titleResId: Int,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = Dimens.spaceL)
    ) {
        Text(
            text = stringResource(titleResId).uppercase(),
            style = EyebrowTextStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(horizontal = Dimens.spaceM, vertical = Dimens.spaceXs)
                .semantics { heading() }
        )
        GroupPanel {
            content()
        }
    }
}

@Composable
fun GroupPanel(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    content: @Composable () -> Unit
) {
    Panel(modifier = modifier.fillMaxWidth(), shape = shape) {
        DividedColumn {
            content()
        }
    }
}

@Preview(showBackground = true, name = "Section — eyebrow + panel of rows")
@Composable
private fun SectionPreview() {
    SwitchifyTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "GENERAL",
                style = EyebrowTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = Dimens.spaceM,
                    vertical = Dimens.spaceXs
                )
            )
            Panel(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    PanelListRow(
                        onClick = {},
                        runtimeTitle = "Settings",
                        runtimeSummary = "Configure switches and scanning",
                        leadingIcon = Icons.Rounded.Settings
                    )
                    PanelListRow(
                        onClick = {},
                        runtimeTitle = "Send feedback",
                        runtimeSummary = "Share your thoughts",
                        leadingIcon = Icons.Rounded.Feedback
                    )
                }
            }
        }
    }
}
