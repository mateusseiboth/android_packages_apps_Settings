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
import android.content.Intent
import android.provider.Settings

import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import com.android.settings.core.TogglePreferenceController
import com.android.settings.system.power.PowerListPreferenceController

/**
 * Smart pointer (packages/apps/PcSmartPointer): Settings.Secure pc_smart_pointer_enabled, off when unset.
 * SystemUI listens for the pointer shake and opens it on Meta+G only while it is on. Shown only where the
 * app is installed (the microG edition; the Google apps edition hides it and has Google's Magic Pointer).
 */
class PcSmartPointerPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = PcSmartPointer.availability(mContext)

    override fun isChecked(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    companion object {
        /** SystemUI ContextualCursorInteractor and PcSmartPointer PointerSettings: the names must match. */
        private const val SETTING = "pc_smart_pointer_enabled"
    }
}

/** Opens the app's own screen (shake, sensitivity, assistant); same availability as the switch. */
class PcSmartPointerPreferencesController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = PcSmartPointer.availability(mContext)
}

object PcSmartPointer {
    private const val ACTION_SETTINGS = "org.lineageos.pcsmartpointer.action.SETTINGS"

    fun availability(context: Context): Int =
        context.packageManager.resolveActivity(Intent(ACTION_SETTINGS), 0)
            ?.let { BasePreferenceController.AVAILABLE }
            ?: BasePreferenceController.UNSUPPORTED_ON_DEVICE
}

/**
 * Google's Magic Pointer (the Gemini add-on), installed and enabled for this user. SystemUI opens it
 * when the pointer is shaken (ContextualCursorInteractor); the shake switch and its sensitivity are
 * the same Settings.Secure keys as Smart pointer's (PcSmartPointer PointerSettings), so the person
 * finds them here when only Magic Pointer is there.
 */
object PcMagicPointer {
    /** SystemUI ContextualCursorCallerVerifier.GOOGLE_POINTER_PACKAGE: the names must match. */
    private const val PACKAGE = "com.google.android.desktop.gpointer.app"

    fun availability(context: Context): Int =
        if (isInstalled(context)) BasePreferenceController.AVAILABLE
        else BasePreferenceController.UNSUPPORTED_ON_DEVICE

    private fun isInstalled(context: Context): Boolean =
        runCatching { context.packageManager.getApplicationInfo(PACKAGE, 0).enabled }
            .getOrDefault(false)
}

/** Shaking the pointer opens Magic Pointer (pc_smart_pointer_shake, off when unset, #606). */
class PcMagicPointerShakePreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = PcMagicPointer.availability(mContext)

    override fun isChecked(): Boolean =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    private companion object {
        const val SETTING = "pc_smart_pointer_shake"
    }
}

/**
 * How firm a shake must be (pc_smart_pointer_shake_sensitivity): an index in SystemUI's threshold
 * table (GestureDetectionInteractor), 0 low, 1 medium (AOSP's values, when unset), 2 high.
 */
class PcMagicPointerShakeSensitivityPreferenceController(context: Context, preferenceKey: String) :
    PowerListPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = PcMagicPointer.availability(mContext)

    override fun choices(): Map<String, Int> = CHOICES

    override fun readValue(): String =
        Settings.Secure.getInt(mContext.contentResolver, SETTING, MEDIUM).toString()

    override fun writeValue(value: String): Boolean =
        Settings.Secure.putInt(mContext.contentResolver, SETTING, value.toInt())

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    private companion object {
        const val SETTING = "pc_smart_pointer_shake_sensitivity"
        const val MEDIUM = 1
        val CHOICES = linkedMapOf(
            "0" to R.string.pc_pointer_shake_sensitivity_low,
            "1" to R.string.pc_pointer_shake_sensitivity_medium,
            "2" to R.string.pc_pointer_shake_sensitivity_high,
        )
    }
}
