/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.safeer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aurora.store.R
import com.aurora.store.compose.composable.SafeerGumb
import com.aurora.store.compose.composable.SafeerMeta
import com.aurora.store.compose.composable.SafeerMreza
import com.aurora.store.compose.composable.safeerMreza
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.data.safeer.FDroidVir
import com.aurora.store.data.safeer.KatalogDatoteka
import com.aurora.store.data.safeer.SafeerIzdaje
import com.aurora.store.data.safeer.SafeerPriljubljene
import com.aurora.store.data.safeer.SafeerZvrsti
import com.aurora.store.data.safeer.SafeerZvrsti.Skupina
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Sirina stranske vrstice (dp). */
private const val SIRINA_MENIJA = 230

/** Domov: najvec aplikacij v vrstici. */
private const val V_VRSTICI = 20

private const val DOMOV = "domov"
private const val POSODOBITVE = "posodobitve"
private const val MOJE = "moje"
private const val SKUPINA = "skupina:"
private const val VIR = "vir:"

private class Postavka(val kljuc: String, val znak: String, val oznaka: String)

@Composable
private fun imeSkupine(s: Skupina): String = stringResource(
    when (s) {
        Skupina.VIDEO -> R.string.safeer_grp_video
        Skupina.GLASBA -> R.string.safeer_grp_music
        Skupina.IGRE -> R.string.safeer_grp_games
        Skupina.NOVICE -> R.string.safeer_grp_news
        Skupina.KOMUNIKACIJA -> R.string.safeer_grp_communication
        Skupina.IZOBRAZEVANJE -> R.string.safeer_grp_education
        Skupina.SPORT -> R.string.safeer_grp_sport
        Skupina.INTERNET -> R.string.safeer_grp_internet
        Skupina.VARNOST -> R.string.safeer_grp_security
        Skupina.ORODJA -> R.string.safeer_grp_tools
    }
)

private fun znakSkupine(s: Skupina): String = when (s) {
    Skupina.VIDEO -> "🎬"
    Skupina.GLASBA -> "🎵"
    Skupina.IGRE -> "🎮"
    Skupina.NOVICE -> "📰"
    Skupina.KOMUNIKACIJA -> "💬"
    Skupina.IZOBRAZEVANJE -> "🎓"
    Skupina.SPORT -> "🏃"
    Skupina.INTERNET -> "🌐"
    Skupina.VARNOST -> "🔒"
    Skupina.ORODJA -> "🧰"
}

/**
 * Safeer Play Store na TV (lastnik 3. 11. 2026, 17:48 in 19:25): en vmesnik s prijavo ali brez - levo navpicen meni
 * (Domov, Posodobitve, Moje aplikacije, zvrsti, viri; Google Play samo s sejo), zgoraj lupa, desno vsebina z naslovom
 * in stevilom. Daljinec: GOR/DOL po meniju (fokus izbere postavko), DESNO v vsebino, LEVO in Nazaj iz vsebine na
 * izbrano postavko, Nazaj iz menija zapusti trgovino. Po vrnitvi v trgovino ima fokus izbrana postavka (TV 3. 11.:
 * prej brez fokusa).
 */
