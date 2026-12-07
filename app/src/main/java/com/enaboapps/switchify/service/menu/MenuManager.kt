package com.enaboapps.switchify.service.menu

import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.core.ServiceCore
import com.enaboapps.switchify.service.gestures.GesturePoint
import com.enaboapps.switchify.service.gestures.visuals.GestureTargetIndicatorController
import com.enaboapps.switchify.service.gestures.visuals.GestureTargetIndicatorOwner
import com.enaboapps.switchify.service.gestures.visuals.GestureTargetPoint
import com.enaboapps.switchify.service.menu.menus.actions.accessibilityActionItems
import com.enaboapps.switchify.service.menu.menus.switchprofiles.switchProfileConfirmationItems
import com.enaboapps.switchify.service.menu.structure.MenuId
import com.enaboapps.switchify.service.menu.structure.MenuUserItemsHelper
import com.enaboapps.switchify.service.scanning.ScanningManager
import com.enaboapps.switchify.service.techniques.nodes.NodeActionTarget
import com.enaboapps.switchify.service.techniques.nodes.NodeActionLocator
import com.enaboapps.switchify.service.techniques.nodes.AccessibilityActionCoordinator
import com.enaboapps.switchify.service.techniques.nodes.AndroidNodeActionResolver
import com.enaboapps.switchify.switches.profiles.SwitchProfileActivationCancelReason
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger

/**
 * This class manages the menu
 */
class MenuManager {
    companion object {
        private var instance: MenuManager? = null

        /**
         * This function gets the instance of the menu manager
         */
        fun getInstance(): MenuManager {
            if (instance == null) {
                instance = MenuManager()
            }
            return instance!!
        }
    }

    private var gestureTargetIndicator: GestureTargetIndicatorController? = null

    /**
     * The scanning manager
     */
    private var scanningManager: ScanningManager? = null

    /**
     * The accessibility service
     */
    private var accessibilityService: SwitchifyAccessibilityService? = null

    private var accessibilityActionCoordinator: AccessibilityActionCoordinator? = null

    /**
     * The menu hierarchy
     */
    var menuHierarchy: MenuHierarchy? = null

    /**
     * This function sets up the menu manager
     * @param scanningManager The scanning manager
     * @param accessibilityService The accessibility service
     */
    fun setup(
        scanningManager: ScanningManager,
        accessibilityService: SwitchifyAccessibilityService,
        gestureTargetIndicator: GestureTargetIndicatorController
    ) {
        this.scanningManager = scanningManager
        menuHierarchy = MenuHierarchy(scanningManager)
        this.accessibilityService = accessibilityService
        this.gestureTargetIndicator = gestureTargetIndicator
        accessibilityActionCoordinator?.cancel()
        accessibilityActionCoordinator = AccessibilityActionCoordinator(
            scope = accessibilityService.getServiceScope(),
            resolver = AndroidNodeActionResolver(accessibilityService, accessibilityService),
            menuActions = AndroidAccessibilityActionMenuActions(
                openMenu = ::openResolvedAccessibilityActionsMenu,
                replaceMenu = ::replaceResolvedAccessibilityActionsMenu,
                showMain = ::rebuildMainMenuWithoutAccessibilityActions,
                closeMenus = ::closeMenuHierarchy
            )
        )
    }

    fun switchToPointScan() {
        scanningManager?.setPointScanType()
    }

    fun switchToRadar() {
        scanningManager?.setRadarType()
    }

    fun switchToItemScan() {
        scanningManager?.setItemScanType()
    }

    /**
     * Opens [menuId] built from current state. Menus that need arguments have their own open function.
     */
    fun openMenu(menuId: MenuId) {
        val service = serviceOrNull() ?: return
        val buildItems = menuId.buildItems
        if (buildItems == null) {
            android.util.Log.w("MenuManager", "Ignoring request to open ${menuId.storedId}: it needs arguments")
            return
        }
        openMenu(Menu(service, menuId, buildItems(service), menuId.buildLeadingItems(service)).build())
    }

    internal fun openAccessibilityActionsMenu(locator: NodeActionLocator) {
        accessibilityActionCoordinator?.open(locator)
    }

    internal fun selectAccessibilityAction(target: NodeActionTarget, actionId: Int) {
        accessibilityActionCoordinator?.select(target, actionId)
    }

    private fun openResolvedAccessibilityActionsMenu(target: NodeActionTarget) {
        openMenu(accessibilityActionsMenu(serviceOrNull() ?: return, target).build())
    }

