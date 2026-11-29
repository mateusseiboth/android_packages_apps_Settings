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

package com.android.settings.system.power

import android.app.settings.SettingsEnums

import androidx.preference.PreferenceCategory

import com.android.settings.R
import com.android.settings.dashboard.DashboardFragment
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable

/**
 * Settings > System > Power: power button, lid, performance, battery charge limit, and the processor
 * and cooling controls this PC has.
 */
@SearchIndexable
class PowerSettingsFragment : DashboardFragment() {

    // A LineageOS for PCs page: no metrics category of its own.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun getPreferenceScreenResId(): Int = R.xml.pc_power_settings

    override fun getLogTag(): String = TAG

    /** A category whose items this PC has none of goes too, instead of a title alone. */
    override fun updatePreferenceStates() {
        super.updatePreferenceStates()
        val screen = preferenceScreen ?: return
        for (i in 0 until screen.preferenceCount) {
            val category = screen.getPreference(i) as? PreferenceCategory ?: continue
            category.isVisible = (0 until category.preferenceCount).any { category.getPreference(it).isVisible }
        }
    }

    companion object {
        private const val TAG = "PowerSettingsFragment"

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER: BaseSearchIndexProvider =
            BaseSearchIndexProvider(R.xml.pc_power_settings)
    }
}
