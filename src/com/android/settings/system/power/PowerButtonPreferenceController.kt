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
import android.provider.Settings

import com.android.settings.R

/**
 * What a short press of the power button does (Settings.Global.POWER_BUTTON_SHORT_PRESS, values of
 * PhoneWindowManager's SHORT_PRESS_POWER_*). Without a stored value the device's
 * config_shortPressOnPowerBehavior applies.
 */
class PowerButtonPreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun choices(): Map<String, Int> = CHOICES

    override fun readValue(): String =
        Settings.Global.getInt(
            mContext.contentResolver,
            Settings.Global.POWER_BUTTON_SHORT_PRESS,
            mContext.resources.getInteger(
                com.android.internal.R.integer.config_shortPressOnPowerBehavior),
        ).toString()

    override fun writeValue(value: String): Boolean =
        Settings.Global.putInt(
            mContext.contentResolver, Settings.Global.POWER_BUTTON_SHORT_PRESS, value.toInt())

    companion object {
        private val CHOICES = linkedMapOf(
            "1" to R.string.pc_power_sleep, // SHORT_PRESS_POWER_GO_TO_SLEEP
            "10" to R.string.pc_power_button_menu, // SHORT_PRESS_POWER_GLOBAL_ACTIONS
            "11" to R.string.pc_power_button_shut_down, // SHORT_PRESS_POWER_SHUT_DOWN
            "0" to R.string.pc_power_do_nothing, // SHORT_PRESS_POWER_NOTHING
        )
    }
}
