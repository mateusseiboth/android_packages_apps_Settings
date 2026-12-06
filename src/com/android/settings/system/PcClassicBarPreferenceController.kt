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
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * The classic layout of the single bar (Settings.Secure pc_classic_bar): the apps button and the icons start at the left edge and the navigation buttons go to the right end. It is part of the single bar, so it is off limits while that is off.
 */
class PcClassicBarPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = if (isSingleBarOn()) AVAILABLE else DISABLED_DEPENDENT_SETTING

    override fun isChecked(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, if (isChecked) 1 else 0)

    private fun isSingleBarOn(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, "pc_single_bar", 0) != 0

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val SETTING = "pc_classic_bar"
    }
}
