/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.safeer

import android.content.Context
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aurora.store.R
import com.aurora.store.compose.composable.SafeerGumb
import com.aurora.store.compose.composable.SafeerMeta
import com.aurora.store.compose.composable.lastenFokus
import com.aurora.store.compose.composable.safeerMreza
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.data.safeer.FDroidVir
import com.aurora.store.data.safeer.KatalogDatoteka
import com.aurora.store.data.safeer.SafeerIzdaje
import com.aurora.store.data.safeer.SafeerLupa
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val NASTAVITVE = "safeer_lupa"
private const val KLJUC_ZGODOVINE = "zgodovina"
private const val NAJVEC_FDROID = 60

private fun zgodovina(context: Context): List<String> = SafeerLupa.ocistiZgodovino(
    context.getSharedPreferences(NASTAVITVE, Context.MODE_PRIVATE)
        .getString(KLJUC_ZGODOVINE, "").orEmpty().split('\n')
)

private fun shrani(context: Context, poizvedba: String): List<String> {
    val nova = SafeerLupa.dodajVZgodovino(zgodovina(context), poizvedba)
    context.getSharedPreferences(NASTAVITVE, Context.MODE_PRIVATE).edit()
        .putString(KLJUC_ZGODOVINE, nova.joinToString("\n")).apply()
    return nova
}

/**
 * Lupa Safeer Play Store (lastnik 3. 11. 2026): iskanje aplikacij po IMENU v virih Safeer in F-Droid, sproti ob vsaki
 * crki, brez omrezja (katalog F-Droid je ze na napravi). Prej je bila lupa brez seje Google skrita, s sejo pa je iskala
 * samo v Google Play. S sejo Google je prva vrstica »Isci v Google Play: <q>« (ista poizvedba, brez ponovnega tipkanja).
 * Daljinec: polje ima fokus ob odprtju, Isci na tipkovnici ali DOL gre na zadetke, Nazaj najprej skrije tipkovnico.
 */
