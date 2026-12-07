package com.enaboapps.switchify.service.scanning

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.enaboapps.switchify.backend.preferences.PreferenceManager
import com.enaboapps.switchify.service.techniques.AccessTechnique.Technique
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AppScanRulesTest {
    @Test fun preferencesSurviveReloadAndRemoveOnlyTheChosenRule() {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "app_scan_rules_${UUID.randomUUID()}"
        val prefs = base.getSharedPreferences(name, Context.MODE_PRIVATE)
        val context = object : ContextWrapper(base) {
            override fun createDeviceProtectedStorageContext(): Context = this
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = prefs
        }
        try {
            val settings = AppScanTechniqueSettings(context)
            assertTrue(settings.rules().isEmpty())
            settings.setRule("com.android.chrome", Technique.RADAR)
            settings.setRule("com.android.settings", Technique.ITEM_SCAN)
            val restored = AppScanTechniqueSettings(context)
            assertEquals(Technique.RADAR, restored.techniqueFor("com.android.chrome"))
            restored.setRule("com.android.chrome", null)
            assertNull(settings.techniqueFor("com.android.chrome"))
            assertEquals(Technique.ITEM_SCAN, settings.techniqueFor("com.android.settings"))
            val stored = JSONObject(prefs.getString(PreferenceManager.PREFERENCE_KEY_APP_SCAN_TECHNIQUES, null).orEmpty())
            assertEquals("item_scan", stored.getString("com.android.settings"))
        } finally {
            base.deleteSharedPreferences(name)
        }
    }
}
