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

package com.android.settings.system.root

import android.content.Context
import android.net.Uri
import android.os.Bundle

/**
 * Calls the provider of the root manager (packages/apps/PcRoot), which answers only to the system uid.
 * Blocking: call it off the main thread.
 */
class PcRootClient(private val context: Context) {

    fun isInstalled(): Boolean = context.packageManager.resolveContentProvider(AUTHORITY, 0) != null

    /** Whether root access is on, or null when the manager did not answer. */
    fun readEnabled(): Boolean? = call(GET_STATE, false)

    /** The state after the change, or null when the manager did not answer. */
    fun writeEnabled(isOn: Boolean): Boolean? = call(SET_ENABLED, isOn)

    private fun call(method: String, isOn: Boolean): Boolean? {
        val extras = Bundle().apply { putBoolean(KEY_ENABLED, isOn) }
        val result = runCatching {
            context.contentResolver.call(Uri.parse("content://$AUTHORITY"), method, null, extras)
        }.getOrNull()
        return result?.getBoolean(KEY_ENABLED)
    }

    companion object {
        const val AUTHORITY = "org.lineageos.pcroot.state"
        private const val GET_STATE = "get_state"
        private const val SET_ENABLED = "set_enabled"
        private const val KEY_ENABLED = "enabled"
    }
}
