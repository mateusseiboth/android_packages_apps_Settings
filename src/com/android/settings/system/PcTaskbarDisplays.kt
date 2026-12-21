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
import android.hardware.display.DisplayManager
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import java.util.Locale

/**
 * The taskbar's options that each display keeps on its own (#486): the auto hide, the size and how
 * many pinned apps it shows, Settings.Secure integers.
 *
 * The built-in display keeps the plain name, so what was set before stays. Any other display adds
 * its uniqueId ([suffixOf]), which stays the same across boots and plugs, unlike its displayId. A
 * display with no value of its own takes the plain one. Launcher3's PcDisplaySettings, SystemUI's
 * PcBarSettings and the shell's DisplayLayout build the same names: change them together.
 */
object PcTaskbarDisplays {
    /** The suffix of the built-in display: none. */
    const val BUILT_IN = ""

    private val NOT_IN_KEY = Regex("[^a-z0-9_]")

    /** The displays that have a taskbar: the built-in one and those with system decorations. */
    fun findTaskbarDisplays(context: Context): List<Display> {
        val displays = context.getSystemService(DisplayManager::class.java)?.displays
        val windowManager = context.getSystemService(WindowManager::class.java)
        return displays.orEmpty().filter {
            it.displayId == Display.DEFAULT_DISPLAY || hasTaskbar(windowManager, it.displayId)
        }
    }

    private fun hasTaskbar(windowManager: WindowManager?, displayId: Int): Boolean =
        runCatching { windowManager?.shouldShowSystemDecors(displayId) == true }.getOrDefault(false)

    /** What [display]'s names add to the plain one: [BUILT_IN] for the built-in display. */
    fun suffixOf(display: Display): String {
        val uniqueId =
            display.takeIf { it.displayId != Display.DEFAULT_DISPLAY }?.uniqueId ?: return BUILT_IN
        return "_" + uniqueId.lowercase(Locale.ROOT).replace(NOT_IN_KEY, "_")
    }

    /** The option [name] of the display with [suffix]: its own value, else the plain one. */
    fun readInt(context: Context, name: String, suffix: String, default: Int): Int {
        val resolver = context.contentResolver
        val own = Settings.Secure.getString(resolver, name + suffix)?.toIntOrNull()
        return own ?: Settings.Secure.getInt(resolver, name, default)
    }

    /** Sets the option [name] of the display with [suffix] only. */
    fun putInt(context: Context, name: String, suffix: String, value: Int): Boolean =
        Settings.Secure.putInt(context.contentResolver, name + suffix, value)
}

/** An option of Settings > System > Taskbar that applies to the display chosen on the page. */
interface PcTaskbarDisplayOption {
    /** [PcTaskbarDisplays.suffixOf] the display chosen. */
    var displaySuffix: String
}
