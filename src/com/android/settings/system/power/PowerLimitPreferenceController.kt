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

import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen

import com.android.settings.R
import com.android.settings.Utils
import com.android.settings.core.BasePreferenceController

/**
 * One of the CPU's power limits on one power source, applied by the Power HAL: the sustained (PL1) or
 * boost (PL2) limit, on AC or on battery. The choices are the firmware's limit and steps of the range
 * the HAL found (vendor.pc.power.pl1, .pl2: "min,max" in watts); without a range the item is hidden,
 * and the battery ones also without a battery.
 */
class PowerLimitPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey), Preference.OnPreferenceChangeListener {

    private data class LimitKey(val rangeProp: String, val firmwareProp: String, val prop: String,
                                val battery: Boolean)

    private val limit: LimitKey? = LIMITS[preferenceKey]

    override fun getAvailabilityStatus(): Int {
        val limit = limit ?: return UNSUPPORTED_ON_DEVICE
        if (limit.battery && !Utils.isBatteryPresent(mContext)) return UNSUPPORTED_ON_DEVICE
        return if (range() == null) UNSUPPORTED_ON_DEVICE else AVAILABLE
    }

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        val preference: ListPreference = screen.findPreference(preferenceKey) ?: return
        val choices = choices()
        preference.entries = choices.values.toTypedArray()
        preference.entryValues = choices.keys.toTypedArray<CharSequence>()
    }

    override fun updateState(preference: Preference) {
        (preference as ListPreference).value = readValue()
        super.updateState(preference)
    }

    // AbstractPreferenceController sets the summary straight; a ListPreference formats it (ListSummary.kt).
    override fun refreshSummary(preference: Preference?) {
        val summary = summary ?: return
        preference?.setPlainSummary(summary)
    }

    override fun getSummary(): CharSequence? = choices()[readValue()]

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        val limit = limit ?: return false
        if (runCatching { SystemProperties.set(limit.prop, newValue as String) }.isFailure) {
            return false
        }
        refreshSummary(preference)
        return true
    }

    private fun readValue(): String {
        val limit = limit ?: return FIRMWARE
        val watts = SystemProperties.getInt(limit.prop, 0)
        return if (watts > 0 && watts.toString() in choices()) watts.toString() else FIRMWARE
    }

    private fun range(): IntRange? {
        val limit = limit ?: return null
        val parts = SystemProperties.get(limit.rangeProp).split(',').mapNotNull { it.trim().toIntOrNull() }
        if (parts.size != 2 || parts[1] <= parts[0]) return null
        return parts[0]..parts[1]
    }

    /** "0" for the firmware's limit, then steps of 5 W (1 W in a narrow range) up to the maximum. */
    private fun choices(): Map<String, CharSequence> {
        val limit = limit ?: return emptyMap()
        val range = range() ?: return emptyMap()
        val firmware = SystemProperties.getInt(limit.firmwareProp, 0)
        val choices = linkedMapOf<String, CharSequence>(
            FIRMWARE to if (firmware > 0) {
                mContext.getString(R.string.pc_power_limit_firmware_watts, firmware)
            } else {
                mContext.getString(R.string.pc_power_limit_firmware)
            }
        )
        val step = if (range.last - range.first > 20) 5 else 1
        val first = (range.first + step - 1) / step * step
        (first..range.last step step).plus(range.last).distinct().forEach { watts ->
            choices[watts.toString()] = mContext.getString(R.string.pc_power_limit_watts, watts)
        }
        return choices
    }

    companion object {
        private const val FIRMWARE = "0"
        private const val PL1_RANGE = "vendor.pc.power.pl1"
        private const val PL2_RANGE = "vendor.pc.power.pl2"
        private const val PL1_FIRMWARE = "vendor.pc.power.pl1_firmware"
        private const val PL2_FIRMWARE = "vendor.pc.power.pl2_firmware"

        private val LIMITS = mapOf(
            "pc_power_pl1_ac" to LimitKey(PL1_RANGE, PL1_FIRMWARE, "persist.sys.pc.power.pl1_ac", false),
            "pc_power_pl1_battery" to
                LimitKey(PL1_RANGE, PL1_FIRMWARE, "persist.sys.pc.power.pl1_battery", true),
            "pc_power_pl2_ac" to LimitKey(PL2_RANGE, PL2_FIRMWARE, "persist.sys.pc.power.pl2_ac", false),
            "pc_power_pl2_battery" to
                LimitKey(PL2_RANGE, PL2_FIRMWARE, "persist.sys.pc.power.pl2_battery", true),
        )
    }
}
