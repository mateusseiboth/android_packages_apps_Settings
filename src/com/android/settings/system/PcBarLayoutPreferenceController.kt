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

import android.content.Context
import android.provider.Settings
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController

/**
 * Picks the layout of the PC's bar by writing the two Settings.Secure flags that describe it:
 * pc_single_bar and pc_classic_bar. SystemUI and the launcher's taskbar watch both and restart their
 * interface on a change.
 */
class PcBarLayoutPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    private var picker: PcBarLayoutPreference? = null

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        picker = screen.findPreference<Preference>(preferenceKey) as? PcBarLayoutPreference
        picker?.onLayoutSelected = ::select
    }

    override fun updateState(preference: Preference) {
        (preference as? PcBarLayoutPreference)?.selectedLayout = current()
    }

    private fun current(): PcBarLayout =
        PcBarLayout.of(read(SINGLE_BAR), read(CLASSIC_BAR))

    private fun read(name: String): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, name, 0) != 0

    private fun write(name: String, on: Boolean) {
        Settings.Secure.putInt(mContext.contentResolver, name, if (on) 1 else 0)
    }

    /**
     * The classic flag counts only while the single bar is on, so the order of the two writes keeps
     * the bar from restarting twice: classic first when the single bar is going on, last when it is
     * going off.
     */
    private fun select(layout: PcBarLayout) {
        val writes =
            listOf(CLASSIC_BAR to layout.classicBar, SINGLE_BAR to layout.singleBar)
                .let { if (layout.singleBar) it else it.reversed() }
        writes.forEach { (name, on) -> write(name, on) }
        picker?.selectedLayout = layout
    }

    override fun isSliceable(): Boolean = false

    companion object {
        const val SINGLE_BAR = "pc_single_bar"
        const val CLASSIC_BAR = "pc_classic_bar"
    }
}
