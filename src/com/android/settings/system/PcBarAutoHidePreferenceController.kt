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
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * Auto hide of one of the PC's bars, a Settings.Secure integer that is off when unset: the bar
 * hides until the pointer reaches its screen edge and reserves no space. SystemUI and the
 * launcher's taskbar watch it and restart their interface on a change. Both settings replace
 * pc_bar_autohide, which hid the two bars together; the settings database copied its value to
 * each of them once (SettingsProvider, version 239).
 */
abstract class PcBarAutoHidePreferenceController(
    context: Context,
    preferenceKey: String,
    private val setting: String,
) : TogglePreferenceController(context, preferenceKey) {

    override fun isChecked(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, setting, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, setting, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system
}

/**
 * The taskbar's auto hide (Settings.Secure pc_taskbar_autohide). In the single bar and its classic
 * layout the taskbar holds the status contents too, and the whole bar hides. The taskbar's hide
 * button writes the same setting. Each display keeps its own: the one chosen on the page
 * (PcTaskbarDisplays, #486).
 */
class PcTaskbarAutoHidePreferenceController(context: Context, preferenceKey: String) :
    PcBarAutoHidePreferenceController(context, preferenceKey, SETTING), PcTaskbarDisplayOption {

    override var displaySuffix = PcTaskbarDisplays.BUILT_IN

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun isChecked(): Boolean =
        PcTaskbarDisplays.readInt(mContext, SETTING, displaySuffix, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        PcTaskbarDisplays.putInt(mContext, SETTING, displaySuffix, if (isChecked) 1 else 0)

    private companion object {
        const val SETTING = "pc_taskbar_autohide"
    }
}

/**
 * The top bar's auto hide (Settings.Secure pc_top_bar_autohide), in the two bars layout. Hidden
 * with the single bar, which has no top bar.
 */
class PcTopBarAutoHidePreferenceController(context: Context, preferenceKey: String) :
    PcBarAutoHidePreferenceController(context, preferenceKey, "pc_top_bar_autohide"),
    DefaultLifecycleObserver {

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

    companion object {
        private const val SINGLE_BAR = PcBarLayoutPreferenceController.SINGLE_BAR
    }
}
