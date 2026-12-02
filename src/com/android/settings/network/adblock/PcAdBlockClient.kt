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

import android.content.Context
import android.net.Uri
import android.os.Bundle

/** What PcAdBlock reports: the switch, the lists, the counts and the person's own names. */
data class AdBlockState(
    val isEnabled: Boolean,
    val isUpdating: Boolean,
    val lastUpdateMillis: Long,
    val blockedCount: Int,
    val lists: List<AdBlockList>,
    val allow: List<String>,
    val block: List<String>,
)

data class AdBlockList(val url: String, val isEnabled: Boolean, val domainCount: Int, val error: String)

/**
 * Calls the provider of PcAdBlock (packages/apps/PcAdBlock), which answers only to the system uid. Blocking:
 * call it off the main thread.
 */
class PcAdBlockClient(private val context: Context) {

    fun isInstalled(): Boolean = context.packageManager.resolveContentProvider(AUTHORITY, 0) != null

    fun call(method: String, value: String? = null, isOn: Boolean = false): AdBlockState? {
        val extras = Bundle().apply {
            putString(KEY_VALUE, value)
            putBoolean(KEY_ENABLED, isOn)
        }
        val result = runCatching {
            context.contentResolver.call(Uri.parse("content://$AUTHORITY"), method, null, extras)
        }.getOrNull() ?: return null
        return parse(result)
    }

    private fun parse(b: Bundle): AdBlockState {
        val urls = b.getStringArray("list_urls").orEmpty()
        val enabled = b.getBooleanArray("list_enabled") ?: BooleanArray(urls.size)
        val counts = b.getIntArray("list_counts") ?: IntArray(urls.size)
        val errors = b.getStringArray("list_errors").orEmpty()
        val lists = urls.indices.map { AdBlockList(urls[it], enabled[it], counts[it], errors.getOrElse(it) { "" }) }
        return AdBlockState(
            b.getBoolean(KEY_ENABLED), b.getBoolean("updating"), b.getLong("last_update"),
            b.getInt("blocked_count"), lists,
            b.getStringArray("allow").orEmpty().toList(), b.getStringArray("block").orEmpty().toList(),
        )
    }

    companion object {
        const val AUTHORITY = "org.lineageos.pcadblock.state"
        const val KEY_VALUE = "value"
        const val KEY_ENABLED = "enabled"

        const val GET_STATE = "get_state"
        const val SET_ENABLED = "set_enabled"
        const val ADD_LIST = "add_list"
        const val REMOVE_LIST = "remove_list"
        const val SET_LIST_ENABLED = "set_list_enabled"
        const val UPDATE_NOW = "update_now"
        const val ADD_ALLOW = "add_allow"
        const val REMOVE_ALLOW = "remove_allow"
        const val ADD_BLOCK = "add_block"
        const val REMOVE_BLOCK = "remove_block"
    }
}
