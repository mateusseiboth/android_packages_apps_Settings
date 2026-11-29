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
 * How deep the CPU may sleep when idle, applied by the Power HAL to the C-states. Shown when the CPUs
 * have idle states to limit (vendor.pc.power.cstates=1).
 */
class CStatesPreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (SystemProperties.getInt(PROP_SUPPORTED, 0) == 1) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun choices(): Map<String, Int> = CHOICES

    override fun readValue(): String = SystemProperties.get(PROP_CSTATES, ALL)

    override fun writeValue(value: String): Boolean =
        runCatching { SystemProperties.set(PROP_CSTATES, value) }.isSuccess

    companion object {
        private const val PROP_SUPPORTED = "vendor.pc.power.cstates"
        private const val PROP_CSTATES = "persist.sys.pc.power.cstates"
        private const val ALL = "all"

        private val CHOICES = linkedMapOf(
            ALL to R.string.pc_power_cstates_all,
            "light" to R.string.pc_power_cstates_light,
            "shallow" to R.string.pc_power_cstates_shallow,
        )
    }
}
