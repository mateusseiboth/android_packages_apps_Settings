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

package com.android.settings.system.power

import android.content.Context
import android.os.SystemProperties

import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * Lenovo IdeaPads with DYTC version 4 firmware: ideapad_laptop only takes their power modes with
 * allow_v4_dytc=Y, so without it there is no platform_profile and only Fn+Q changes the mode. The
 * switch makes pc-drivers.sh load the driver with it at the next boot. Shown when the device
 * scripts find an IdeaPad without a platform_profile (vendor.pc.power.ideapad_dytc4_possible). Off
 * by default.
 */
class IdeapadDytc4PreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (SystemProperties.getBoolean(PROP_POSSIBLE, false) || isChecked()) AVAILABLE
        else UNSUPPORTED_ON_DEVICE

    override fun isChecked(): Boolean = SystemProperties.getBoolean(PROP_ENABLED, false)

    override fun setChecked(isChecked: Boolean): Boolean =
        runCatching { SystemProperties.set(PROP_ENABLED, isChecked.toString()) }.isSuccess

    override fun getSummary(): CharSequence =
        mContext.getText(R.string.pc_power_ideapad_dytc4_summary)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val PROP_POSSIBLE = "vendor.pc.power.ideapad_dytc4_possible"
        private const val PROP_ENABLED = "persist.sys.pc.power.ideapad_dytc4"
    }
}
