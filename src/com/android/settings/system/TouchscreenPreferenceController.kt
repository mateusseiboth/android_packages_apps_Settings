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
import android.hardware.input.InputSettings

import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * The built-in touchscreen of a PC, on or off (Settings.Global pc_touchscreen_off), for a damaged
 * panel that touches by itself (#400). The input service disables the touchscreen and keeps it
 * off across restarts and resume; external touch monitors keep working. Shown once the input
 * service has seen a built-in touchscreen, and always while it is off, so it can be turned back
 * on.
 */
class TouchscreenPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (InputSettings.isPcTouchscreenToggleAvailable(mContext)) AVAILABLE
        else CONDITIONALLY_UNAVAILABLE

    override fun isChecked(): Boolean = !InputSettings.isPcTouchscreenOff(mContext)

    override fun setChecked(isChecked: Boolean): Boolean {
        InputSettings.setPcTouchscreenOff(mContext, !isChecked)
        return true
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system
}
