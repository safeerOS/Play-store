/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.safeer

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.aurora.store.R
import com.aurora.store.compose.composable.SafeerGumb
import com.aurora.store.compose.composable.SafeerMeta

/** Gumb okna aplikacije; prvi dobi fokus daljinca. */
class GumbOkna(val besedilo: String, val poudarek: Boolean, val akcija: () -> Unit)

/**
 * Eno okno aplikacije za vse vire (lastnik 3. 11. 2026, 19:25: isti vmesnik s prijavo ali brez): F-Droid,
 * IzzyOnDroid in Google Play. Ikona, ime, opis, verzija, vir, paket, podpisnik, opozorila, stanje prenosa, gumbi
 * in priljubljene. Nazaj zapre okno (ne trgovine), prvi gumb ima fokus.
 */
@Composable
fun SafeerOkno(
    ime: String,
    ikona: Any?,
    opis: String,
    podatki: List<String>,
    podpisnik: String?,
    opozorilo: String?,
    opomba: String?,
    /** Gumbi za drug vir iste aplikacije (svoja vrstica: na telefonu trije gumbi v vrsti niso sli). */
    viri: List<GumbOkna> = emptyList(),
    stanje: String?,
    gumbi: List<GumbOkna>,
    priljubljena: Boolean?,
    preklopiPriljubljeno: () -> Unit,
    zapri: () -> Unit,
    podpisnikOznaka: Int = R.string.safeer_signer
) {
    val prviGumb = remember { FocusRequester() }
    LaunchedEffect(gumbi.size) {
        try {
            prviGumb.requestFocus()
        } catch (_: Exception) {}
    }
    AlertDialog(
        onDismissRequest = zapri,
        containerColor = Color(0xFF141C1E),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (ikona is ImageBitmap) {
                    Image(
                        ikona,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(Modifier.width(12.dp))
                } else if (ikona != null) {
                    AsyncImage(
                        model = ikona,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Text(ime, color = SafeerMeta, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (opis.isNotBlank()) Text(opis, color = Color.White, fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                for (v in podatki) Text(v, color = Color(0xCCFFFFFF), fontSize = 14.sp)
                podpisnik?.let {
                    Text(
                        stringResource(podpisnikOznaka, it),
                        color = Color(0x99FFFFFF),
                        fontSize = 12.sp
                    )
                }
                opozorilo?.let { Text(it, color = Color(0xFFFFC870), fontSize = 14.sp) }
                opomba?.let { Text(it, color = SafeerMeta, fontSize = 14.sp) }
                stanje?.let { Text(it, color = SafeerMeta, fontSize = 13.sp) }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    gumbi.forEachIndexed { i, g ->
                        SafeerGumb(
                            g.besedilo,
                            g.poudarek,
                            if (i == 0) Modifier.focusRequester(prviGumb) else Modifier,
                            g.akcija
                        )
                    }
                    if (gumbi.isEmpty()) {
                        SafeerGumb(
                            stringResource(R.string.safeer_close),
                            false,
                            Modifier.focusRequester(prviGumb),
                            zapri
                        )
                    }
                }
                if (viri.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        viri.forEach { g -> SafeerGumb(g.besedilo, g.poudarek, onClick = g.akcija) }
                    }
                }
                if (priljubljena != null) {
                    // Priljubljene v svoji vrstici: trije gumbi v eni vrstici na telefonu niso sli (3. 11. 2026).
                    Spacer(Modifier.height(8.dp))
                    SafeerGumb(
                        stringResource(
                            if (priljubljena) {
                                R.string.safeer_fav_remove
                            } else {
                                R.string.safeer_fav_add
                            }
                        ),
                        false,
                        onClick = preklopiPriljubljeno
                    )
                }
            }
        },
        confirmButton = {}
    )
}

/** SHA-256 v zapisu z dvopicjem (aa:bb:...). */
fun podpisZDvopicji(hex: String): String = hex.chunked(2).joinToString(":")
