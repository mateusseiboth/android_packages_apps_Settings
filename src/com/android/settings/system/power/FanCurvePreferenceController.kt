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
 * The fans' curve, written by the Power HAL to laptops whose firmware takes one (ASUS). Shown when the
 * HAL found such fans (vendor.pc.power.fan_curve=1).
 */
class FanCurvePreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (SystemProperties.getInt(PROP_SUPPORTED, 0) == 1) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun choices(): Map<String, Int> = CHOICES

    override fun readValue(): String = SystemProperties.get(PROP_CURVE, AUTO)

    override fun writeValue(value: String): Boolean =
        runCatching { SystemProperties.set(PROP_CURVE, value) }.isSuccess

    companion object {
        private const val PROP_SUPPORTED = "vendor.pc.power.fan_curve"
        private const val PROP_CURVE = "persist.sys.pc.power.fan_curve"
        private const val AUTO = "auto"

        private val CHOICES = linkedMapOf(
            AUTO to R.string.pc_power_fan_auto,
            "quiet" to R.string.pc_power_fan_quiet,
            "cool" to R.string.pc_power_fan_cool,
        )
    }
}
