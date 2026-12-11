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

import android.os.SystemProperties

import com.android.settings.R

/**
 * The performance modes the Power HAL offers and the one chosen, shared by the Power page and the
 * Quick Settings tile. The HAL lists what this PC can apply in vendor.pc.power.profiles; the choice
 * is persist.sys.pc.power.profile, which the HAL reads.
 */
object PowerProfiles {
    private const val PROP_OFFERED = "vendor.pc.power.profiles"
    private const val PROP_PROFILE = "persist.sys.pc.power.profile"
    const val BALANCED = "balanced"

    /** Stored value to label, in the order shown. */
    private val ALL = linkedMapOf(
        BALANCED to R.string.pc_power_profile_balanced,
        "saving" to R.string.pc_power_profile_saving,
        "performance" to R.string.pc_power_profile_performance,
    )

    /** The modes this PC can apply; empty when the HAL offers none. */
    fun offered(): Map<String, Int> {
        val names = SystemProperties.get(PROP_OFFERED).split(',').map { it.trim() }
        return ALL.filterKeys { it in names }
    }

    fun current(): String = SystemProperties.get(PROP_PROFILE, BALANCED)

    /** The mode after this one, going round; the first one when this one is not offered. */
    fun next(current: String): String {
        val modes = offered().keys.toList()
        val at = modes.indexOf(current)
        return modes[(at + 1) % modes.size]
    }

    /** Returns whether the value was stored. */
    fun write(value: String): Boolean = runCatching { SystemProperties.set(PROP_PROFILE, value) }.isSuccess
}
