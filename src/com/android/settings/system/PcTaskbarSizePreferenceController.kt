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

package com.android.settings.system

import android.content.Context
import com.android.settings.R
import com.android.settings.system.power.PowerListPreferenceController

/**
 * The size of the PC's taskbar (Settings.Secure pc_taskbar_size, 0 when unset): small (1x), medium
 * (1.25x) or large (1.5x) (#346). The bar, its buttons, its icons and the status area grow
 * together, and the space apps leave for it follows. The launcher's taskbar follows it live,
 * SystemUI restarts its interface (#248). Each display keeps its own: the one chosen on the page
 * (PcTaskbarDisplays, #486).
 */
class PcTaskbarSizePreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey), PcTaskbarDisplayOption {

    override var displaySuffix = PcTaskbarDisplays.BUILT_IN

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun choices(): Map<String, Int> = CHOICES

    override fun readValue(): String =
        PcTaskbarDisplays.readInt(mContext, SETTING, displaySuffix, 0).toString()

    override fun writeValue(value: String): Boolean =
        PcTaskbarDisplays.putInt(mContext, SETTING, displaySuffix, value.toInt())

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val SETTING = "pc_taskbar_size"
        private val CHOICES =
            linkedMapOf(
                "0" to R.string.pc_taskbar_size_normal,
                "1" to R.string.pc_taskbar_size_large,
                "2" to R.string.pc_taskbar_size_larger,
            )
    }
}

/**
 * How many pinned apps the PC's taskbar shows before the rest go into its folder (Settings.Secure
 * pc_taskbar_pinned_limit, 10 when unset): 10, 15, 20, or Automatic (0), as many as fit beside the
 * bar's buttons and status area (#357). The launcher's taskbar follows it live; its PcBar keeps the
 * same values. Each display keeps its own: the one chosen on the page (PcTaskbarDisplays, #486).
 */
class PcTaskbarPinnedLimitPreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey), PcTaskbarDisplayOption {

    override var displaySuffix = PcTaskbarDisplays.BUILT_IN

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun choices(): Map<String, Int> = CHOICES

    override fun readValue(): String =
        PcTaskbarDisplays.readInt(mContext, SETTING, displaySuffix, DEFAULT_LIMIT).toString()

    override fun writeValue(value: String): Boolean =
        PcTaskbarDisplays.putInt(mContext, SETTING, displaySuffix, value.toInt())

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val SETTING = "pc_taskbar_pinned_limit"
        private const val DEFAULT_LIMIT = 10
        private val CHOICES =
            linkedMapOf(
                "10" to R.string.pc_taskbar_pinned_limit_10,
                "15" to R.string.pc_taskbar_pinned_limit_15,
                "20" to R.string.pc_taskbar_pinned_limit_20,
                "0" to R.string.pc_taskbar_pinned_limit_auto,
            )
    }
}
