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

package com.android.settings.system.graphics

import android.os.SystemProperties
import android.system.Os
import com.android.settings.core.BasePreferenceController
import java.io.File

/**
 * Whether a driver drives a GPU: the driver link of a /sys/class/drm/cardN device ends in its name
 * (only cardN, not the connectors like card0-eDP-1). The links are read by name with readlink: every
 * domain may read sysfs links and search sysfs folders (system/sepolicy domain.te), but system_app
 * may not list /sys/class/drm under an enforcing policy. Read each time, so a GPU added later counts.
 */
internal object PcDrmDriver {
    private const val DRM = "/sys/class/drm"

    // DRM primary nodes are card0 upwards; a PC has a few at most.
    private const val MAX_CARDS = 16

    fun isPresent(driver: String): Boolean = (0 until MAX_CARDS).any { driverOf(it) == driver }

    private fun driverOf(card: Int): String? =
        runCatching { File(Os.readlink("$DRM/card$card/device/driver")).name }.getOrNull()
}

/** Whether nouveau drives a GPU (an NVIDIA card), see [PcDrmDriver]. */
internal object PcNouveau {
    fun isPresent(): Boolean = PcDrmDriver.isPresent("nouveau")
}

/** Whether amdgpu drives a GPU (an AMD Radeon card or a Ryzen's graphics, #724), see [PcDrmDriver]. */
internal object PcAmdGpu {
    fun isPresent(): Boolean = PcDrmDriver.isPresent("amdgpu")
}

/**
 * What decides which Graphics options show: nouveau, amdgpu (#724), or the Intel Gen7 Vulkan driver
 * offered (#664).
 */
internal object PcGpuOptions {
    private const val VULKAN_OPT_IN = "vendor.pc.gpu.vulkan_opt_in"
    private const val HASVK_GEN7 = "hasvk_gen7"
    private const val NVIDIA_3D = "vendor.pc.gpu.nvidia_3d"
    private const val PANEL_PLANES = "vendor.pc.gpu.panel_planes"

    fun isHasvkGen7Offered(): Boolean = SystemProperties.get(VULKAN_OPT_IN) == HASVK_GEN7

    /** An NVIDIA 3D controller (a hybrid laptop's card, PCI class 0x0302) is there (#730, pc-drivers.sh). */
    fun hasNvidia3d(): Boolean = SystemProperties.getBoolean(NVIDIA_3D, false)

    /** pc-gpu-power.sh turned overlay planes on for the panel (Intel or AMD), so their switch shows. */
    fun hasPanelPlanes(): Boolean = SystemProperties.get(PANEL_PLANES) == "panel"

    fun hasAny(): Boolean = hasCardOptions() || isHasvkGen7Offered() || hasPanelPlanes()

    /** Whether the page has options for a graphics card (NVIDIA or AMD), not only Intel's. */
    fun hasCardOptions(): Boolean = PcNouveau.isPresent() || PcAmdGpu.isPresent() || hasNvidia3d()

    fun availability(isShown: Boolean): Int =
        if (isShown) BasePreferenceController.AVAILABLE
        else BasePreferenceController.UNSUPPORTED_ON_DEVICE
}
