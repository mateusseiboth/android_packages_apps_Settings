/*
 * Copyright (C) 2019-2025 The LineageOS Project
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

package com.android.settings.deviceinfo.firmwareversion

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.os.SystemProperties
import android.os.UserHandle
import android.os.UserManager
import android.util.AttributeSet
import android.widget.Toast
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.android.settings.R
import com.android.settings.Utils
import com.android.settings.contract.TAG_DEVICE_STATE_PREFERENCE
import com.android.settingslib.RestrictedLockUtils
import com.android.settingslib.RestrictedLockUtilsInternal
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.PreferenceSummaryProvider
import com.android.settingslib.preference.PreferenceBinding
import java.io.File

// LINT.IfChange
class LineageVersionDetailPreference :
    PreferenceMetadata, PreferenceSummaryProvider, PreferenceBinding,
    Preference.OnPreferenceClickListener {

    private val hits = LongArray(ACTIVITY_TRIGGER_COUNT)

    override val key: String
        get() = "lineage_version"

    override val purpose: Int
        get() = R.string.os_firmware_version_purpose

    override val title: Int
        get() = org.lineageos.platform.internal.R.string.lineage_version

    override val indexable
        get() = false

    override fun tags(context: Context) = arrayOf(TAG_DEVICE_STATE_PREFERENCE)

    override fun intent(context: Context): Intent? =
        Intent(Intent.ACTION_MAIN)
            .setClassName(PLATLOGO_PACKAGE_NAME, PLATLOGO_ACTIVITY_CLASS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    override fun bind(preference: Preference, metadata: PreferenceMetadata) {
        super.bind(preference, metadata)
        preference.isCopyingEnabled = true
        preference.onPreferenceClickListener = this
    }

    override fun getSummary(context: Context): CharSequence =
        SystemProperties.get(LINEAGE_VERSION_PROPERTY, context.getString(R.string.unknown));

    // return true swallows the click event, while return false will start the intent
    override fun onPreferenceClick(preference: Preference): Boolean {
        if (Utils.isMonkeyRunning()) return true

        // remove oldest hit and check whether there are 3 clicks within 500ms
        for (index in 1..<ACTIVITY_TRIGGER_COUNT) hits[index - 1] = hits[index]
        hits[ACTIVITY_TRIGGER_COUNT - 1] = SystemClock.uptimeMillis()
        if (hits[ACTIVITY_TRIGGER_COUNT - 1] - hits[0] > DELAY_TIMER_MILLIS) return true

        val context = preference.context
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        if (userManager?.hasUserRestriction(UserManager.DISALLOW_FUN) != true) return false

        // Sorry, no fun for you!
        val myUserId = UserHandle.myUserId()
        val enforcedAdmin =
            RestrictedLockUtilsInternal.checkIfRestrictionEnforced(
                context,
                UserManager.DISALLOW_FUN,
                myUserId,
            ) ?: return true
        val disallowedBySystem =
            RestrictedLockUtilsInternal.hasBaseUserRestriction(
                context,
                UserManager.DISALLOW_FUN,
                myUserId,
            )
        if (!disallowedBySystem) {
            RestrictedLockUtils.sendShowAdminSupportDetailsIntent(context, enforcedAdmin)
        }
        return true
    }

    companion object {
        const val ACTIVITY_TRIGGER_COUNT = 3
        const val DELAY_TIMER_MILLIS = 500L

        const val LINEAGE_VERSION_PROPERTY: String = "ro.lineage.version"

        const val PLATLOGO_PACKAGE_NAME: String = "org.lineageos.lineageparts"
        const val PLATLOGO_ACTIVITY_CLASS: String = PLATLOGO_PACKAGE_NAME + ".logo.PlatLogoActivity"
    }
}
// LINT.ThenChange(LineageVersionDetailPreferenceController.java)

/**
 * "LineageOS for PCs 20261216-1540, microG". ro.build.version.incremental is the release stamp of the OTA and ISO
 * file names without its dash (build-all.sh sets BUILD_NUMBER from it); ro.lineage.version only has the UTC day.
 */
object PcVersion {
    private const val INCREMENTAL_PROPERTY = "ro.build.version.incremental"
    private val INCREMENTAL = Regex("""(\d{8})(\d{4})""")

    /**
     * The folders PcInstaller and pc-installd tell the edition by. The google-apps add-on comes first: it lays the
     * Play Store over a microG install, which stays the microG edition for updates.
     */
    private val EDITION_MARKS = listOf(
        "/system/product/etc/pc-addons/google-apps" to R.string.pc_version_edition_microg_google_apps,
        "/system/product/priv-app/Phonesky" to R.string.pc_version_edition_gapps,
        "/system/system_ext/priv-app/Phonesky" to R.string.pc_version_edition_gapps,
        "/system/priv-app/Phonesky" to R.string.pc_version_edition_gapps,
        "/system/product/priv-app/GmsCore" to R.string.pc_version_edition_microg,
        "/system/system_ext/priv-app/GmsCore" to R.string.pc_version_edition_microg,
        "/system/priv-app/GmsCore" to R.string.pc_version_edition_microg,
    )

    @JvmStatic
    fun read(context: Context): String {
        val stamp = formatStamp(SystemProperties.get(INCREMENTAL_PROPERTY))
            .ifEmpty { context.getString(R.string.unknown) }
        val edition = EDITION_MARKS.firstOrNull { File(it.first).isDirectory }?.second
            ?: return context.getString(R.string.pc_version_summary, stamp)
        return context.getString(R.string.pc_version_summary_edition, stamp, context.getString(edition))
    }

    /** 202612161540 as 20261216-1540; anything else (eng.user on a local build) as it is. */
    @JvmStatic
    fun formatStamp(incremental: String): String =
        INCREMENTAL.matchEntire(incremental.trim())?.let { "${it.groupValues[1]}-${it.groupValues[2]}" }
            ?: incremental.trim()
}

/** The version row of About: a long press copies it at once; a right click keeps the Copy menu. */
class PcVersionPreference @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    Preference(context, attrs) {

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.itemView.setOnLongClickListener { copySummary() }
    }

    private fun copySummary(): Boolean {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText(title, summary))
        Toast.makeText(context, R.string.pc_version_copied, Toast.LENGTH_SHORT).show()
        return true
    }
}
