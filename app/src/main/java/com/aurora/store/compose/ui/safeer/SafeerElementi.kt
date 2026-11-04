/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.safeer

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.aurora.store.R
import com.aurora.store.compose.composable.SafeerMeta
import com.aurora.store.compose.composable.SafeerMreza
import com.aurora.store.data.safeer.SafeerDom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Element navpicne mreze (lastnik 4. 11. 2026: povsod mreza kartic kot v »Moje aplikacije«, nikjer vodoravnega
 * brskanja). [ikona] = naslov slike iz vira; ce je ni, ikona namescene aplikacije [paket]; sicer znak Safeer.
 */
internal class ElementMreze(
    val kljuc: String,
    val vir: String,
    val ime: String,
    val ikona: String?,
    val paket: String,
    val posodobljeno: Long = 0,
    val dodano: Long = 0,
    val priljubljen: Boolean = false,
    /** Vir namestitve pri aplikaciji, ki je v vec virih (»F-Droid«, »IzzyOnDroid«); null = ni namescena. */
    val oznaka: String? = null,
    val odpri: () -> Unit
)

/** Oznaka: aplikacija nima ikone ne v viru ne na napravi. */
private object ZACETNICA

/** Kartica z ikono in imenom pod njo; fokus obroc 3 dp. */
@Composable
internal fun KarticaElementa(e: ElementMreze, sirina: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    // Vrednost vedno na novo: mreza kartice ponovno uporabi, prej je ostala ikona prejsnje aplikacije (WP28 S
    // 4. 11. 2026: »Note Calendar« je ob menjavi filtra kazal ikono VLC).
    var napaka by remember(e.ikona, e.paket) { mutableStateOf(false) }
    val ikona by produceState<Any?>(e.ikona, e.ikona, e.paket) {
        value = e.ikona
        if (e.ikona == null) {
            value = withContext(Dispatchers.IO) {
                try {
                    context.packageManager.getApplicationIcon(e.paket)
                } catch (_: Exception) {
                    // Znak Safeer samo za nase aplikacije; tuja brez ikone dobi zacetnico (WP28 S 4. 11. 2026:
                    // »Note Calendar« iz kazala brez ikone je kazal scit Safeer).
                    if (e.vir == SafeerDom.VIR_SAFEER) R.drawable.safeer_zagon else ZACETNICA
                }
            }
        }
    }
    val interakcija = remember { MutableInteractionSource() }
    val fokus by interakcija.collectIsFocusedAsState()
    val oblika = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .width(sirina)
            .clip(oblika)
            .background(if (fokus) Color(0x332DD4BF) else Color(0x28FFFFFF))
            .border(
                BorderStroke(
                    if (fokus) 3.dp else 1.dp,
                    if (fokus) SafeerMeta else Color(0x22FFFFFF)
                ),
                oblika
            )
            .clickable(interactionSource = interakcija, indication = null, onClick = e.odpri)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x33000000)),
            contentAlignment = Alignment.Center
        ) {
            if (ikona == ZACETNICA || napaka) {
                Text(
                    e.ime.trim().take(1).uppercase(),
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )
            } else if (ikona != null) {
                AsyncImage(
                    model = ikona,
                    contentDescription = e.ime,
                    modifier = Modifier.size(sirina - 24.dp),
                    contentScale = ContentScale.Fit,
                    onError = { napaka = true }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            e.ime,
            modifier = Modifier.fillMaxWidth(),
            color = if (fokus) SafeerMeta else Color.White,
            fontSize = 12.sp,
            fontWeight = if (fokus) FontWeight.Bold else FontWeight.Medium,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp
        )
        e.oznaka?.let {
            Text(
                "✓ $it",
                modifier = Modifier.fillMaxWidth(),
                color = SafeerMeta,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Navpicna mreza elementov. Prvi stolpec LEVO na meni ([levo]); prva vrsta GOR na [gor] (izbrani filter);
 * [prvi] = prva kartica (DOL iz filtrov). [glava] = vrstice nad mrezo v istem drsenju.
 */
@Composable
internal fun MrezaElementov(
    elementi: List<ElementMreze>,
    mreza: SafeerMreza,
    levo: FocusRequester?,
    gor: FocusRequester? = null,
    prvi: FocusRequester? = null,
    stanje: LazyListState = rememberLazyListState(),
    glava: LazyListScope.() -> Unit = {}
) {
    val vrstice = remember(elementi, mreza.stolpci) { elementi.chunked(mreza.stolpci) }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = stanje,
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        glava()
        items(vrstice.size, key = { "v$it" }) { i ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                vrstice[i].forEachIndexed { j, e ->
                    var m: Modifier = Modifier
                    if (i == 0 && j == 0 && prvi != null) m = m.focusRequester(prvi)
                    if (j == 0 && levo != null || i == 0 && gor != null) {
                        m = m.focusProperties {
                            if (j == 0 && levo != null) left = levo
                            if (i == 0 && gor != null) up = gor
                        }
                    }
                    KarticaElementa(e, mreza.sirina, m)
                }
            }
        }
    }
}
