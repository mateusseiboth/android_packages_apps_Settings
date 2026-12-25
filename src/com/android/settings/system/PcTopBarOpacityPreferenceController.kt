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
import android.provider.Settings
import androidx.preference.PreferenceScreen
import com.android.settings.core.SliderPreferenceController
import com.android.settingslib.widget.SliderPreference
import com.google.android.material.slider.LabelFormatter

/**
 * How opaque the top bar is (Settings.Secure pc_top_bar_opacity, 0 to 100 percent, #577): from
 * clear, with no blur, to solid. Unset keeps the bar as it was: frosted with Transparency and blur
 * on, clear with it off. SystemUI watches it and changes live.
 */
class PcTopBarOpacityPreferenceController(context: Context, preferenceKey: String) :
    SliderPreferenceController(context, preferenceKey) {

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        val preference = screen.findPreference<SliderPreference>(getPreferenceKey()) ?: return
        preference.setMax(getMax())
        preference.setMin(getMin())
        preference.setTickVisible(true)
        preference.setShowSliderValue(true)
        preference.setLabelFormater(LabelFormatter { "${it.toInt()}%" })
        updateState(preference)
    }

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun getSliderPosition(): Int =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, DEFAULT)

    override fun setSliderPosition(position: Int): Boolean {
        if (position < getMin() || position > getMax()) return false
        return Settings.Secure.putInt(mContext.contentResolver, SETTING, position)
    }

    override fun getMax(): Int = 100

    override fun getMin(): Int = 0

    override fun isSliceable(): Boolean = false

    companion object {
        // SystemUI's PcBarSettings.TOP_BAR_OPACITY: change both together.
        private const val SETTING = "pc_top_bar_opacity"

        // What the slider shows while the setting is unset: the frosted bar's usual opacity.
        private const val DEFAULT = 60
    }
}
