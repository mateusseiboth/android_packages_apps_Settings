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

import androidx.preference.ListPreference
import androidx.preference.Preference

/**
 * Sets a summary that a ListPreference shows as is. ListPreference.getSummary() passes a summary that
 * was set through String.format with the chosen entry, so a literal % in it ("25%" of RAM, a fan
 * curve point) became a conversion and Power crashed as it opened (#411, #326): it is doubled here.
 */
internal fun Preference.setPlainSummary(summary: CharSequence?) {
    this.summary = if (this is ListPreference) summary?.toString()?.replace("%", "%%") else summary
}
