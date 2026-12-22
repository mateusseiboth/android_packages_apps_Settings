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
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * "Variable refresh rate" (#351): drm_hwcomposer sets the screen's VRR_ENABLED while the screen can
 * vary its refresh and runs at its fastest rate, unless this switch is off. The HWC reads the
 * property at every frame, so the change applies at once. The row shows once the HWC saw such a
 * screen in this boot (vendor.pc.display.vrr_capable), and while the switch is off, so it can be
 * turned back on.
 */
class PcVrrPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (!isChecked || SystemProperties.getBoolean(CAPABLE_PROPERTY, false)) AVAILABLE
        else UNSUPPORTED_ON_DEVICE

    override fun isChecked(): Boolean = SystemProperties.getBoolean(PROPERTY, true)

    override fun setChecked(isChecked: Boolean): Boolean =
        runCatching { SystemProperties.set(PROPERTY, if (isChecked) "true" else "false") }.isSuccess

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    companion object {
        /** Settings' switch, read by drm_hwcomposer (device sepolicy: pc_display_settings_prop). */
        const val PROPERTY = "persist.sys.pc.display.vrr"
        /** Set by drm_hwcomposer when a screen that can vary its refresh got a mode. */
        const val CAPABLE_PROPERTY = "vendor.pc.display.vrr_capable"
    }
}
