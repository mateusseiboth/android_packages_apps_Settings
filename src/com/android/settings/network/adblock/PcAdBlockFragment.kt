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

package com.android.settings.network.adblock

import android.app.settings.SettingsEnums
import android.content.Context
import android.os.Bundle
import android.text.format.DateUtils
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.dashboard.DashboardFragment
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable
import java.text.NumberFormat
import java.util.concurrent.Executors

/**
 * Settings > Network & internet > Ad blocking. The work is PcAdBlock's (a system app): this page only reads
 * its state and sends changes, always off the main thread.
 */
@SearchIndexable
class PcAdBlockFragment : DashboardFragment() {
    private val worker = Executors.newSingleThreadExecutor()
    private val client by lazy { PcAdBlockClient(requireContext()) }
    private var state: AdBlockState? = null
    private var isOnScreen = false

    // A LineageOS for PCs page: no metrics category of its own.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun getPreferenceScreenResId(): Int = R.xml.pc_adblock_settings

    override fun getLogTag(): String = TAG

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        findPreference<SwitchPreferenceCompat>(KEY_SWITCH)?.setOnPreferenceChangeListener { _, value ->
            send(PcAdBlockClient.SET_ENABLED, isOn = value as Boolean)
            true
        }
        findPreference<Preference>(KEY_UPDATE)?.setOnPreferenceClickListener {
            send(PcAdBlockClient.UPDATE_NOW)
            true
        }
        findPreference<Preference>(KEY_ADD_LIST)?.setOnPreferenceClickListener {
            askText(R.string.pc_adblock_add_list, R.string.pc_adblock_list_hint, PcAdBlockClient.ADD_LIST)
            true
        }
        findPreference<Preference>(KEY_ADD_ALLOW)?.setOnPreferenceClickListener {
            askText(R.string.pc_adblock_add_allow, R.string.pc_adblock_domain_hint, PcAdBlockClient.ADD_ALLOW)
            true
        }
        findPreference<Preference>(KEY_ADD_BLOCK)?.setOnPreferenceClickListener {
            askText(R.string.pc_adblock_add_block, R.string.pc_adblock_domain_hint, PcAdBlockClient.ADD_BLOCK)
            true
        }
    }

    override fun onResume() {
        super.onResume()
        isOnScreen = true
        send(PcAdBlockClient.GET_STATE)
    }

    override fun onPause() {
        isOnScreen = false
        super.onPause()
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    /** One call to PcAdBlock, then the page draws what it answered; while it updates, ask again soon. */
    private fun send(method: String, value: String? = null, isOn: Boolean = false) {
        val context = context ?: return
        if (worker.isShutdown) return
        worker.execute {
            val answer = client.call(method, value, isOn)
            activity?.runOnUiThread {
                if (answer == null) return@runOnUiThread showUnavailable(context)
                state = answer
                draw(answer)
                if (answer.isUpdating && isOnScreen) view?.postDelayed({ if (isOnScreen) send(PcAdBlockClient.GET_STATE) }, POLL_MS)
            }
        }
    }

    private fun showUnavailable(context: Context) =
        Toast.makeText(context, R.string.pc_adblock_unavailable, Toast.LENGTH_SHORT).show()

    private fun draw(s: AdBlockState) {
        findPreference<SwitchPreferenceCompat>(KEY_SWITCH)?.isChecked = s.isEnabled
        drawStatus(s)
        drawUpdate(s)
        drawLists(s)
        drawNames(KEY_ALLOW, s.allow, PcAdBlockClient.REMOVE_ALLOW, R.string.pc_adblock_remove_allow)
        drawNames(KEY_BLOCK, s.block, PcAdBlockClient.REMOVE_BLOCK, R.string.pc_adblock_remove_block)
    }

    private fun drawStatus(s: AdBlockState) {
        val count = NumberFormat.getIntegerInstance().format(s.blockedCount)
        val last = if (s.lastUpdateMillis == 0L) getString(R.string.pc_adblock_never)
        else DateUtils.getRelativeTimeSpanString(s.lastUpdateMillis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
        findPreference<Preference>(KEY_STATUS)?.summary = getString(R.string.pc_adblock_status, count, last)
    }

    private fun drawUpdate(s: AdBlockState) {
        findPreference<Preference>(KEY_UPDATE)?.apply {
            isEnabled = !s.isUpdating
            summary = if (s.isUpdating) getString(R.string.pc_adblock_updating) else null
        }
    }

    private fun drawLists(s: AdBlockState) {
        val category = findPreference<PreferenceCategory>(KEY_LISTS) ?: return
        clearRows(category, KEY_ADD_LIST)
        s.lists.forEach { list ->
            category.addPreference(Preference(requireContext()).apply {
                key = ROW_PREFIX + list.url
                title = list.url
                summary = describeList(list)
                order = ORDER_ROW
                setOnPreferenceClickListener { showListMenu(list); true }
            })
        }
    }

    private fun describeList(list: AdBlockList): String {
        val count = NumberFormat.getIntegerInstance().format(list.domainCount)
        val state = getString(if (list.isEnabled) R.string.pc_adblock_list_on else R.string.pc_adblock_list_off)
        val detail = list.error.ifEmpty { getString(R.string.pc_adblock_list_count, count) }
        return "$state, $detail"
    }

    private fun showListMenu(list: AdBlockList) {
        val toggle = getString(if (list.isEnabled) R.string.pc_adblock_turn_off else R.string.pc_adblock_turn_on)
        val actions: List<Pair<String, () -> Unit>> = listOf(
            toggle to { send(PcAdBlockClient.SET_LIST_ENABLED, list.url, !list.isEnabled) },
            getString(R.string.pc_adblock_remove) to { send(PcAdBlockClient.REMOVE_LIST, list.url) },
        )
        AlertDialog.Builder(requireContext())
            .setTitle(list.url)
            .setItems(actions.map { it.first }.toTypedArray()) { _, which -> actions[which].second() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun drawNames(categoryKey: String, names: List<String>, removeMethod: String, titleRes: Int) {
        val category = findPreference<PreferenceCategory>(categoryKey) ?: return
        clearRows(category, categoryKey + ADD_SUFFIX)
        names.forEach { name ->
            category.addPreference(Preference(requireContext()).apply {
                key = ROW_PREFIX + categoryKey + name
                title = name
                order = ORDER_ROW
                setOnPreferenceClickListener { confirmRemove(name, removeMethod, titleRes); true }
            })
        }
    }

    private fun confirmRemove(name: String, removeMethod: String, titleRes: Int) {
        AlertDialog.Builder(requireContext())
            .setTitle(titleRes)
            .setMessage(name)
            .setPositiveButton(R.string.pc_adblock_remove) { _, _ -> send(removeMethod, name) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    /** Takes the rows drawn earlier out; the "Add" row (a fixed preference) stays. */
    private fun clearRows(category: PreferenceCategory, keepKey: String) {
        val rows = (0 until category.preferenceCount).map { category.getPreference(it) }.filter { it.key != keepKey }
        rows.forEach { category.removePreference(it) }
    }

    private fun askText(titleRes: Int, hintRes: Int, method: String) {
        val input = EditText(requireContext()).apply { setHint(hintRes); setSingleLine() }
        AlertDialog.Builder(requireContext())
            .setTitle(titleRes)
            .setView(input)
            .setPositiveButton(R.string.pc_adblock_add) { _, _ -> send(method, input.text.toString().trim()) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    companion object {
        private const val TAG = "PcAdBlockFragment"
        private const val KEY_SWITCH = "pc_adblock_switch"
        private const val KEY_STATUS = "pc_adblock_status"
        private const val KEY_UPDATE = "pc_adblock_update"
        private const val KEY_LISTS = "pc_adblock_lists"
        private const val KEY_ADD_LIST = "pc_adblock_add_list"
        private const val KEY_ALLOW = "pc_adblock_allow"
        private const val KEY_ADD_ALLOW = "pc_adblock_allow_add"
        private const val KEY_BLOCK = "pc_adblock_block"
        private const val KEY_ADD_BLOCK = "pc_adblock_block_add"
        private const val ADD_SUFFIX = "_add"
        private const val ROW_PREFIX = "pc_adblock_row:"
        private const val ORDER_ROW = 0
        private const val POLL_MS = 1500L

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER: BaseSearchIndexProvider =
            BaseSearchIndexProvider(R.xml.pc_adblock_settings)
    }
}
