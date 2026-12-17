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
import com.android.settings.inputmethod.InputPeripheralsSettingsUtils

/**
 * Turns the built-in touchpad off while an external mouse is connected (Settings.Global
 * pc_touchpad_off_with_mouse, off by default, #357). The input service follows mice as they come
 * and go. Shown on PCs with a touchpad, and always while it is on, so it can be turned off.
 */
class TouchpadOffWithMousePreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (InputPeripheralsSettingsUtils.isTouchpad() ||
            InputSettings.isPcTouchpadOffWithMouse(mContext)) AVAILABLE
        else CONDITIONALLY_UNAVAILABLE

    override fun isChecked(): Boolean = InputSettings.isPcTouchpadOffWithMouse(mContext)

    override fun setChecked(isChecked: Boolean): Boolean {
        InputSettings.setPcTouchpadOffWithMouse(mContext, isChecked)
        return true
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system
}
