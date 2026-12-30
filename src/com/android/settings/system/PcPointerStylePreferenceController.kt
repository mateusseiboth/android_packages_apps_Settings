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
import com.android.settings.R
import com.android.settings.system.power.PowerListPreferenceController

/**
 * The look of the mouse pointer (Settings.Secure pc_pointer_style, 0 when unset): 0 default black,
 * 1 default white, 2 tailed black, 3 tailed white. The input service reloads the pointer icons
 * when it changes, and the Linux apps of the Terminal show the same pointer.
 */
class PcPointerStylePreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun choices(): Map<String, Int> = CHOICES

    override fun readValue(): String =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 0).toString()

    override fun writeValue(value: String): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, value.toInt())

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val SETTING = "pc_pointer_style"
        private val CHOICES = linkedMapOf(
            "0" to R.string.pc_pointer_style_default,
            "1" to R.string.pc_pointer_style_default_white,
            "2" to R.string.pc_pointer_style_tailed,
            "3" to R.string.pc_pointer_style_tailed_white,
        )
    }
}

/**
 * What the Esc key does (Settings.Secure pc_esc_key_action, 0 when unset), read by
 * PhoneWindowManager at once: 0 as in Android (the app gets Esc; when the app does not use it, it
 * goes Back), 1 Back, 2 Home, 3 Recent apps, 4 nothing. Linux windows and the Terminal keep Esc.
 */
class PcEscKeyPreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun choices(): Map<String, Int> = CHOICES

    override fun readValue(): String =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 0).toString()

    override fun writeValue(value: String): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, value.toInt())

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        /** PhoneWindowManager SETTING_ESC_KEY_ACTION and its ESC_KEY_* values: they must match. */
        private const val SETTING = "pc_esc_key_action"
        private val CHOICES = linkedMapOf(
            "0" to R.string.pc_esc_key_default,
            "1" to R.string.pc_esc_key_back,
            "2" to R.string.pc_esc_key_home,
            "3" to R.string.pc_esc_key_recents,
            "4" to R.string.pc_esc_key_nothing,
        )
    }
}
