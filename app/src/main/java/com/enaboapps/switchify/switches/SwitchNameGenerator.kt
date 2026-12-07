package com.enaboapps.switchify.switches

import android.content.res.Resources
import android.view.KeyEvent
import com.enaboapps.switchify.R

object SwitchNameGenerator {

    private const val KEYCODE_PREFIX = "KEYCODE_"
    private val KEEP_AS_IS = Regex("[A-Z]?[0-9]+")

    private val friendlyKeyNames = mapOf(
        KeyEvent.KEYCODE_SPACE to R.string.switch_key_space,
        KeyEvent.KEYCODE_ENTER to R.string.switch_key_enter,
        KeyEvent.KEYCODE_TAB to R.string.switch_key_tab,
        KeyEvent.KEYCODE_DPAD_UP to R.string.switch_key_up_arrow,
        KeyEvent.KEYCODE_DPAD_DOWN to R.string.switch_key_down_arrow,
        KeyEvent.KEYCODE_DPAD_LEFT to R.string.switch_key_left_arrow,
        KeyEvent.KEYCODE_DPAD_RIGHT to R.string.switch_key_right_arrow,
        KeyEvent.KEYCODE_DPAD_CENTER to R.string.switch_key_center,
        KeyEvent.KEYCODE_ESCAPE to R.string.switch_key_escape,
        KeyEvent.KEYCODE_DEL to R.string.switch_key_backspace,
        KeyEvent.KEYCODE_VOLUME_UP to R.string.menu_item_volume_up,
        KeyEvent.KEYCODE_VOLUME_DOWN to R.string.menu_item_volume_down,
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to R.string.menu_item_play_pause
    )

    fun forKeyCode(resources: Resources, keyCode: Int): String =
        JoystickDirection.fromCode(keyCode)?.let { resources.getString(it.nameRes) }
            ?: friendlyKeyNames[keyCode]?.let(resources::getString)
            ?: fromKeyCodeString(KeyEvent.keyCodeToString(keyCode))
            ?: unnamedKey(resources, keyCode.toString())

    /** Name for a key with no friendly name, such as "Key 999". */
    fun unnamedKey(resources: Resources, keyCode: String): String =
        resources.getString(R.string.switch_key_unnamed, keyCode)

    /**
     * Title-cases an Android key code name, such as "KEYCODE_BUTTON_A" to "Button A".
     * Returns null when the name is missing or only a number.
     */
    fun fromKeyCodeString(raw: String?): String? {
        val stripped = raw?.removePrefix(KEYCODE_PREFIX)?.trim().orEmpty()
        if (stripped.isEmpty() || stripped.all { it.isDigit() }) return null
        return stripped.split('_')
            .filter { it.isNotEmpty() }
            .joinToString(" ") { part ->
                if (part.length == 1 || KEEP_AS_IS.matches(part)) part
                else part.lowercase().replaceFirstChar { it.uppercase() }
            }
    }

    /** The gesture's name, or null when there is no gesture or it has no name. */
    fun forGesture(gesture: CameraSwitchFacialGesture?): String? =
        gesture?.getName()?.takeIf { it.isNotBlank() }
}
