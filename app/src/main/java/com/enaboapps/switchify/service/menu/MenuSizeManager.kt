package com.enaboapps.switchify.service.menu

import android.content.Context
import com.enaboapps.switchify.backend.preferences.PreferenceManager

/**
 * Manager class responsible for determining the appropriate menu item sizes
 * based on device characteristics and user preferences
 */
object MenuSizeManager {

    /**
     * Reads the user's menu-size scale (percent) from preferences. Defaults to
     * 100 (no scaling) so existing users see no change.
     */
    private fun currentScale(context: Context): Int =
        PreferenceManager(context).getIntegerValue(
            PreferenceManager.PREFERENCE_KEY_MENU_SIZE_SCALE,
            100
        )

    /**
     * Determines the appropriate content-item size variant across four tiers
     * of screen width:
     *   < 360 dp  — compact phone
     *   360–599   — standard phone
     *   600–839   — tablet
     *   ≥ 840     — large tablet / unfolded foldable
     *
     * Each tier has its own item dimensions and preferred items-per-page
     * count, read by [com.enaboapps.switchify.service.menu.MenuView.createMenuPages]
     * and the customization screen.
     */
    fun getItemSizeVariant(context: Context): MenuSizeVariant {
        val swdp = context.resources.configuration.smallestScreenWidthDp
        return when {
            swdp < 360 -> MenuSizeVariant.PHONE_COMPACT
            swdp < 600 -> MenuSizeVariant.PHONE
            swdp < 840 -> MenuSizeVariant.TABLET
            else -> MenuSizeVariant.TABLET_LARGE
        }
    }

    /**
     * Gets the MenuItemSize for the main list rows
     * @param context The context to determine device characteristics
     * @return The appropriate MenuItemSize for content items
     */
    fun getItemSize(context: Context): MenuItemSize {
        val variant = getItemSizeVariant(context)
        return MenuSizes.getSizeForVariant(variant).scaledBy(currentScale(context))
    }
}
