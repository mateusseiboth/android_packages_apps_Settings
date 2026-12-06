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
import android.content.Intent
import com.android.settings.R
import com.android.settings.core.BasePreferenceController

/**
 * The link to LineageOS' status bar options (clock, battery, network traffic). They live in
 * LineageParts, so the row goes away on a build without it.
 */
class PcStatusBarLinkPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (mContext.packageManager.resolveActivity(statusBarIntent(), 0) != null) AVAILABLE
        else UNSUPPORTED_ON_DEVICE

    private fun statusBarIntent(): Intent =
        Intent(mContext.getString(R.string.pc_bar_status_bar_action))

    override fun isSliceable(): Boolean = false
}
