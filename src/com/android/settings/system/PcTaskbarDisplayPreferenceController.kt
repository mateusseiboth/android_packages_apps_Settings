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
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import com.android.settings.system.power.setPlainSummary

/**
 * The display that the taskbar's size, pinned apps and auto hide on Settings > System > Taskbar
 * apply to (#486), shown only while more than one display has a taskbar. Each display keeps those
 * options on its own (PcTaskbarDisplays); the page starts on the built-in display, and
 * PcTaskbarFragment hands the choice to those options ([onDisplayChosen]).
 */
class PcTaskbarDisplayPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey),
    Preference.OnPreferenceChangeListener,
    DefaultLifecycleObserver {

    /** Called with [PcTaskbarDisplays.suffixOf] the display chosen. */
    var onDisplayChosen: ((String) -> Unit)? = null

    private var chosen = PcTaskbarDisplays.BUILT_IN
    private var preference: ListPreference? = null

    // Displays come and go while the page is open: the choices follow.
    private val displayListener =
        object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = refresh()

            override fun onDisplayRemoved(displayId: Int) = refresh()

            override fun onDisplayChanged(displayId: Int) {}
        }

    override fun getAvailabilityStatus(): Int =
        if (PcTaskbarDisplays.findTaskbarDisplays(mContext).size > 1) AVAILABLE
        else CONDITIONALLY_UNAVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
    }

    override fun updateState(preference: Preference) {
        val list = preference as? ListPreference ?: return
        val displays = PcTaskbarDisplays.findTaskbarDisplays(mContext)
        list.setEntries(displays.map { it.name as CharSequence }.toTypedArray())
        list.setEntryValues(
            displays.map { PcTaskbarDisplays.suffixOf(it) as CharSequence }.toTypedArray()
        )
        list.value = chosen
        list.setPlainSummary(list.entry)
        super.updateState(preference)
    }

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        choose(newValue as String)
        (preference as? ListPreference)?.let {
            it.value = chosen
            it.setPlainSummary(it.entry)
        }
        return true
    }

    private fun choose(suffix: String) {
        if (suffix == chosen) return
        chosen = suffix
        onDisplayChosen?.invoke(suffix)
    }

    /** The display chosen was disconnected: the options go back to the built-in display. */
    private fun refresh() {
        val displays = PcTaskbarDisplays.findTaskbarDisplays(mContext)
        if (displays.none { PcTaskbarDisplays.suffixOf(it) == chosen }) {
            choose(PcTaskbarDisplays.BUILT_IN)
        }
        val list = preference ?: return
        list.isVisible = isAvailable
        updateState(list)
    }

    override fun onStart(owner: LifecycleOwner) {
        mContext.getSystemService(DisplayManager::class.java)
            ?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
        refresh()
    }

    override fun onStop(owner: LifecycleOwner) {
        mContext.getSystemService(DisplayManager::class.java)
            ?.unregisterDisplayListener(displayListener)
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system
}
