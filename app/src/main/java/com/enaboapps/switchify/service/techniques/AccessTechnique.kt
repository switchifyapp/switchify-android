package com.enaboapps.switchify.service.techniques

import android.content.Context
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.utils.Resources

/**
 * This interface is used to observe the access technique
 */
interface AccessTechniqueObserver {
    /**
     * This function is called when the access technique is changed
     * @param accessTechnique The type of the access technique
     */
    fun onAccessTechniqueChanged(accessTechnique: String)
}

/**
 * This object is used to manage the access technique
 */
object AccessTechnique {
    @Volatile
    private var currentTechnique: String = Technique.ITEM_SCAN
    @Volatile
    private var temporaryTechniqueActive = false
    private var preferenceManager: PreferenceManager? = null
    var observer: AccessTechniqueObserver? = null

    fun init(context: Context) {
        preferenceManager = PreferenceManager(context)
        loadCurrentTechnique()
    }

    /**
     * This enum represents the type of the scanning method
     */
    object Technique {
        const val POINT_SCAN = "point_scan"

        /**
         * This type represents the radar
         */
        const val RADAR = "radar"

        /**
         * This type represents the item scan
         * Sequentially scanning the items on the screen
         */
        const val ITEM_SCAN = "item_scan"

        /**
         * This type represents the menu
         */
        const val MENU = "menu"

        /** Older versions stored Point Scan as "cursor". */
        private const val LEGACY_POINT_SCAN = "cursor"

        /** The one place a stored technique value is read, so the legacy alias is handled once. */
        fun fromStored(stored: String): String = if (stored == LEGACY_POINT_SCAN) POINT_SCAN else stored
    }

    /**
     * This function is used to get the current technique
     * @return The current technique
     */
    fun getCurrentTechnique(): String = currentTechnique

    /**
     * This function gets the name of the access technique
     * @param accessTechnique The type of the access technique
     * @return The name of the access technique
     */
    fun getName(accessTechnique: String): String {
        return when (Technique.fromStored(accessTechnique)) {
            Technique.POINT_SCAN -> Resources.getString(R.string.access_technique_point_scan)
            Technique.RADAR -> Resources.getString(R.string.access_technique_radar)
            Technique.ITEM_SCAN -> Resources.getString(R.string.access_technique_item_scan)
            else -> Resources.getString(R.string.unknown)
        }
    }

    /**
     * This function gets the description of the scanning method
     * @param accessTechnique The type of the scanning method
     * @return The description of the scanning method
     */
    fun getDescription(accessTechnique: String): String {
        return when (Technique.fromStored(accessTechnique)) {
            Technique.POINT_SCAN -> Resources.getString(R.string.access_technique_desc_point_scan)
            Technique.RADAR -> Resources.getString(R.string.access_technique_desc_radar)
            Technique.ITEM_SCAN -> Resources.getString(R.string.access_technique_desc_item_scan)
            else -> Resources.getString(R.string.unknown)
        }
    }

    /**
     * This function is used to set the current technique
     * @param value The type of the access technique
     */
    fun setCurrentTechnique(value: String) {
        val changed = currentTechnique != value
        temporaryTechniqueActive = false
        currentTechnique = value
        if (changed) observer?.onAccessTechniqueChanged(value)
        saveCurrentTechnique()
    }

    internal fun setTemporaryTechnique(value: String) {
        if (currentTechnique == value && temporaryTechniqueActive) return
        val changed = currentTechnique != value
        currentTechnique = value
        temporaryTechniqueActive = true
        if (changed) observer?.onAccessTechniqueChanged(value)
    }

    internal fun restoreTemporaryTechnique(value: String) {
        if (!temporaryTechniqueActive) return
        val changed = currentTechnique != value
        currentTechnique = value
        temporaryTechniqueActive = false
        if (changed) observer?.onAccessTechniqueChanged(value)
    }

    internal fun isTemporaryTechniqueActive(): Boolean = temporaryTechniqueActive

    /**
     * Get the technique stored in preferences (not the current in-memory one)
     * This is useful for getting the underlying technique before switching to MENU
     */
    fun getStoredTechnique(): String? {
        val stored = preferenceManager
            ?.getStringValue(PreferenceManager.PREFERENCE_KEY_ACCESS_TECHNIQUE)
            .orEmpty()
        if (stored.isEmpty()) return null
        return Technique.fromStored(stored)
    }

    /**
     * Reloads the current technique from preferences.
     * Called when configuration changes from the app.
     */
    fun reloadFromPreferences() {
        loadCurrentTechnique()
    }

    /**
     * Loads the current technique from the preferences
     */
    internal fun loadCurrentTechnique() {
        val previousTechnique = currentTechnique
        val wasTemporaryTechniqueActive = temporaryTechniqueActive
        temporaryTechniqueActive = false
        preferenceManager?.let { preferenceManager ->
            val storedType = preferenceManager.getStringValue(
                PreferenceManager.PREFERENCE_KEY_ACCESS_TECHNIQUE
            )
            if (storedType.isNotEmpty()) {
                currentTechnique = Technique.fromStored(storedType)
            } else {
                // Set default technique for new users and save it
                currentTechnique = Technique.ITEM_SCAN
                saveCurrentTechnique()
            }
        }
        if (previousTechnique != currentTechnique || wasTemporaryTechniqueActive) {
            observer?.onAccessTechniqueChanged(currentTechnique)
        }
    }

    /**
     * Saves the current technique to the preferences
     */
    private fun saveCurrentTechnique() {
        if (currentTechnique != Technique.MENU && preferenceManager != null) {
            preferenceManager?.setStringValue(
                PreferenceManager.PREFERENCE_KEY_ACCESS_TECHNIQUE,
                currentTechnique
            )
        }
    }

}
