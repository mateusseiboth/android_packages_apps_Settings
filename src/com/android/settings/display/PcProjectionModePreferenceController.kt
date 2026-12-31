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

package com.android.settings.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.SystemProperties
import android.os.UserHandle
import android.provider.Settings
import android.view.Display
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import com.android.settings.system.power.setPlainSummary

/**
 * "Multiple screens" (#772): what a connected monitor shows, as the projection choices of a desktop
 * system.
 * - Extend (the default): the monitor is a screen of its own.
 * - Duplicate: the monitor shows the PC's screen (Settings.Secure.mirror_built_in_display,
 *   applied by DisplayManagerService at once).
 * - PC screen only: every monitor stays off (Settings.Global pc_projection_mode, applied by
 *   ExternalDisplayPolicy at once and to monitors connected later).
 * - Second screen only: the PC's own screen stays off and the monitor is the main display
 *   (persist.sys.pc.display.external_only, read by drm_hwcomposer when it starts: from the next
 *   restart, #283).
 * The row shows while a monitor is connected (also one this setting turned off), and while a mode
 * other than Extend is chosen, so it can be put back from the monitor.
 */
class PcProjectionModePreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey), Preference.OnPreferenceChangeListener {

    /** "Second screen only" changed here: it applies from the next restart. */
    private var isRestartPending = false

    override fun getAvailabilityStatus(): Int =
        if (hasMonitor() || currentMode() != EXTEND) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        val preference: ListPreference = screen.findPreference(preferenceKey) ?: return
        preference.entries = MODES.map { mContext.getString(titleOf(it)) }.toTypedArray()
        preference.entryValues = MODES.toTypedArray()
    }

    override fun updateState(preference: Preference) {
        (preference as ListPreference).value = currentMode()
        super.updateState(preference)
    }

    override fun refreshSummary(preference: Preference?) {
        preference?.setPlainSummary(summary)
    }

    override fun getSummary(): CharSequence {
        val mode = currentMode()
        val title = mContext.getString(titleOf(mode))
        return if (isRestartPending) {
            mContext.getString(R.string.pc_projection_restart, title)
        } else {
            title
        }
    }

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        val mode = newValue as String
        if (mode !in MODES) return false
        val saved = runCatching {
            Settings.Global.putString(mContext.contentResolver, MODE_SETTING, mode)
            Settings.Secure.putIntForUser(
                mContext.contentResolver,
                Settings.Secure.MIRROR_BUILT_IN_DISPLAY,
                if (mode == DUPLICATE) 1 else 0,
                UserHandle.USER_CURRENT,
            )
            SystemProperties.set(EXTERNAL_ONLY_PROPERTY, if (mode == SECOND_ONLY) "1" else "0")
        }.isSuccess
        if (saved) {
            isRestartPending = isRestartPending || mode == SECOND_ONLY
            refreshSummary(preference)
        }
        return saved
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    /** The chosen mode; "second only" while its property is set, whatever set it. */
    private fun currentMode(): String {
        if (SystemProperties.getBoolean(EXTERNAL_ONLY_PROPERTY, false)) return SECOND_ONLY
        val mode = Settings.Global.getString(mContext.contentResolver, MODE_SETTING)
        if (mode == PC_ONLY) return PC_ONLY
        val isMirroring = Settings.Secure.getIntForUser(
            mContext.contentResolver, Settings.Secure.MIRROR_BUILT_IN_DISPLAY, 0,
            UserHandle.USER_CURRENT) != 0
        return if (isMirroring) DUPLICATE else EXTEND
    }

    // A monitor, not a cast or a remote session's virtual display, also one "PC screen only" off.
    private fun hasMonitor(): Boolean =
        mContext.getSystemService(DisplayManager::class.java)
            .getDisplays(DisplayManager.DISPLAY_CATEGORY_ALL_INCLUDING_DISABLED)
            .any { it.type == Display.TYPE_EXTERNAL }

    private fun titleOf(mode: String): Int =
        when (mode) {
            DUPLICATE -> R.string.pc_projection_duplicate
            PC_ONLY -> R.string.pc_projection_pc_only
            SECOND_ONLY -> R.string.pc_projection_second_only
            else -> R.string.pc_projection_extend
        }

    companion object {
        /** Read by ExternalDisplayPolicy (frameworks/base pc, #772). */
        const val MODE_SETTING = "pc_projection_mode"
        const val EXTEND = "extend"
        const val DUPLICATE = "duplicate"
        const val PC_ONLY = "pc_only"
        const val SECOND_ONLY = "second_only"
        private val MODES = listOf(EXTEND, DUPLICATE, PC_ONLY, SECOND_ONLY)
        /** drm_hwcomposer leaves the built-in panel out from the next start (#283). */
        const val EXTERNAL_ONLY_PROPERTY = PcExternalOnlyPreferenceController.PROPERTY
    }
}