@Composable
fun SafeerIskanjeScreen(google: Boolean, onNavigateTo: (Destination) -> Unit) {
    val context = LocalContext.current.applicationContext
    val vmF: FDroidViewModel = viewModel(key = "vir_fdroid")
    val vmI: FDroidViewModel = viewModel(key = "vir_izzy")
    val vmS: SafeerViewModel = viewModel()
    val stanjeF by vmF.stanje.collectAsStateWithLifecycle()
    val stanjeI by vmI.stanje.collectAsStateWithLifecycle()
    val stanjeS by vmS.stanje.collectAsStateWithLifecycle()
    val sporocila by SafeerIzdaje.sporocila.collectAsStateWithLifecycle()
    val namescenih by SafeerIzdaje.namestitve.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        vmF.nalozi(context, vir = FDroidVir.FDROID)
        vmI.nalozi(context, vir = FDroidVir.IZZY)
    }
    LaunchedEffect(namescenih) { vmS.nalozi(context) }
    // Google Play je vir v istem vmesniku (lastnik 3. 11. 2026, 19:25): s sejo zadetki Google v isti lupi.

    var q by rememberSaveable { mutableStateOf("") }
    var zgodovina by remember { mutableStateOf(zgodovina(context)) }
    var izbrana by remember { mutableStateOf<KatalogDatoteka.Povzetek?>(null) }
    var izbranaSafeer by remember { mutableStateOf<SafeerViewModel.Vrstica?>(null) }
    val polje = remember { FocusRequester() }
    val tipkovnica = LocalSoftwareKeyboardController.current
    val fokus = LocalFocusManager.current
    LaunchedEffect(Unit) {
        try {
            polje.requestFocus()
            tipkovnica?.show()
        } catch (_: Exception) {}
    }

    val katalog = (stanjeF as? FDroidViewModel.Stanje.Pripravljen)?.katalog
    val katalogI = (stanjeI as? FDroidViewModel.Stanje.Pripravljen)?.katalog
    // TV 3. 11. 2026: iskanje po ~4600 imenih na glavni niti ob vsaki crki je zadrzalo tipkovnico (»vlc« se je
    // v polju pokazal sele po nekaj sekundah). Zadetki se zato racunajo v ozadju, z kratkim zamikom med tipkanjem.
    var zadetkiF by remember { mutableStateOf(emptyList<KatalogDatoteka.Povzetek>()) }
    var zadetkiI by remember { mutableStateOf(emptyList<KatalogDatoteka.Povzetek>()) }
    // N8: kljuci imen enkrat na katalog (ne ob vsaki crki za vsako ime), v ozadju.
    val kljuciF by produceState(emptyList<String>(), katalog) {
        value = withContext(Dispatchers.Default) {
            katalog?.aplikacije?.map { SafeerLupa.kljucImena(it.ime) }.orEmpty()
        }
    }
    val kljuciI by produceState(emptyList<String>(), katalogI) {
        value = withContext(Dispatchers.Default) {
            katalogI?.aplikacije?.map { SafeerLupa.kljucImena(it.ime) }.orEmpty()
        }
    }
    LaunchedEffect(katalog, katalogI, kljuciF, kljuciI, q) {
        if (q.isBlank()) {
            zadetkiF = emptyList()
            zadetkiI = emptyList()
            return@LaunchedEffect
        }
        delay(150)
        val izid = withContext(Dispatchers.Default) {
            fun isci(k: FDroidVir.Katalog?, kljuci: List<String>) =
                k?.aplikacije?.takeIf { it.size == kljuci.size }?.let {
                    SafeerLupa.najboljsiPoKljucih(it, kljuci, q, NAJVEC_FDROID) { a -> a.ime }
                }.orEmpty()
            val vF = isci(katalog, kljuciF)
            val vI = isci(katalogI, kljuciI)
            vF to vI
        }
        zadetkiF = izid.first
        zadetkiI = izid.second
    }
    val zadetkiS = remember(stanjeS, q) {
        (stanjeS as? SafeerViewModel.Stanje.Seznam)?.vrstice
            ?.let { SafeerLupa.najboljsi(it, q, Int.MAX_VALUE) { v -> v.paket.ime } }
            .orEmpty()
    }
    val mreza = safeerMreza(LocalConfiguration.current.screenWidthDp)
    val vrsticeF = remember(zadetkiF, mreza.stolpci) { zadetkiF.chunked(mreza.stolpci) }
    val vrsticeI = remember(zadetkiI, mreza.stolpci) { zadetkiI.chunked(mreza.stolpci) }
    val iscem =
        stanjeF is FDroidViewModel.Stanje.Nalagam || stanjeI is FDroidViewModel.Stanje.Nalagam
    val zadetkiG = if (google) googleZadetki(q) else emptyList()
    val vrsticeS = remember(zadetkiS, mreza.stolpci) { zadetkiS.chunked(mreza.stolpci) }
    // Brez seje in brez odprtokodnih zadetkov: ena vrstica s prijavo (lastnik 4. 11. 2026, 04:43).
    val prijavaG = !google &&
        q.isNotBlank() &&
        !iscem &&
        zadetkiS.isEmpty() &&
        zadetkiF.isEmpty() &&
        zadetkiI.isEmpty()
    val vrsticeG = remember(zadetkiG, mreza.stolpci) { zadetkiG.chunked(mreza.stolpci) }

    // Prvi zadetek dobi fokus z DOL ali OK/Isci (TV 3. 11. 2026: DOL s polja je po prostorski blizini pristal na
    // drugi kartici). Vrstni red virov: Safeer, F-Droid, IzzyOnDroid, Google Play (odprti viri pred Googlom).
    val prvi = remember { FocusRequester() }
    val prviJe = when {
        q.isBlank() -> if (zgodovina.isNotEmpty()) "z" else ""
        zadetkiS.isNotEmpty() -> "s"
        zadetkiF.isNotEmpty() -> "f"
        zadetkiI.isNotEmpty() -> "i"
        zadetkiG.isNotEmpty() -> "g"
        google -> "gv"
        prijavaG -> "gp"
        else -> ""
    }
    fun prviModifier(skupina: String, indeks: Int): Modifier =
        if (skupina == prviJe && indeks == 0) Modifier.focusRequester(prvi) else Modifier
    val naPrvega: () -> Boolean = {
        tipkovnica?.hide()
        try {
            prvi.requestFocus()
            true
        } catch (_: Exception) {
            fokus.moveFocus(FocusDirection.Down)
        }
    }
    val naZadetke = {
        zgodovina = shrani(context, q)
        naPrvega()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1214))
            .safeDrawingPadding(),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = q,
                onValueChange = { q = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.safeer_search_hint)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { naZadetke() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = SafeerMeta,
                    cursorColor = SafeerMeta
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    // Polje ima svoj obris fokusa; okvir trgovine okrog njega ne rise (5. 11. 2026).
                    .lastenFokus()
                    .focusRequester(polje)
                    .onPreviewKeyEvent { e ->
                        val n = e.nativeKeyEvent
                        when {
                            n.action != KeyEvent.ACTION_DOWN -> false
                            n.keyCode == KeyEvent.KEYCODE_DPAD_DOWN -> naPrvega()
                            // OK na praznem polju odpre tipkovnico, z besedilom isce (fokus na prvi
                            // zadetek) - ne samo znova odpre tipkovnice (zunanji pregled 3. 11. 2026).
                            n.keyCode == KeyEvent.KEYCODE_DPAD_CENTER -> {
                                if (q.isBlank()) tipkovnica?.show() else naZadetke()
                                true
                            }
                            else -> false
                        }
                    }
            )
        }
        if (q.isBlank()) {
            if (zgodovina.isNotEmpty()) {
                item { Naslov(stringResource(R.string.safeer_search_history)) }
                itemsIndexed(zgodovina, key = { _, z -> "z_$z" }) { n, z ->
                    SafeerGumb(
                        z,
                        false,
                        prviModifier("z", n).fillMaxWidth().padding(horizontal = 16.dp)
                    ) { q = z }
                }
            }
        } else {
            if (zadetkiS.isNotEmpty()) {
                item { Naslov(stringResource(R.string.safeer_apps_title)) }
                // Safeer kot ikone v mrezi, enako kot drugi viri (lastnik 4. 11. 2026, 04:41).
                items(vrsticeS.size, key = { "s_$it" }) { i ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        vrsticeS[i].forEachIndexed { j, v ->
                            val e = ElementMreze(
                                kljuc = "s_" + v.paket.paket,
                                vir = "safeer",
                                ime = v.paket.ime,
                                ikona = null,
                                paket = v.paket.paket
                            ) {
                                zgodovina = shrani(context, q)
                                izbranaSafeer = v
                            }
                            KarticaElementa(e, mreza.sirina, prviModifier("s", i + j))
                        }
                    }
                }
            }
            if (zadetkiF.isNotEmpty()) {
                item { Naslov(FDroidVir.FDROID.ime) }
                items(vrsticeF.size, key = { "f_$it" }) { i ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        vrsticeF[i].forEachIndexed { j, a ->
                            Kartica(a, mreza.sirina, prviModifier("f", i + j)) {
                                zgodovina = shrani(context, q)
                                izbrana = a
                            }
                        }
                    }
                }
            }
            if (zadetkiI.isNotEmpty()) {
                item { Naslov(FDroidVir.IZZY.ime) }
                items(vrsticeI.size, key = { "i_$it" }) { i ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        vrsticeI[i].forEachIndexed { j, a ->
                            Kartica(a, mreza.sirina, prviModifier("i", i + j)) {
                                zgodovina = shrani(context, q)
                                izbrana = a
                            }
                        }
                    }
                }
            }
            if (zadetkiG.isNotEmpty()) {
                item { Naslov(stringResource(R.string.safeer_source_google)) }
                items(vrsticeG.size, key = { "g_$it" }) { i ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        vrsticeG[i].forEachIndexed { j, a ->
                            GoogleKartica(a, mreza.sirina, prviModifier("g", i + j)) {
                                zgodovina = shrani(context, q)
                                onNavigateTo(Destination.AppDetails(a.paket))
                            }
                        }
                    }
                }
            }
            if (google) {
                item {
                    SafeerGumb(
                        stringResource(R.string.safeer_search_google, q.trim()),
                        false,
                        prviModifier("gv", 0).fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        zgodovina = shrani(context, q)
                        onNavigateTo(Destination.Search(q.trim()))
                    }
                }
            }
            if (zadetkiF.isEmpty() &&
                zadetkiI.isEmpty() &&
                zadetkiS.isEmpty() &&
                zadetkiG.isEmpty()
            ) {
                item {
                    Naslov(
                        if (iscem) {
                            stringResource(R.string.safeer_search_loading)
                        } else {
                            stringResource(R.string.safeer_search_no_results, q.trim())
                        }
                    )
                }
                if (prijavaG) {
                    item {
                        SafeerGumb(
                            stringResource(R.string.safeer_google_login_search),
                            true,
                            prviModifier("gp", 0).fillMaxWidth().padding(horizontal = 16.dp)
                        ) {
                            zgodovina = shrani(context, q)
                            onNavigateTo(Destination.GoogleLogin())
                        }
                    }
                }
            }
        }
    }

    izbrana?.let { a ->
        FDroidPodrobnosti(a, if (a.vir == FDroidVir.IZZY.id) vmI else vmF) { izbrana = null }
    }
    izbranaSafeer?.let { v -> SafeerIzdajaOkno(v, vmS) { izbranaSafeer = null } }
}

@Composable
private fun Naslov(besedilo: String) {
    Text(
        besedilo,
        modifier = Modifier.padding(horizontal = 16.dp),
        color = Color(0xCCFFFFFF),
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold
    )
}
