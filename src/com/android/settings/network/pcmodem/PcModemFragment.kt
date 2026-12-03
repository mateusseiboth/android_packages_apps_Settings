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

package com.android.settings.network.pcmodem

import android.app.settings.SettingsEnums
import android.os.Bundle
import android.view.View
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.dashboard.DashboardFragment
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable

/**
 * Settings > Network & internet > Mobile data: the switch and the APN of the PC's built-in modem, and what the
 * modem daemon (pc-modemd) says it is doing. The daemon reads the two choices from system properties.
 */
@SearchIndexable
class PcModemFragment : DashboardFragment() {
    private var isOnScreen = false

    // A LineageOS for PCs page: no metrics category of its own.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun getPreferenceScreenResId(): Int = R.xml.pc_modem_settings

    override fun getLogTag(): String = TAG

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        findPreference<SwitchPreferenceCompat>(KEY_SWITCH)?.setOnPreferenceChangeListener { _, value ->
            PcModemState.setEnabled(value as Boolean)
            true
        }
        findPreference<Preference>(KEY_APN)?.setOnPreferenceClickListener {
            askApn()
            true
        }
    }

    override fun onResume() {
        super.onResume()
        isOnScreen = true
        refresh()
    }

    override fun onPause() {
        isOnScreen = false
        super.onPause()
    }

    private fun refresh() {
        if (!isOnScreen) return
        findPreference<SwitchPreferenceCompat>(KEY_SWITCH)?.isChecked = PcModemState.isEnabled()
        findPreference<Preference>(KEY_APN)?.summary =
            PcModemState.readApn().ifEmpty { getString(R.string.pc_modem_apn_automatic) }
        findPreference<Preference>(KEY_STATUS)?.summary = describeState()
        findPreference<Preference>(KEY_GPS)?.summary = getString(PcModemState.findGpsText())
        view?.postDelayed({ refresh() }, REFRESH_MS)
    }

    private fun describeState(): String {
        val operator = PcModemState.readOperator()
        val text = getString(PcModemState.findStateText(), operator)
        return if (PcModemState.isConnected() && operator.isEmpty()) getString(R.string.pc_modem_state_connected_plain) else text
    }

    private fun askApn() {
        val input = EditText(requireContext()).apply {
            setHint(R.string.pc_modem_apn_hint)
            setSingleLine()
            setText(PcModemState.readApn())
        }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.pc_modem_apn_title)
            .setView(input)
            .setPositiveButton(R.string.pc_modem_apn_save) { _, _ ->
                PcModemState.saveApn(input.text.toString())
                refresh()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    companion object {
        private const val TAG = "PcModemFragment"
        private const val KEY_SWITCH = "pc_modem_switch"
        private const val KEY_APN = "pc_modem_apn"
        private const val KEY_STATUS = "pc_modem_status"
        private const val KEY_GPS = "pc_modem_gps"
        private const val REFRESH_MS = 2000L

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER: BaseSearchIndexProvider =
            BaseSearchIndexProvider(R.xml.pc_modem_settings)
    }
}
