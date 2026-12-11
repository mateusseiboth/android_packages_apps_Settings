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
import android.view.Display

/**
 * The resolutions the internal display offers (Settings > Display > Resolution), from the modes
 * the composer reads off the monitor. One mode per resolution: the one with the current refresh
 * rate, or the one closest to it.
 */
object PcResolutions {

    data class Choice(val key: String, val label: String, val mode: Display.Mode)

    fun choices(context: Context): List<Choice> {
        val display = display(context)
        val refresh = display.mode.refreshRate
        return display.supportedModes
            .groupBy { it.physicalWidth to it.physicalHeight }
            .map { (size, modes) ->
                val mode = modes.minByOrNull { Math.abs(it.refreshRate - refresh) } ?: modes.first()
                Choice(key(size.first, size.second), "${size.first} x ${size.second}", mode)
            }
            .sortedByDescending { it.mode.physicalWidth * it.mode.physicalHeight }
    }

    fun currentKey(context: Context): String =
        display(context).mode.let { key(it.physicalWidth, it.physicalHeight) }

    fun currentLabel(context: Context): String =
        choices(context).firstOrNull { it.key == currentKey(context) }?.label ?: currentKey(context)

    /** Kept across restarts and reconnections. */
    fun apply(context: Context, choice: Choice) =
        context
            .getSystemService(DisplayManager::class.java)
            .setUserPreferredDisplayMode(Display.DEFAULT_DISPLAY, choice.mode, true)

    private fun key(width: Int, height: Int) = "${width}x${height}"

    private fun display(context: Context): Display =
        context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
}
