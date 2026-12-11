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

/** Settings > Display > Scale: Automatic, 100%, 125%, 150%, 175% or 200%. */
class PcScaleSettings : RadioButtonPickerFragment() {

    // A LineageOS for PCs page: no metrics category of its own.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun getPreferenceScreenResId(): Int = R.xml.pc_scale_settings

    override fun getCandidates(): List<CandidateInfo> =
        PcDisplayScale.keys().map { ScaleCandidate(PcDisplayScale.label(requireContext(), it), it) }

    override fun getDefaultKey(): String = PcDisplayScale.currentKey(requireContext())

    override fun setDefaultKey(key: String): Boolean {
        PcDisplayScale.apply(requireContext(), key)
        return true
    }

    private class ScaleCandidate(private val label: String, private val key: String) :
        CandidateInfo(true) {
        override fun loadLabel(): CharSequence = label

        override fun loadIcon(): Drawable? = null

        override fun getKey(): String = key
    }
}
