package com.enaboapps.switchify.screens.account

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private var settingsCleared = false

    private fun viewModel(actionResult: Result<Unit>) = AccountViewModel(
        signOutUser = { actionResult },
        deleteUser = { actionResult },
        clearLocalSettings = { settingsCleared = true }
    )

    private val failure = Result.failure<Unit>(IOException("offline"))

    @Test
    fun failedDeleteKeepsSettings() {
        val viewModel = viewModel(failure)
        viewModel.deleteAccount(LocalSettingsChoice.CLEAR)
        assertEquals(false, settingsCleared)
        assertEquals(AccountActionOutcome.DELETE_FAILED, viewModel.outcome.value)
    }

    @Test
    fun successfulDeleteClearsSettingsWhenAsked() {
        val viewModel = viewModel(Result.success(Unit))
        viewModel.deleteAccount(LocalSettingsChoice.CLEAR)
        assertEquals(true, settingsCleared)
        assertEquals(AccountActionOutcome.DELETED, viewModel.outcome.value)
    }

    @Test
    fun successfulDeleteKeepsSettingsWhenAsked() {
        viewModel(Result.success(Unit)).deleteAccount(LocalSettingsChoice.KEEP)
        assertEquals(false, settingsCleared)
    }

    @Test
    fun failedSignOutKeepsSettings() {
        val viewModel = viewModel(failure)
        viewModel.signOut(LocalSettingsChoice.CLEAR)
        assertEquals(false, settingsCleared)
        assertEquals(AccountActionOutcome.SIGN_OUT_FAILED, viewModel.outcome.value)
    }

    @Test
    fun successfulSignOutClearsSettingsWhenAsked() {
        val viewModel = viewModel(Result.success(Unit))
        viewModel.signOut(LocalSettingsChoice.CLEAR)
        assertEquals(true, settingsCleared)
        assertEquals(AccountActionOutcome.SIGNED_OUT, viewModel.outcome.value)
    }

    @Test
    fun handledOutcomeIsCleared() {
        val viewModel = viewModel(failure)
        viewModel.signOut(LocalSettingsChoice.KEEP)
        viewModel.outcomeHandled()
        assertNull(viewModel.outcome.value)
    }
}
