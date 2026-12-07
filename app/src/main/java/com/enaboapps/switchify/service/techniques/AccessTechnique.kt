package com.enaboapps.switchify.service.techniques

import android.content.Context
import androidx.annotation.StringRes
import com.enaboapps.switchify.R
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.utils.Resources

/**
 * This interface is used to observe the access technique
 */
interface AccessTechniqueObserver {
    /**
     * This function is called when the access technique is changed
     * @param accessTechnique The access technique now in use
     */
    fun onAccessTechniqueChanged(accessTechnique: AccessTechnique.Technique)
}

/**
 * This object is used to manage the access technique
 */
object AccessTechnique {
    @Volatile
    private var currentTechnique: Technique = Technique.ITEM_SCAN
    @Volatile
    private var temporaryTechniqueActive = false
    private var preferenceManager: PreferenceManager? = null
    var observer: AccessTechniqueObserver? = null

    fun init(context: Context) {
        preferenceManager = PreferenceManager(context)
        loadCurrentTechnique()
    }

    /**
     * The access techniques. [storedValue] is the string held in preferences, app scan rules and telemetry.
     */
    enum class Technique(
        val storedValue: String,
        @StringRes val nameRes: Int,
        @StringRes val descriptionRes: Int
    ) {
        POINT_SCAN("point_scan", R.string.access_technique_point_scan, R.string.access_technique_desc_point_scan),
        RADAR("radar", R.string.access_technique_radar, R.string.access_technique_desc_radar),

        /** Sequentially scanning the items on the screen */
        ITEM_SCAN("item_scan", R.string.access_technique_item_scan, R.string.access_technique_desc_item_scan),
        MENU("menu", R.string.unknown, R.string.unknown);

        companion object {
            /** The techniques a user can choose to scan with, in the order they are offered. */
            val SCAN_TECHNIQUES = listOf(ITEM_SCAN, POINT_SCAN, RADAR)

            /** Older versions stored Point Scan as "cursor". */
            private const val LEGACY_POINT_SCAN = "cursor"

            /**
             * The one place a stored technique value is read, so the legacy alias is handled once.
             * Returns null for a missing or unknown value so the caller chooses the fallback.
             */
            fun fromStored(stored: String?): Technique? =
                if (stored == LEGACY_POINT_SCAN) POINT_SCAN else entries.firstOrNull { it.storedValue == stored }
        }
    }

    /**
     * This function is used to get the current technique
     * @return The current technique
     */
    fun getCurrentTechnique(): Technique = currentTechnique

    fun getName(accessTechnique: Technique): String = Resources.getString(accessTechnique.nameRes)

    fun getDescription(accessTechnique: Technique): String =
        Resources.getString(accessTechnique.descriptionRes)

    /**
     * This function is used to set the current technique
     * @param value The access technique
     */
    fun setCurrentTechnique(value: Technique) {
        val changed = currentTechnique != value
        temporaryTechniqueActive = false
        currentTechnique = value
        if (changed) observer?.onAccessTechniqueChanged(value)
        saveCurrentTechnique()
    }

    internal fun setTemporaryTechnique(value: Technique) {
        if (currentTechnique == value && temporaryTechniqueActive) return
        val changed = currentTechnique != value
        currentTechnique = value
        temporaryTechniqueActive = true
        if (changed) observer?.onAccessTechniqueChanged(value)
    }

    internal fun restoreTemporaryTechnique(value: Technique) {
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
    fun getStoredTechnique(): Technique? = Technique.fromStored(
        preferenceManager?.getStringValue(PreferenceManager.PREFERENCE_KEY_ACCESS_TECHNIQUE)
    )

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
            currentTechnique = Technique.fromStored(storedType) ?: Technique.ITEM_SCAN
            // Only a new user's empty value is saved, so a value from a newer version is not overwritten
            if (storedType.isEmpty()) saveCurrentTechnique()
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
                currentTechnique.storedValue
            )
        }
    }

}
