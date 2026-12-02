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

package com.android.settings.network

import android.content.Context
import android.content.Intent

import androidx.preference.Preference

import com.android.settings.R
import com.android.settings.core.BasePreferenceController

/** Opens the network manager (PcNetwork); hidden where that app is not installed. */
class NetworkManagerPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (networkManagerIntent() == null) UNSUPPORTED_ON_DEVICE else AVAILABLE

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (preferenceKey != preference.key) {
            return false
        }
        val intent = networkManagerIntent() ?: return false
        preference.context.startActivity(intent)
        return true
    }

    private fun networkManagerIntent(): Intent? {
        val intent = Intent(mContext.getString(R.string.network_manager_action))
            .setPackage(mContext.getString(R.string.network_manager_package))
        mContext.packageManager.resolveActivity(intent, 0) ?: return null
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
