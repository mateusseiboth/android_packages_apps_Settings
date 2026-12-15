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

package com.android.settings.wifi

import android.content.Context
import android.provider.Settings

import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * Wi-Fi power saving (Settings.Global pc_wifi_power_save, on when unset, #325). Off, ClientModeImpl
 * (packages/modules/Wifi pc) keeps the adapter out of power save whatever Wi-Fi lock, DHCP or
 * reconnect asks for. It observes the key, so a change applies at once to the connected network.
 */
class PcWifiPowerSavePreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun isChecked(): Boolean =
        Settings.Global.getInt(mContext.contentResolver, SETTING, 1) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Global.putInt(mContext.contentResolver, SETTING, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_network

    companion object {
        private const val SETTING = "pc_wifi_power_save"
    }
}
