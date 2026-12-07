package com.enaboapps.switchify.pc.remote.actions

import androidx.annotation.StringRes
import com.enaboapps.switchify.R
import com.enaboapps.switchify.pc.protocol.PcDisplayDirection
import com.enaboapps.switchify.pc.protocol.PcModifierKey
import com.enaboapps.switchify.pc.remote.layouts.PcLayoutSurface

enum class PcClickButton {
    Left,
    Right,
    Double
}

enum class PcDraftOperation {
    Clear,
    Send
}

enum class PcKey(val protocolValue: String, @StringRes val nameRes: Int) {
    Backspace("Backspace", R.string.pc_action_key_backspace),
    Enter("Enter", R.string.pc_action_key_enter),
    Escape("Escape", R.string.pc_action_key_escape),
    Tab("Tab", R.string.pc_action_key_tab),
    ArrowLeft("ArrowLeft", R.string.pc_action_key_arrow_left),
    ArrowUp("ArrowUp", R.string.pc_action_key_arrow_up),
    ArrowDown("ArrowDown", R.string.pc_action_key_arrow_down),
    ArrowRight("ArrowRight", R.string.pc_action_key_arrow_right)
}

enum class PcShortcutKey(val protocolValue: String) {
    A("A"),
    C("C"),
    V("V"),
    X("X")
}

enum class PcWindowAction(val protocolValue: String, @StringRes val nameRes: Int) {
    SwitchNext("switchNext", R.string.pc_action_window_switch_next),
    SwitchPrevious("switchPrevious", R.string.pc_action_window_switch_previous),
    TaskView("taskView", R.string.pc_action_window_task_view),
    ShowDesktop("showDesktop", R.string.pc_action_window_show_desktop),
    MinimizeFocused("minimizeFocused", R.string.pc_action_window_minimize),
    MaximizeFocused("maximizeFocused", R.string.pc_action_window_maximize),
    CloseFocused("closeFocused", R.string.pc_action_window_close)
}

sealed class PcActionBehavior {
    data class Movement(val dx: Int, val dy: Int) : PcActionBehavior()
    data class Click(val button: PcClickButton) : PcActionBehavior()
    data object Drag : PcActionBehavior()
    data class Scroll(val dy: Int) : PcActionBehavior()
    data class Speed(val direction: Int) : PcActionBehavior()
    data class Monitor(val direction: PcDisplayDirection) : PcActionBehavior()
    data class Modifier(val key: PcModifierKey) : PcActionBehavior()
    data class Shortcut(val key: PcShortcutKey) : PcActionBehavior()
    data class Window(val action: PcWindowAction) : PcActionBehavior()
    data class Key(val key: PcKey) : PcActionBehavior()
    data class Draft(val operation: PcDraftOperation) : PcActionBehavior()
}

enum class PcActionCategory {
    PointerMovement,
    MouseButtons,
    Scrolling,
    PointerSpeed,
    Monitors,
    Modifiers,
    Windows,
    Shortcuts,
    PcKeys,
    DraftText
}

data class PcActionDefinition(
    val id: String,
    @StringRes val nameRes: Int,
    val category: PcActionCategory,
    val keywords: List<String>,
    val behavior: PcActionBehavior
)

object PcActionCatalog {
    private data class Direction(val dx: Int, val dy: Int, val words: String, @StringRes val nameRes: Int)

    private val directions = listOf(
        Direction(-1, -1, "up and left", R.string.pc_action_move_up_left),
        Direction(0, -1, "up", R.string.pc_action_move_up),
        Direction(1, -1, "up and right", R.string.pc_action_move_up_right),
        Direction(-1, 0, "left", R.string.pc_action_move_left),
        Direction(1, 0, "right", R.string.pc_action_move_right),
        Direction(-1, 1, "down and left", R.string.pc_action_move_down_left),
        Direction(0, 1, "down", R.string.pc_action_move_down),
        Direction(1, 1, "down and right", R.string.pc_action_move_down_right)
    )

    val monitorDirections = listOf(
        PcDisplayDirection.Left,
        PcDisplayDirection.Up,
        PcDisplayDirection.Down,
        PcDisplayDirection.Right
    )

