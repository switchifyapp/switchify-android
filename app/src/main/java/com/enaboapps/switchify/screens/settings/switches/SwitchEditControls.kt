package com.enaboapps.switchify.screens.settings.switches

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.enaboapps.switchify.R
import com.enaboapps.switchify.components.ActionButton
import com.enaboapps.switchify.components.ActionButtonType
import com.enaboapps.switchify.components.SwitchifyAlertDialog

/**
 * Save and delete buttons shown under the add and edit switch screens. Delete is shown only
 * when [onDelete] is given, which is when an existing switch is being edited.
 */
@Composable
internal fun SwitchEditBottomBar(
    onSave: () -> Unit,
    onDelete: (() -> Unit)?,
    saveEnabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActionButton(
            textResId = R.string.button_save,
            enabled = saveEnabled,
            onClick = onSave,
            modifier = Modifier.weight(1f),
            applyPadding = false
        )
        if (onDelete != null) {
            ActionButton(
                textResId = R.string.button_delete,
                type = ActionButtonType.DESTRUCTIVE,
                onClick = onDelete,
                modifier = Modifier.weight(1f),
                applyPadding = false
            )
        }
    }
}

@Composable
internal fun DeleteSwitchDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    SwitchifyAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_title_delete)) },
        text = { Text(stringResource(R.string.dialog_message_delete)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.button_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.button_cancel))
            }
        }
    )
}
