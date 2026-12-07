package com.enaboapps.switchify.service.scanning

import android.content.Context
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.service.techniques.AccessTechnique.Technique
import org.json.JSONObject

internal class AppScanTechniqueSettings(context: Context) : AppScanTechniquePolicy {
    private val preferences = PreferenceManager(context)

    fun rules(): Map<String, Technique> = decode(preferences.getStringValue(
        PreferenceManager.PREFERENCE_KEY_APP_SCAN_TECHNIQUES, "{}"
    ))

    override fun techniqueFor(packageName: String): Technique? = rules()[packageName]

    fun setRule(packageName: String, technique: Technique?) {
        if (packageName.isBlank() || technique != null && technique !in Technique.SCAN_TECHNIQUES) return
        val updated = rules().mapValues { it.value.storedValue }.toMutableMap()
        if (technique == null) updated.remove(packageName) else updated[packageName] = technique.storedValue
        preferences.setStringValue(PreferenceManager.PREFERENCE_KEY_APP_SCAN_TECHNIQUES, JSONObject(updated).toString())
    }

    companion object {
        fun decode(value: String): Map<String, Technique> = runCatching {
            val json = JSONObject(value)
            json.keys().asSequence().mapNotNull { key ->
                val technique = Technique.fromStored(json.optString(key))?.takeIf { it in Technique.SCAN_TECHNIQUES }
                if (key.isNotBlank() && technique != null) key to technique else null
            }.toMap()
        }.getOrDefault(emptyMap())
    }
}
