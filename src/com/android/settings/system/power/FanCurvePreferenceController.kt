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

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemProperties
import android.text.InputType
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.Preference
import androidx.preference.PreferenceScreen

import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import com.android.settingslib.Utils

/**
 * The Power HAL's fan modes (FanControl.cpp, #283): the modes this PC offers come from
 * vendor.pc.power.fan_modes, empty when it has no fan to control. Replaces the older fan_curve choice,
 * which the HAL ignores once fan_mode is set.
 */
class FanModePreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey) {

    private var screen: PreferenceScreen? = null

    override fun getAvailabilityStatus(): Int =
        if (FanSettings.offeredModes().isEmpty()) UNSUPPORTED_ON_DEVICE else AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        this.screen = screen
    }

    override fun choices(): Map<String, Int> =
        FanSettings.offeredModes().mapNotNull { mode -> LABELS[mode]?.let { mode to it } }
            .toMap(LinkedHashMap())

    override fun readValue(): String =
        FanSettings.mode().takeIf { it in FanSettings.offeredModes() } ?: FanSettings.AUTO

    override fun writeValue(value: String): Boolean {
        val isCustom = value == FanSettings.CUSTOM
        // Custom with no curve yet starts from the balanced one, which the editor then changes.
        val hasPoints = FanPoints.parse(SystemProperties.get(FanSettings.PROP_POINTS)) != null
        if (isCustom && !hasPoints && !FanSettings.savePoints(FanPoints.BALANCED)) return false
        if (runCatching { SystemProperties.set(FanSettings.PROP_MODE, value) }.isFailure) return false
        screen?.findPreference<Preference>(FanCurvePreferenceController.KEY)?.isVisible = isCustom
        return true
    }

    companion object {
        private val LABELS = mapOf(
            FanSettings.AUTO to R.string.pc_power_fan_auto,
            "quiet" to R.string.pc_power_fan_quiet,
            "balanced" to R.string.pc_power_fan_balanced,
            "performance" to R.string.pc_power_fan_performance,
            FanSettings.CUSTOM to R.string.pc_power_fan_custom,
        )
    }
}

/** The custom curve, shown while the mode is Custom; a click opens the point editor. */
class FanCurvePreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (FanSettings.CUSTOM in FanSettings.offeredModes()) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        preference.isVisible = FanSettings.mode() == FanSettings.CUSTOM
    }

    override fun getSummary(): CharSequence = currentPoints().joinToString(", ") {
        mContext.getString(R.string.pc_power_fan_point, it.celsius, it.percent)
    }

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (preference.key != preferenceKey) return false
        FanCurveEditor(preference.context, currentPoints()) { points ->
            FanSettings.savePoints(points).also { saved -> if (saved) refreshSummary(preference) }
        }.show()
        return true
    }

    private fun currentPoints(): List<FanPoint> =
        FanPoints.parse(SystemProperties.get(FanSettings.PROP_POINTS)) ?: FanPoints.BALANCED

    companion object {
        const val KEY = "pc_power_fan_points"
    }
}

/** Temperature, duty and speed while a mode of ours runs (vendor.pc.power.fan_status), every 2 s. */
class FanStatusPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey), DefaultLifecycleObserver {

    private val handler = Handler(Looper.getMainLooper())
    private var preference: Preference? = null
    private val tick = object : Runnable {
        override fun run() {
            preference?.summary = summary
            handler.postDelayed(this, REFRESH_MS)
        }
    }

    // fan_kind is set only where the HAL drives a fan itself; firmware curves report no status.
    override fun getAvailabilityStatus(): Int =
        if (SystemProperties.get(PROP_KIND).isEmpty()) UNSUPPORTED_ON_DEVICE else AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
    }

    override fun onStart(owner: LifecycleOwner) {
        handler.post(tick)
    }

    override fun onStop(owner: LifecycleOwner) {
        handler.removeCallbacks(tick)
    }

    override fun getSummary(): CharSequence {
        // "temp=62 percent=40 rpm=3100"; empty while the firmware runs the fans.
        val values = SystemProperties.get(PROP_STATUS).split(' ').mapNotNull { pair ->
            val parts = pair.split('=')
            val number = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            parts[0] to number
        }.toMap()
        val celsius = values["temp"]
        val percent = values["percent"]
        if (celsius == null || percent == null) return mContext.getString(R.string.pc_power_fan_status_firmware)
        val rpm = values["rpm"] ?: 0
        if (rpm <= 0) return mContext.getString(R.string.pc_power_fan_status, celsius, percent)
        return mContext.getString(R.string.pc_power_fan_status_rpm, celsius, percent, rpm)
    }

    companion object {
        private const val PROP_KIND = "vendor.pc.power.fan_kind"
        private const val PROP_STATUS = "vendor.pc.power.fan_status"
        private const val REFRESH_MS = 2000L
    }
}

/** The keys the Power HAL reads and publishes for the fans. */
private object FanSettings {
    const val PROP_MODE = "persist.sys.pc.power.fan_mode"
    const val PROP_POINTS = "persist.sys.pc.power.fan_points"
    private const val PROP_MODES = "vendor.pc.power.fan_modes"
    private const val PROP_OLD_CURVE = "persist.sys.pc.power.fan_curve"
    const val AUTO = "auto"
    const val CUSTOM = "custom"

    // The older choice, as the HAL maps it while fan_mode is unset.
    private val OLD_CURVES = mapOf("quiet" to "quiet", "cool" to "performance")