@Composable
fun SafeerTvTrgovina(
    google: Boolean,
    googlePosodobitev: Int,
    izberiVrsto: (Int) -> Unit,
    onNavigateTo: (Destination) -> Unit,
    onPrenosi: () -> Unit,
    onRacun: () -> Unit,
    vsebinaVira: @Composable () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val vmF: FDroidViewModel = viewModel(key = "vir_fdroid")
    val vmI: FDroidViewModel = viewModel(key = "vir_izzy")
    val vmS: SafeerViewModel = viewModel()
    val vmT: SafeerTvViewModel = viewModel()
    val stanjeF by vmF.stanje.collectAsStateWithLifecycle()
    val stanjeI by vmI.stanje.collectAsStateWithLifecycle()
    val stanjeS by vmS.stanje.collectAsStateWithLifecycle()
    val namescenih by SafeerIzdaje.namestitve.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        vmF.nalozi(context, vir = FDroidVir.FDROID)
        vmI.nalozi(context, vir = FDroidVir.IZZY)
        SafeerPriljubljene.nalozi(context)
    }
    LaunchedEffect(namescenih) { vmS.nalozi(context) }
    val katalogF = (stanjeF as? FDroidViewModel.Stanje.Pripravljen)?.katalog
    val katalogI = (stanjeI as? FDroidViewModel.Stanje.Pripravljen)?.katalog
    val odprte by produceState(emptyList<KatalogDatoteka.Povzetek>(), katalogF, katalogI) {
        value = withContext(Dispatchers.Default) {
            (katalogF?.aplikacije.orEmpty() + katalogI?.aplikacije.orEmpty()).distinctBy {
                it.paket
            }
        }
    }
    val poSkupinah by produceState(emptyMap<Skupina, List<KatalogDatoteka.Povzetek>>(), odprte) {
        value = withContext(Dispatchers.Default) {
            val m = LinkedHashMap<Skupina, MutableList<KatalogDatoteka.Povzetek>>()
            for (a in odprte) {
                for (s in SafeerZvrsti.skupine(a.zvrsti)) {
                    m.getOrPut(s) { mutableListOf() } +=
                        a
                }
            }
            m
        }
    }

    val postavke = buildList {
        add(Postavka(DOMOV, "🏠", stringResource(R.string.safeer_tv_home)))
        add(Postavka(POSODOBITVE, "🔄", stringResource(R.string.safeer_tv_updates)))
        add(Postavka(MOJE, "📱", stringResource(R.string.safeer_tv_my_apps)))
        for (s in Skupina.entries) add(Postavka(SKUPINA + s.name, znakSkupine(s), imeSkupine(s)))
        add(Postavka(VIR + 3, "🛡️", "Safeer"))
        add(Postavka(VIR + 4, "🤖", FDroidVir.FDROID.ime))
        add(Postavka(VIR + 5, "📦", FDroidVir.IZZY.ime))
        // Google Play je vir samo s prijavo z lastnim racunom (prijava je izbira v Racunu).
        if (google) {
            add(Postavka(VIR + 0, "▶️", stringResource(R.string.safeer_tv_google_apps)))
            add(Postavka(VIR + 1, "🕹️", stringResource(R.string.safeer_tv_google_games)))
        }
    }
    var izbira by rememberSaveable { mutableStateOf(DOMOV) }
    if (postavke.none { it.kljuc == izbira } && izbira != VIR + 2) izbira = DOMOV
    val izbranaFokus = remember { FocusRequester() }
    var vsebinaFokus by remember { mutableStateOf(false) }
    var kajFokus by remember { mutableStateOf(false) }
    var izbranaApl by remember { mutableStateOf<KatalogDatoteka.Povzetek?>(null) }

    fun izberi(k: String) {
        izbira = k
        if (k.startsWith(VIR)) izberiVrsto(k.removePrefix(VIR).toInt())
    }

    // Fokus na izbrano postavko ob odprtju in ob vsaki vrnitvi, ce ga nima nic.
    var vrnitev by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vrnitev++ }
    LaunchedEffect(vrnitev) {
        delay(200)
        if (!kajFokus) {
            try {
                izbranaFokus.requestFocus()
            } catch (_: Exception) {}
        }
    }
    BackHandler(enabled = vsebinaFokus) {
        try {
            izbranaFokus.requestFocus()
        } catch (_: Exception) {}
    }

    val sirinaVsebine = LocalConfiguration.current.screenWidthDp - SIRINA_MENIJA - 8
    val mreza = remember(sirinaVsebine) { safeerMreza(sirinaVsebine) }
    val odpri: (KatalogDatoteka.Povzetek) -> Unit = { izbranaApl = it }

    Column(
        Modifier
            .fillMaxSize()
            .onFocusChanged { kajFokus = it.hasFocus }
    ) {
        // Zgoraj: lupa, prenosi, racun.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SafeerGumb(
                "🔍  " + stringResource(R.string.safeer_search_hint),
                false,
                Modifier.weight(1f)
            ) { onNavigateTo(Destination.SafeerIskanje(google)) }
            SafeerGumb(stringResource(R.string.title_download_manager), false, onClick = onPrenosi)
            SafeerGumb(stringResource(R.string.title_more), false, onClick = onRacun)
        }
        Row(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .width(SIRINA_MENIJA.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 6.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (p in postavke) {
                    val izbrana = p.kljuc == izbira || (izbira == VIR + 2 && p.kljuc == POSODOBITVE)
                    PostavkaMenija(
                        p,
                        izbrana,
                        if (izbrana) Modifier.focusRequester(izbranaFokus) else Modifier
                    ) { izberi(p.kljuc) }
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .onFocusChanged { vsebinaFokus = it.hasFocus }
            ) {
                when {
                    izbira == DOMOV -> Domov(odprte, mreza, izbranaFokus, odpri)
                    izbira == POSODOBITVE -> Posodobitve(
                        vmT,
                        vmS,
                        stanjeS,
                        google,
                        googlePosodobitev,
                        izbranaFokus,
                        odpri = odpri,
                        googlePosodobitve = { izberi(VIR + 2) }
                    )
                    izbira == MOJE -> Moje(vmT, mreza, izbranaFokus) {
                        onNavigateTo(Destination.AppDetails(it))
                    }
                    izbira.startsWith(SKUPINA) -> {
                        val s = Skupina.valueOf(izbira.removePrefix(SKUPINA))
                        Seznam(
                            znakSkupine(s) + "  " + imeSkupine(s),
                            poSkupinah[s].orEmpty(),
                            odprte.isEmpty(),
                            mreza,
                            izbranaFokus,
                            odpri
                        )
                    }
                    else -> vsebinaVira()
                }
            }
        }
    }

    izbranaApl?.let { a ->
        FDroidPodrobnosti(a, if (a.vir == FDroidVir.IZZY.id) vmI else vmF) { izbranaApl = null }
    }
}

