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

package com.android.settings.system.root

import android.app.settings.SettingsEnums
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.dashboard.DashboardFragment
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable
import java.util.concurrent.Executors

/** Settings > System > Root access: the switch (off by default) and the way to the root manager. */
@SearchIndexable
class RootAccessFragment : DashboardFragment() {
    private val worker = Executors.newSingleThreadExecutor()
    private val client by lazy { PcRootClient(requireContext()) }

    // A LineageOS for PCs page: no metrics category of its own.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun getPreferenceScreenResId(): Int = R.xml.pc_root_settings

    override fun getLogTag(): String = TAG

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        findPreference<SwitchPreferenceCompat>(KEY_SWITCH)?.setOnPreferenceChangeListener { _, value ->
            onSwitchChange(value as Boolean)
            false
        }
        findPreference<Preference>(KEY_MANAGER)?.setOnPreferenceClickListener {
            openManager()
            true
        }
    }

    override fun onResume() {
        super.onResume()
        readState()
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    // The switch only moves when the manager confirms the new state (we return false above).
    private fun onSwitchChange(isOn: Boolean) {
        if (!isOn) return writeState(false)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.pc_root_confirm_title)
            .setMessage(R.string.pc_root_confirm_message)
            .setPositiveButton(R.string.pc_root_confirm_on) { _, _ -> writeState(true) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun readState() = runOnWorker { client.readEnabled() }

    private fun writeState(isOn: Boolean) = runOnWorker { client.writeEnabled(isOn) }

    private fun runOnWorker(call: () -> Boolean?) {
        if (worker.isShutdown) return
        worker.execute {
            val state = call()
            activity?.runOnUiThread { drawState(state) }
        }
    }

    private fun drawState(state: Boolean?) {
        if (state == null) {
            Toast.makeText(context ?: return, R.string.pc_root_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        findPreference<SwitchPreferenceCompat>(KEY_SWITCH)?.isChecked = state
    }

    private fun openManager() {
        val context = context ?: return
        val intent = context.packageManager
            .getLaunchIntentForPackage(context.getString(R.string.pc_root_package)) ?: return
        context.startActivity(intent)
    }

    companion object {
        private const val TAG = "RootAccessFragment"
        private const val KEY_SWITCH = "pc_root_switch"
        private const val KEY_MANAGER = "pc_root_manager"

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER: BaseSearchIndexProvider =
            BaseSearchIndexProvider(R.xml.pc_root_settings)
    }
}
