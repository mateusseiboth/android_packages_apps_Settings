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
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * The floating Single bar and docks (Settings.Secure pc_bar_floating, on when unset): off puts them
 * on the screen's edge with no gap. SystemUI and the launcher's taskbar watch it and restart their
 * interface on a change.
 */
class PcBarFloatingPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun isChecked(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 1) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val SETTING = "pc_bar_floating"
    }
}

/**
 * The floating bar sits on the edge while the focused window is maximized (Settings.Secure
 * pc_bar_attach_maximized, off when unset). Greyed out while the bar does not float, through the
 * switch's dependency on the floating one.
 */
class PcBarAttachPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun isChecked(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val SETTING = "pc_bar_attach_maximized"
    }
}

/**
 * The bars turn opaque while the focused window is maximized (Settings.Secure
 * pc_bar_opaque_maximized, off when unset), as in dash-to-panel. Greyed out without Transparency and
 * blur, through the switch's dependency on that one: without it the bars are opaque already. The
 * launcher's taskbar and SystemUI's top bar follow it live.
 */
class PcBarOpaquePreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    // As Transparency and blur: without window blurs the bars are never see through.
    override fun getAvailabilityStatus(): Int =
        if (CrossWindowBlurListeners.CROSS_WINDOW_BLUR_SUPPORTED) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun isChecked(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val SETTING = "pc_bar_opaque_maximized"
    }
}
