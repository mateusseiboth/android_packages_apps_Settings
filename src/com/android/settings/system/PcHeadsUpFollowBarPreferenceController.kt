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
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * Heads-up notifications follow the bar to the bottom of the screen (Settings.Secure
 * pc_heads_up_follow_bar, on when unset): with the single bar, its classic layout and its dock they
 * appear above the bar, where its panels open, instead of at the top right (#478). Only with the
 * single bar: the two bars layout keeps its notifications under the top bar. SystemUI's
 * PcBarSettings.HEADS_UP_FOLLOW_BAR keeps the same name and reads it for the next heads-up.
 */
class PcHeadsUpFollowBarPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey), DefaultLifecycleObserver {

    private var screen: PreferenceScreen? = null

    // The layout picker above switches between the bars while this page is open.
    private val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val screen = screen ?: return
                displayPreference(screen)
                if (!isAvailable) return
                screen.findPreference<Preference>(preferenceKey)?.let { updateState(it) }
            }
        }

    override fun getAvailabilityStatus(): Int =
        if (Settings.Secure.getInt(mContext.contentResolver, SINGLE_BAR, 0) != 0) {
            AVAILABLE
        } else {
            CONDITIONALLY_UNAVAILABLE
        }

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        this.screen = screen
    }

    override fun onStart(owner: LifecycleOwner) {
        mContext.contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(SINGLE_BAR), false, observer)
    }

    override fun onStop(owner: LifecycleOwner) {
        mContext.contentResolver.unregisterContentObserver(observer)
    }

    override fun isChecked(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 1) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val SETTING = "pc_heads_up_follow_bar"
        private const val SINGLE_BAR = PcBarLayoutPreferenceController.SINGLE_BAR
    }
}
