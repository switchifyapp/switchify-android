package com.enaboapps.switchify.service.menu.menus.system

import android.content.ActivityNotFoundException
import android.content.Intent
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.actions.AudioActionManager
import com.enaboapps.switchify.service.actions.GlobalActionManager
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.MenuManager
import com.enaboapps.switchify.service.menu.structure.MenuConstants
import com.enaboapps.switchify.service.menu.structure.MenuId
import com.enaboapps.switchify.service.menu.structure.MenuItemRegistry
import com.enaboapps.switchify.service.screenshot.ScreenshotManager
import com.enaboapps.switchify.service.window.MessageSeverity
import com.enaboapps.switchify.service.window.ServiceMessageHUD

class SystemMenuStructure(private val accessibilityService: SwitchifyAccessibilityService) {

    private val openVolumeControlMenu: MenuItem? =
        MenuItemRegistry.getDefinition(MenuId.DEVICE, MenuConstants.ItemIds.Device.VOLUME_CONTROL)?.let { def ->
            MenuItem(
                definition = def,
                isLinkToMenu = true,
                action = { MenuManager.getInstance().openMenu(MenuId.VOLUME_CONTROL) }
            )
        }

    fun buildDeviceItems(): List<MenuItem> = listOfNotNull(
        MenuItemRegistry.getDefinition(MenuId.DEVICE, MenuConstants.ItemIds.Device.RECENT_APPS)?.let { def ->
            MenuItem(
                definition = def,
                action = { GlobalActionManager.openRecents() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.DEVICE, MenuConstants.ItemIds.Device.NOTIFICATIONS)?.let { def ->
            MenuItem(
                definition = def,
                action = { GlobalActionManager.openNotifications() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.DEVICE, MenuConstants.ItemIds.Device.OPEN_ASSISTANT)?.let { def ->
            MenuItem(
                definition = def,
                action = {
                    val intent = Intent(Intent.ACTION_VOICE_COMMAND)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    try {
                        accessibilityService.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        showAssistantUnavailable()
                    } catch (_: SecurityException) {
                        showAssistantUnavailable()
                    }
                }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.DEVICE, MenuConstants.ItemIds.Device.QUICK_SETTINGS)?.let { def ->
            MenuItem(
                definition = def,
                action = { GlobalActionManager.openQuickSettings() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.DEVICE, MenuConstants.ItemIds.Device.LOCK_SCREEN)?.let { def ->
            MenuItem(
                definition = def,
                action = { GlobalActionManager.lockScreen() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.DEVICE, MenuConstants.ItemIds.Device.POWER_DIALOG)?.let { def ->
            MenuItem(
                definition = def,
                action = { GlobalActionManager.openPowerDialog() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.DEVICE, MenuConstants.ItemIds.Device.TAKE_SCREENSHOT)?.let { def ->
            MenuItem(
                definition = def,
                action = {
                    ScreenshotManager.takeScreenshotAndSave(
                        accessibilityService = accessibilityService,
                        context = accessibilityService.applicationContext
                    )
                }
            )
        },
        openVolumeControlMenu
    )

    fun buildVolumeControlItems(): List<MenuItem> = listOfNotNull(
        MenuItemRegistry.getDefinition(MenuId.VOLUME_CONTROL, MenuConstants.ItemIds.Volume.VOLUME_UP)?.let { def ->
            MenuItem(
                definition = def,
                closeOnSelect = false,
                action = { AudioActionManager.volumeUp() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.VOLUME_CONTROL, MenuConstants.ItemIds.Volume.VOLUME_DOWN)?.let { def ->
            MenuItem(
                definition = def,
                closeOnSelect = false,
                action = { AudioActionManager.volumeDown() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.VOLUME_CONTROL, MenuConstants.ItemIds.Volume.FULL_VOLUME)?.let { def ->
            MenuItem(
                definition = def,
                closeOnSelect = false,
                action = { AudioActionManager.setFullVolume() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.VOLUME_CONTROL, MenuConstants.ItemIds.Volume.MUTE)?.let { def ->
            MenuItem(
                definition = def,
                closeOnSelect = false,
                action = { AudioActionManager.mute() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.VOLUME_CONTROL, MenuConstants.ItemIds.Volume.HALF_VOLUME)?.let { def ->
            MenuItem(
                definition = def,
                closeOnSelect = false,
                action = { AudioActionManager.setHalfVolume() }
            )
        }
    )

    private fun showAssistantUnavailable() {
        ServiceMessageHUD.instance.showMessage(
            R.string.hud_assistant_unavailable,
            ServiceMessageHUD.MessageType.DISAPPEARING,
            severity = MessageSeverity.Warning
        )
    }
}