    private fun replaceResolvedAccessibilityActionsMenu(target: NodeActionTarget) {
        menuHierarchy?.replaceTopMenu(accessibilityActionsMenu(serviceOrNull() ?: return, target).build())
    }

    private fun accessibilityActionsMenu(service: SwitchifyAccessibilityService, target: NodeActionTarget) =
        Menu(service, MenuId.ACCESSIBILITY_ACTIONS, accessibilityActionItems(target))

    private fun rebuildMainMenuWithoutAccessibilityActions() {
        val service = serviceOrNull() ?: return
        val mainItems = MenuId.MAIN.buildItems?.invoke(service) ?: return
        menuHierarchy?.replaceAllMenus(Menu(service, MenuId.MAIN, mainItems).build())
    }

    internal fun cancelAccessibilityActionResolution() {
        accessibilityActionCoordinator?.cancel()
    }

    internal fun cleanupAccessibilityActions() {
        accessibilityActionCoordinator?.cancel()
        accessibilityActionCoordinator = null
    }

    internal fun cleanup() {
        cleanupAccessibilityActions()
        MenuUserItemsHelper.clearCache()
        menuHierarchy?.dispose()
        menuHierarchy = null
        scanningManager = null
        accessibilityService = null
        gestureTargetIndicator = null
    }

    /**
     * Returns the bound accessibility service, or null once [cleanup] has run so
     * late menu requests no-op instead of crashing the service process.
     */
    private fun serviceOrNull(): SwitchifyAccessibilityService? {
        val service = accessibilityService
        if (service == null) {
            android.util.Log.w("MenuManager", "Ignoring menu request: accessibility service is not bound")
        }
        return service
    }

    fun openSwitchProfileConfirmationMenu(profileName: String) {
        val service = serviceOrNull() ?: return
        openMenu(
            Menu(
                service,
                MenuId.SWITCH_PROFILE_CONFIRMATION,
                switchProfileConfirmationItems(service, profileName)
            ).build()
        )
    }

    fun dismissSwitchProfileConfirmationMenu() {
        if (getCurrentMenuView()?.menuId == MenuId.SWITCH_PROFILE_CONFIRMATION) {
            menuHierarchy?.popMenu()
        }
    }

    /**
     * This function opens the menu
     * @param menu The menu to open
     */
    private fun openMenu(menu: MenuView) {
        menuHierarchy?.let { hierarchy ->
            val point = GesturePoint.getPoint()
            gestureTargetIndicator?.acquire(
                GestureTargetIndicatorOwner.MENU,
                GestureTargetPoint(point.x.toInt(), point.y.toInt())
            )
            hierarchy.openMenu(menu)
        }
    }

    /**
     * This function replaces the current menu with a new menu with a delay
     * @param menu The new menu to replace the current menu with
     */
    fun replaceCurrentMenu(menu: MenuView) {
        menuHierarchy?.popMenu()

        // Wait 300ms before opening the new menu
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            menuHierarchy?.openMenu(menu)
        }, 300)
    }

    /**
     * This function closes the menu hierarchy
     */
    fun closeMenuHierarchy() {
        accessibilityActionCoordinator?.cancel()
        if (getCurrentMenuView()?.menuId == MenuId.SWITCH_PROFILE_CONFIRMATION) {
            ServiceCore.getSwitchProfileActivationCoordinator()?.cancel(
                reason = SwitchProfileActivationCancelReason.MENU_DISMISSED,
                dismissConfirmationMenu = false
            )
        }
        menuHierarchy?.removeAllMenus()

        gestureTargetIndicator?.release(GestureTargetIndicatorOwner.MENU)
    }

    /**
     * Get the current menu view
     * @return The current menu view or null if no menu is open
     */
    fun getCurrentMenuView(): MenuView? {
        return menuHierarchy?.getTopMenu()
    }

    /**
     * Record that a menu was opened
     */
    internal fun notifyMenuOpened(menuView: MenuView) {
        Logger.log(
            LogEvent.MenuOpened,
            data = mapOf(
                "result" to "success",
                "menu_id" to menuView.menuId.storedId
            )
        )
    }

    /**
     * Record that a menu was closed
     */
    internal fun notifyMenuClosed(menuView: MenuView) {
        if (menuView.menuId == MenuId.ACCESSIBILITY_ACTIONS) {
            accessibilityActionCoordinator?.cancel()
        }
        Logger.log(
            LogEvent.MenuClosed,
            data = mapOf(
                "result" to "success",
                "menu_id" to menuView.menuId.storedId
            )
        )
    }
}
