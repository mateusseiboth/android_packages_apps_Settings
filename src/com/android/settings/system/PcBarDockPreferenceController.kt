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

package com.android.settings.system

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController
import com.android.settings.system.power.PowerListPreferenceController

/**
 * Dock mode of the PC's bar (Settings.Secure pc_bar_dock, off when unset): the taskbar floats above the
 * screen edge, centered and as wide as what it holds, and grows or shrinks with it. The classic layout
 * ignores it. SystemUI and the launcher's taskbar watch it and restart their interface on a change.
 */
class PcBarDockPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun isChecked(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val SETTING = "pc_bar_dock"
    }
}

/**
 * The side of Back, Home, Overview and CapivaConnect's button in the two bars layout, with or
 * without the dock (Settings.Secure pc_nav_buttons_start, 0 when unset): the taskbar's end, or its
 * start like Samsung DeX (#249). Start is the left, the right in RTL. Hidden with the single bar,
 * which has its own places for them. The launcher's taskbar follows it live.
 */
class PcNavButtonsSidePreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey), DefaultLifecycleObserver {

    private var screen: PreferenceScreen? = null

    // The layout picker above switches between the bars while this page is open.
    private val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val screen = screen ?: return
                displayPreference(screen)
                if (!isAvailable) return
                screen.findPreference<Preference>(preferenceKey)?.let { updateState(it) }
            }
        }

    override fun getAvailabilityStatus(): Int =
        if (Settings.Secure.getInt(mContext.contentResolver, SINGLE_BAR, 0) != 0) {
            CONDITIONALLY_UNAVAILABLE
        } else {
            AVAILABLE
        }

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        this.screen = screen
    }

    override fun onStart(owner: LifecycleOwner) {
        mContext.contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(SINGLE_BAR), false, observer)
    }

    override fun onStop(owner: LifecycleOwner) {
        mContext.contentResolver.unregisterContentObserver(observer)
    }

    // The end first: it is where they sit when the setting is unset.
    override fun choices(): Map<String, Int> =
        if (mContext.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) {
            RTL_CHOICES
        } else {
            CHOICES
        }

    override fun readValue(): String =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 0).toString()

    override fun writeValue(value: String): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, value.toInt())

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val SETTING = "pc_nav_buttons_start"
        private const val SINGLE_BAR = PcBarLayoutPreferenceController.SINGLE_BAR
        private val CHOICES =
            linkedMapOf("0" to R.string.pc_nav_buttons_right, "1" to R.string.pc_nav_buttons_left)
        private val RTL_CHOICES =
            linkedMapOf("0" to R.string.pc_nav_buttons_left, "1" to R.string.pc_nav_buttons_right)
    }
}
