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

import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen

import com.android.settings.core.BasePreferenceController

/** A list of choices, each a stored value shown with its label. */
abstract class PowerListPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey), Preference.OnPreferenceChangeListener {

    /** Stored value to label, in the order shown. */
    protected abstract fun choices(): Map<String, Int>

    protected abstract fun readValue(): String

    /** Returns whether the value was stored. */
    protected abstract fun writeValue(value: String): Boolean

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        val preference: ListPreference = screen.findPreference(preferenceKey) ?: return
        val choices = choices()
        preference.setEntries(choices.values.map { mContext.getText(it) }.toTypedArray())
        preference.setEntryValues(choices.keys.toTypedArray<CharSequence>())
    }

    override fun updateState(preference: Preference) {
        (preference as ListPreference).value = readValue()
        super.updateState(preference)
    }

    override fun getSummary(): CharSequence? = choices()[readValue()]?.let { mContext.getText(it) }

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        if (!writeValue(newValue as String)) {
            return false
        }
        refreshSummary(preference)
        return true
    }
}
