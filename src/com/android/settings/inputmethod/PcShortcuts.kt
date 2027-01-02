/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.inputmethod

import android.content.Context
import android.hardware.input.InputGestureData
import android.hardware.input.KeyGestureEvent
import android.view.KeyCharacterMap
import android.view.KeyEvent
import androidx.annotation.StringRes
import com.android.settings.R

/** Sections of the PC keyboard shortcuts page (#376), in the order they show. */
enum class PcShortcutCategory(@StringRes val title: Int) {
    SYSTEM(R.string.pc_shortcuts_category_system),
    SCREENSHOTS(R.string.pc_shortcuts_category_screenshots),
    WINDOWS(R.string.pc_shortcuts_category_windows),
    DESKTOPS(R.string.pc_shortcuts_category_desktops),
    LANGUAGE(R.string.pc_shortcuts_category_language),
    ACCESSIBILITY(R.string.pc_shortcuts_category_accessibility),
    OTHER(R.string.pc_shortcuts_category_other),
}

/**
 * One system action of the page: the key gesture type the framework runs for it. An action
 * listed without keys has no default and shows as off until the person gives it keys.
 */
data class PcShortcutAction(
    @KeyGestureEvent.KeyGestureType val type: Int,
    @StringRes val label: Int,
    val category: PcShortcutCategory,
    val isListedWithoutKeys: Boolean = false,
)

/** A key combination as the framework stores it: key code and META_*_ON modifiers. */
data class PcKeyCombo(val keyCode: Int, val modifiers: Int) {
    val trigger: InputGestureData.Trigger
        get() = InputGestureData.createKeyTrigger(keyCode, modifiers)

    /** Ctrl, Alt or Win is held, or the key does nothing when typed (F keys, Print Screen). */
    val isUsableAlone: Boolean
        get() = modifiers and COMMAND_MODIFIERS != 0 || keyCode in STANDALONE_KEYS

    companion object {
        const val MODIFIERS =
            KeyEvent.META_CTRL_ON or KeyEvent.META_ALT_ON or KeyEvent.META_SHIFT_ON or
                KeyEvent.META_META_ON
        private const val COMMAND_MODIFIERS =
            KeyEvent.META_CTRL_ON or KeyEvent.META_ALT_ON or KeyEvent.META_META_ON
        private val STANDALONE_KEYS =
            (KeyEvent.KEYCODE_F1..KeyEvent.KEYCODE_F12).toSet() +
                setOf(KeyEvent.KEYCODE_SYSRQ, KeyEvent.KEYCODE_BREAK, KeyEvent.KEYCODE_SCROLL_LOCK)

        fun of(trigger: InputGestureData.Trigger): PcKeyCombo? =
            (trigger as? InputGestureData.KeyTrigger)?.let {
                PcKeyCombo(it.keycode, it.modifierState and MODIFIERS)
            }

        fun of(event: KeyEvent): PcKeyCombo {
            val modifiers =
                listOf(
                        event.isCtrlPressed to KeyEvent.META_CTRL_ON,
                        event.isAltPressed to KeyEvent.META_ALT_ON,
                        event.isShiftPressed to KeyEvent.META_SHIFT_ON,
                        event.isMetaPressed to KeyEvent.META_META_ON,
                    )
                    .filter { it.first }
                    .fold(0) { all, modifier -> all or modifier.second }
            return PcKeyCombo(event.keyCode, modifiers)
        }
    }
}

/** The actions of the page and how their keys read on screen. */
object PcShortcuts {

