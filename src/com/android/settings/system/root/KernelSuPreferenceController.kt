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
import android.os.UserManager
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController
import java.io.File

/**
 * KernelSU in System, off unless turned on: persist.sys.pc.ksu. init (device rootdir/pc-ksu.rc) keeps
 * /metadata/pc-ksu.on while it is on, and pc-init then loads KernelSU's module from the next start on. Off by
 * default: loading it killed init on Intel CPUs with IBT (#494).
 * With it off, ro.pc.ksu stays unset and Root access (RootAccessPreferenceController) shows again. Only where the
 * image has the module, and only for an admin: it changes how the whole PC starts.
 */
class KernelSuPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (isAdmin() && File(MODULE).exists()) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun isChecked(): Boolean = SystemProperties.getBoolean(PROP_ENABLED, false)

    override fun setChecked(isChecked: Boolean): Boolean {
        SystemProperties.set(PROP_ENABLED, isChecked.toString())
        return true
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    private fun isAdmin() = mContext.getSystemService(UserManager::class.java)?.isAdminUser == true

    private companion object {
        const val PROP_ENABLED = "persist.sys.pc.ksu"
        const val MODULE = "/vendor/lib/modules/kernelsu.ko"
    }
}
