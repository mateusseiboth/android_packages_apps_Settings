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
import android.provider.Settings

import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * Whether a 2-in-1 switches tablet mode by itself when its screen folds back (Settings.Global
 * pc_tablet_mode_auto, off by default). Shown only with a touchscreen, like the tablet mode switch.
 */
class TabletModeAutoPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (InputSettings.isPcTabletModeAvailable(mContext)) AVAILABLE
        else CONDITIONALLY_UNAVAILABLE

    override fun isChecked(): Boolean = InputSettings.isPcTabletModeAutoEnabled(mContext)

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Global.putInt(
            mContext.contentResolver, InputSettings.PC_TABLET_MODE_AUTO, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system
}
