package com.enaboapps.switchify.backend.supabase.models

import kotlinx.serialization.Serializable

@Serializable
data class TypedPreferenceValue(
    val value: String,
    val type: String
)

@Serializable
data class TypedUserPreferences(
    val user_id: String,
    val preferences: Map<String, TypedPreferenceValue>,
    val created_at: String? = null,
    val updated_at: String? = null
)

/** The value types a synced preference can hold. [wireName] is stored in Supabase and must not change. */
enum class PreferenceValueType(val wireName: String) {
    STRING("string"),
    BOOLEAN("boolean"),
    INT("int"),
    LONG("long"),
    FLOAT("float");

    companion object {
        fun fromWireName(wireName: String): PreferenceValueType? =
            entries.firstOrNull { it.wireName == wireName }
    }
}

object PreferenceTypeConverter {
    fun toTypedValue(value: Any): TypedPreferenceValue {
        val type = when (value) {
            is Boolean -> PreferenceValueType.BOOLEAN
            is Int -> PreferenceValueType.INT
            is Long -> PreferenceValueType.LONG
            is Float -> PreferenceValueType.FLOAT
            else -> PreferenceValueType.STRING
        }
        return TypedPreferenceValue(value.toString(), type.wireName)
    }

    /** Returns null when the type is unknown or the value does not parse, so a bad remote value never overwrites a local setting. */
    fun fromTypedValue(typedValue: TypedPreferenceValue): Any? {
        val type = PreferenceValueType.fromWireName(typedValue.type) ?: return null
        return when (type) {
            PreferenceValueType.STRING -> typedValue.value
            PreferenceValueType.BOOLEAN -> typedValue.value.toBooleanStrictOrNull()
            PreferenceValueType.INT -> typedValue.value.toIntOrNull()
            PreferenceValueType.LONG -> typedValue.value.toLongOrNull()
            PreferenceValueType.FLOAT -> typedValue.value.toFloatOrNull()
        }
    }

    fun fromTypedPreferences(typedPrefs: Map<String, TypedPreferenceValue>): Map<String, Any> =
        typedPrefs.mapNotNull { (key, typedValue) ->
            fromTypedValue(typedValue)?.let { key to it }
        }.toMap()

    fun toTypedPreferences(prefs: Map<String, Any>): Map<String, TypedPreferenceValue> {
        return prefs.mapValues { (_, value) -> toTypedValue(value) }
    }
}
