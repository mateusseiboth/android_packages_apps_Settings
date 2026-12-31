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
import android.content.Context
import android.hardware.display.DisplayManager
import android.text.TextUtils
import android.view.Display
import androidx.preference.Preference
import com.android.settings.R
import com.android.settings.connecteddevice.display.TabbedDisplayPreferenceFragment
import com.android.settings.core.BasePreferenceController
import com.android.settings.core.SubSettingLauncher

/**
 * "Arrange screens" (#772): AOSP's connected displays page (TabbedDisplayPreferenceFragment), where
 * the screens are dragged to where they sit on the desk (the display topology the pointer and the
 * windows move across) and each one gets its resolution, size and rotation. It is also under
 * Connected devices; here it sits next to Multiple screens. The row shows while a monitor is
 * connected and on.
 */
class PcDisplayArrangementPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (hasMonitorOn()) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (!TextUtils.equals(preference.key, preferenceKey)) return false
        SubSettingLauncher(mContext)
            .setDestination(TabbedDisplayPreferenceFragment::class.java.name)
            .setTitleRes(R.string.external_display_settings_title)
            .setSourceMetricsCategory(SettingsEnums.DISPLAY)
            .launch()
        return true
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    // An enabled monitor, not a cast or a remote session's virtual display.
    private fun hasMonitorOn(): Boolean =
        mContext.getSystemService(DisplayManager::class.java).displays.any {
            it.type == Display.TYPE_EXTERNAL
        }
}
