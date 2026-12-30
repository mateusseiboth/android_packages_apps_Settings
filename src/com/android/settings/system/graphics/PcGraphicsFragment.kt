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

package com.android.settings.system.graphics

import android.app.settings.SettingsEnums
import android.content.Context
import com.android.settings.R
import com.android.settings.dashboard.DashboardFragment
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable

/**
 * Settings > System > Graphics: the NVIDIA options for GPUs nouveau drives, the AMD clocks for GPUs
 * amdgpu drives (#724), and Vulkan on Intel Gen7 graphics when it is offered (see
 * [PcGpuPropertyPreferenceController]). Without any of them the page and its entry are hidden.
 */
@SearchIndexable
class PcGraphicsFragment : DashboardFragment() {

    // A LineageOS for PCs page: no metrics category of its own.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun getPreferenceScreenResId(): Int = R.xml.pc_graphics_settings

    override fun getLogTag(): String = TAG

    companion object {
        private const val TAG = "PcGraphicsFragment"

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER: BaseSearchIndexProvider =
            object : BaseSearchIndexProvider(R.xml.pc_graphics_settings) {
                override fun isPageSearchEnabled(context: Context): Boolean = PcGpuOptions.hasAny()
            }
    }
}
