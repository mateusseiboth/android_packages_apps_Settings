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
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import com.android.settings.core.TogglePreferenceController

/**
 * The login screen's options. They are Settings.Global, not Secure: PcLogin runs as the headless
 * system user and reads this table, while Settings writes as the person's own user. PcLogin's
 * LoginSettings holds the same keys: change both together, it follows them live.
 */
internal object PcLoginKeys {
    const val HIDE_GUEST = "pc_login_hide_guest"
    const val HIDE_ADD_USER = "pc_login_hide_add_user"
    const val DEFAULT_USER = "pc_login_default_user"
    const val STRAIGHT = "pc_login_straight"
    const val NO_USER = -1

    /** Only an admin who is not a guest changes what everyone sees at login. */
    fun availabilityFor(context: Context): Int {
        val userManager = context.getSystemService(UserManager::class.java)
        val isAllowed = userManager.isAdminUser && !userManager.isGuestUser
        return if (isAllowed) BasePreferenceController.AVAILABLE
        else BasePreferenceController.DISABLED_FOR_USER
    }
}

/** The System page's entry for the Login screen page: only for an admin. */
class PcLoginScreenEntryPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = PcLoginKeys.availabilityFor(mContext)
}

/** Hides "Use as guest" on the login screen (off when unset). */
class PcLoginHideGuestPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = PcLoginKeys.availabilityFor(mContext)

    override fun isChecked(): Boolean =
        Settings.Global.getInt(mContext.contentResolver, PcLoginKeys.HIDE_GUEST, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Global.putInt(
            mContext.contentResolver, PcLoginKeys.HIDE_GUEST, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system
}

/** Hides "Add user" on the login screen (off when unset). */
class PcLoginHideAddUserPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = PcLoginKeys.availabilityFor(mContext)

    override fun isChecked(): Boolean =
        Settings.Global.getInt(mContext.contentResolver, PcLoginKeys.HIDE_ADD_USER, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Global.putInt(
            mContext.contentResolver, PcLoginKeys.HIDE_ADD_USER, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system
}

/**
 * The user the login screen favors: one of the full users, or none (unset). A user that was
 * removed no longer counts: the value goes back to none the next time this page reads it.
 */
class PcLoginDefaultUserPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey), Preference.OnPreferenceChangeListener {

    private val userManager = context.getSystemService(UserManager::class.java)

    override fun getAvailabilityStatus(): Int = PcLoginKeys.availabilityFor(mContext)

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        val preference: ListPreference = screen.findPreference(preferenceKey) ?: return
        val users = findUsers()
        preference.setEntries(
            (listOf(mContext.getText(R.string.pc_login_default_user_none)) +
                    users.map { it.name ?: mContext.getText(R.string.pc_login_unnamed_user) })
                .toTypedArray())
        preference.setEntryValues(
            (listOf(PcLoginKeys.NO_USER.toString()) + users.map { it.id.toString() })
                .toTypedArray<CharSequence>())
    }

    override fun updateState(preference: Preference) {
        (preference as ListPreference).value = readValue().toString()
        super.updateState(preference)
    }

    override fun getSummary(): CharSequence? =
        findUsers().firstOrNull { it.id == readValue() }?.let {
            it.name ?: mContext.getText(R.string.pc_login_unnamed_user)
        } ?: mContext.getText(R.string.pc_login_default_user_none)

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        val stored =
            Settings.Global.putInt(
                mContext.contentResolver, PcLoginKeys.DEFAULT_USER, (newValue as String).toInt())
        if (stored) refreshSummary(preference)
        return stored
    }

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    private fun findUsers() =
        userManager.aliveUsers.filter {
            it.isFull && !it.isGuest && it.isEnabled && it.id != UserHandle.USER_SYSTEM
        }

    /** The stored user, or none when it is gone (and then the stored value is cleared). */
    private fun readValue(): Int {
        val stored =
            Settings.Global.getInt(
                mContext.contentResolver, PcLoginKeys.DEFAULT_USER, PcLoginKeys.NO_USER)
        val isPresent = findUsers().any { it.id == stored }
        if (!isPresent && stored != PcLoginKeys.NO_USER) {
            Settings.Global.putInt(
                mContext.contentResolver, PcLoginKeys.DEFAULT_USER, PcLoginKeys.NO_USER)
        }
        return stored.takeIf { isPresent } ?: PcLoginKeys.NO_USER
    }
}

/**
 * "Go straight to the user": the login screen skips the cards and opens the default user's panel.
 * Only on with a default user, so the switch is off and dimmed without one.
 */
class PcLoginStraightPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey), DefaultLifecycleObserver {

    private var screen: PreferenceScreen? = null

    // The list above changes the default user while this page is open.
    private val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val preference = screen?.findPreference<Preference>(preferenceKey) ?: return
                updateState(preference)
            }
        }

    override fun getAvailabilityStatus(): Int = PcLoginKeys.availabilityFor(mContext)

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        this.screen = screen
    }

    override fun onStart(owner: LifecycleOwner) {
        mContext.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(PcLoginKeys.DEFAULT_USER), false, observer)
    }

    override fun onStop(owner: LifecycleOwner) {
        mContext.contentResolver.unregisterContentObserver(observer)
    }

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        preference.isEnabled = isDefaultUserSet()
    }

    override fun isChecked(): Boolean =
        isDefaultUserSet() &&
            Settings.Global.getInt(mContext.contentResolver, PcLoginKeys.STRAIGHT, 0) != 0

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Global.putInt(
            mContext.contentResolver, PcLoginKeys.STRAIGHT, if (isChecked) 1 else 0)

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system

    private fun isDefaultUserSet(): Boolean =
        Settings.Global.getInt(
            mContext.contentResolver, PcLoginKeys.DEFAULT_USER, PcLoginKeys.NO_USER) !=
            PcLoginKeys.NO_USER
}
