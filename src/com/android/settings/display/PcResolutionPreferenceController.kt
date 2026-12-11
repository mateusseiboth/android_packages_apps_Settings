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
import com.android.settings.core.BasePreferenceController

/** The Resolution row of Settings > Display, with the resolution in use. Hidden with one choice. */
class PcResolutionPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (PcResolutions.choices(mContext).size > 1) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun getSummary(): CharSequence = PcResolutions.currentLabel(mContext)

    override fun isSliceable(): Boolean = false
}
