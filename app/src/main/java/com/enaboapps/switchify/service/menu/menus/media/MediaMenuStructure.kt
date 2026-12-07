package com.enaboapps.switchify.service.menu.menus.media

import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.actions.AudioActionManager
import com.enaboapps.switchify.service.actions.MediaPlaybackState
import com.enaboapps.switchify.service.menu.MenuItem
import com.enaboapps.switchify.service.menu.MenuManager
import com.enaboapps.switchify.service.menu.structure.MenuConstants
import com.enaboapps.switchify.service.menu.structure.MenuId
import com.enaboapps.switchify.service.menu.structure.MenuItemRegistry

class MediaMenuStructure {
    fun buildItems(): List<MenuItem> = listOfNotNull(
        MenuItemRegistry.getDefinition(MenuId.MEDIA_CONTROL, MenuConstants.ItemIds.Media.PLAY_PAUSE)?.let { def ->
            val active = AudioActionManager.playbackState() == MediaPlaybackState.ACTIVE
            MenuItem(
                id = def.id,
                labelResource = if (active) R.string.menu_item_media_pause else R.string.menu_item_media_play,
                descriptionResource = def.descriptionResource,
                drawableId = if (active) R.drawable.ic_pause else R.drawable.ic_play,
                action = { AudioActionManager.togglePlayback() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.MEDIA_CONTROL, MenuConstants.ItemIds.Media.PREVIOUS_TRACK)?.let { def ->
            MenuItem(
                definition = def,
                closeOnSelect = false,
                action = { AudioActionManager.previousTrack() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.MEDIA_CONTROL, MenuConstants.ItemIds.Media.NEXT_TRACK)?.let { def ->
            MenuItem(
                definition = def,
                closeOnSelect = false,
                action = { AudioActionManager.nextTrack() }
            )
        },
        MenuItemRegistry.getDefinition(MenuId.MEDIA_CONTROL, MenuConstants.ItemIds.Media.VOLUME_CONTROL)?.let { def ->
            MenuItem(
                definition = def,
                isLinkToMenu = true,
                action = { MenuManager.getInstance().openMenu(MenuId.VOLUME_CONTROL) }
            )
        }
    )
}
