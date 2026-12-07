package com.enaboapps.switchify.backend.supabase.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreferenceTypeConverterTest {

    @Test
    fun everyStoredTypeNameParses() {
        assertEquals(PreferenceValueType.STRING, PreferenceValueType.fromWireName("string"))
        assertEquals(PreferenceValueType.BOOLEAN, PreferenceValueType.fromWireName("boolean"))
        assertEquals(PreferenceValueType.INT, PreferenceValueType.fromWireName("int"))
        assertEquals(PreferenceValueType.LONG, PreferenceValueType.fromWireName("long"))
        assertEquals(PreferenceValueType.FLOAT, PreferenceValueType.fromWireName("float"))
    }

    @Test
    fun unknownTypeNameIsNull() {
        assertNull(PreferenceValueType.fromWireName("double"))
    }

    @Test
    fun valuesRoundTripWithTheirStoredTypeNames() {
        val prefs = mapOf<String, Any>(
            "s" to "hello",
            "b" to true,
            "i" to 42,
            "l" to 9_000_000_000L,
            "f" to 1.5f
        )
        val typed = PreferenceTypeConverter.toTypedPreferences(prefs)

        assertEquals(TypedPreferenceValue("hello", "string"), typed["s"])
        assertEquals(TypedPreferenceValue("true", "boolean"), typed["b"])
        assertEquals(TypedPreferenceValue("42", "int"), typed["i"])
        assertEquals(TypedPreferenceValue("9000000000", "long"), typed["l"])
        assertEquals(TypedPreferenceValue("1.5", "float"), typed["f"])
        assertEquals(prefs, PreferenceTypeConverter.fromTypedPreferences(typed))
    }

    @Test
    fun malformedOrUnknownValuesAreSkippedNotZeroed() {
        val typed = mapOf(
            "badInt" to TypedPreferenceValue("abc", "int"),
            "badLong" to TypedPreferenceValue("", "long"),
            "badFloat" to TypedPreferenceValue("x", "float"),
            "badBoolean" to TypedPreferenceValue("yes", "boolean"),
            "unknownType" to TypedPreferenceValue("1", "double"),
            "good" to TypedPreferenceValue("7", "int")
        )

        assertEquals(mapOf<String, Any>("good" to 7), PreferenceTypeConverter.fromTypedPreferences(typed))
    }
}
