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

package com.android.settings.spa.app.appinfo

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.android.settings.R
import com.android.settingslib.spa.widget.preference.Preference
import com.android.settingslib.spa.widget.preference.PreferenceModel

/** Opens the page of this app in the network manager (PcNetwork); hidden where that app is not installed. */
@Composable
fun AppNetworkManagerPreference(app: ApplicationInfo) {
    val context = LocalContext.current
    val intent = remember(app.packageName) { buildNetworkManagerIntent(context, app.packageName) }
    if (intent == null) return

    val summary = stringResource(R.string.network_manager_summary)
    Preference(object : PreferenceModel {
        override val title = stringResource(R.string.network_manager_title)
        override val summary = { summary }
        override val onClick = { context.startActivity(intent) }
    })
}

private fun buildNetworkManagerIntent(context: Context, packageName: String): Intent? {
    val intent = Intent(context.getString(R.string.network_manager_app_action))
        .setPackage(context.getString(R.string.network_manager_package))
        .putExtra(Intent.EXTRA_PACKAGE_NAME, packageName)
    context.packageManager.resolveActivity(intent, 0) ?: return null
    return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