    fun offeredModes(): List<String> =
        SystemProperties.get(PROP_MODES).split(',').map { it.trim() }.filter { it.isNotEmpty() }

    fun mode(): String = SystemProperties.get(PROP_MODE).ifEmpty {
        OLD_CURVES[SystemProperties.get(PROP_OLD_CURVE)] ?: AUTO
    }

    fun savePoints(points: List<FanPoint>): Boolean =
        runCatching { SystemProperties.set(PROP_POINTS, FanPoints.format(points)) }.isSuccess
}

data class FanPoint(val celsius: Int, val percent: Int)

/** "45:0,60:30,75:100", checked as the HAL's parseFanPoints does (FanControl.cpp). */
object FanPoints {
    private const val MIN_CELSIUS = 20
    private const val MAX_CELSIUS = 110
    private const val MIN_POINTS = 2
    const val MAX_POINTS = 10

    /** The HAL's balanced preset. */
    val BALANCED = listOf(FanPoint(40, 15), FanPoint(55, 30), FanPoint(65, 55), FanPoint(75, 80),
                          FanPoint(82, 100))

    fun parse(text: String): List<FanPoint>? {
        val points = text.split(',').map { pair ->
            val parts = pair.split(':')
            if (parts.size != 2) return null
            val celsius = parts[0].trim().toIntOrNull() ?: return null
            val percent = parts[1].trim().toIntOrNull() ?: return null
            FanPoint(celsius, percent)
        }.sortedBy { it.celsius }
        return points.takeIf { errorOf(it) == null }
    }

    fun format(points: List<FanPoint>): String = points.joinToString(",") { "${it.celsius}:${it.percent}" }

    /** The message for a curve the HAL would refuse, or null. The points are sorted by temperature. */
    fun errorOf(points: List<FanPoint>): Int? {
        val isOutOfRange = points.any { it.celsius !in MIN_CELSIUS..MAX_CELSIUS || it.percent !in 0..100 }
        val pairs = points.zipWithNext()
        return when {
            isOutOfRange -> R.string.pc_power_fan_curve_error_range
            points.size !in MIN_POINTS..MAX_POINTS -> R.string.pc_power_fan_curve_error_count
            pairs.any { (a, b) -> a.celsius == b.celsius } -> R.string.pc_power_fan_curve_error_repeated
            pairs.any { (a, b) -> b.percent < a.percent } -> R.string.pc_power_fan_curve_error_falling
            else -> null
        }
    }
}

/**
 * A dialog with a row per point (temperature, speed); empty rows are left out. Save checks the curve
 * before it closes, Reset fills in the balanced curve.
 */
private class FanCurveEditor(
    private val context: Context,
    private val points: List<FanPoint>,
    private val onSave: (List<FanPoint>) -> Boolean,
) {
    private val rows = List(maxOf(ROWS, points.size).coerceAtMost(FanPoints.MAX_POINTS)) {
        numberField(R.string.pc_power_fan_curve_celsius) to numberField(R.string.pc_power_fan_curve_percent)
    }
    private val error = TextView(context).apply {
        setTextColor(Utils.getColorError(context))
        visibility = View.GONE
    }

    fun show() {
        fill(points)
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.pc_power_fan_curve_title)
            .setView(content())
            .setPositiveButton(R.string.pc_power_save, null)
            .setNegativeButton(android.R.string.cancel, null)
            .setNeutralButton(R.string.pc_power_fan_curve_reset, null)
            .create()
        // Set once shown, so a refused curve keeps the dialog open.
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { save(dialog) }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener { fill(FanPoints.BALANCED) }
        }
        dialog.show()
    }

    private fun save(dialog: AlertDialog) {
        val points = readPoints()
        val message = if (points == null) R.string.pc_power_fan_curve_error_incomplete else FanPoints.errorOf(points)
        if (message != null) {
            error.setText(message)
            error.visibility = View.VISIBLE
            return
        }
        if (points != null && onSave(points)) dialog.dismiss()
    }

    /** Null when a row has one value only. */
    private fun readPoints(): List<FanPoint>? = rows.mapNotNull { (celsiusField, percentField) ->
        val celsius = celsiusField.text.toString().trim()
        val percent = percentField.text.toString().trim()
        if (celsius.isEmpty() && percent.isEmpty()) return@mapNotNull null
        FanPoint(celsius.toIntOrNull() ?: return null, percent.toIntOrNull() ?: return null)
    }.sortedBy { it.celsius }

    private fun fill(points: List<FanPoint>) {
        rows.forEachIndexed { i, (celsiusField, percentField) ->
            val point = points.getOrNull(i)
            celsiusField.setText(point?.celsius?.toString().orEmpty())
            percentField.setText(point?.percent?.toString().orEmpty())
        }
        error.visibility = View.GONE
    }

    private fun content(): ScrollView {
        val padding = dp(24)
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, dp(8), padding, 0)
        }
        column.addView(TextView(context).apply { setText(R.string.pc_power_fan_curve_message) })
        rows.forEach { (celsiusField, percentField) ->
            column.addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(celsiusField, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(percentField, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginStart = dp(16) })
            })
        }
        column.addView(error)
        return ScrollView(context).apply { addView(column) }
    }

    private fun numberField(hint: Int) = EditText(context).apply {
        inputType = InputType.TYPE_CLASS_NUMBER
        setHint(hint)
        isSingleLine = true
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), context.resources.displayMetrics).toInt()

    companion object {
        private const val ROWS = 6
    }
}
