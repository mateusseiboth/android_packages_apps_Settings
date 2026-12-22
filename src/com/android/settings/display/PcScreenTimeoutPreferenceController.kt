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
import android.provider.Settings

import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen

import com.android.settings.R
import com.android.settings.Utils
import com.android.settings.core.BasePreferenceController
import com.android.settings.system.power.setPlainSummary

/**
 * Screen timeout on battery and when plugged in (#511), in place of the single Screen timeout on a
 * PC with a battery. The preference key is the Settings.Secure key that the power manager reads
 * (pc_screen_off_timeout_battery or pc_screen_off_timeout_charger), in milliseconds. Until it is
 * set, the row shows Settings.System SCREEN_OFF_TIMEOUT, which the power manager also uses then.
 */
class PcScreenTimeoutPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey), Preference.OnPreferenceChangeListener {

    private val entries: Array<CharSequence> =
        context.resources.getTextArray(R.array.screen_timeout_entries)
    private val values: Array<CharSequence> =
        context.resources.getTextArray(R.array.screen_timeout_values)

    override fun getAvailabilityStatus(): Int =
        if (Utils.isBatteryPresent(mContext)) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        val preference: ListPreference = screen.findPreference(preferenceKey) ?: return
        preference.entries = entries
        preference.entryValues = values
    }

    override fun updateState(preference: Preference) {
        (preference as ListPreference).value = values[choice()].toString()
        super.updateState(preference)
    }

    override fun refreshSummary(preference: Preference?) {
        preference?.setPlainSummary(summary)
    }

    override fun getSummary(): CharSequence =
        mContext.getString(R.string.screen_timeout_summary, entries[choice()])

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        val timeout = (newValue as String).toLong()
        if (!Settings.Secure.putLong(mContext.contentResolver, preferenceKey, timeout)) {
            return false
        }
        refreshSummary(preference)
        return true
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    /** The longest choice not above the timeout in use, so a value set elsewhere still shows. */
    private fun choice(): Int {
        val timeout = timeout()
        return values.indexOfLast { it.toString().toLong() <= timeout }.coerceAtLeast(0)
    }

    private fun timeout(): Long {
        val resolver = mContext.contentResolver
        return Settings.Secure.getLong(resolver, preferenceKey, 0L).takeIf { it > 0 }
            ?: Settings.System.getLong(resolver, Settings.System.SCREEN_OFF_TIMEOUT,
                ScreenTimeoutSettings.FALLBACK_SCREEN_TIMEOUT_VALUE.toLong())
    }
}
