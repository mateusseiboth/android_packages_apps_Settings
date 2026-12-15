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

package com.android.settings.connecteddevice

import android.content.Context
import android.content.Intent
import android.provider.Settings

import androidx.preference.Preference

import com.android.settings.R
import com.android.settings.core.BasePreferenceController

/**
 * Opens CapivaConnect's settings (the phone link: its main switch, pairing and the phone app's QR
 * code); hidden where that app is not installed. The summary says whether its main switch is on.
 */
class CapivaConnectPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (capivaConnectIntent() == null) UNSUPPORTED_ON_DEVICE else AVAILABLE

    override fun getSummary(): CharSequence =
        mContext.getString(if (isEnabled()) R.string.switch_on_text else R.string.switch_off_text)

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        refreshSummary(preference)
    }

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (preferenceKey != preference.key) {
            return false
        }
        val intent = capivaConnectIntent() ?: return false
        preference.context.startActivity(intent)
        return true
    }

    // The key is CapivaConnect's ConnectSettings.KEY_ENABLED; on by default (unset counts as on).
    private fun isEnabled(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, ENABLED_KEY, 1) == 1

    private fun capivaConnectIntent(): Intent? {
        val intent = Intent(mContext.getString(R.string.capiva_connect_action))
            .setPackage(mContext.getString(R.string.capiva_connect_package))
        mContext.packageManager.resolveActivity(intent, 0) ?: return null
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private companion object {
        const val ENABLED_KEY = "capiva_connect_enabled"
    }
}
