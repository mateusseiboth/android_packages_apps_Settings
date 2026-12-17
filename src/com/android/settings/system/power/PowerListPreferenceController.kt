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

import android.app.ActivityManager
import android.content.Context
import android.os.SystemProperties
import android.provider.Settings
import android.text.format.Formatter
import android.util.TypedValue
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

import androidx.appcompat.app.AlertDialog
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen

import com.android.settings.R
import com.android.settings.core.BasePreferenceController

/** A list of choices, each a stored value shown with its label. */
abstract class PowerListPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey), Preference.OnPreferenceChangeListener {

    /** Stored value to label, in the order shown. */
    protected abstract fun choices(): Map<String, Int>

    protected abstract fun readValue(): String

    /** Returns whether the value was stored. */
    protected abstract fun writeValue(value: String): Boolean

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        val preference: ListPreference = screen.findPreference(preferenceKey) ?: return
        val choices = choices()
        preference.setEntries(choices.values.map { mContext.getText(it) }.toTypedArray())
        preference.setEntryValues(choices.keys.toTypedArray<CharSequence>())
    }

    override fun updateState(preference: Preference) {
        (preference as ListPreference).value = readValue()
        super.updateState(preference)
    }

    // AbstractPreferenceController sets the summary straight; a ListPreference formats it (ListSummary.kt).
    override fun refreshSummary(preference: Preference?) {
        val summary = summary ?: return
        preference?.setPlainSummary(summary)
    }

    override fun getSummary(): CharSequence? = choices()[readValue()]?.let { mContext.getText(it) }

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        if (!writeValue(newValue as String)) {
            return false
        }
        refreshSummary(preference)
        return true
    }
}

/**
 * The size of the compressed swap in RAM (zram, #326), read by init at the next boot
 * (device init.pc.tuning.rc): persist.sys.pc.zram is auto, off, 25, 50 or custom, and custom takes
 * persist.sys.pc.zram_percent of the RAM. "Restart to apply" stays until the PC restarts, unless the
 * choice goes back to the one it started with.
 */
class ZramPreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun choices(): Map<String, Int> = CHOICES

    override fun readValue(): String = SystemProperties.get(PROP_MODE, AUTO).takeIf { it in CHOICES } ?: AUTO

    override fun writeValue(value: String): Boolean {
        rememberBootChoice()
        return runCatching { SystemProperties.set(PROP_MODE, value) }.isSuccess
    }

    override fun getSummary(): CharSequence? {
        val choice = if (readValue() == CUSTOM) percentLabel(customPercent()) else super.getSummary()
        return if (isRestartPending()) mContext.getString(R.string.pc_zram_restart, choice) else choice
    }

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        if (newValue != CUSTOM) return super.onPreferenceChange(preference, newValue)
        showSizeDialog(preference as ListPreference)
        return false
    }

    /** A slider from 10% to 100% of the RAM, in steps of 5, with the size in GB. */
    private fun showSizeDialog(preference: ListPreference) {
        val context = preference.context
        val label = TextView(context)
        val slider = SeekBar(context).apply {
            max = (MAX_PERCENT - MIN_PERCENT) / STEP
            progress = (customPercent() - MIN_PERCENT) / STEP
        }
        val percentOf = { progress: Int -> MIN_PERCENT + progress * STEP }
        label.text = percentLabel(percentOf(slider.progress))
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                label.text = percentLabel(percentOf(progress))
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
        val padding = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 24f,
            context.resources.displayMetrics).toInt()
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding / 2, padding, 0)
            addView(label)
            addView(slider)
        }
        AlertDialog.Builder(context)
            .setTitle(R.string.pc_zram_custom)
            .setView(content)
            .setPositiveButton(R.string.pc_power_save) { _, _ ->
                if (saveCustom(percentOf(slider.progress))) preference.value = CUSTOM
                refreshSummary(preference)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun saveCustom(percent: Int): Boolean {
        rememberBootChoice()
        return runCatching {
            SystemProperties.set(PROP_PERCENT, percent.toString())
            SystemProperties.set(PROP_MODE, CUSTOM)
        }.isSuccess
    }

    private fun customPercent(): Int =
        SystemProperties.getInt(PROP_PERCENT, DEFAULT_PERCENT).coerceIn(MIN_PERCENT, MAX_PERCENT)

    private fun percentLabel(percent: Int): String {
        val memory = ActivityManager.MemoryInfo()
        mContext.getSystemService(ActivityManager::class.java)?.getMemoryInfo(memory)
        val size = Formatter.formatShortFileSize(mContext, memory.totalMem / 100 * percent)
        return mContext.getString(R.string.pc_zram_percent, percent, size)
    }

    /** The choice init used at this boot, as "mode" or "custom:percent". */
    private fun currentChoice(): String {
        val mode = SystemProperties.get(PROP_MODE, AUTO).ifEmpty { AUTO }
        return if (mode == CUSTOM) "$CUSTOM:${SystemProperties.get(PROP_PERCENT)}" else mode
    }

    private fun bootCount(): Int = Settings.Global.getInt(mContext.contentResolver, Settings.Global.BOOT_COUNT, 0)

    private fun prefs() = mContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Keeps the choice of this boot before its first change. */
    private fun rememberBootChoice() {
        if (prefs().getInt(KEY_BOOT, -1) == bootCount()) return
        prefs().edit().putInt(KEY_BOOT, bootCount()).putString(KEY_CHOICE, currentChoice()).apply()
    }

    private fun isRestartPending(): Boolean =
        prefs().getInt(KEY_BOOT, -1) == bootCount() && prefs().getString(KEY_CHOICE, null) != currentChoice()

    companion object {
        private const val PROP_MODE = "persist.sys.pc.zram"
        private const val PROP_PERCENT = "persist.sys.pc.zram_percent"
        private const val AUTO = "auto"
        private const val CUSTOM = "custom"
        private const val MIN_PERCENT = 10
        private const val MAX_PERCENT = 100
        private const val STEP = 5
        private const val DEFAULT_PERCENT = 50
        private const val PREFS = "pc_zram"
        private const val KEY_BOOT = "boot_count"
        private const val KEY_CHOICE = "boot_choice"

        private val CHOICES = linkedMapOf(
            "off" to R.string.pc_zram_off,
            AUTO to R.string.pc_zram_auto,
            "25" to R.string.pc_zram_25,
            "50" to R.string.pc_zram_50,
            CUSTOM to R.string.pc_zram_custom,
        )
    }
}