/** Postavka menija: izbrana ima polnilo in robni pas levo, fokus obroc 3 dp (vidno z dveh metrov). */
@Composable
private fun PostavkaMenija(p: Postavka, izbrana: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interakcija = remember { MutableInteractionSource() }
    val fokus by interakcija.collectIsFocusedAsState()
    // Fokus izbere postavko z zamikom (hitro listanje ne nalaga vsake vsebine).
    LaunchedEffect(fokus) {
        if (fokus && !izbrana) {
            delay(250)
            onClick()
        }
    }
    val oblika = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(oblika)
            .background(
                when {
                    fokus -> SafeerMeta.copy(alpha = 0.24f)
                    izbrana -> SafeerMeta.copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
            )
            .border(
                if (fokus) 3.dp else 0.dp,
                if (fokus) SafeerMeta else Color.Transparent,
                oblika
            )
            .clickable(interactionSource = interakcija, indication = null, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(40.dp)
                .background(if (izbrana) SafeerMeta else Color.Transparent)
        )
        Text(p.znak, fontSize = 18.sp, modifier = Modifier.padding(start = 10.dp, end = 10.dp))
        Text(
            p.oznaka,
            color = if (fokus || izbrana) Color.White else Color(0xCCFFFFFF),
            fontSize = 16.sp,
            fontWeight = if (izbrana || fokus) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 10.dp)
        )
    }
}

@Composable
private fun Naslov(besedilo: String, podnaslov: String? = null) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text(besedilo, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        podnaslov?.let { Text(it, color = Color(0xB3FFFFFF), fontSize = 15.sp) }
    }
}

/** Vrstica kartic; prva kartica LEVO na meni. */
@Composable
private fun VrsticaKartic(
    seznam: List<KatalogDatoteka.Povzetek>,
    mreza: SafeerMreza,
    levo: FocusRequester,
    odpri: (KatalogDatoteka.Povzetek) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(seznam, key = { _, a -> a.vir + a.paket }) { i, a ->
            Kartica(
                a,
                mreza.sirina,
                if (i == 0) Modifier.focusProperties { left = levo } else Modifier
            ) { odpri(a) }
        }
    }
}

