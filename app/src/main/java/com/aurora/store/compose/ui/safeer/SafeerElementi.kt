/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.safeer

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import coil3.compose.AsyncImage
import com.aurora.store.R
import com.aurora.store.compose.composable.SafeerMeta
import com.aurora.store.compose.composable.SafeerMreza
import com.aurora.store.compose.composable.opisElementa
import com.aurora.store.compose.composable.robKartice
import com.aurora.store.compose.composable.videnFokus
import com.aurora.store.data.safeer.SafeerDom
import com.aurora.store.data.safeer.SafeerFokusPravila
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

/**
 * Ikona namescenega paketa kot ImageBitmap (z ozadja). Drawable iz PackageManagerja ne gre v Coil (neodvisni pregled
 * 4. 11. 2026), zato ga sami pretvorimo; null, ce paket ni namescen.
 */
internal fun ikonaPaketa(context: Context, paket: String): ImageBitmap? = try {
    context.packageManager.getApplicationIcon(paket).toBitmap(IKONA_PX, IKONA_PX).asImageBitmap()
} catch (_: Exception) {
    null
}

/** Znak Safeer (layer-list, ki ga painterResource ne zna) kot ImageBitmap. */
internal fun znakSafeer(context: Context): ImageBitmap? = ContextCompat.getDrawable(
    context,
    R.drawable.safeer_zagon
)?.toBitmap(IKONA_PX, IKONA_PX)?.asImageBitmap()

private const val IKONA_PX = 128

/** Kartica z ikono in imenom pod njo; fokus obroc 3 dp. */
@Composable
internal fun KarticaElementa(e: ElementMreze, sirina: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    // Stanje po kljucu aplikacije: mreza kartice ponovno uporabi (WP28 S 4. 11. 2026: ob menjavi filtra je ostala
    // ikona prejsnje aplikacije).
    var napaka by remember(e.ikona, e.paket) { mutableStateOf(false) }
    val potrebna = e.ikona == null || napaka
    val nasa = e.vir == SafeerDom.VIR_SAFEER
    val slika by produceState<ImageBitmap?>(null, e.paket, potrebna) {
        value = null
        if (potrebna) {
            value = withContext(Dispatchers.IO) {
                ikonaPaketa(context, e.paket)
            }
        }
    }
    val znak by produceState<ImageBitmap?>(null, nasa) {
        if (nasa) value = withContext(Dispatchers.IO) { znakSafeer(context) }
    }
    val vrsta = SafeerDom.ikona(e.ikona != null, napaka, slika != null, nasa)
    val interakcija = remember { MutableInteractionSource() }
    val fokus = videnFokus(interakcija)
    val oblika = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .width(sirina)
            .clip(oblika)
            .background(if (fokus) Color(0x332DD4BF) else Color(0x28FFFFFF))
            .border(robKartice(fokus), oblika)
            .clickable(interactionSource = interakcija, indication = null, onClick = e.odpri)
            // Opis na vozliscu clickable (s fokusom), TV 5. 11. 2026.
            // Otroci so iz semantike izbrisani: ime in vir namestitve v opisu.
            .opisElementa(listOfNotNull(e.ime, e.oznaka).joinToString(", "))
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
            when (vrsta) {
                SafeerDom.Ikona.URL -> AsyncImage(
                    model = e.ikona,
                    contentDescription = e.ime,
                    modifier = Modifier.size(sirina - 24.dp),
                    contentScale = ContentScale.Fit,
                    onError = { napaka = true }
                )
                SafeerDom.Ikona.PAKET, SafeerDom.Ikona.SAFEER -> {
                    val bm = if (vrsta == SafeerDom.Ikona.PAKET) slika else znak
                    bm?.let {
                        Image(
                            it,
                            contentDescription = e.ime,
                            modifier = Modifier.size(sirina - 24.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                SafeerDom.Ikona.CRKA -> Text(
                    e.ime.trim().take(1).uppercase(),
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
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
/**
 * Fokus v mrezi kartic (TV 5. 11. 2026): GOR gre na kartico v vrsti nad (SafeerFokusPravila.zgoraj), ne
 * geometrijsko drugam (»Vec« zgoraj desno). Celica nad se uporabi samo, ce je sestavljena (LazyColumn vrstic izven
 * zaslona nima), sicer obicajno iskanje.
 */
internal class FokusMreze {
    private val zahteve = HashMap<String, FocusRequester>()
    private val prisotni = HashSet<String>()

    fun zahteva(k: String): FocusRequester = zahteve.getOrPut(k) { FocusRequester() }

    fun nad(kljuci: List<List<String>>, i: Int, j: Int): FocusRequester? {
        val (vi, vj) = SafeerFokusPravila.zgoraj(kljuci.map { it.size }, i, j) ?: return null
        val k = kljuci[vi][vj]
        return if (k in prisotni) zahteva(k) else null
    }

    fun prisoten(k: String) {
        prisotni += k
    }

    fun odsoten(k: String) {
        prisotni -= k
        zahteve.remove(k)
    }
}

/** Fokus celice [i], [j]: LEVO iz prvega stolpca na meni, GOR iz prve vrste na [gor], sicer na vrsto nad. */
@Composable
internal fun FokusMreze.celica(
    kljuci: List<List<String>>,
    i: Int,
    j: Int,
    levo: FocusRequester?,
    gor: FocusRequester? = null
): Modifier {
    val k = kljuci[i][j]
    DisposableEffect(this, k) {
        prisoten(k)
        onDispose { odsoten(k) }
    }
    return Modifier
        .focusRequester(zahteva(k))
        .focusProperties {
            if (j == 0 && levo != null) left = levo
            if (i == 0 && gor != null) up = gor
            nad(kljuci, i, j)?.let { up = it }
        }
}

@Composable
internal fun MrezaElementov(
    elementi: List<ElementMreze>,
    mreza: SafeerMreza,
    levo: FocusRequester?,
    gor: FocusRequester? = null,
    prvi: FocusRequester? = null,
    stanje: LazyListState = rememberLazyListState(),
    noga: LazyListScope.() -> Unit = {},
    glava: LazyListScope.() -> Unit = {}
) {
    val vrstice = remember(elementi, mreza.stolpci) { elementi.chunked(mreza.stolpci) }
    val kljuci = remember(vrstice) { vrstice.map { v -> v.map { it.kljuc } } }
    val fokusMreze = remember { FokusMreze() }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = stanje,
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        glava()
        // Kljuc po vsebini (neodvisni pregled 4. 11. 2026): s kljucem po indeksu sta fokus in stanje ob menjavi
        // filtra ostala na mestu druge aplikacije.
        items(vrstice.size, key = {
            SafeerDom.kljucVrstice(vrstice[it].map { e -> e.kljuc })
        }) { i ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                vrstice[i].forEachIndexed { j, e ->
                    key(e.kljuc) {
                        var m: Modifier = fokusMreze.celica(kljuci, i, j, levo, gor)
                        if (i == 0 && j == 0 && prvi != null) m = m.focusRequester(prvi)
                        KarticaElementa(e, mreza.sirina, m)
                    }
                }
            }
        }
        noga()
    }
}
