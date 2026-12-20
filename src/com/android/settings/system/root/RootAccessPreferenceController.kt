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
import android.os.SystemProperties
import com.android.settings.core.BasePreferenceController
import com.android.settingslib.development.DevelopmentSettingsEnabler

/**
 * The Root access entry in System: only with Developer options on, only where the root manager is installed, and not
 * on a start with KernelSU (pc-init sets ro.pc.ksu), whose own manager grants root then.
 */
class RootAccessPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (isRootReachable()) AVAILABLE else CONDITIONALLY_UNAVAILABLE

    private fun isRootReachable() =
        !isKernelSuRunning() &&
            DevelopmentSettingsEnabler.isDevelopmentSettingsEnabled(mContext) &&
            PcRootClient(mContext).isInstalled()

    private fun isKernelSuRunning() = SystemProperties.getBoolean(PROP_KSU, false)

    private companion object {
        const val PROP_KSU = "ro.pc.ksu"
    }
}
