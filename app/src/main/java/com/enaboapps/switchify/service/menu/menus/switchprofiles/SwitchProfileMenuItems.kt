package com.enaboapps.switchify.service.menu.menus.switchprofiles

import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.core.ServiceCore
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.switches.profiles.SwitchProfileConfirmationMode
import com.enaboapps.switchify.switches.profiles.SwitchProfileRepository

/** One item per switch profile; selecting an inactive one starts its confirmation. */
suspend fun loadSwitchProfileItems(accessibilityService: SwitchifyAccessibilityService): List<MenuItem> {
    val repository = SwitchProfileRepository.getInstance(accessibilityService)
    repository.initialize()
    val activeProfileId = repository.document.value.activeProfileId
    return repository.profiles().map { profile ->
        val active = profile.id == activeProfileId
        MenuItem(
            id = "switch_profile_${profile.id}",
            userProvidedText = profile.name,
            descriptionResource = if (active) {
                R.string.switch_profile_status_active
            } else {
                R.string.switch_profile_menu_test_and_activate
            },
            drawableId = R.drawable.ic_hand_switch_press,
            circleText = if (active) "✓" else null,
            closeOnSelect = false,
            action = {
                if (!active) {
                    ServiceCore.getSwitchProfileActivationCoordinator()
                        ?.begin(profile.id, SwitchProfileConfirmationMode.MENU)
                }
            }
        )
    }
}

/** Activate or cancel, where activating only accepts a scanning selection. */
fun switchProfileConfirmationItems(
    accessibilityService: SwitchifyAccessibilityService,
    profileName: String
): List<MenuItem> = listOf(
    MenuItem(
        id = "activate_switch_profile",
        userProvidedText = accessibilityService.getString(
            R.string.switch_profile_confirmation_activate,
            profileName
        ),
        descriptionResource = R.string.switch_profile_confirmation_activate_description,
        drawableId = R.drawable.ic_confirm,
        closeOnSelect = false,
        requiresScanningSelection = true,
        onRejectedTouchSelection = {
            ServiceCore.getSwitchProfileActivationCoordinator()?.repeatMenuPrompt()
        },
        action = {
            ServiceCore.getSwitchProfileActivationCoordinator()?.confirmFromMenu()
        }
    ),
    MenuItem(
        id = "cancel_switch_profile_activation",
        labelResource = R.string.menu_item_cancel,
        descriptionResource = R.string.switch_profile_confirmation_cancel_description,
        drawableId = R.drawable.ic_cancel,
        closeOnSelect = false,
        action = {
            ServiceCore.getSwitchProfileActivationCoordinator()?.cancel()
        }
    )
)
