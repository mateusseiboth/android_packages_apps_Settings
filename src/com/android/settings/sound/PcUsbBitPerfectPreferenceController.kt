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

package com.android.settings.sound

import android.content.Context
import android.os.SystemProperties

import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * Bit-perfect output to a USB DAC for media (#317), off by default. The audio policy (audioserver,
 * frameworks/av patch in device/pc/pc_x86_64/patches) reads the property each time a track is created:
 * with it on, media on a USB output goes through the bit-perfect mix port at the track's own rate,
 * format and channels, without AudioFlinger's mixing or resampling, whether or not the app asked for
 * it through AudioManager.setPreferredMixerAttributes(). Tracks already playing keep their path.
 */
class PcUsbBitPerfectPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun isChecked(): Boolean = SystemProperties.getBoolean(PROPERTY, false)

    override fun setChecked(isChecked: Boolean): Boolean {
        SystemProperties.set(PROPERTY, if (isChecked) "1" else "0")
        return true
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_sound

    companion object {
        private const val PROPERTY = "persist.sys.pc.audio.usb_bitperfect"
    }
}
