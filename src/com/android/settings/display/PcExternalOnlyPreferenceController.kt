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
import android.hardware.display.DisplayManager
import android.view.Display
import android.os.SystemProperties
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * "Use only the external display" (#283): the PC's own screen stays off and the monitor is the
 * main display. drm_hwcomposer (vendor) reads the property when it starts and, with a monitor
 * connected, never attaches the built-in panel, so the change comes with the next restart. With no
 * monitor connected at that start the built-in panel is used anyway, so the PC is never left with
 * no screen. The row shows while a second display is connected, and while the switch is on, so it
 * can be turned off from the monitor.
 */
class PcExternalOnlyPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (isChecked || hasSecondDisplay()) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun isChecked(): Boolean = SystemProperties.getBoolean(PROPERTY, false)

    override fun setChecked(isChecked: Boolean): Boolean =
        runCatching { SystemProperties.set(PROPERTY, if (isChecked) "1" else "0") }.isSuccess

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    private fun hasSecondDisplay(): Boolean =
        // A monitor, not a cast or a remote session's virtual display.
        mContext.getSystemService(DisplayManager::class.java).displays.any { it.type == Display.TYPE_EXTERNAL }

    companion object {
        const val PROPERTY = "persist.sys.pc.display.external_only"
    }
}