/**
 * Domov: priljubljene uporabnika, nedavno posodobljene in nove v odprtih virih. Kazali F-Droid in IzzyOnDroid nimata
 * stevila prenosov (izmerjeno v index-v2 3. 11. 2026), zato razvrstitev po datumu in tako tudi pise.
 */
@Composable
private fun Domov(
    odprte: List<KatalogDatoteka.Povzetek>,
    mreza: SafeerMreza,
    levo: FocusRequester,
    odpri: (KatalogDatoteka.Povzetek) -> Unit
) {
    val priljubljene by SafeerPriljubljene.seznam.collectAsStateWithLifecycle()
    val moje = remember(odprte, priljubljene) {
        odprte.filter { SafeerZvrsti.kljuc(it.vir, it.paket) in priljubljene }
    }
    val nedavno = remember(odprte) {
        SafeerZvrsti.najnovejse(odprte, V_VRSTICI, { it.posodobljeno }, { it.paket })
    }
    val nove = remember(odprte) {
        SafeerZvrsti.najnovejse(odprte, V_VRSTICI, { it.dodano }, { it.paket })
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Naslov("🏠  " + stringResource(R.string.safeer_tv_home)) }
        item { Naslov(stringResource(R.string.safeer_home_favourites)) }
        if (moje.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.safeer_home_favourites_empty),
                    color = Color(0xB3FFFFFF),
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            item { VrsticaKartic(moje, mreza, levo, odpri) }
        }
        if (odprte.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.safeer_fdroid_loading),
                    color = Color(0xB3FFFFFF),
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            item {
                Naslov(
                    stringResource(R.string.safeer_home_recent),
                    stringResource(R.string.safeer_home_note)
                )
            }
            item { VrsticaKartic(nedavno, mreza, levo, odpri) }
            item { Naslov(stringResource(R.string.safeer_home_new)) }
            item { VrsticaKartic(nove, mreza, levo, odpri) }
        }
    }
}

/** Zvrst: naslov s stevilom in mreza; prvi stolpec LEVO na meni. */
@Composable
private fun Seznam(
    naslov: String,
    seznam: List<KatalogDatoteka.Povzetek>,
    nalagam: Boolean,
    mreza: SafeerMreza,
    levo: FocusRequester,
    odpri: (KatalogDatoteka.Povzetek) -> Unit
) {
    val vrstice = remember(seznam, mreza.stolpci) { seznam.chunked(mreza.stolpci) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Naslov(
                naslov,
                if (nalagam) {
                    stringResource(R.string.safeer_fdroid_loading)
                } else {
                    stringResource(R.string.safeer_tv_count, seznam.size)
                }
            )
        }
        items(vrstice.size, key = { "v$it" }) { i ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                vrstice[i].forEachIndexed { j, a ->
                    Kartica(
                        a,
                        mreza.sirina,
                        if (j == 0) Modifier.focusProperties { left = levo } else Modifier
                    ) { odpri(a) }
                }
            }
        }
    }
}

