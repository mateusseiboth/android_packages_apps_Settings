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

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Quick Settings tile that goes round the performance modes the Power HAL offers (balanced, battery
 * saving, performance). It lives in Settings because Settings already stores the choice and runs as
 * the system app that may write it, and works on a PC without a battery.
 */
class PowerProfileTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        if (PowerProfiles.offered().isEmpty()) return
        PowerProfiles.write(PowerProfiles.next(PowerProfiles.current()))
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val label = PowerProfiles.offered()[PowerProfiles.current()]
        tile.state = if (label == null) Tile.STATE_UNAVAILABLE else Tile.STATE_ACTIVE
        tile.subtitle = label?.let { getText(it) }
        tile.updateTile()
    }
}
