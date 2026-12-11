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

/** Settings > Display > Resolution: the resolutions the screen offers. */
class PcResolutionSettings : RadioButtonPickerFragment() {

    // A LineageOS for PCs page: no metrics category of its own.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun getPreferenceScreenResId(): Int = R.xml.pc_resolution_settings

    override fun getCandidates(): List<CandidateInfo> =
        PcResolutions.choices(requireContext()).map(::ResolutionCandidate)

    override fun getDefaultKey(): String = PcResolutions.currentKey(requireContext())

    override fun setDefaultKey(key: String): Boolean {
        val choice = PcResolutions.choices(requireContext()).firstOrNull { it.key == key }
        choice ?: return false
        PcResolutions.apply(requireContext(), choice)
        return true
    }

    private class ResolutionCandidate(private val choice: PcResolutions.Choice) :
        CandidateInfo(true) {
        override fun loadLabel(): CharSequence = choice.label

        override fun loadIcon(): Drawable? = null

        override fun getKey(): String = choice.key
    }
}
