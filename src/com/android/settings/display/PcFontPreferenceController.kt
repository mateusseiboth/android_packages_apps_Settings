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
import android.os.UserManager
import com.android.settings.core.BasePreferenceController

/**
 * The Font row of Settings > Display, with the font in use. The font is the device's, for every
 * user, so only an admin changes it.
 */
class PcFontPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        when {
            PcSystemFonts.fontManager(mContext) == null -> UNSUPPORTED_ON_DEVICE
            mContext.getSystemService(UserManager::class.java)?.isAdminUser != true ->
                DISABLED_FOR_USER
            else -> AVAILABLE
        }

    override fun getSummary(): CharSequence = PcSystemFonts.currentLabel(mContext)

    override fun isSliceable(): Boolean = false
}
