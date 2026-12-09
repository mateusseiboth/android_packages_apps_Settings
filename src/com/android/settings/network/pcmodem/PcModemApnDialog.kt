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

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.Spinner
import androidx.appcompat.app.AlertDialog
import com.android.settings.R

/**
 * Mobile data > Access point name: every field of [PcModemAccessPoint] in one dialog, saved together, so
 * pc-modemd reconnects once with the whole access point. Reset puts every field back to automatic.
 */
class PcModemApnDialog(private val context: Context, private val onSaved: () -> Unit) {

    fun show() {
        val view = LayoutInflater.from(context).inflate(R.layout.pc_modem_apn_dialog, null)
        fill(view, PcModemAccessPoint.read())
        AlertDialog.Builder(context)
            .setTitle(R.string.pc_modem_apn_title)
            .setView(view)
            .setPositiveButton(R.string.pc_modem_apn_save) { _, _ -> save(collect(view)) }
            .setNeutralButton(R.string.pc_modem_apn_reset) { _, _ -> save(PcModemAccessPoint()) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun save(point: PcModemAccessPoint) {
        point.save()
        onSaved()
    }

    private fun fill(view: View, point: PcModemAccessPoint) {
        view.findText(R.id.pc_modem_apn).setText(point.apn)
        view.findText(R.id.pc_modem_apn_user).setText(point.user)
        view.findText(R.id.pc_modem_apn_password).setText(point.password)
        view.findText(R.id.pc_modem_apn_mcc).setText(point.mcc)
        view.findText(R.id.pc_modem_apn_mnc).setText(point.mnc)
        view.findText(R.id.pc_modem_apn_type).setText(point.type)
        view.selectChoice(R.id.pc_modem_apn_auth, PcModemAccessPoint.AUTH_VALUES, point.auth)
        view.selectChoice(R.id.pc_modem_apn_protocol, PcModemAccessPoint.PROTOCOL_VALUES, point.protocol)
        view.selectChoice(R.id.pc_modem_apn_roaming_protocol, PcModemAccessPoint.PROTOCOL_VALUES, point.roamingProtocol)
    }

    // The password is kept as typed: spaces can be part of it.
    private fun collect(view: View) = PcModemAccessPoint(
        apn = view.readTrimmed(R.id.pc_modem_apn),
        user = view.readTrimmed(R.id.pc_modem_apn_user),
        password = view.findText(R.id.pc_modem_apn_password).text.toString(),
        auth = view.readChoice(R.id.pc_modem_apn_auth, PcModemAccessPoint.AUTH_VALUES),
        mcc = view.readTrimmed(R.id.pc_modem_apn_mcc),
        mnc = view.readTrimmed(R.id.pc_modem_apn_mnc),
        type = view.readTrimmed(R.id.pc_modem_apn_type),
        protocol = view.readChoice(R.id.pc_modem_apn_protocol, PcModemAccessPoint.PROTOCOL_VALUES),
        roamingProtocol = view.readChoice(R.id.pc_modem_apn_roaming_protocol, PcModemAccessPoint.PROTOCOL_VALUES),
    )

    private fun View.findText(id: Int): EditText = requireViewById(id)

    private fun View.readTrimmed(id: Int): String = findText(id).text.toString().trim()

    // A value the list does not know (set with setprop) shows as automatic.
    private fun View.selectChoice(id: Int, values: List<String>, value: String) =
        requireViewById<Spinner>(id).setSelection(values.indexOf(value).coerceAtLeast(0))

    private fun View.readChoice(id: Int, values: List<String>): String =
        values.getOrElse(requireViewById<Spinner>(id).selectedItemPosition) { "" }
}
