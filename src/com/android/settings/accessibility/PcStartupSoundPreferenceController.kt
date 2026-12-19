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

package com.android.settings.accessibility

import android.content.Context
import android.provider.Settings
import com.android.settings.R
import com.android.settings.system.power.PowerListPreferenceController

/**
 * Settings.Global pc_startup_sound: the chime once the PC has started (the device tree's
 * PcPreferredApps plays it at the login screen). Global, since the login screen (user 0) reads
 * it before anyone signs in. Unset or -1 plays it when someone on this PC uses a screen reader,
 * 1 always, 0 never.
 */
class PcStartupSoundPreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun choices(): Map<String, Int> = CHOICES

    override fun readValue(): String {
        val value = Settings.Global.getInt(mContext.contentResolver, SETTING, MODE_AUTO)
        return if (value.toString() in CHOICES) value.toString() else MODE_AUTO.toString()
    }

    override fun writeValue(value: String): Boolean =
        Settings.Global.putInt(mContext.contentResolver, SETTING, value.toInt())

    // The list shows the choice; the summary says what the option does.
    override fun getSummary(): CharSequence = mContext.getText(R.string.pc_startup_sound_summary)

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_accessibility

    companion object {
        private const val SETTING = "pc_startup_sound"
        private const val MODE_AUTO = -1
        private val CHOICES = linkedMapOf(
            "-1" to R.string.pc_startup_sound_screen_reader,
            "1" to R.string.pc_startup_sound_always,
            "0" to R.string.pc_startup_sound_never,
        )
    }
}
