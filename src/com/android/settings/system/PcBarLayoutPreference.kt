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
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.TextView
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.android.settings.R

/** The three layouts of the PC's bar, each with the schematic drawing and the name its card shows. */
enum class PcBarLayout(
    val cardId: Int,
    val previewRes: Int,
    val titleRes: Int,
    val singleBar: Boolean,
    val classicBar: Boolean,
) {
    TWO_BARS(
        R.id.pc_bar_card_two_bars,
        R.drawable.pc_bar_preview_two_bars,
        R.string.pc_bar_layout_two_bars,
        singleBar = false,
        classicBar = false,
    ),
    SINGLE_BAR(
        R.id.pc_bar_card_single_bar,
        R.drawable.pc_bar_preview_single_bar,
        R.string.pc_bar_layout_single_bar,
        singleBar = true,
        classicBar = false,
    ),
    CLASSIC(
        R.id.pc_bar_card_classic,
        R.drawable.pc_bar_preview_classic,
        R.string.pc_bar_layout_classic,
        singleBar = true,
        classicBar = true,
    );

    companion object {
        /** The classic layout is part of the single bar, so a stored classic flag alone means nothing. */
        fun of(singleBar: Boolean, classicBar: Boolean): PcBarLayout =
            entries.first { it.singleBar == singleBar && (!singleBar || it.classicBar == classicBar) }
    }
}

/** A row with one selectable preview card per [PcBarLayout]. */
class PcBarLayoutPreference(context: Context, attrs: AttributeSet?) : Preference(context, attrs) {

    var selectedLayout: PcBarLayout = PcBarLayout.TWO_BARS
        set(value) {
            if (field == value) return
            field = value
            notifyChanged()
        }

    var onLayoutSelected: ((PcBarLayout) -> Unit)? = null

    init {
        layoutResource = R.layout.pc_bar_layout_picker
        isSelectable = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        PcBarLayout.entries.forEach { bind(requireNotNull(holder.findViewById(it.cardId)), it) }
    }

    private fun bind(card: View, layout: PcBarLayout) {
        val checked = layout == selectedLayout
        card.isSelected = checked
        card.findViewById<ImageView>(R.id.pc_bar_card_preview).setImageResource(layout.previewRes)
        card.findViewById<TextView>(R.id.pc_bar_card_title).setText(layout.titleRes)
        card.findViewById<RadioButton>(R.id.pc_bar_card_radio).isChecked = checked
        card.setOnClickListener { onLayoutSelected?.invoke(layout) }
    }
}
