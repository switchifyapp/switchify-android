package com.enaboapps.switchify.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.auth.repository.AuthRepository
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.components.ActionButton
import com.enaboapps.switchify.components.BaseView
import com.enaboapps.switchify.components.Panel
import com.enaboapps.switchify.components.Picker
import com.enaboapps.switchify.components.PreferenceSwitch
import com.enaboapps.switchify.components.ScrollableView
import com.enaboapps.switchify.components.Section
import com.enaboapps.switchify.components.SwitchifyTextField
import com.enaboapps.switchify.theme.Dimens
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger
import com.enaboapps.switchify.utils.TelemetryConsent

@Composable
fun UserFeedbackScreen(navController: NavController) {
    var submitted by remember { mutableStateOf(false) }

    BaseView(
        titleResId = R.string.screen_title_feedback,
        navController = navController,
        enableScroll = false
    ) {
        ScrollableView {
            if (submitted) {
                FeedbackSent(onDone = { navController.popBackStack() })
            } else {
                FeedbackForm(onSubmitted = { submitted = true })
            }
        }
    }
}

@Composable
private fun FeedbackForm(onSubmitted: () -> Unit) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val resources = LocalResources.current
    val preferenceManager = remember(context) { PreferenceManager(context) }

    var feedbackType by remember { mutableStateOf(FeedbackType.SUGGESTION) }
    var feedbackText by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var telemetryEnabled by remember { mutableStateOf(preferenceManager.isTelemetryEnabled()) }

    LaunchedEffect(Unit) {
        val authRepository = AuthRepository.instance
        if (authRepository.isUserSignedIn()) {
            authRepository.getCurrentUser()?.email?.let { contactEmail = it }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.feedback_intro),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = Dimens.spaceXs,
                end = Dimens.spaceXs,
                bottom = Dimens.spaceL
            )
        )

        if (!telemetryEnabled) {
            Section(titleResId = R.string.feedback_sharing_section) {
                PreferenceSwitch(
                    titleResId = R.string.settings_title_telemetry,
                    summaryResId = R.string.feedback_sharing_summary,
                    explanationResId = R.string.settings_explanation_telemetry,
                    checked = false,
                    onCheckedChange = { enabled ->
                        TelemetryConsent.setEnabled(preferenceManager, enabled)
                        telemetryEnabled = enabled
                    }
                )
            }
        }

        Section(titleResId = R.string.feedback_details_section) {
            Picker(
                titleResId = R.string.feedback_type_section,
                selectedItem = feedbackType,
                items = FeedbackType.entries,
                onItemSelected = { feedbackType = it },
                itemToString = { resources.getString(it.titleResId) },
                itemDescription = { resources.getString(it.descriptionResId) }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceM)) {
            SwitchifyTextField(
                value = feedbackText,
                onValueChange = { feedbackText = it },
                label = { Text(stringResource(R.string.feedback_text_label)) },
                placeholder = { Text(stringResource(R.string.feedback_text_placeholder)) },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    keyboardType = KeyboardType.Text
                ),
                minLines = 5,
                maxLines = 10,
                singleLine = false,
                modifier = Modifier.fillMaxWidth()
            )

            SwitchifyTextField(
                value = contactEmail,
                onValueChange = { contactEmail = it },
                label = { Text(stringResource(R.string.feedback_email_label)) },
                placeholder = { Text(stringResource(R.string.feedback_email_placeholder)) },
                supportingText = { Text(stringResource(R.string.feedback_email_supporting)) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        ActionButton(
            textResId = R.string.feedback_submit,
            onClick = {
                submitFeedback(feedbackType, feedbackText.trim(), contactEmail.trim())
                onSubmitted()
            },
            enabled = telemetryEnabled && feedbackText.isNotBlank(),
            applyPadding = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Dimens.spaceL)
        )
    }
}

@Composable
private fun FeedbackSent(onDone: () -> Unit) {
    Panel(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spaceL),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceM)
        ) {
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)
            ) {
                Text(
                    text = stringResource(R.string.feedback_success_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.feedback_success_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center
                )
            }
            ActionButton(
                textResId = R.string.button_done,
                onClick = onDone,
                applyPadding = false,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun submitFeedback(feedbackType: FeedbackType, feedbackText: String, contactEmail: String) {
    Logger.log(
        event = LogEvent.UserFeedbackSubmitted,
        data = buildMap {
            put("feedback_type", feedbackType.name.lowercase())
            put("has_contact_email", contactEmail.isNotBlank())
            put("feedback_text", feedbackText)
            if (contactEmail.isNotBlank()) put("contact_email", contactEmail)
            put("is_bug_report", feedbackType == FeedbackType.BUG_REPORT)
        }
    )
}

enum class FeedbackType(val titleResId: Int, val descriptionResId: Int) {
    BUG_REPORT(R.string.feedback_type_bug_report, R.string.feedback_type_bug_description),
    FEATURE_REQUEST(R.string.feedback_type_feature_request, R.string.feedback_type_feature_description),
    SUGGESTION(R.string.feedback_type_suggestion, R.string.feedback_type_suggestion_description),
    OTHER(R.string.feedback_type_other, R.string.feedback_type_other_description)
}