    private val ACTIONS =
        listOf(
            action(KeyGestureEvent.KEY_GESTURE_TYPE_HOME, R.string.pc_shortcut_home),
            action(KeyGestureEvent.KEY_GESTURE_TYPE_BACK, R.string.pc_shortcut_back),
            action(KeyGestureEvent.KEY_GESTURE_TYPE_RECENT_APPS, R.string.pc_shortcut_recents),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_RECENT_APPS_SWITCHER,
                R.string.pc_shortcut_switch_apps,
            ),
            action(KeyGestureEvent.KEY_GESTURE_TYPE_ALL_APPS, R.string.pc_shortcut_all_apps),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_NOTIFICATION_PANEL,
                R.string.pc_shortcut_notifications,
            ),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_QUICK_SETTINGS_PANEL,
                R.string.pc_shortcut_quick_settings,
            ),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_CLIPBOARD_HISTORY,
                R.string.pc_shortcut_clipboard,
            ),
            action(KeyGestureEvent.KEY_GESTURE_TYPE_PC_OPEN_GAME_HUB, R.string.pc_shortcut_game_hub),
            action(KeyGestureEvent.KEY_GESTURE_TYPE_PC_SAVE_REPLAY, R.string.pc_shortcut_game_replay),
            action(KeyGestureEvent.KEY_GESTURE_TYPE_LOCK_SCREEN, R.string.pc_shortcut_lock),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_LAUNCH_SYSTEM_SETTINGS,
                R.string.pc_shortcut_settings,
            ),
            action(KeyGestureEvent.KEY_GESTURE_TYPE_LAUNCH_ASSISTANT, R.string.pc_shortcut_assistant),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_OPEN_SHORTCUT_HELPER,
                R.string.pc_shortcut_shortcut_list,
            ),
            action(KeyGestureEvent.KEY_GESTURE_TYPE_OPEN_NOTES, R.string.pc_shortcut_notes),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_KEYBOARD_BACKLIGHT_UP,
                R.string.pc_shortcut_backlight_up,
            ),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_KEYBOARD_BACKLIGHT_DOWN,
                R.string.pc_shortcut_backlight_down,
            ),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_LAUNCH_CONTEXTUAL_CURSOR,
                R.string.pc_shortcut_contextual_cursor,
            ),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_CONTEXTUAL_INPUT,
                R.string.pc_shortcut_contextual_input,
            ),
            action(KeyGestureEvent.KEY_GESTURE_TYPE_TRIGGER_BUG_REPORT, R.string.pc_shortcut_bug_report),
            // No keys by default (#787, #788): the person picks them here.
            unset(KeyGestureEvent.KEY_GESTURE_TYPE_VOLUME_UP, R.string.pc_shortcut_volume_up),
            unset(KeyGestureEvent.KEY_GESTURE_TYPE_VOLUME_DOWN, R.string.pc_shortcut_volume_down),
            unset(KeyGestureEvent.KEY_GESTURE_TYPE_GLOBAL_ACTIONS, R.string.pc_shortcut_power_menu),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_TAKE_SCREENSHOT,
                R.string.pc_shortcut_screenshot,
                PcShortcutCategory.SCREENSHOTS,
            ),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_TAKE_PARTIAL_SCREENSHOT,
                R.string.pc_shortcut_screenshot_area,
                PcShortcutCategory.SCREENSHOTS,
            ),
            window(
                KeyGestureEvent.KEY_GESTURE_TYPE_QUIT_FOCUSED_DESKTOP_TASK,
                R.string.pc_shortcut_close_window,
            ),
            window(
                KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_MAXIMIZE_FREEFORM_WINDOW,
                R.string.pc_shortcut_maximize,
            ),
            window(
                KeyGestureEvent.KEY_GESTURE_TYPE_MINIMIZE_FREEFORM_WINDOW,
                R.string.pc_shortcut_minimize,
            ),
            window(
                KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_ALWAYS_ON_TOP_FREEFORM_WINDOW,
                R.string.pc_shortcut_always_on_top,
            ),
            window(
                KeyGestureEvent.KEY_GESTURE_TYPE_SNAP_LEFT_FREEFORM_WINDOW,
                R.string.pc_shortcut_snap_left,
            ),
            window(
                KeyGestureEvent.KEY_GESTURE_TYPE_SNAP_RIGHT_FREEFORM_WINDOW,
                R.string.pc_shortcut_snap_right,
            ),
            window(KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_FULLSCREEN, R.string.pc_shortcut_fullscreen),
            window(
                KeyGestureEvent.KEY_GESTURE_TYPE_MOVE_TO_NEXT_DISPLAY,
                R.string.pc_shortcut_next_display,
            ),
            window(
                KeyGestureEvent.KEY_GESTURE_TYPE_SPLIT_SCREEN_NAVIGATION_LEFT,
                R.string.pc_shortcut_split_left,
            ),
            window(
                KeyGestureEvent.KEY_GESTURE_TYPE_SPLIT_SCREEN_NAVIGATION_RIGHT,
                R.string.pc_shortcut_split_right,
            ),
            window(
                KeyGestureEvent.KEY_GESTURE_TYPE_MULTI_WINDOW_NAVIGATION,
                R.string.pc_shortcut_leave_split,
            ),
            window(KeyGestureEvent.KEY_GESTURE_TYPE_DESKTOP_MODE, R.string.pc_shortcut_desktop_window),
            desk(
                KeyGestureEvent.KEY_GESTURE_TYPE_SWITCH_TO_PREVIOUS_DESK,
                R.string.pc_shortcut_desk_previous,
            ),
            desk(KeyGestureEvent.KEY_GESTURE_TYPE_SWITCH_TO_NEXT_DESK, R.string.pc_shortcut_desk_next),
            desk(
                KeyGestureEvent.KEY_GESTURE_TYPE_MOVE_FOCUSED_TASK_TO_PREVIOUS_DESK,
                R.string.pc_shortcut_move_desk_previous,
            ),
            desk(
                KeyGestureEvent.KEY_GESTURE_TYPE_MOVE_FOCUSED_TASK_TO_NEXT_DESK,
                R.string.pc_shortcut_move_desk_next,
            ),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_LANGUAGE_SWITCH,
                R.string.pc_shortcut_language_next,
                PcShortcutCategory.LANGUAGE,
            ),
            action(
                KeyGestureEvent.KEY_GESTURE_TYPE_LANGUAGE_SWITCH_PREVIOUS,
                R.string.pc_shortcut_language_previous,
                PcShortcutCategory.LANGUAGE,
            ),
            access(
                KeyGestureEvent.KEY_GESTURE_TYPE_ACCESSIBILITY_SHORTCUT,
                R.string.pc_shortcut_accessibility,
            ),
            access(KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_SCREEN_READER, R.string.pc_shortcut_reader),
            access(
                KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_MAGNIFICATION,
                R.string.pc_shortcut_magnification,
            ),
            access(
                KeyGestureEvent.KEY_GESTURE_TYPE_ACTIVATE_SELECT_TO_SPEAK,
                R.string.pc_shortcut_select_to_speak,
            ),
            access(
                KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_DISPLAY_COLOR_INVERSION,
                R.string.pc_shortcut_color_inversion,
            ),
            access(
                KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_VOICE_ACCESS,
                R.string.pc_shortcut_voice_access,
            ),
            access(KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_STICKY_KEYS, R.string.pc_shortcut_sticky_keys),
            access(KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_SLOW_KEYS, R.string.pc_shortcut_slow_keys),
            access(KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_BOUNCE_KEYS, R.string.pc_shortcut_bounce_keys),
            access(KeyGestureEvent.KEY_GESTURE_TYPE_TOGGLE_MOUSE_KEYS, R.string.pc_shortcut_mouse_keys),
        )

    private val ACTIONS_BY_TYPE = ACTIONS.associateBy { it.type }

    /** Every known action, in page order. */
    val actions: List<PcShortcutAction> = ACTIONS

    /** The action of a gesture type; one the page does not know goes under Other. */
    fun actionOf(type: Int): PcShortcutAction =
        ACTIONS_BY_TYPE[type] ?: PcShortcutAction(type, 0, PcShortcutCategory.OTHER)

    /** The name of an action on screen. */
    fun labelOf(context: Context, action: PcShortcutAction): String =
        context.getString(if (action.label != 0) action.label else R.string.pc_shortcut_other_action)

    /** The keys offered with one tap for the power menu (#788). */
    val CTRL_ALT_DEL =
        PcKeyCombo(KeyEvent.KEYCODE_FORWARD_DEL, KeyEvent.META_CTRL_ON or KeyEvent.META_ALT_ON)

    /** A combination as the keyboard shows it: Ctrl+Alt+T, Win+Space, Copilot key. */
    fun comboLabel(context: Context, combo: PcKeyCombo): String {
        if (combo == COPILOT_KEY) {
            return context.getString(R.string.pc_key_copilot)
        }
        val modifiers =
            MODIFIER_NAMES.filter { (flag, _) -> combo.modifiers and flag != 0 }
                .map { (_, name) -> name(context) }
        val key = if (KeyEvent.isModifierKey(combo.keyCode)) emptyList() else listOf(keyLabel(context, combo.keyCode))
        return (modifiers + key).joinToString("+")
    }

    private fun keyLabel(context: Context, keyCode: Int): String {
        KEY_NAMES[keyCode]?.let {
            return context.getString(it)
        }
        KEY_SHORT_NAMES[keyCode]?.let {
            return it
        }
        val printed = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD).getDisplayLabel(keyCode)
        return if (printed.code > ' '.code) printed.uppercaseChar().toString()
        else
            KeyEvent.keyCodeToString(keyCode)
                .removePrefix("KEYCODE_")
                .replace('_', ' ')
                .lowercase()
                .replaceFirstChar { it.uppercase() }
    }

    private val COPILOT_KEY =
        PcKeyCombo(KeyEvent.KEYCODE_F23, KeyEvent.META_META_ON or KeyEvent.META_SHIFT_ON)

    private val MODIFIER_NAMES: List<Pair<Int, (Context) -> String>> =
        listOf(
            KeyEvent.META_CTRL_ON to { _ -> "Ctrl" },
            KeyEvent.META_ALT_ON to { _ -> "Alt" },
            KeyEvent.META_SHIFT_ON to { _ -> "Shift" },
            KeyEvent.META_META_ON to { context -> context.getString(R.string.pc_key_win) },
        )

    private val KEY_NAMES =
        mapOf(
            KeyEvent.KEYCODE_SPACE to R.string.pc_key_space,
            KeyEvent.KEYCODE_BUTTON_MODE to R.string.pc_key_controller_home,
            KeyEvent.KEYCODE_DPAD_LEFT to R.string.pc_key_left,
            KeyEvent.KEYCODE_DPAD_RIGHT to R.string.pc_key_right,
            KeyEvent.KEYCODE_DPAD_UP to R.string.pc_key_up,
            KeyEvent.KEYCODE_DPAD_DOWN to R.string.pc_key_down,
            KeyEvent.KEYCODE_META_LEFT to R.string.pc_key_win,
            KeyEvent.KEYCODE_META_RIGHT to R.string.pc_key_win,
        )

    private val KEY_SHORT_NAMES =
        mapOf(
            KeyEvent.KEYCODE_DEL to "Backspace",
            KeyEvent.KEYCODE_FORWARD_DEL to "Delete",
            KeyEvent.KEYCODE_ESCAPE to "Esc",
            KeyEvent.KEYCODE_ENTER to "Enter",
            KeyEvent.KEYCODE_TAB to "Tab",
            KeyEvent.KEYCODE_SYSRQ to "PrtSc",
            KeyEvent.KEYCODE_INSERT to "Insert",
            KeyEvent.KEYCODE_MOVE_HOME to "Home",
            KeyEvent.KEYCODE_MOVE_END to "End",
            KeyEvent.KEYCODE_PAGE_UP to "PgUp",
            KeyEvent.KEYCODE_PAGE_DOWN to "PgDn",
        ) + (1..12).associate { (KeyEvent.KEYCODE_F1 + it - 1) to "F$it" }

    private fun action(
        type: Int,
        @StringRes label: Int,
        category: PcShortcutCategory = PcShortcutCategory.SYSTEM,
    ) = PcShortcutAction(type, label, category)

    private fun unset(type: Int, @StringRes label: Int) =
        PcShortcutAction(type, label, PcShortcutCategory.SYSTEM, isListedWithoutKeys = true)

    private fun window(type: Int, @StringRes label: Int) =
        action(type, label, PcShortcutCategory.WINDOWS)

    private fun desk(type: Int, @StringRes label: Int) =
        action(type, label, PcShortcutCategory.DESKTOPS)

    private fun access(type: Int, @StringRes label: Int) =
        action(type, label, PcShortcutCategory.ACCESSIBILITY)
}
