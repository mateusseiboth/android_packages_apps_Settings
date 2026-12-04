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
import android.hardware.input.InputSettings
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
 * Tablet mode of a PC with a touchscreen (Settings.Global pc_tablet_mode): the system turns the
 * built-in keyboard and touchpad off and hides them from apps, so games show their touch
 * controls. Shown only with a touchscreen.
 */
class TabletModePreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey), DefaultLifecycleObserver {

    private var preference: Preference? = null

    // A 2-in-1 switches it when it folds or unfolds, also while this page is open.
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            preference?.let { updateState(it) }
        }
    }

    override fun getAvailabilityStatus(): Int =
        if (InputSettings.isPcTabletModeAvailable(mContext)) AVAILABLE
        else CONDITIONALLY_UNAVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
    }

    override fun onStart(owner: LifecycleOwner) {
        mContext.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(InputSettings.PC_TABLET_MODE), false, observer)
    }

    override fun onStop(owner: LifecycleOwner) {
        mContext.contentResolver.unregisterContentObserver(observer)
    }

    override fun isChecked(): Boolean = InputSettings.isPcTabletModeEnabled(mContext)

    override fun setChecked(isChecked: Boolean): Boolean {
        InputSettings.setPcTabletModeEnabled(mContext, isChecked)
        return true
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system
}
