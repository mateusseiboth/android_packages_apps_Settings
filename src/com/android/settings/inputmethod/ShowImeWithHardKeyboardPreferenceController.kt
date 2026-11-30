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

package com.android.settings.inputmethod

import android.content.Context
import android.provider.Settings

import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * Whether the on-screen keyboard opens while a physical keyboard is connected. Tablets with a
 * detachable keyboard often report one that is not attached.
 */
class ShowImeWithHardKeyboardPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun isChecked(): Boolean = Settings.Secure.getInt(
        mContext.contentResolver, Settings.Secure.SHOW_IME_WITH_HARD_KEYBOARD, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean = Settings.Secure.putInt(
        mContext.contentResolver, Settings.Secure.SHOW_IME_WITH_HARD_KEYBOARD,
        if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system
}
