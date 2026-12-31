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

package com.android.settings.display

import android.content.Context
import android.os.SystemProperties

import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen

import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import com.android.settings.system.power.setPlainSummary

/**
 * "Color depth" (#754): the bits per channel drm_hwcomposer sets as the screen's "max bpc", for a
 * monitor that asks for more than its panel takes. 0 is automatic, the driver's own choice. The
 * HWC sets it at a mode set, so it applies after a restart. The list offers the depths of
 * 6, 8, 10 and 12 that the screen accepts (vendor.pc.display.max_bpc_range, "MIN-MAX", set by the
 * HWC), and the row shows only once that is known, or while a depth is chosen, so it can be put
 * back to automatic.
 */
class PcMaxBpcPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey), Preference.OnPreferenceChangeListener {

    override fun getAvailabilityStatus(): Int =
        if (savedDepth() != AUTOMATIC || range() != null) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        val preference: ListPreference = screen.findPreference(preferenceKey) ?: return
        val depths = depths()
        preference.entries = depths.map { entryOf(it) }.toTypedArray()
        preference.entryValues = depths.map { it.toString() }.toTypedArray()
    }

    override fun updateState(preference: Preference) {
        (preference as ListPreference).value = savedDepth().toString()
        super.updateState(preference)
    }

    override fun refreshSummary(preference: Preference?) {
        preference?.setPlainSummary(summary)
    }

    override fun getSummary(): CharSequence =
        mContext.getString(R.string.pc_max_bpc_summary, entryOf(savedDepth()))

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        val saved = runCatching { SystemProperties.set(PROPERTY, newValue as String) }.isSuccess
        if (saved) {
            refreshSummary(preference)
        }
        return saved
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    private fun entryOf(depth: Int): String =
        if (depth == AUTOMATIC) mContext.getString(R.string.pc_max_bpc_automatic)
        else mContext.getString(R.string.pc_max_bpc_entry, depth)

    /** Automatic, then each depth the screen accepts; the saved one stays so it still shows. */
    private fun depths(): List<Int> {
        val range = range()
        val accepted = CHOICES.filter { range != null && it in range }
        return (listOf(AUTOMATIC) + accepted + savedDepth()).distinct().sorted()
    }

    private fun savedDepth(): Int = SystemProperties.getInt(PROPERTY, AUTOMATIC).coerceAtLeast(0)

    /** The "MIN-MAX" the HWC set, null while it has not. */
    private fun range(): IntRange? {
        val parts = SystemProperties.get(RANGE_PROPERTY, "").split("-")
        val min = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val max = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return min..max
    }

    companion object {
        /** Settings' choice, read by drm_hwcomposer (device sepolicy: pc_display_settings_prop). */
        const val PROPERTY = "persist.sys.pc.display.max_bpc"
        /** Set by drm_hwcomposer: the depths the screen's "max bpc" accepts, as "MIN-MAX". */
        const val RANGE_PROPERTY = "vendor.pc.display.max_bpc_range"
        private const val AUTOMATIC = 0
        private val CHOICES = listOf(6, 8, 10, 12)
    }
}
