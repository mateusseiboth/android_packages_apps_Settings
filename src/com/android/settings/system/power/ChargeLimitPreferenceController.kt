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
import com.android.settingslib.Utils

/**
 * Stops charging at a limit to make the battery last longer, through the Power HAL. Shown when the
 * HAL can do it (vendor.pc.power.charge_limit=1). The limit is 80%, or the one the hardware fixes
 * (vendor.pc.power.charge_limit_fixed).
 */
class ChargeLimitPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (SystemProperties.getInt(PROP_SUPPORTED, 0) == 1) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun isChecked(): Boolean = SystemProperties.getInt(PROP_LIMIT, 0) > 0

    override fun setChecked(isChecked: Boolean): Boolean {
        val limit = if (isChecked) limit() else 0
        return runCatching { SystemProperties.set(PROP_LIMIT, limit.toString()) }.isSuccess
    }

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        refreshSummary(preference)
    }

    override fun getSummary(): CharSequence =
        mContext.getString(R.string.pc_power_charge_limit_summary, Utils.formatPercentage(limit()))

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    private fun limit(): Int =
        SystemProperties.getInt(PROP_FIXED, 0).takeIf { it in 1..100 } ?: DEFAULT_LIMIT

    companion object {
        private const val PROP_SUPPORTED = "vendor.pc.power.charge_limit"
        private const val PROP_FIXED = "vendor.pc.power.charge_limit_fixed"
        private const val PROP_LIMIT = "persist.sys.pc.power.charge_limit"
        private const val DEFAULT_LIMIT = 80
    }
}
