package com.enaboapps.switchify.switches

import com.google.gson.annotations.SerializedName

/** Where a switch's input comes from. [wireValue] is stored in switch files and profiles and must not change. */
enum class SwitchEventKind(val wireValue: String) {
    EXTERNAL("external"),
    CAMERA("camera");

    companion object {
        fun fromWireValue(wireValue: String?): SwitchEventKind? = entries.firstOrNull { it.wireValue == wireValue }
    }
}

data class SwitchEvent(
    @SerializedName("type") var type: String = SwitchEventKind.EXTERNAL.wireValue,
    @SerializedName("name") var name: String,
    @SerializedName("code") var code: String,
    @SerializedName("press_action") var pressAction: SwitchAction,
    @SerializedName("hold_actions") var holdActions: List<SwitchAction>
) {
    /** Null when the stored type is not a known kind, for example one written by a newer app version. */
    val kind: SwitchEventKind? get() = SwitchEventKind.fromWireValue(type)

    constructor(
        kind: SwitchEventKind,
        name: String,
        code: String,
        pressAction: SwitchAction,
        holdActions: List<SwitchAction>
    ) : this(kind.wireValue, name, code, pressAction, holdActions)

    fun toMap(): Map<String, Any> = mapOf(
        "type" to (type.takeIf { it.isNotEmpty() } ?: SwitchEventKind.EXTERNAL.wireValue),
        "name" to name,
        "code" to code,
        "press_action" to pressAction.toMap(),
        "hold_actions" to holdActions.map { it.toMap() }
    )

    fun log() {
        println(
            "SwitchEvent: $type, $name, $code, ${pressAction.id}, ${
                holdActions.joinToString(
                    separator = ";"
                ) { it.id.toString() }
            }"
        )
    }

    fun normalized(): SwitchEvent =
        copy(pressAction = pressAction.normalized(), holdActions = holdActions.map { it.normalized() })

    fun containsAction(actionId: Int): Boolean {
        return pressAction.id == actionId || holdActions.any { it.id == actionId }
    }

    /**
     * Fills in fields that Gson leaves null when they are missing from older JSON
     * (for example switch files written before hold_actions or type existed).
     * Returns null when the event has no usable press action.
     */
    fun sanitized(): SwitchEvent? {
        val safeType: String? = type
        val safeName: String? = name
        val safeCode: String? = code
        val safePressAction: SwitchAction? = pressAction
        val safeHoldActions: List<SwitchAction>? = holdActions
        if (safePressAction == null || safeCode == null) return null
        return SwitchEvent(
            type = safeType?.takeIf { it.isNotEmpty() } ?: SwitchEventKind.EXTERNAL.wireValue,
            name = safeName ?: safeCode,
            code = safeCode,
            pressAction = safePressAction,
            holdActions = safeHoldActions?.filterNotNull() ?: emptyList()
        )
    }
}