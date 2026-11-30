package com.enaboapps.switchify.screens.settings.switches

import android.content.Context
import android.widget.Toast
import androidx.navigation.NavController
import com.enaboapps.switchify.R

internal fun onSwitchSaveResult(success: Boolean, context: Context, navController: NavController) {
    if (success) {
        Toast.makeText(context, R.string.toast_switch_saved, Toast.LENGTH_SHORT).show()
        navController.popBackStack()
    } else {
        Toast.makeText(context, R.string.toast_switch_save_error, Toast.LENGTH_SHORT).show()
    }
}

internal fun onSwitchDeleteResult(success: Boolean, context: Context, navController: NavController) {
    if (success) {
        navController.popBackStack()
    } else {
        Toast.makeText(context, R.string.toast_switch_delete_error, Toast.LENGTH_SHORT).show()
    }
}
