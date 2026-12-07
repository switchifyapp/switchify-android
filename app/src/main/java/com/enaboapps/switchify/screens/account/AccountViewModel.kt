package com.enaboapps.switchify.screens.account

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.enaboapps.switchify.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class LocalSettingsChoice {
    KEEP,
    CLEAR
}

enum class AccountActionOutcome(
    @StringRes val messageResId: Int?,
    val leavesAccountScreen: Boolean
) {
    SIGNED_OUT(messageResId = null, leavesAccountScreen = true),
    SIGN_OUT_FAILED(messageResId = R.string.account_sign_out_failed, leavesAccountScreen = false),
    DELETED(messageResId = R.string.account_deleted, leavesAccountScreen = true),
    DELETE_FAILED(messageResId = R.string.account_delete_failed, leavesAccountScreen = false)
}

class AccountViewModel(
    private val signOutUser: suspend () -> Result<Unit>,
    private val deleteUser: suspend () -> Result<Unit>,
    private val clearLocalSettings: () -> Unit
) : ViewModel() {
    private val _outcome = MutableStateFlow<AccountActionOutcome?>(null)
    val outcome: StateFlow<AccountActionOutcome?> = _outcome.asStateFlow()

    fun signOut(settings: LocalSettingsChoice) {
        runAccountAction(
            action = signOutUser,
            settings = settings,
            success = AccountActionOutcome.SIGNED_OUT,
            failure = AccountActionOutcome.SIGN_OUT_FAILED
        )
    }

    fun deleteAccount(settings: LocalSettingsChoice) {
        runAccountAction(
            action = deleteUser,
            settings = settings,
            success = AccountActionOutcome.DELETED,
            failure = AccountActionOutcome.DELETE_FAILED
        )
    }

    fun outcomeHandled() {
        _outcome.value = null
    }

    // Settings are cleared only after the action succeeds, so a failed sign-out
    // or delete never leaves the user with an account but no settings.
    private fun runAccountAction(
        action: suspend () -> Result<Unit>,
        settings: LocalSettingsChoice,
        success: AccountActionOutcome,
        failure: AccountActionOutcome
    ) {
        viewModelScope.launch {
            _outcome.value = action().fold(
                onSuccess = {
                    when (settings) {
                        LocalSettingsChoice.CLEAR -> clearLocalSettings()
                        LocalSettingsChoice.KEEP -> Unit
                    }
                    success
                },
                onFailure = { failure }
            )
        }
    }
}
