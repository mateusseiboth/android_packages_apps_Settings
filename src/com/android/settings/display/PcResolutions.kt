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
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.WindowManagerGlobal

/**
 * The resolutions of the internal display (Settings > Display > Resolution).
 *
 * Real ones come from the modes the composer reads off the monitor, one per resolution: the one
 * with the current refresh rate, or the closest to it. A laptop panel usually offers only its
 * native resolution, so smaller sizes with the panel's aspect ratio are offered too: the window
 * manager draws at that size and the display scales it up, as a desktop does.
 */
object PcResolutions {

    /** [mode] is the monitor mode to switch to; it is the native one for a scaled size. */
    data class Choice(
        val key: String,
        val label: String,
        val width: Int,
        val height: Int,
        val mode: Display.Mode,
        val isScaled: Boolean,
    )

    // Landscape sizes desktops offer, tried only when they have the panel's aspect ratio.
    private val STANDARD =
        listOf(
            3840 to 2160, 3200 to 1800, 2560 to 1600, 2560 to 1440, 1920 to 1200, 1920 to 1080,
            1680 to 1050, 1600 to 900, 1440 to 900, 1366 to 768, 1280 to 800, 1280 to 720,
            1024 to 576,
        )
    // Fractions of the native size, for panels whose ratio no standard size fits.
    private val FRACTIONS = listOf(3 to 4, 1 to 2)
    private const val ASPECT_TOLERANCE = 0.01f
    private const val MIN_WIDTH = 960
    private const val MIN_HEIGHT = 540

    fun choices(context: Context): List<Choice> {
        val real = realChoices(context)
        // A monitor with its own resolutions keeps only those: scaled sizes are for a single-mode panel.
        val native = real.singleOrNull() ?: return real
        return real + scaledChoices(native)
    }

    private fun realChoices(context: Context): List<Choice> {
        val display = display(context)
        val refresh = display.mode.refreshRate
        return display.supportedModes
            .groupBy { it.physicalWidth to it.physicalHeight }
            .map { (size, modes) ->
                val mode = modes.minByOrNull { Math.abs(it.refreshRate - refresh) } ?: modes.first()
                choice(size.first, size.second, mode, false)
            }
            .sortedByDescending { it.width * it.height }
    }

    private fun scaledChoices(native: Choice): List<Choice> {
        val isPortrait = native.height > native.width
        val long = maxOf(native.width, native.height)
        val short = minOf(native.width, native.height)
        val aspect = long.toFloat() / short
        val standard =
            STANDARD.filter { (w, h) -> Math.abs(w.toFloat() / h - aspect) / aspect < ASPECT_TOLERANCE }
        val fractions = FRACTIONS.map { (n, d) -> even(long * n / d) to even(short * n / d) }
        return (standard + fractions)
            .filter { (w, h) -> w < long && h < short && w >= MIN_WIDTH && h >= MIN_HEIGHT }
            .distinct()
            .sortedByDescending { it.first * it.second }
            .map { (w, h) ->
                if (isPortrait) choice(h, w, native.mode, true) else choice(w, h, native.mode, true)
            }
    }

    private fun even(value: Int) = value and 1.inv()

    fun currentKey(context: Context): String =
        baseSize().let { key(it.x, it.y) }

    fun currentLabel(context: Context): String =
        choices(context).firstOrNull { it.key == currentKey(context) }?.label ?: currentKey(context)

    /** Kept across restarts and reconnections. */
    fun apply(context: Context, choice: Choice) {
        val windowManager = WindowManagerGlobal.getWindowManagerService() ?: return
        val displayManager = context.getSystemService(DisplayManager::class.java)
        if (!choice.isScaled) windowManager.clearForcedDisplaySize(Display.DEFAULT_DISPLAY)
        if (choice.mode != display(context).mode) {
            displayManager.setUserPreferredDisplayMode(Display.DEFAULT_DISPLAY, choice.mode, true)
        }
        if (choice.isScaled) {
            windowManager.setForcedDisplaySize(Display.DEFAULT_DISPLAY, choice.width, choice.height)
        }
    }

    private fun choice(width: Int, height: Int, mode: Display.Mode, isScaled: Boolean) =
        Choice(key(width, height), "$width x $height", width, height, mode, isScaled)

    private fun key(width: Int, height: Int) = "${width}x${height}"

    /** The size the window manager draws at: the forced one, else the one of the mode in use. */
    private fun baseSize(): Point =
        Point().also {
            WindowManagerGlobal.getWindowManagerService()?.getBaseDisplaySize(Display.DEFAULT_DISPLAY, it)
        }

    private fun display(context: Context): Display =
        context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
}
