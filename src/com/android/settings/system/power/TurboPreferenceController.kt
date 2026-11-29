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

import androidx.preference.Preference

import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * The CPU's turbo, switched by the Power HAL. Shown when the HAL can (vendor.pc.power.turbo=1). Never
 * chosen, the firmware's turbo stays, which is on.
 */
class TurboPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (SystemProperties.getInt(PROP_SUPPORTED, 0) == 1) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun isChecked(): Boolean = SystemProperties.get(PROP_TURBO) != "0"

    override fun setChecked(isChecked: Boolean): Boolean =
        runCatching { SystemProperties.set(PROP_TURBO, if (isChecked) "1" else "0") }.isSuccess

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        refreshSummary(preference)
    }

    override fun getSummary(): CharSequence = mContext.getText(R.string.pc_power_turbo_summary)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val PROP_SUPPORTED = "vendor.pc.power.turbo"
        private const val PROP_TURBO = "persist.sys.pc.power.turbo"
    }
}
