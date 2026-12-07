package com.enaboapps.switchify.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState

@Composable
fun PreferenceSwitch(
    titleResId: Int,
    summaryResId: Int,
    explanationResId: Int? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    PreferenceComponentBase(
        titleResId = titleResId,
        summaryResId = summaryResId,
        explanationResId = explanationResId,
        onClick = if (enabled) {
            { onCheckedChange(!checked) }
        } else {
            null
        },
        role = Role.Switch,
        rowSemantics = {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
        },
        trailing = {
            SwitchifyToggle(
                checked = checked,
                enabled = enabled,
            )
        }
    )
}
