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

import android.app.settings.SettingsEnums
import android.graphics.drawable.Drawable
import com.android.settings.R
import com.android.settings.widget.RadioButtonPickerFragment
import com.android.settingslib.widget.CandidateInfo

/** Settings > Display > Refresh rate: the refresh rates the screen offers. */
class PcRefreshRateSettings : RadioButtonPickerFragment() {

    // A LineageOS for PCs page: no metrics category of its own.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun getPreferenceScreenResId(): Int = R.xml.pc_refresh_rate_settings

    override fun getCandidates(): List<CandidateInfo> =
        PcRefreshRates.choices(requireContext()).map(::RefreshRateCandidate)

    override fun getDefaultKey(): String = PcRefreshRates.currentKey(requireContext())

    override fun setDefaultKey(key: String): Boolean {
        val choice = PcRefreshRates.choices(requireContext()).firstOrNull { it.key == key }
        choice ?: return false
        PcRefreshRates.apply(requireContext(), choice)
        return true
    }

    private class RefreshRateCandidate(private val choice: PcRefreshRates.Choice) :
        CandidateInfo(true) {
        override fun loadLabel(): CharSequence = choice.label

        override fun loadIcon(): Drawable? = null

        override fun getKey(): String = choice.key
    }
}
