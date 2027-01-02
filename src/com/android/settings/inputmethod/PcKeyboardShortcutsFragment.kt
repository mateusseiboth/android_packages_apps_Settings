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

import android.app.Dialog
import android.app.settings.SettingsEnums
import android.hardware.input.InputGestureData
import android.hardware.input.InputManager
import android.hardware.input.KeyGestureEvent
import android.os.Bundle
import android.util.TypedValue
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment

/**
 * Settings > Keyboard > Physical keyboard > Keyboard shortcuts on a PC (#376): every system
 * shortcut, grouped like the shortcuts list (Win+/), can get other keys, a second combination, be
 * turned off or go back to its default.
 *
 * Built on the framework's custom input gestures, stored per user and applied at once: a custom
 * gesture adds keys to an action, takes a default's keys from it, or with
 * [KeyGestureEvent.KEY_GESTURE_TYPE_PC_DISABLED] turns a default off. The defaults come from
 * [InputManager.getDefaultInputGestures]; the fixed ones (Copilot key, Alt+Tab, the Win key,
 * Ctrl+Alt+Z) are shown and never changed.
 */
class PcKeyboardShortcutsFragment : SettingsPreferenceFragment() {

    private lateinit var inputManager: InputManager
    private var dialog: Dialog? = null

    override fun getMetricsCategory(): Int = SettingsEnums.PHYSICAL_KEYBOARDS

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        super.onCreatePreferences(savedInstanceState, rootKey)
        inputManager = requireContext().getSystemService(InputManager::class.java)!!
        preferenceScreen = preferenceManager.createPreferenceScreen(prefContext)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        dialog?.dismiss()
        super.onDestroy()
    }

    /** One action with its keys as the user has them now. */
    private class Row(
        val action: PcShortcutAction,
        val defaults: List<PcKeyCombo>,
        val fixed: List<PcKeyCombo>,
        /** Defaults the user has not turned off or given to another action. */
        val activeDefaults: List<PcKeyCombo>,
        /** Keys the user added for this action. */
        val userGestures: List<InputGestureData>,
        /** The user's gestures that turned off one of this action's defaults. */
        val disabledDefaults: List<InputGestureData>,
    ) {
        val active: List<PcKeyCombo>
            get() = activeDefaults + userGestures.mapNotNull { PcKeyCombo.of(it.trigger) }

        val isChanged: Boolean
            get() = userGestures.isNotEmpty() || activeDefaults.size != defaults.size

        /** Alt+Tab and the accessibility shortcut are stateful or must stay reachable. */
        val isEditable: Boolean
            get() = action.type !in FIXED_TYPES
    }

    private fun customGestures(): List<InputGestureData> =
        inputManager.getCustomInputGestures(InputGestureData.Filter.KEY)

    private fun buildRows(): List<Row> {
        val defaults = inputManager.getDefaultInputGestures(/* fixed= */ false)
        val fixed = inputManager.getDefaultInputGestures(/* fixed= */ true)
        val custom = customGestures()
        val customByCombo = custom.associateBy { PcKeyCombo.of(it.trigger) }
        val types =
            (PcShortcuts.actions.map { it.type } +
                    (defaults + fixed + custom).map { it.action.keyGestureType() })
                .distinct()
                .filter { it !in HIDDEN_TYPES }
        return types
            .map { type ->
                val ownDefaults = defaults.combosOf(type)
                Row(
                    action = PcShortcuts.actionOf(type),
                    defaults = ownDefaults,
                    fixed = fixed.combosOf(type),
                    activeDefaults = ownDefaults.filter { customByCombo[it] == null },
                    userGestures = custom.filter { it.action.keyGestureType() == type },
                    disabledDefaults =
                        ownDefaults.mapNotNull { customByCombo[it] }.filter { it.isDisabled },
                )
            }
            .filter {
                it.defaults.isNotEmpty() || it.fixed.isNotEmpty() || it.userGestures.isNotEmpty() ||
                    it.action.isListedWithoutKeys
            }
            .sortedBy { it.action.category.ordinal }
    }

    private fun refresh() {
        val context = prefContext
        val screen = preferenceScreen
        screen.removeAll()
        screen.addPreference(
            Preference(context).apply {
                key = "pc_shortcuts_view_all"
                setTitle(R.string.pc_shortcuts_view_all)
                setOnPreferenceClickListener {
                    requireActivity().requestShowKeyboardShortcuts()
                    true
                }
            }
        )
        buildRows().groupBy { it.action.category }.forEach { (category, rows) ->
            val group = PreferenceCategory(context).apply { setTitle(category.title) }
            screen.addPreference(group)
            rows.forEach { row -> group.addPreference(rowPreference(row)) }
        }
        screen.addPreference(
            Preference(context).apply {
                key = "pc_shortcuts_reset_all"
                setTitle(R.string.pc_shortcuts_reset_all)
                setOnPreferenceClickListener {
                    confirmResetAll()
                    true
                }
            }
        )
    }

    private fun rowPreference(row: Row) =
        Preference(prefContext).apply {
            key = "pc_shortcut_${row.action.type}"
            title = PcShortcuts.labelOf(context, row.action)
            summary = summaryOf(row)
            isSelectable = row.isEditable
            setOnPreferenceClickListener {
                showOptions(row)
                true
            }
        }

    private fun summaryOf(row: Row): String {
        val keys = (row.active + row.fixed).joinToString(", ") { label(it) }
        return when {
            keys.isEmpty() -> getString(R.string.pc_shortcuts_off)
            row.isEditable -> keys
            else -> getString(R.string.pc_shortcuts_fixed, keys)
        }
    }

    private fun label(combo: PcKeyCombo) = PcShortcuts.comboLabel(prefContext, combo)

    private fun showOptions(row: Row) {
        val options =
            listOfNotNull(
                R.string.pc_shortcuts_change to { record(row, replace = true) },
                (R.string.pc_shortcuts_use_ctrl_alt_del to { useCtrlAltDel(row) })
                    .takeIf {
                        row.action.type == KeyGestureEvent.KEY_GESTURE_TYPE_GLOBAL_ACTIONS &&
                            PcShortcuts.CTRL_ALT_DEL !in row.active
                    },
                (R.string.pc_shortcuts_add to { record(row, replace = false) })
                    .takeIf { row.active.isNotEmpty() },
                (R.string.pc_shortcuts_turn_off to { commit { turnOff(row, except = null) } })
                    .takeIf { row.active.isNotEmpty() },
                (R.string.pc_shortcuts_reset_one to { commit { reset(row) } })
                    .takeIf { row.isChanged },
            )
        show(
            AlertDialog.Builder(prefContext)
                .setTitle(PcShortcuts.labelOf(prefContext, row.action))
                .setItems(options.map { getString(it.first) }.toTypedArray()) { _, which ->
                    options[which].second()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .create()
        )
    }

    /** The power menu on Ctrl+Alt+Del in one tap, asked before it takes another action's keys. */
    private fun useCtrlAltDel(row: Row) {
        val combo = PcShortcuts.CTRL_ALT_DEL
        val result = check(row, combo)
        if (result is Check.Free || result is Check.InUse) save(row, combo, result, replace = true)
    }

    /** What the keys just pressed would do for this action. */
    private sealed interface Check {
        data object Free : Check
        data object Same : Check
        data object NeedsModifier : Check
        data object Reserved : Check
        data object LinuxApp : Check
        data class InUse(val other: PcShortcutAction) : Check
    }

    private fun check(row: Row, combo: PcKeyCombo): Check {
        if (!combo.isUsableAlone) return Check.NeedsModifier
        if (combo in row.active) return Check.Same
        val gesture = inputManager.getInputGesture(combo.trigger) ?: return Check.Free
        val type = gesture.action.keyGestureType()
        return when (type) {
            KeyGestureEvent.KEY_GESTURE_TYPE_SYSTEM_RESERVED -> Check.Reserved
            // Held by a running Linux app through the GlobalShortcuts portal, only while it runs:
            // it is not an action of this page and cannot be replaced from here (#480).
            KeyGestureEvent.KEY_GESTURE_TYPE_PC_LINUX_SHORTCUT -> Check.LinuxApp
            row.action.type -> Check.Same
            else -> Check.InUse(PcShortcuts.actionOf(type))
        }
    }

    /** Asks for keys: the next combination pressed is checked and shown, Save applies it. */
    private fun record(row: Row, replace: Boolean) {
        val context = prefContext
        val padding = dp(24)
        val keys =
            TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
                setPadding(0, dp(16), 0, dp(8))
            }
        val message = TextView(context)
        val content =
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(padding, dp(8), padding, 0)
                addView(TextView(context).apply { setText(R.string.pc_shortcuts_press) })
                addView(keys)
                addView(message)
            }
        var pending: Pair<PcKeyCombo, Check>? = null
        val recorder =
            AlertDialog.Builder(context)
                .setTitle(PcShortcuts.labelOf(context, row.action))
                .setView(content)
                .setPositiveButton(R.string.pc_shortcuts_save, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create()
        val save = {
            pending?.let { (combo, result) ->
                recorder.dismiss()
                save(row, combo, result, replace)
            }
        }
        recorder.setOnShowListener {
            recorder.getButton(AlertDialog.BUTTON_POSITIVE).apply {
                isEnabled = false
                setOnClickListener { save() }
            }
        }
        recorder.setOnKeyListener { _, _, event ->
            val combo = PcKeyCombo.of(event)
            when {
                combo.modifiers == 0 && combo.keyCode in DIALOG_KEYS -> {
                    // Enter saves; Esc, Back and Tab work the dialog as usual.
                    val enter = combo.keyCode in ENTER_KEYS
                    if (enter && event.action == KeyEvent.ACTION_UP) save()
                    enter
                }
                event.action != KeyEvent.ACTION_DOWN || KeyEvent.isModifierKey(combo.keyCode) ->
                    true
                else -> {
                    val result = check(row, combo)
                    pending = combo to result
                    keys.text = label(combo)
                    message.text = messageOf(combo, result)
                    // Changing to one of several keys the action has keeps only that one.
                    recorder.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled =
                        result is Check.Free ||
                            result is Check.InUse ||
                            (result == Check.Same && replace && row.active.size > 1)
                    true
                }
            }
        }
        // Win key combinations reach this window instead of running their shortcut.
        recorder.window?.addPrivateFlags(
            WindowManager.LayoutParams.PRIVATE_FLAG_ALLOW_ACTION_KEY_EVENTS
        )
        show(recorder)
    }

    private fun messageOf(combo: PcKeyCombo, result: Check): String =
        when (result) {
            Check.Free -> ""
            Check.Same -> getString(R.string.pc_shortcuts_same)
            Check.NeedsModifier -> getString(R.string.pc_shortcuts_need_modifier)
            Check.Reserved -> getString(R.string.pc_shortcuts_reserved, label(combo))
            Check.LinuxApp -> getString(R.string.pc_shortcuts_linux_app, label(combo))
            is Check.InUse ->
                getString(
                    R.string.pc_shortcuts_in_use,
                    label(combo),
                    PcShortcuts.labelOf(prefContext, result.other),
                )
        }

    private fun save(row: Row, combo: PcKeyCombo, result: Check, replace: Boolean) {
        if (result !is Check.InUse) {
            commit { assign(row, combo, replace) }
            return
        }
        show(
            AlertDialog.Builder(prefContext)
                .setTitle(R.string.pc_shortcuts_replace_title)
                .setMessage(
                    getString(
                        R.string.pc_shortcuts_replace_message,
                        label(combo),
                        PcShortcuts.labelOf(prefContext, result.other),
                        PcShortcuts.labelOf(prefContext, row.action),
                    )
                )
                .setPositiveButton(R.string.pc_shortcuts_replace) { _, _ ->
                    commit { assign(row, combo, replace) }
                }
                .setNegativeButton(android.R.string.cancel, null)
                .create()
        )
    }

    /**
     * Gives the keys to the action. Another action's own keys there are dropped; a default of
     * this action comes back by removing what the user put on its keys.
     */
    private fun assign(row: Row, combo: PcKeyCombo, replace: Boolean): Boolean {
        val turnedOff = !replace || turnOff(row, except = combo)
        customGestures()
            .firstOrNull { PcKeyCombo.of(it.trigger) == combo }
            ?.let { inputManager.removeCustomInputGesture(it) }
        if (combo in row.defaults) return turnedOff
        val added =
            inputManager.addCustomInputGesture(
                InputGestureData.Builder()
                    .setTrigger(combo.trigger)
                    .setKeyGestureType(row.action.type)
                    .build()
            )
        return turnedOff && added == InputManager.CUSTOM_INPUT_GESTURE_RESULT_SUCCESS
    }

    /** Turns off every key of the action but [except]: defaults get freed, own keys removed. */
    private fun turnOff(row: Row, except: PcKeyCombo?): Boolean {
        row.userGestures
            .filter { PcKeyCombo.of(it.trigger) != except }
            .forEach { inputManager.removeCustomInputGesture(it) }
        return row.activeDefaults
            .filter { it != except }
            .map { combo ->
                inputManager.addCustomInputGesture(
                    InputGestureData.Builder()
                        .setTrigger(combo.trigger)
                        .setKeyGestureType(KeyGestureEvent.KEY_GESTURE_TYPE_PC_DISABLED)
                        .build()
                )
            }
            .all { it == InputManager.CUSTOM_INPUT_GESTURE_RESULT_SUCCESS }
    }

    /** Back to the defaults: own keys removed, defaults turned on again. */
    private fun reset(row: Row): Boolean {
        (row.userGestures + row.disabledDefaults).forEach {
            inputManager.removeCustomInputGesture(it)
        }
        return true
    }

    private fun confirmResetAll() {
        show(
            AlertDialog.Builder(prefContext)
                .setMessage(R.string.pc_shortcuts_reset_all_message)
                .setPositiveButton(R.string.pc_shortcuts_reset) { _, _ ->
                    commit {
                        inputManager.removeAllCustomInputGestures(InputGestureData.Filter.KEY)
                        true
                    }
                }
                .setNegativeButton(android.R.string.cancel, null)
                .create()
        )
    }

    /** Runs a change and shows the page again; a change the system refused says so. */
    private fun commit(change: () -> Boolean) {
        if (!change()) {
            Toast.makeText(prefContext, R.string.pc_shortcuts_failed, Toast.LENGTH_SHORT).show()
        }
        refresh()
    }

    private fun show(newDialog: Dialog) {
        dialog?.dismiss()
        dialog = newDialog
        newDialog.show()
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value.toFloat(),
                resources.displayMetrics,
            )
            .toInt()

    private fun List<InputGestureData>.combosOf(type: Int): List<PcKeyCombo> =
        filter { it.action.keyGestureType() == type }.mapNotNull { PcKeyCombo.of(it.trigger) }

    private val InputGestureData.isDisabled: Boolean
        get() = action.keyGestureType() == KeyGestureEvent.KEY_GESTURE_TYPE_PC_DISABLED

    private companion object {
        val FIXED_TYPES =
            setOf(
                KeyGestureEvent.KEY_GESTURE_TYPE_RECENT_APPS_SWITCHER,
                KeyGestureEvent.KEY_GESTURE_TYPE_ACCESSIBILITY_SHORTCUT,
            )
        val ENTER_KEYS = setOf(KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER)

        /**
         * Not actions of this page: freed keys, app shortcuts from the shortcuts list, and the
         * shortcuts Linux apps hold while they run (#480).
         */
        val HIDDEN_TYPES =
            setOf(
                KeyGestureEvent.KEY_GESTURE_TYPE_PC_DISABLED,
                KeyGestureEvent.KEY_GESTURE_TYPE_LAUNCH_APPLICATION,
                KeyGestureEvent.KEY_GESTURE_TYPE_PC_LINUX_SHORTCUT,
            )

        /** Without modifiers these keys work the dialog: Esc and Back cancel, Tab moves, Enter saves. */
        val DIALOG_KEYS =
            ENTER_KEYS + setOf(KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_TAB)
    }
}
