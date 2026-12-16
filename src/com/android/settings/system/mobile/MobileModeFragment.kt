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
import android.content.pm.ApplicationInfo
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
 * Settings > System > Device for Play Store: the switch of the mobile mode, the device list, the
 * mode ("Selected apps" or "All apps") and its list: the apps that get the device, or the ones
 * that keep this PC. Every change goes through [MobileModeController], which also restarts the
 * apps that change side.
 */
@SearchIndexable
class MobileModeFragment : DashboardFragment() {
    private val controller by lazy { MobileModeController(requireContext()) }

    // The list under the mode, one per mode, keyed by MobileModeController.isAllApps.
    private val appLists by lazy {
        mapOf<Boolean, AppList>(false to SelectedApps(), true to ExcludedApps())
    }

    private val appList: AppList
        get() = appLists.getValue(controller.isAllApps)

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
        findPreference<ListPreference>(KEY_APPS_MODE)?.setOnPreferenceChangeListener { _, value ->
            controller.setAllApps(value == MODE_ALL)
            drawMode()
            drawApps()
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
        drawMode()
        drawApps()
    }

    private fun drawSwitch() {
        findPreference<SwitchPreferenceCompat>(KEY_SWITCH)?.isChecked = controller.isEnabled
    }

    private fun drawMode() {
        val mode = findPreference<ListPreference>(KEY_APPS_MODE) ?: return
        mode.entries = arrayOf(
            getString(R.string.pc_mobile_mode_selected_apps_title),
            getString(R.string.pc_mobile_mode_all_apps_title),
        )
        mode.entryValues = arrayOf(MODE_SELECTED, MODE_ALL)
        mode.value = appList.mode
        mode.setSummary(appList.modeSummary)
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
        val list = appList
        category.removeAll()
        category.setTitle(list.title)
        list.fixedRows().forEach { category.addPreference(buildFixedRow(it, list.fixedSummary)) }
        list.read().forEach { category.addPreference(buildExtraRow(it)) }
        category.addPreference(buildAddRow())
    }

    private fun buildFixedRow(label: String, summary: Int) = Preference(requireContext()).apply {
        title = label
        setSummary(summary)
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
            .setPositiveButton(R.string.pc_mobile_mode_remove) { _, _ -> saveApps(appList.read() - pkg) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun pickApp() {
        val choices = listInstalledApps()
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.pc_mobile_mode_add_app_title)
            .setItems(choices.map { it.second }.toTypedArray()) { _, index ->
                saveApps(appList.read() + choices[index].first)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun saveApps(packages: Set<String>) {
        appList.save(packages.toCollection(LinkedHashSet()))
        Toast.makeText(requireContext(), R.string.pc_mobile_mode_apps_restart, Toast.LENGTH_SHORT).show()
        drawApps()
    }

    // Apps with a launcher entry that the current list can take and does not have yet, by name.
    private fun listInstalledApps(): List<Pair<String, String>> {
        val list = appList
        val taken = MobileMode.DEFAULT_PACKAGES + list.read()
        val pm = requireContext().packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(launcher, 0)
            .filter { list.canAdd(it.activityInfo.applicationInfo) }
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

    /** What the list under the mode shows and saves. */
    private interface AppList {
        val mode: String
        val modeSummary: Int
        val title: Int
        val fixedSummary: Int

        /** Rows that cannot be removed, by name. */
        fun fixedRows(): List<String>

        fun read(): Set<String>

        fun save(packages: Set<String>)

        fun canAdd(app: ApplicationInfo): Boolean
    }

    /** "Selected apps": Play Store and the apps the user adds get the device. */
    private inner class SelectedApps : AppList {
        override val mode = MODE_SELECTED
        override val modeSummary = R.string.pc_mobile_mode_selected_apps_summary
        override val title = R.string.pc_mobile_mode_apps_title
        override val fixedSummary = R.string.pc_mobile_mode_fixed_summary

        override fun fixedRows() = MobileMode.DEFAULT_PACKAGES.map { labelOf(it) }

        override fun read(): Set<String> = controller.extraPackages

        override fun save(packages: Set<String>) = controller.setExtraPackages(packages)

        override fun canAdd(app: ApplicationInfo) = true
    }

    /**
     * "All apps": every app the user installed gets the device, except the ones the user adds
     * here. System apps and the Play packages always keep this PC, so they are fixed rows.
     */
    private inner class ExcludedApps : AppList {
        override val mode = MODE_ALL
        override val modeSummary = R.string.pc_mobile_mode_all_apps_summary
        override val title = R.string.pc_mobile_mode_excluded_title
        override val fixedSummary = R.string.pc_mobile_mode_never_summary

        override fun fixedRows() =
            listOf(getString(R.string.pc_mobile_mode_system_apps)) +
                MobileMode.DEFAULT_PACKAGES.map { labelOf(it) }

        override fun read(): Set<String> = controller.excludedPackages

        override fun save(packages: Set<String>) = controller.setExcludedPackages(packages)

        override fun canAdd(app: ApplicationInfo) = (app.flags and ApplicationInfo.FLAG_SYSTEM) == 0
    }

    companion object {
        private const val TAG = "MobileModeFragment"
        private const val KEY_SWITCH = "pc_mobile_mode_switch"
        private const val KEY_APPS_MODE = "pc_mobile_mode_apps_mode"
        private const val MODE_SELECTED = "selected"
        private const val MODE_ALL = "all"
        private const val KEY_PROFILE = "pc_mobile_mode_profile"
        private const val KEY_APPS = "pc_mobile_mode_apps"

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER: BaseSearchIndexProvider =
            BaseSearchIndexProvider(R.xml.pc_mobile_mode_settings)
    }
}
