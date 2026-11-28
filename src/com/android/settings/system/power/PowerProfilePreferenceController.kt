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

/**
 * Performance mode, read by the Power HAL. Shows only the modes the HAL offers in
 * vendor.pc.power.profiles, and nothing when it offers none.
 */
class PowerProfilePreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (choices().isEmpty()) UNSUPPORTED_ON_DEVICE else AVAILABLE

    override fun choices(): Map<String, Int> {
        val offered = SystemProperties.get(PROP_OFFERED).split(',').map { it.trim() }
        return PROFILES.filterKeys { it in offered }
    }

    override fun readValue(): String = SystemProperties.get(PROP_PROFILE, BALANCED)

    override fun writeValue(value: String): Boolean =
        runCatching { SystemProperties.set(PROP_PROFILE, value) }.isSuccess

    companion object {
        private const val PROP_OFFERED = "vendor.pc.power.profiles"
        private const val PROP_PROFILE = "persist.sys.pc.power.profile"
        private const val BALANCED = "balanced"

        private val PROFILES = linkedMapOf(
            BALANCED to R.string.pc_power_profile_balanced,
            "saving" to R.string.pc_power_profile_saving,
            "performance" to R.string.pc_power_profile_performance,
        )
    }
}
