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

package com.android.settings.system.mobile

import android.app.settings.SettingsEnums
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.SwitchPreferenceCompat
import com.android.internal.pc.MobileMode
import com.android.internal.pc.MobileModeController
import com.android.settings.R
import com.android.settings.dashboard.DashboardFragment
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable

/**
 * Settings > System > Device for Play Store: the switch of the mobile mode, the device list and
 * the apps that receive it. Every change goes through [MobileModeController], which also restarts
 * the marked apps.
 */
@SearchIndexable
class MobileModeFragment : DashboardFragment() {
    private val controller by lazy { MobileModeController(requireContext()) }

    // A LineageOS for PCs page: no metrics category of its own.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun getPreferenceScreenResId(): Int = R.xml.pc_mobile_mode_settings

    override fun getLogTag(): String = TAG

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        findPreference<SwitchPreferenceCompat>(KEY_SWITCH)?.setOnPreferenceChangeListener { _, value ->
            controller.setEnabled(value as Boolean)
            true
        }
        findPreference<SwitchPreferenceCompat>(KEY_ALL_APPS)?.setOnPreferenceChangeListener { _, value ->
            controller.setAllApps(value as Boolean)
            true
        }
        findPreference<ListPreference>(KEY_PROFILE)?.setOnPreferenceChangeListener { _, value ->
            controller.setProfile(value as String)
            true
        }
    }

    override fun onResume() {
        super.onResume()
        drawSwitch()
        drawProfiles()
        drawApps()
    }

    private fun drawSwitch() {
        findPreference<SwitchPreferenceCompat>(KEY_SWITCH)?.isChecked = controller.isEnabled
        findPreference<SwitchPreferenceCompat>(KEY_ALL_APPS)?.isChecked = controller.isAllApps
    }

    // "This PC" is the empty id: no device, only the locked phone state.
    private fun drawProfiles() {
        val list = findPreference<ListPreference>(KEY_PROFILE) ?: return
        val profiles = controller.listProfiles()
        list.entries = (listOf(getString(R.string.pc_mobile_mode_profile_this_pc)) + profiles.map { it.name })
            .toTypedArray()
        list.entryValues = (listOf("") + profiles.map { it.id }).toTypedArray()
        list.value = profiles.firstOrNull { it.id == controller.profileId }?.id ?: ""
    }

    private fun drawApps() {
        val category = findPreference<PreferenceCategory>(KEY_APPS) ?: return
        category.removeAll()
        MobileMode.DEFAULT_PACKAGES.forEach { category.addPreference(buildFixedRow(it)) }
        controller.extraPackages.forEach { category.addPreference(buildExtraRow(it)) }
        category.addPreference(buildAddRow())
    }

    private fun buildFixedRow(pkg: String) = Preference(requireContext()).apply {
        title = labelOf(pkg)
        setSummary(R.string.pc_mobile_mode_fixed_summary)
        isSelectable = false
    }

    private fun buildExtraRow(pkg: String) = Preference(requireContext()).apply {
        title = labelOf(pkg)
        setSummary(R.string.pc_mobile_mode_extra_summary)
        setOnPreferenceClickListener {
            confirmRemove(pkg)
            true
        }
    }

    private fun buildAddRow() = Preference(requireContext()).apply {
        setTitle(R.string.pc_mobile_mode_add_app)
        setOnPreferenceClickListener {
            pickApp()
            true
        }
    }

    private fun confirmRemove(pkg: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.pc_mobile_mode_remove_title, labelOf(pkg)))
            .setPositiveButton(R.string.pc_mobile_mode_remove) { _, _ -> saveExtras(controller.extraPackages - pkg) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun pickApp() {
        val choices = listInstalledApps()
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.pc_mobile_mode_add_app_title)
            .setItems(choices.map { it.second }.toTypedArray()) { _, index ->
                saveExtras(controller.extraPackages + choices[index].first)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun saveExtras(packages: Set<String>) {
        controller.setExtraPackages(packages.toCollection(LinkedHashSet()))
        Toast.makeText(requireContext(), R.string.pc_mobile_mode_apps_restart, Toast.LENGTH_SHORT).show()
        drawApps()
    }

    // Apps with a launcher entry that are not already on the list, by name.
    private fun listInstalledApps(): List<Pair<String, String>> {
        val taken = MobileMode.DEFAULT_PACKAGES + controller.extraPackages
        val pm = requireContext().packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first !in taken }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }

    private fun labelOf(pkg: String): String = try {
        val pm = requireContext().packageManager
        pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        pkg
    }

    companion object {
        private const val TAG = "MobileModeFragment"
        private const val KEY_SWITCH = "pc_mobile_mode_switch"
        private const val KEY_ALL_APPS = "pc_mobile_mode_all_apps"
        private const val KEY_PROFILE = "pc_mobile_mode_profile"
        private const val KEY_APPS = "pc_mobile_mode_apps"

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER: BaseSearchIndexProvider =
            BaseSearchIndexProvider(R.xml.pc_mobile_mode_settings)
    }
}
