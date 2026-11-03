/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val SafeerMeta = Color(0xFF7EDCAB)

/**
 * Gumb in cip Safeer (F-Droid, lupa, podrobnosti): fokus daljinca z obrobo in barvo, [poudarek] = izbran ali glavni.
 * Prej zasebno v FDroidScreen; skupno, da lupa in stranska vrstica zvrsti izgledata enako (3. 11. 2026).
 */
@Composable
fun SafeerGumb(
    besedilo: String,
    poudarek: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interakcija = remember { MutableInteractionSource() }
    val fokus by interakcija.collectIsFocusedAsState()
    val oblika = RoundedCornerShape(14.dp)
    Text(
        besedilo,
        modifier = modifier
            .clip(oblika)
            .background(
                if (fokus) {
                    SafeerMeta.copy(alpha = 0.22f)
                } else if (poudarek) {
                    Color(0x337EDCAB)
                } else {
                    Color(0x28FFFFFF)
                }
            )
            .border(
                BorderStroke(
                    if (fokus) 2.dp else 1.dp,
                    if (fokus) SafeerMeta else Color(0x33FFFFFF)
                ),
                oblika
            )
            .clickable(interactionSource = interakcija, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        color = if (fokus) SafeerMeta else Color.White,
        fontSize = 14.sp,
        fontWeight = if (fokus || poudarek) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
