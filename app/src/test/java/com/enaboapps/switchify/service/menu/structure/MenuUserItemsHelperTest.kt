package com.enaboapps.switchify.service.menu.structure

import com.enaboapps.switchify.service.menu.database.MenuItemConfiguration
import org.junit.Assert.assertEquals
import org.junit.Test

class MenuUserItemsHelperTest {

    private fun userAdded(itemId: String, sourceMenuId: String?) =
        MenuItemConfiguration(MenuId.MAIN.storedId, itemId, position = 0, sourceMenuId = sourceMenuId)

    @Test
    fun storedSourceMenusResolveToTheirDefinitions() {
        val items = MenuUserItemsHelper.userAddedItems(
            listOf(
                userAdded(MenuConstants.ItemIds.Edit.COPY, "edit_menu"),
                userAdded(MenuConstants.ItemIds.Ai.REPLY_DRAFTER, "ai_menu")
            )
        )

        assertEquals(
            listOf(
                MenuId.EDIT to MenuConstants.ItemIds.Edit.COPY,
                MenuId.AI to MenuConstants.ItemIds.Ai.REPLY_DRAFTER
            ),
            items.map { it.sourceMenu to it.definition.id }
        )
    }

    @Test
    fun itemsWhoseSourceOrDefinitionNoLongerExistsAreSkipped() {
        val items = MenuUserItemsHelper.userAddedItems(
            listOf(
                userAdded("pc_switch_forwarding", "main_menu"),
                userAdded(MenuConstants.ItemIds.Edit.COPY, "retired_menu"),
                userAdded(MenuConstants.ItemIds.Edit.COPY, null)
            )
        )

        assertEquals(emptyList<UserAddedMenuItem>(), items)
    }
}
