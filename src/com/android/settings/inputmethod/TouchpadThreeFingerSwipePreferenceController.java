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

package com.android.settings.inputmethod;

import android.content.Context;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/**
 * PC: what a three finger swipe left or right on the touchpad does while a desk is shown: switch to
 * the desk before or after it, or go back. SystemUI's EdgeBackGestureHandler reads the same
 * Settings.Secure string; unset means desks.
 */
public class TouchpadThreeFingerSwipePreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    /** Settings.Secure, also named in SystemUI's EdgeBackGestureHandler: change both together. */
    static final String SETTING = "pc_touchpad_three_finger_horizontal";
    static final String DESKS = "desks";
    static final String BACK = "back";

    public TouchpadThreeFingerSwipePreferenceController(@NonNull Context context,
            @NonNull String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return InputPeripheralsSettingsUtils.isTouchpad() ? AVAILABLE : CONDITIONALLY_UNAVAILABLE;
    }

    @Override
    public void displayPreference(@NonNull PreferenceScreen screen) {
        super.displayPreference(screen);
        ListPreference preference = screen.findPreference(getPreferenceKey());
        if (preference == null) {
            return;
        }
        preference.setEntries(new CharSequence[] {
                mContext.getString(R.string.pc_touchpad_three_finger_swipe_desks),
                mContext.getString(R.string.pc_touchpad_three_finger_swipe_back),
        });
        preference.setEntryValues(new CharSequence[] {DESKS, BACK});
    }

    @Override
    public void updateState(@NonNull Preference preference) {
        super.updateState(preference);
        ListPreference listPreference = (ListPreference) preference;
        listPreference.setValue(readChoice());
        listPreference.setSummary(listPreference.getEntry());
    }

    @Override
    public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {
        String choice = BACK.equals(newValue) ? BACK : DESKS;
        Settings.Secure.putString(mContext.getContentResolver(), SETTING, choice);
        updateState(preference);
        return true;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_system;
    }

    private String readChoice() {
        String choice = Settings.Secure.getString(mContext.getContentResolver(), SETTING);
        return BACK.equals(choice) ? BACK : DESKS;
    }
}
