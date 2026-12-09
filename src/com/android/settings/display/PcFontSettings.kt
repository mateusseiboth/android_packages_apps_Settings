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

import android.app.AlertDialog
import android.app.settings.SettingsEnums
import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.fonts.FontManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.widget.RadioButtonPickerFragment
import com.android.settingslib.widget.CandidateInfo
import com.android.settingslib.widget.FooterPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings > Display > Font: the system font (see [PcSystemFonts]) and "Add font", which installs
 * a TTF or OTF file the person picks and uses it.
 */
class PcFontSettings : RadioButtonPickerFragment() {

    private val pickFont =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri ?: return@registerForActivityResult
            applyInBackground { context -> PcSystemFonts.add(context, uri) }
        }

    private var isWorking = false

    // A LineageOS for PCs page: no metrics category of its own.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun getPreferenceScreenResId(): Int = R.xml.pc_font_settings

    override fun getCandidates(): List<CandidateInfo> =
        PcSystemFonts.choices(requireContext()).map(::FontCandidate)

    override fun getDefaultKey(): String = PcSystemFonts.currentKey(requireContext())

    /** Applies off the main thread; the list shows the new choice when FontManager is done. */
    override fun setDefaultKey(key: String): Boolean {
        if (key == getDefaultKey()) return true
        val choice = PcSystemFonts.choices(requireContext()).firstOrNull { it.key == key }
        choice ?: return false
        applyInBackground { context -> PcSystemFonts.apply(context, choice) }
        return false
    }

    override fun addStaticPreferences(screen: PreferenceScreen) {
        val add = Preference(prefContext)
        add.key = KEY_ADD
        add.setTitle(R.string.pc_font_add)
        add.setSummary(R.string.pc_font_add_summary)
        add.setIcon(R.drawable.ic_add_24dp)
        add.setOnPreferenceClickListener {
            if (!isWorking) pickFont.launch(PcSystemFonts.MIME_TYPES)
            true
        }
        screen.addPreference(add)

        val footer = FooterPreference(prefContext)
        footer.key = KEY_FOOTER
        footer.setTitle(R.string.pc_font_footer)
        screen.addPreference(footer)
    }

    private fun applyInBackground(work: (Context) -> Int) {
        if (isWorking) return
        isWorking = true
        val context = requireContext().applicationContext
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { work(context) }
            isWorking = false
            updateCandidates()
            errorMessage(result)?.let(::showError)
        }
    }

    private fun showError(message: Int) {
        AlertDialog.Builder(requireContext())
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private class FontCandidate(private val choice: PcSystemFonts.Choice) : CandidateInfo(true) {
        override fun loadLabel(): CharSequence = choice.label

        override fun loadIcon(): Drawable? = null

        override fun getKey(): String = choice.key
    }

    private companion object {
        const val KEY_ADD = "pc_font_add"
        const val KEY_FOOTER = "pc_font_footer"

        private val ERRORS =
            mapOf(
                FontManager.RESULT_ERROR_INVALID_FONT_FILE to R.string.pc_font_error_file,
                FontManager.RESULT_ERROR_INVALID_FONT_NAME to R.string.pc_font_error_file,
                FontManager.RESULT_ERROR_VERIFICATION_FAILURE to R.string.pc_font_error_disk,
                FontManager.RESULT_ERROR_FONT_UPDATER_DISABLED to R.string.pc_font_error_disk,
                FontManager.RESULT_ERROR_DOWNGRADING to R.string.pc_font_error_older,
            )

        /** null on success; FontManager's other failures get the generic message. */
        fun errorMessage(result: Int): Int? =
            if (result == FontManager.RESULT_SUCCESS) null
            else ERRORS[result] ?: R.string.pc_font_error
    }
}
