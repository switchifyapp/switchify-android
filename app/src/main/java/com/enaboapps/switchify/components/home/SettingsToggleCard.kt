package com.enaboapps.switchify.components.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.enaboapps.switchify.R
import com.enaboapps.switchify.components.DefaultChevron
import com.enaboapps.switchify.components.PreferenceRowLeadingIcon
import com.enaboapps.switchify.components.PreferenceRowScaffold

@Composable
fun SettingsToggleCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PreferenceRowScaffold(
        title = stringResource(R.string.screen_title_settings),
        summary = stringResource(R.string.screen_summary_settings),
        modifier = modifier,
        onClick = onClick,
        leadingContent = {
            PreferenceRowLeadingIcon(imageVector = Icons.Rounded.Settings)
        }
    ) {
        DefaultChevron()
    }
}