    val actions: List<PcActionDefinition> = buildList {
        directions.forEach { direction ->
            add(
                PcActionDefinition(
                    id = "move.${direction.dx + 1}.${direction.dy + 1}",
                    nameRes = direction.nameRes,
                    category = PcActionCategory.PointerMovement,
                    keywords = listOf("mouse", "direction", direction.words),
                    behavior = PcActionBehavior.Movement(direction.dx, direction.dy)
                )
            )
        }
        add(PcActionDefinition("move.1.1", R.string.pc_action_left_click, PcActionCategory.MouseButtons, listOf("mouse", "click"), PcActionBehavior.Click(PcClickButton.Left)))
        add(PcActionDefinition("click.double", R.string.pc_action_double_click, PcActionCategory.MouseButtons, listOf("mouse", "click"), PcActionBehavior.Click(PcClickButton.Double)))
        add(PcActionDefinition("click.right", R.string.pc_action_right_click, PcActionCategory.MouseButtons, listOf("mouse", "context menu"), PcActionBehavior.Click(PcClickButton.Right)))
        add(PcActionDefinition("drag.toggle", R.string.pc_action_drag_toggle, PcActionCategory.MouseButtons, listOf("mouse", "hold", "release"), PcActionBehavior.Drag))
        add(PcActionDefinition("scroll.up", R.string.pc_action_scroll_up, PcActionCategory.Scrolling, listOf("mouse", "wheel", "up"), PcActionBehavior.Scroll(5)))
        add(PcActionDefinition("scroll.down", R.string.pc_action_scroll_down, PcActionCategory.Scrolling, listOf("mouse", "wheel", "down"), PcActionBehavior.Scroll(-5)))
        add(PcActionDefinition("speed.slower", R.string.pc_action_speed_slower, PcActionCategory.PointerSpeed, listOf("mouse", "speed", "slower"), PcActionBehavior.Speed(-1)))
        add(PcActionDefinition("speed.faster", R.string.pc_action_speed_faster, PcActionCategory.PointerSpeed, listOf("mouse", "speed", "faster"), PcActionBehavior.Speed(1)))
        monitorDirections.forEach { direction ->
            add(
                PcActionDefinition(
                    id = "monitor.${direction.protocolValue}",
                    nameRes = monitorName(direction),
                    category = PcActionCategory.Monitors,
                    keywords = listOf("display", "screen", direction.protocolValue),
                    behavior = PcActionBehavior.Monitor(direction)
                )
            )
        }
        PcModifierKey.entries.forEach { key ->
            add(
                PcActionDefinition(
                    id = "modifier.${key.protocolValue}",
                    nameRes = R.string.pc_action_hold_modifier,
                    category = PcActionCategory.Modifiers,
                    keywords = listOf("keyboard", key.protocolValue) + modifierAliases(key),
                    behavior = PcActionBehavior.Modifier(key)
                )
            )
        }
        PcWindowAction.entries.forEach { action ->
            add(
                PcActionDefinition(
                    id = "window.${action.protocolValue}",
                    nameRes = action.nameRes,
                    category = PcActionCategory.Windows,
                    keywords = listOf("window", "app", action.protocolValue),
                    behavior = PcActionBehavior.Window(action)
                )
            )
        }
        PcShortcutKey.entries.forEach { key ->
            add(
                PcActionDefinition(
                    id = "shortcut.${key.protocolValue}",
                    nameRes = R.string.pc_action_shortcut,
                    category = PcActionCategory.Shortcuts,
                    keywords = listOf("keyboard", "shortcut", key.protocolValue),
                    behavior = PcActionBehavior.Shortcut(key)
                )
            )
        }
        PcKey.entries.forEach { key ->
            add(
                PcActionDefinition(
                    id = "key.${key.protocolValue}",
                    nameRes = key.nameRes,
                    category = PcActionCategory.PcKeys,
                    keywords = listOf("keyboard", key.protocolValue),
                    behavior = PcActionBehavior.Key(key)
                )
            )
        }
        add(PcActionDefinition("draft.clear", R.string.pc_action_draft_clear, PcActionCategory.DraftText, listOf("typing", "text", "clear"), PcActionBehavior.Draft(PcDraftOperation.Clear)))
        add(PcActionDefinition("draft.send", R.string.pc_action_draft_send, PcActionCategory.DraftText, listOf("typing", "text", "send"), PcActionBehavior.Draft(PcDraftOperation.Send)))
    }

    private val byId = actions.associateBy { it.id }

    fun get(id: String): PcActionDefinition? = byId[id]

    fun idsIn(category: PcActionCategory): List<String> = actions.filter { it.category == category }.map { it.id }

    fun canPlace(id: String, surface: PcLayoutSurface): Boolean {
        val action = get(id) ?: return false
        return action.behavior !is PcActionBehavior.Draft || surface == PcLayoutSurface.Typing
    }

    private fun modifierAliases(key: PcModifierKey) = when (key) {
        PcModifierKey.Meta -> listOf("command", "start", "windows")
        PcModifierKey.Alt -> listOf("option")
        PcModifierKey.Ctrl -> listOf("control")
        PcModifierKey.Shift -> emptyList()
    }

    @StringRes
    private fun monitorName(direction: PcDisplayDirection) = when (direction) {
        PcDisplayDirection.Left -> R.string.pc_action_monitor_left
        PcDisplayDirection.Up -> R.string.pc_action_monitor_up
        PcDisplayDirection.Down -> R.string.pc_action_monitor_down
        PcDisplayDirection.Right -> R.string.pc_action_monitor_right
    }
}