/** En seznam posodobitev: Safeer, F-Droid, IzzyOnDroid (isti podpis) in vrstica za Google Play s sejo. */
@Composable
private fun Posodobitve(
    vmT: SafeerTvViewModel,
    vmS: SafeerViewModel,
    stanjeS: SafeerViewModel.Stanje,
    google: Boolean,
    googlePosodobitev: Int,
    levo: FocusRequester,
    odpri: (KatalogDatoteka.Povzetek) -> Unit,
    googlePosodobitve: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val seznam by vmT.posodobitve.collectAsStateWithLifecycle()
    val sporocila by SafeerIzdaje.sporocila.collectAsStateWithLifecycle()
    val namescenih by SafeerIzdaje.namestitve.collectAsStateWithLifecycle()
    LaunchedEffect(stanjeS, namescenih) {
        vmT.naloziPosodobitve(
            context,
            (stanjeS as? SafeerViewModel.Stanje.Seznam)?.vrstice.orEmpty()
        )
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val s = seznam
        item {
            Naslov(
                "🔄  " + stringResource(R.string.safeer_tv_updates),
                when {
                    s == null -> stringResource(R.string.safeer_updates_checking)
                    s.isEmpty() && !(google && googlePosodobitev > 0) ->
                        stringResource(R.string.safeer_updates_none)
                    else -> stringResource(R.string.safeer_tv_count, s.size + googlePosodobitev)
                }
            )
        }
        if (google && googlePosodobitev > 0) {
            item {
                Row(Modifier.padding(horizontal = 16.dp)) {
                    SafeerKartica(
                        modifier = Modifier.focusProperties { left = levo },
                        naslov = stringResource(R.string.safeer_source_google),
                        opis = stringResource(R.string.safeer_updates_google, googlePosodobitev),
                        desno = stringResource(R.string.safeer_update),
                        onClick = googlePosodobitve
                    )
                }
            }
        }
        items(s.orEmpty(), key = { it.vir + it.paket }) { p ->
            Row(Modifier.padding(horizontal = 16.dp)) {
                SafeerKartica(
                    modifier = Modifier.focusProperties { left = levo },
                    naslov = p.ime,
                    opis = stringResource(R.string.safeer_updates_row, p.vir, p.namesceno, p.novo),
                    stanje = sporocila[p.paket],
                    desno = stringResource(R.string.safeer_update)
                ) {
                    p.safeer?.let { vmS.namesti(context, it) }
                    p.odprt?.let {
                        odpri(
                            KatalogDatoteka.Povzetek(
                                it.paket,
                                it.ime,
                                it.zvrsti,
                                it.ikona,
                                it.posodobljeno,
                                it.dodano,
                                it.vir
                            )
                        )
                    }
                }
            }
        }
    }
}

/** Moje aplikacije: namescene uporabnikove aplikacije; OK odpre podrobnosti. */
@Composable
private fun Moje(
    vmT: SafeerTvViewModel,
    mreza: SafeerMreza,
    levo: FocusRequester,
    odpri: (String) -> Unit
) {
    val context = LocalContext.current.applicationContext
    val seznam by vmT.moje.collectAsStateWithLifecycle()
    val namescenih by SafeerIzdaje.namestitve.collectAsStateWithLifecycle()
    var vrnitev by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vrnitev++ }
    LaunchedEffect(namescenih, vrnitev) { vmT.naloziMoje(context) }
    val vrstice = remember(seznam, mreza.stolpci) { seznam.orEmpty().chunked(mreza.stolpci) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Naslov(
                "📱  " + stringResource(R.string.safeer_tv_my_apps),
                seznam?.let { stringResource(R.string.safeer_tv_count, it.size) }
            )
        }
        items(vrstice.size, key = { "m$it" }) { i ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                vrstice[i].forEachIndexed { j, a ->
                    KarticaNaprave(
                        a,
                        mreza.sirina,
                        if (j == 0) Modifier.focusProperties { left = levo } else Modifier
                    ) { odpri(a.paket) }
                }
            }
        }
    }
}

@Composable
private fun KarticaNaprave(
    a: SafeerTvViewModel.Moja,
    sirina: Dp,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val ikona by produceState<ImageBitmap?>(null, a.paket) {
        value = withContext(Dispatchers.IO) {
            try {
                context.packageManager.getApplicationIcon(
                    a.paket
                ).toBitmap(128, 128).asImageBitmap()
            } catch (_: Exception) {
                null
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
            .border(if (fokus) 3.dp else 1.dp, if (fokus) SafeerMeta else Color(0x22FFFFFF), oblika)
            .clickable(interactionSource = interakcija, indication = null, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            ikona?.let {
                Image(
                    it,
                    contentDescription = a.ime,
                    modifier = Modifier.size(
                        sirina - 32.dp
                    )
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            a.ime,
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
    }
}
