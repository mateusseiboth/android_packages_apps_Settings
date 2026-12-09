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

package com.android.settings.datetime

import android.content.Context
import android.os.SystemProperties

import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * Hardware clock in local time, for a dual boot with Windows (#252): Windows keeps the RTC in local
 * time, Android in UTC. system_server (SystemClockTime, frameworks/base pc) reads the property at
 * boot to read the RTC as local time, and writes the RTC in local time when the clock is set and at
 * shutdown, so the change reaches the RTC at the next restart or shutdown. Off unless
 * androidboot.pc.rtc_local=1 is on the kernel command line; this switch then overrides it.
 */
class PcRtcLocalPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun isChecked(): Boolean =
        SystemProperties.getBoolean(PROPERTY, SystemProperties.getBoolean(BOOT_PROPERTY, false))

    override fun setChecked(isChecked: Boolean): Boolean {
        SystemProperties.set(PROPERTY, if (isChecked) "1" else "0")
        return true
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val PROPERTY = "persist.sys.pc.rtc_local"
        private const val BOOT_PROPERTY = "ro.boot.pc.rtc_local"
    }
}
