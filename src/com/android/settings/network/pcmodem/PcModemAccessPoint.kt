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

/**
 * The access point pc-modemd connects with (device/pc/pc_x86_64/modem/daemon/AccessPoint.cpp): the fields of
 * Android's APN editor that an MBIM data session uses, one persist.sys.pc.modem.apn* property each. An empty
 * field is automatic. [auth] is one of [AUTH_VALUES], [protocol] and [roamingProtocol] one of [PROTOCOL_VALUES],
 * in the order of the dialog's lists.
 */
data class PcModemAccessPoint(
    val apn: String = "",
    val user: String = "",
    val password: String = "",
    val auth: String = "",
    val mcc: String = "",
    val mnc: String = "",
    val type: String = "",
    val protocol: String = "",
    val roamingProtocol: String = "",
) {
    fun save() {
        mapOf(
            APN to apn,
            USER to user,
            PASSWORD to password,
            AUTH to auth,
            MCC to mcc,
            MNC to mnc,
            TYPE to type,
            PROTOCOL to protocol,
            ROAMING_PROTOCOL to roamingProtocol,
        ).forEach { (name, value) -> SystemProperties.set(name, value.take(MAX_LENGTH)) }
    }

    companion object {
        /** A property holds 91 characters. */
        const val MAX_LENGTH = 90

        val AUTH_VALUES = listOf("", "none", "pap", "chap", "pap_chap")
        val PROTOCOL_VALUES = listOf("", "ipv4", "ipv6", "ipv4v6")

        private const val APN = "persist.sys.pc.modem.apn"
        private const val USER = "persist.sys.pc.modem.apn_user"
        private const val PASSWORD = "persist.sys.pc.modem.apn_password"
        private const val AUTH = "persist.sys.pc.modem.apn_auth"
        private const val MCC = "persist.sys.pc.modem.apn_mcc"
        private const val MNC = "persist.sys.pc.modem.apn_mnc"
        private const val TYPE = "persist.sys.pc.modem.apn_type"
        private const val PROTOCOL = "persist.sys.pc.modem.apn_protocol"
        private const val ROAMING_PROTOCOL = "persist.sys.pc.modem.apn_roaming_protocol"

        fun read() = PcModemAccessPoint(
            apn = get(APN),
            user = get(USER),
            password = get(PASSWORD),
            auth = get(AUTH),
            mcc = get(MCC),
            mnc = get(MNC),
            type = get(TYPE),
            protocol = get(PROTOCOL),
            roamingProtocol = get(ROAMING_PROTOCOL),
        )

        private fun get(name: String): String = SystemProperties.get(name, "")
    }
}
