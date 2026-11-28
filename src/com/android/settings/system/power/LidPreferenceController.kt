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
import com.android.settings.Utils

/**
 * What closing the lid does (Settings.Global.LID_BEHAVIOR, values of WindowManagerPolicy's
 * LID_BEHAVIOR_*). Shown on laptops, the PCs with a battery.
 */
class LidPreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (Utils.isBatteryPresent(mContext)) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun choices(): Map<String, Int> = CHOICES

    override fun readValue(): String =
        Settings.Global.getInt(mContext.contentResolver, Settings.Global.LID_BEHAVIOR, 0)
            .toString()

    override fun writeValue(value: String): Boolean =
        Settings.Global.putInt(
            mContext.contentResolver, Settings.Global.LID_BEHAVIOR, value.toInt())

    companion object {
        private val CHOICES = linkedMapOf(
            "1" to R.string.pc_power_sleep, // LID_BEHAVIOR_SLEEP
            "2" to R.string.pc_power_lid_lock, // LID_BEHAVIOR_LOCK
            "0" to R.string.pc_power_do_nothing, // LID_BEHAVIOR_NONE
        )
    }
}
