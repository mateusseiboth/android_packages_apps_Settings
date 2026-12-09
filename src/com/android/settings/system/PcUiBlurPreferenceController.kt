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
import android.view.CrossWindowBlurListeners
import androidx.preference.Preference
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * Transparency and blur of the PC's bars and panels (Settings.Secure pc_ui_blur, on when unset):
 * the taskbar, the top bar, the shade panels and the app library are translucent with the screen
 * behind them blurred. Off, they are opaque. SystemUI and the launcher watch it and change live.
 * The system's window blurs come first: Reduce blur effects and battery saver pause it.
 */
class PcUiBlurPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    // Without ro.surface_flinger.supports_background_blur nothing can be blurred.
    override fun getAvailabilityStatus(): Int =
        if (CrossWindowBlurListeners.CROSS_WINDOW_BLUR_SUPPORTED) AVAILABLE
        else UNSUPPORTED_ON_DEVICE

    override fun isChecked(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 1) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, if (isChecked) 1 else 0)

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        val isPaused = !CrossWindowBlurListeners.getInstance().isCrossWindowBlurEnabled
        preference.summary =
            mContext.getString(
                if (isPaused) R.string.pc_ui_blur_summary_paused else R.string.pc_ui_blur_summary
            )
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        // SystemUI's PcBarSettings.UI_BLUR and Launcher3's Modules.PC_UI_BLUR: change all together.
        private const val SETTING = "pc_ui_blur"
    }
}
