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

import android.content.Context
import android.os.SystemProperties
import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import com.android.settings.core.TogglePreferenceController

/**
 * The System page's entry for the Graphics page: when nouveau or amdgpu (#724) drives a GPU or the
 * Intel Gen7 Vulkan driver is offered (#664). Its summary names the cards the page has options for.
 */
class PcGraphicsEntryPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = PcGpuOptions.availability(PcGpuOptions.hasAny())

    override fun getSummary(): CharSequence =
        mContext.getString(
            if (PcGpuOptions.hasCardOptions()) R.string.pc_graphics_summary
            else R.string.pc_graphics_summary_intel
        )
}

/**
 * A switch on the Graphics page: a boolean system property ("true" or "false", [default] when
 * unset), shown only while [isShown] (the GPU it is for is there). The property types and who reads them
 * are in device/pc/pc_x86_64 (sepolicy pc_gpu_settings_prop, README "NVIDIA options"). One more
 * option is a subclass below that names its property, plus its entry in pc_graphics_settings.xml.
 */
abstract class PcGpuPropertyPreferenceController(
    context: Context,
    preferenceKey: String,
    private val property: String,
    private val isShown: () -> Boolean,
    private val default: Boolean = false,
) : TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = PcGpuOptions.availability(isShown())

    override fun isChecked(): Boolean = SystemProperties.getBoolean(property, default)

    override fun setChecked(isChecked: Boolean): Boolean {
        SystemProperties.set(property, isChecked.toString())
        return true
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system
}

/**
 * NVIDIA reclocking: init.pc.rc runs pc-gpu-clock.sh at each change, which sets a Kepler, Fermi
 * (core and shader only, #703) or GeForce GT 2xx/3xx card to its fastest level, and back to its
 * slowest when turned off.
 */
class PcGpuReclockPreferenceController(context: Context, preferenceKey: String) :
    PcGpuPropertyPreferenceController(
        context, preferenceKey, "persist.sys.pc.gpu.reclock", PcNouveau::isPresent)

/**
 * NVK for NVIDIA cards older than Turing: pc-gpu.rc keeps it as /metadata/pc-nvk-older, read by
 * pc-drivers.sh at the next start.
 */
class PcGpuNvkOlderPreferenceController(context: Context, preferenceKey: String) :
    PcGpuPropertyPreferenceController(
        context, preferenceKey, "persist.sys.pc.gpu.nvk_older", PcNouveau::isPresent)

/** OpenGL through Zink on NVK (GeForce RTX 20 to 40, GTX 16), from the next start. */
class PcGpuZinkPreferenceController(context: Context, preferenceKey: String) :
    PcGpuPropertyPreferenceController(
        context, preferenceKey, "persist.sys.pc.gpu.zink", PcNouveau::isPresent)

/**
 * Vulkan (hasvk) on Intel Gen7 graphics, HD 2500 to 5000 (#664): off by default since some games
 * close with it. pc-drivers.sh offers it (vendor.pc.gpu.vulkan_opt_in=hasvk_gen7) and reads the
 * choice at the next start.
 */
class PcGpuHasvkGen7PreferenceController(context: Context, preferenceKey: String) :
    PcGpuPropertyPreferenceController(
        context, preferenceKey, "persist.sys.pc.gpu.hasvk_gen7", PcGpuOptions::isHasvkGen7Offered)

/**
 * AMD graphics at their highest clocks (#724): init.pc.rc runs `pc-gpu-clock.sh amd` at each change
 * and once the boot completed, which writes "high" to power_dpm_force_performance_level of every
 * card amdgpu drives, and "auto" again when turned off. Applies at once.
 */
class PcGpuAmdHighClocksPreferenceController(context: Context, preferenceKey: String) :
    PcGpuPropertyPreferenceController(
        context, preferenceKey, "persist.sys.pc.gpu.amd_high_clocks", PcAmdGpu::isPresent)

/**
 * Overlay planes on the panel (#351, #713), on when unset: pc-gpu-power.sh turns them on for an
 * Intel or AMD panel and sets vendor.pc.gpu.panel_planes, and init.pc.rc sets
 * vendor.hwc.drm.use_overlay_planes to 0 or "panel" at each change, which drm_hwcomposer reads every
 * frame. Applies at once.
 */
class PcGpuOverlayPlanesPreferenceController(context: Context, preferenceKey: String) :
    PcGpuPropertyPreferenceController(
        context,
        preferenceKey,
        "persist.sys.pc.gpu.overlay_planes",
        PcGpuOptions::hasPanelPlanes,
        default = true,
    )

/**
 * The NVIDIA card of a hybrid laptop for Linux apps (#730): pc-gpu.rc keeps the choice as
 * /metadata/pc-dgpu-linux, and pc-drivers.sh keeps nouveau bound to the card and the card on from the
 * next start, for DRI_PRIME=1. Shown when pc-drivers.sh found an NVIDIA 3D controller.
 */
class PcGpuDgpuLinuxPreferenceController(context: Context, preferenceKey: String) :
    PcGpuPropertyPreferenceController(
        context, preferenceKey, "persist.sys.pc.gpu.dgpu_linux", PcGpuOptions::hasNvidia3d)
