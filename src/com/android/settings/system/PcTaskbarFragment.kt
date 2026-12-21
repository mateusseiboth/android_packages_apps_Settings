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

import android.app.settings.SettingsEnums
import android.content.Context
import com.android.settings.R
import com.android.settings.dashboard.DashboardFragment
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable

/**
 * Settings > System > Taskbar: the layout of the PC's bar (two bars, single bar, classic) and what
 * the bar shows. The taskbar's size, pinned apps and auto hide apply to the display chosen on the
 * page, each display keeping its own (PcTaskbarDisplayPreferenceController, #486).
 */
@SearchIndexable
class PcTaskbarFragment : DashboardFragment() {

    // A LineageOS for PCs page: no metrics category of its own.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun getPreferenceScreenResId(): Int = R.xml.pc_taskbar_settings

    override fun getLogTag(): String = TAG

    override fun onAttach(context: Context) {
        super.onAttach(context)
        use(PcTaskbarDisplayPreferenceController::class.java)?.onDisplayChosen = ::applyDisplay
    }

    /** The options each display keeps now show and change the display with [suffix]. */
    private fun applyDisplay(suffix: String) {
        findDisplayOptions().forEach { it?.displaySuffix = suffix }
        updatePreferenceStates()
    }

    /** The options each display keeps on its own (PcTaskbarDisplays). */
    private fun findDisplayOptions(): List<PcTaskbarDisplayOption?> =
        listOf(
            use(PcTaskbarSizePreferenceController::class.java),
            use(PcTaskbarPinnedLimitPreferenceController::class.java),
            use(PcTaskbarAutoHidePreferenceController::class.java),
        )

    companion object {
        private const val TAG = "PcTaskbarFragment"

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER: BaseSearchIndexProvider =
            BaseSearchIndexProvider(R.xml.pc_taskbar_settings)
    }
}
