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
import android.os.SystemProperties
import android.provider.Settings

import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/**
 * Whether the boot shows the live system log instead of the boot animation (pc-bootlog reads the property when it
 * starts). Off unless set to "1": the boot animation is the default.
 */
class BootLogPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun isChecked(): Boolean = SystemProperties.get(PROPERTY, "0") == "1"

    override fun setChecked(isChecked: Boolean): Boolean {
        SystemProperties.set(PROPERTY, if (isChecked) "1" else "0")
        return true
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val PROPERTY = "persist.sys.pc.bootlog"
    }
}

/**
 * Use LineageOS boot animation: "lineage" in persist.sys.pc.bootanim makes pc-bootlog play LineageOS's zip, and init
 * binds it over CapivaOS's for the stock animation (device/pc/pc_x86_64 bootlog/pc-bootlog.rc), from the next start.
 * Off ("capivaos", or unset) keeps CapivaOS's. Hidden when the image has no CapivaOS animation
 * (ro.product.bootanim.file unset): LineageOS's plays anyway.
 */
class LineageBootAnimationPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (SystemProperties.get(CAPIVAOS_FILE_PROPERTY).isEmpty()) UNSUPPORTED_ON_DEVICE else AVAILABLE

    override fun isChecked(): Boolean = SystemProperties.get(PROPERTY) == LINEAGE

    override fun setChecked(isChecked: Boolean): Boolean {
        SystemProperties.set(PROPERTY, if (isChecked) LINEAGE else CAPIVAOS)
        return true
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val PROPERTY = "persist.sys.pc.bootanim"
        private const val CAPIVAOS_FILE_PROPERTY = "ro.product.bootanim.file"
        private const val LINEAGE = "lineage"
        private const val CAPIVAOS = "capivaos"
    }
}

/**
 * Install old apps (Settings.Global pc_allow_old_apps, off when unset): the package manager
 * (InstallPackageHelper, frameworks/base pc) then installs apps that target an SDK below the minimum,
 * as adb install --bypass-low-target-sdk-block does. It is read at each install, no restart needed.
 * ProcessList (frameworks/base pc) also reads it when a 32-bit ARM app starts, to let its libraries
 * with text relocations load: a running app picks it up at its next start.
 */
class PcAllowOldAppsPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun isChecked(): Boolean =
        Settings.Global.getInt(mContext.contentResolver, SETTING, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Global.putInt(mContext.contentResolver, SETTING, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        private const val SETTING = "pc_allow_old_apps"
    }
}
