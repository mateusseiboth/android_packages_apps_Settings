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

package com.android.settings.network.pcmodem

import android.os.SystemProperties
import com.android.settings.R

/**
 * The modem daemon's side (device/pc/pc_x86_64/modem, pc-modemd) as properties: what it publishes under
 * vendor.pc.modem.*, and the two choices Settings hands it under persist.sys.pc.modem.*.
 */
object PcModemState {
    private const val PRESENT = "vendor.pc.modem.present"
    private const val STATE = "vendor.pc.modem.state"
    private const val OPERATOR = "vendor.pc.modem.operator"
    private const val GPS = "vendor.pc.modem.gps"
    private const val ENABLED = "persist.sys.pc.modem.enabled"
    private const val APN = "persist.sys.pc.modem.apn"

    /** A property holds 91 characters. */
    const val APN_MAX_LENGTH = 90

    private val STATE_TEXTS = mapOf(
        "absent" to R.string.pc_modem_state_absent,
        "starting" to R.string.pc_modem_state_starting,
        "no_sim" to R.string.pc_modem_state_no_sim,
        "sim_locked" to R.string.pc_modem_state_sim_locked,
        "sim_error" to R.string.pc_modem_state_sim_error,
        "radio_off" to R.string.pc_modem_state_radio_off,
        "disabled" to R.string.pc_modem_state_disabled,
        "searching" to R.string.pc_modem_state_searching,
        "denied" to R.string.pc_modem_state_denied,
        "connecting" to R.string.pc_modem_state_connecting,
        "connected" to R.string.pc_modem_state_connected,
        "failed" to R.string.pc_modem_state_failed,
        "gps_only" to R.string.pc_modem_state_gps_only,
    )

    private val GPS_TEXTS = mapOf(
        "off" to R.string.pc_modem_gps_off,
        "starting" to R.string.pc_modem_gps_starting,
        "streaming" to R.string.pc_modem_gps_streaming,
        "failed" to R.string.pc_modem_gps_failed,
    )

    fun isPresent(): Boolean = SystemProperties.getBoolean(PRESENT, false)

    fun isEnabled(): Boolean = SystemProperties.getBoolean(ENABLED, true)

    fun setEnabled(isOn: Boolean) = SystemProperties.set(ENABLED, isOn.toString())

    fun readApn(): String = SystemProperties.get(APN, "")

    fun saveApn(apn: String) = SystemProperties.set(APN, apn.trim().take(APN_MAX_LENGTH))

    fun findStateText(): Int = STATE_TEXTS[SystemProperties.get(STATE, "")] ?: R.string.pc_modem_state_starting

    fun readOperator(): String = SystemProperties.get(OPERATOR, "")

    fun isConnected(): Boolean = SystemProperties.get(STATE, "") == "connected"

    /** "streaming qmi-loc-over-mbim" and the like: the first word is the state. */
    fun findGpsText(): Int =
        GPS_TEXTS[SystemProperties.get(GPS, "off").substringBefore(' ')] ?: R.string.pc_modem_gps_off
}
