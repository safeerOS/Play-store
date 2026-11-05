/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Naglasna barva Safeer (izbran filter, fokus). */
val SafeerMeta = Color(0xFF7EDCAB)

/** Besedilo na naglasni barvi: ozadje temne teme (theme/Color.kt), kontrast na SafeerMeta okoli 11 : 1. */
val SafeerNaMeti = Color(0xFF0D1214)

/** Povecava gumba s fokusom (TV 4. 11. 2026: viden z dveh metrov). */
private const val POVECAVA_FOKUS = 1.06f

/**
 * Zmanjsano gibanje: sistemska nastavitev »Merilo trajanja animacije« = izklopljeno (0). Android 11 nima posebne
 * nastavitve za zmanjsano gibanje, to je ista, ki jo spostuje sistem.
 */
fun zmanjsanoGibanje(context: Context): Boolean = try {
    val merilo = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    )
    merilo == 0f
} catch (_: Exception) {
    false
}

/**
 * Gumb in cip Safeer (okna aplikacij, Dom, lupa, podrobnosti) - en vir za vse gumbe. [poudarek] = izbran ali glavni.
 * Fokus (lastnik 4. 11. 2026, TV: »fokus se skoraj ne vidi«, prej le tanek rob in prosojno polnilo): polno ozadje v
 * naglasni barvi, temno besedilo, bel rob 3 dp in povecava; ob zmanjsanem gibanju brez animacije.
 */
@Composable
fun SafeerGumb(
    besedilo: String,
    poudarek: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interakcija = remember { MutableInteractionSource() }
    val fokus = videnFokus(interakcija)
    val context = LocalContext.current
    val brezGibanja = remember { zmanjsanoGibanje(context) }
    val povecava by animateFloatAsState(
        if (fokus) POVECAVA_FOKUS else 1f,
        if (brezGibanja) snap() else tween(120),
        label = "povecava"
    )
    val oblika = RoundedCornerShape(14.dp)
    Text(
        besedilo,
        modifier = modifier
            .graphicsLayer {
                scaleX = povecava
                scaleY = povecava
            }
            .clip(oblika)
            .background(
                when {
                    fokus -> SafeerMeta
                    poudarek -> SafeerMeta.copy(alpha = 0.2f)
                    else -> Color(0x28FFFFFF)
                }
            )
            .border(
                BorderStroke(
                    if (fokus) 3.dp else 1.dp,
                    if (fokus) Color.White else Color(0x33FFFFFF)
                ),
                oblika
            )
            // Lasten slog fokusa: okvir trgovine okrog gumba ne rise (en okvir, lastnik 5. 11. 2026).
            .lastenFokus()
            .clickable(interactionSource = interakcija, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        color = if (fokus) SafeerNaMeti else Color.White,
        fontSize = 14.sp,
        fontWeight = if (fokus || poudarek) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
