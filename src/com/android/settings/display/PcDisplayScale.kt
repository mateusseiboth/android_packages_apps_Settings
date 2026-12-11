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

package com.android.settings.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import com.android.settings.R
import com.android.settingslib.display.DisplayDensityConfiguration
import kotlin.math.abs

/**
 * The scale of the screen as a desktop shows it (Settings > Display > Scale): a percentage of the
 * 160 dpi that init.pc.rc gives a PC, or Automatic, which picks the step closest to the monitor's
 * physical dpi. It sets the forced density of the internal display.
 */
object PcDisplayScale {

    /** Settings.Secure: the key the person picked, so Automatic stays Automatic. */
    private const val SETTING = "pc_display_scale"

    const val AUTO = "auto"

    /** Percent to density, 100% being 160 dpi. */
    val STEPS: Map<String, Int> =
        linkedMapOf("100" to 160, "125" to 200, "150" to 240, "175" to 280, "200" to 320)

    fun keys(): List<String> = listOf(AUTO) + STEPS.keys

    fun label(context: Context, key: String): String =
        if (key == AUTO) context.getString(R.string.pc_scale_auto)
        else context.getString(R.string.pc_scale_percent, key)

    /** The step closest to the monitor's physical dpi. */
    fun autoDensity(context: Context): Int =
        STEPS.values.minBy { abs(it - metrics(context).xdpi) }

    fun currentDensity(context: Context): Int = metrics(context).densityDpi

    /** The picked key while it still describes the screen; else the step of the density in use. */
    fun currentKey(context: Context): String {
        val density = currentDensity(context)
        val picked = Settings.Secure.getString(context.contentResolver, SETTING)
        val pickedDensity = if (picked == AUTO) autoDensity(context) else STEPS[picked]
        return when {
            picked != null && pickedDensity == density -> picked
            else -> STEPS.entries.firstOrNull { it.value == density }?.key ?: ""
        }
    }

    fun currentLabel(context: Context): String =
        currentKey(context).let {
            if (it.isEmpty()) "${currentDensity(context)} dpi" else label(context, it)
        }

    fun apply(context: Context, key: String) {
        val density = if (key == AUTO) autoDensity(context) else STEPS[key] ?: return
        Settings.Secure.putString(context.contentResolver, SETTING, key)
        DisplayDensityConfiguration.setForcedDisplayDensity(Display.DEFAULT_DISPLAY, density)
    }

    private fun metrics(context: Context): DisplayMetrics =
        DisplayMetrics().also {
            context
                .getSystemService(DisplayManager::class.java)
                .getDisplay(Display.DEFAULT_DISPLAY)
                .getRealMetrics(it)
        }
}
