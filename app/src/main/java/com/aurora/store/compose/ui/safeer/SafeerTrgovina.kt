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
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.store.HomeStash
import com.aurora.store.R
import com.aurora.store.compose.composable.SafeerGumb
import com.aurora.store.compose.composable.SafeerMeta
import com.aurora.store.compose.composable.SafeerMreza
import com.aurora.store.compose.composable.opisElementa
import com.aurora.store.compose.composable.robKartice
import com.aurora.store.compose.composable.safeerMreza
import com.aurora.store.compose.composable.videnFokus
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.ui.apps.category
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.room.update.Update
import com.aurora.store.data.safeer.FDroidVir
import com.aurora.store.data.safeer.KatalogDatoteka
import com.aurora.store.data.safeer.OdprtiViriPravila
import com.aurora.store.data.safeer.SafeerDom
import com.aurora.store.data.safeer.SafeerDom.Okno
import com.aurora.store.data.safeer.SafeerIzdaje
import com.aurora.store.data.safeer.SafeerPriljubljene
import com.aurora.store.data.safeer.SafeerViriNamestitev
import com.aurora.store.data.safeer.SafeerZvrsti
import com.aurora.store.data.safeer.SafeerZvrsti.Skupina
import com.aurora.store.util.PackageUtil
import com.aurora.store.viewmodel.homestream.StreamViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Sirina stranske vrstice (dp). */
private const val SIRINA_MENIJA = 230

private const val DOMOV = "domov"
private const val POSODOBITVE = "posodobitve"
private const val MOJE = "moje"
private const val SKUPINA = "skupina:"
private const val VIR = "vir:"
private const val GOOGLE = "google:"
private const val GOOGLE_PRIJAVA = "google-prijava"

/** Pod to sirino (dp) je meni v predalu (telefon), sicer ob strani (tablica, TV). */
private const val SIRINA_PREDAL = 600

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
 * Safeer Play Store - en vmesnik za TV, tablico in telefon (lastnik 3. 11. 2026, 17:48, 19:25 in 20:30): meni
 * (Domov, Posodobitve, Moje aplikacije, zvrsti, viri; Google Play samo s prijavo), zgoraj lupa, desno vsebina z
 * naslovom in stevilom. TV in tablica imata meni ob strani, telefon v predalu (gumb ☰). Daljinec: GOR/DOL po meniju
 * (fokus izbere postavko), DESNO v vsebino, LEVO in Nazaj iz vsebine na izbrano postavko, Nazaj iz menija zapusti
 * trgovino; po vrnitvi v trgovino ima fokus izbrana postavka (TV 3. 11.: prej brez fokusa). Dotik: klik izbere.
 */
@Composable
fun SafeerTrgovina(
    google: Boolean,
    googlePosodobitve: List<Update>,
    googlePrenosi: Set<String>,
    posodobiGoogle: (Update) -> Unit,
    streamViewModel: StreamViewModel,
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
    val vmG: SafeerGoogleViewModel = hiltViewModel()
    val stanjeF by vmF.stanje.collectAsStateWithLifecycle()
    val stanjeI by vmI.stanje.collectAsStateWithLifecycle()
    val stanjeS by vmS.stanje.collectAsStateWithLifecycle()
    val namescenih by SafeerIzdaje.namestitve.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        vmF.nalozi(context, vir = FDroidVir.FDROID)
        vmI.nalozi(context, vir = FDroidVir.IZZY)
        SafeerPriljubljene.nalozi(context)
    }
    // Po vrnitvi (npr. iz sistemske odstranitve) znova: okno Safeer in Moje pokazeta pravo namescenost.
    var vrnitevS by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vrnitevS++ }
    LaunchedEffect(namescenih, vrnitevS) { vmS.nalozi(context) }
    val katalogF = (stanjeF as? FDroidViewModel.Stanje.Pripravljen)?.katalog
    val katalogI = (stanjeI as? FDroidViewModel.Stanje.Pripravljen)?.katalog
    val zdruzene by produceState(Zdruzene(), katalogF, katalogI, namescenih) {
        value = withContext(Dispatchers.IO) { zdruzi(context, katalogF, katalogI) }
    }
    val odprte = zdruzene.aplikacije
    val poSkupinah by produceState(emptyMap<Skupina, List<KatalogDatoteka.Povzetek>>(), odprte) {
        value = withContext(Dispatchers.Default) {
            val m = LinkedHashMap<Skupina, MutableList<KatalogDatoteka.Povzetek>>()
            for (a in odprte) {
                for (s in SafeerZvrsti.skupine(a.zvrsti)) {
                    m.getOrPut(s) { mutableListOf() } += a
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
            add(Postavka(GOOGLE + 0, "▶️", stringResource(R.string.safeer_tv_google_apps)))
            add(Postavka(GOOGLE + 1, "🕹️", stringResource(R.string.safeer_tv_google_games)))
        } else {
            // Brez prijave: postavka z razlago in gumbom za prijavo (lastnik 4. 11. 2026, 04:43).
            add(Postavka(GOOGLE_PRIJAVA, "▶️", stringResource(R.string.safeer_source_google)))
        }
    }
    var izbira by rememberSaveable { mutableStateOf(DOMOV) }
    if (postavke.none { it.kljuc == izbira }) izbira = DOMOV
    val izbranaFokus = remember { FocusRequester() }
    var vsebinaFokus by remember { mutableStateOf(false) }
    val domFilter = remember { FocusRequester() }
    var kajFokus by remember { mutableStateOf(false) }
    var izbranaApl by remember { mutableStateOf<KatalogDatoteka.Povzetek?>(null) }
    var izbranaIzPosodobitev by remember { mutableStateOf(false) }
    var izbranaSafeer by remember { mutableStateOf<String?>(null) }
    val priljubljeneVse by SafeerPriljubljene.seznam.collectAsStateWithLifecycle()
    val ozek = LocalConfiguration.current.screenWidthDp < SIRINA_PREDAL
    val predal = rememberDrawerState(DrawerValue.Closed)
    val zadaj = rememberCoroutineScope()

    fun izberi(k: String) {
        izbira = k
        if (k.startsWith(VIR)) izberiVrsto(k.removePrefix(VIR).toInt())
        if (ozek) zadaj.launch { predal.close() }
    }

    // Fokus na izbrano postavko ob odprtju in ob vsaki vrnitvi, ce ga nima nic (meni ob strani).
    var vrnitev by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vrnitev++ }
    LaunchedEffect(vrnitev) {
        delay(200)
        if (!kajFokus && !ozek) {
            try {
                izbranaFokus.requestFocus()
            } catch (_: Exception) {}
        }
    }
    BackHandler(enabled = vsebinaFokus && !ozek) {
        try {
            izbranaFokus.requestFocus()
        } catch (_: Exception) {}
    }
    BackHandler(enabled = ozek && predal.isOpen) { zadaj.launch { predal.close() } }

    val sirinaVsebine =
        LocalConfiguration.current.screenWidthDp - if (ozek) 0 else SIRINA_MENIJA + 8
    val mreza = remember(sirinaVsebine) { safeerMreza(sirinaVsebine) }
    val odpri: (KatalogDatoteka.Povzetek) -> Unit = {
        izbranaIzPosodobitev = false
        izbranaApl = it
    }
    val odpriGoogle: (String) -> Unit = { onNavigateTo(Destination.AppDetails(it)) }
    // Moje aplikacije: okno po viru namestitve (TV 4. 11. 2026: MovieFlix iz F-Droida je odprl Googlove podrobnosti).
    val odpriNamesceno: (String) -> Unit = { paket ->
        val jeSafeer = (stanjeS as? SafeerViewModel.Stanje.Seznam)?.vrstice.orEmpty()
            .any { it.paket.paket == paket }
        zadaj.launch {
            val (izbira, povzetek) = withContext(Dispatchers.IO) {
                oknoNamescene(context, paket, jeSafeer, google)
            }
            when (izbira.okno) {
                Okno.SAFEER -> izbranaSafeer = paket
                Okno.ODPRT -> povzetek?.let { odpri(it) } ?: odpriGoogle(paket)
                Okno.GOOGLE, Okno.NAPRAVA -> odpriGoogle(paket)
            }
        }
    }

    val meni: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .width(SIRINA_MENIJA.dp)
                .fillMaxHeight()
                // Vsak vstop fokusa v meni (LEVO iz mreze, DOL iz glave ...) gre na izbrano postavko, ne na
                // geometrijsko najblizjo (TV 5. 11. 2026: izbrana »Google Play: igre«, fokus je pristal na
                // »Komunikacija« in jo izbral). Fokus izbere postavko z zamikom (PostavkaMenija) - tako je zelel
                // lastnik 3. 11. 2026; popravljen je samo vstop.
                .focusProperties {
                    // DOL na dnu menija ostane v meniju (TV 5. 11. 2026: skocil je v mrezo desno gor).
                    onExit = {
                        if (requestedFocusDirection == FocusDirection.Down) cancelFocusChange()
                    }
                    onEnter = {
                        // Samo pri premiku z daljincem; requestFocus (smer Enter) ne preusmerja - brez zanke.
                        if (requestedFocusDirection != FocusDirection.Enter) {
                            try {
                                izbranaFokus.requestFocus()
                            } catch (_: Exception) {}
                        }
                    }
                }
                .focusGroup()
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (p in postavke) {
                val izbrana = p.kljuc == izbira
                // DESNO iz menija na Dom gre na izbrani filter (TV 4. 11. 2026: prej vedno Priljubljene).
                val m = if (izbrana) Modifier.focusRequester(izbranaFokus) else Modifier
                PostavkaMenija(
                    p,
                    izbrana,
                    !ozek,
                    m.focusProperties { if (izbira == DOMOV) right = domFilter }
                ) { izberi(p.kljuc) }
            }
        }
    }
    val vsebina: @Composable () -> Unit = {
        Box(
            Modifier
                .fillMaxSize()
                .onFocusChanged { vsebinaFokus = it.hasFocus }
        ) {
            when {
                izbira == DOMOV -> Dom(
                    domFilter,
                    odprte,
                    zdruzene.namescenIz,
                    (stanjeS as? SafeerViewModel.Stanje.Seznam)?.vrstice.orEmpty(),
                    google,
                    vmG,
                    streamViewModel,
                    mreza,
                    izbranaFokus,
                    odpri,
                    odpriGoogle
                ) { izbranaSafeer = it }
                izbira == VIR + 3 -> SafeerScreen(vmS, mreza, izbranaFokus)
                izbira == GOOGLE_PRIJAVA -> GooglePrijava(izbranaFokus) {
                    onNavigateTo(Destination.GoogleLogin())
                }
                izbira == POSODOBITVE -> Posodobitve(
                    vmT, vmS, stanjeS, google, googlePosodobitve, googlePrenosi, izbranaFokus,
                    odpri = {
                        izbranaIzPosodobitev = true
                        izbranaApl = it
                    },
                    prijava = { onNavigateTo(Destination.GoogleLogin()) },
                    posodobiGoogle = posodobiGoogle
                )
                izbira == MOJE -> Moje(
                    vmT,
                    mreza,
                    izbranaFokus,
                    google,
                    { onNavigateTo(Destination.GoogleLogin()) },
                    odpriNamesceno
                )
                izbira.startsWith(SKUPINA) -> {
                    val sk = Skupina.valueOf(izbira.removePrefix(SKUPINA))
                    val elementi = remember(poSkupinah, sk, priljubljeneVse, zdruzene) {
                        poSkupinah[sk].orEmpty().map {
                            elementOdprt(it, priljubljeneVse, zdruzene.namescenIz[it.paket], odpri)
                        }
                    }
                    MrezaElementov(elementi, mreza, izbranaFokus) {
                        item {
                            Naslov(
                                znakSkupine(sk) + "  " + imeSkupine(sk),
                                if (odprte.isEmpty()) {
                                    stringResource(R.string.safeer_fdroid_loading)
                                } else {
                                    stringResource(R.string.safeer_tv_count, elementi.size)
                                }
                            )
                        }
                    }
                }
                izbira.startsWith(GOOGLE) -> GoogleVsebina(
                    izbira.removePrefix(GOOGLE).toInt(),
                    postavke.first { it.kljuc == izbira }.let { it.znak + "  " + it.oznaka },
                    streamViewModel,
                    mreza,
                    izbranaFokus,
                    odpriGoogle
                )
                else -> vsebinaVira()
            }
        }
    }
    val zgoraj: @Composable () -> Unit = {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (ozek) SafeerGumb("☰", false) { zadaj.launch { predal.open() } }
            SafeerGumb(
                "🔍  " + stringResource(R.string.safeer_search_hint),
                false,
                Modifier.weight(1f)
            ) { onNavigateTo(Destination.SafeerIskanje(google)) }
            SafeerGumb(
                if (ozek) "⬇" else stringResource(R.string.title_download_manager),
                false,
                onClick = onPrenosi
            )
            SafeerGumb(
                if (ozek) "⚙" else stringResource(R.string.title_more),
                false,
                onClick = onRacun
            )
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            // Telefon 3. 11. 2026: zgornja vrstica je segla pod sistemsko vrstico.
            .safeDrawingPadding()
            .onFocusChanged { kajFokus = it.hasFocus }
    ) {
        if (ozek) {
            // Telefon: meni v predalu, isti meni in vsebina kot na TV in tablici.
            ModalNavigationDrawer(
                drawerState = predal,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = Color(0xFF141C1E)) { meni() }
                }
            ) {
                Column(Modifier.fillMaxSize().background(Color(0xEA0D1214))) {
                    zgoraj()
                    vsebina()
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                zgoraj()
                Row(Modifier.fillMaxSize()) {
                    meni()
                    Box(Modifier.weight(1f).fillMaxHeight()) { vsebina() }
                }
            }
        }
    }

    izbranaApl?.let { a ->
        FDroidPodrobnosti(
            a,
            if (a.vir == FDroidVir.IZZY.id) vmI else vmF,
            drugi = zdruzene.viri[a.paket].orEmpty().filter { it.vir != a.vir },
            zamenjaj = { izbranaApl = it },
            izPosodobitev = izbranaIzPosodobitev
        ) { izbranaApl = null }
    }
    (stanjeS as? SafeerViewModel.Stanje.Seznam)?.vrstice?.firstOrNull {
        it.paket.paket ==
            izbranaSafeer
    }
        ?.let { v -> SafeerIzdajaOkno(v, vmS) { izbranaSafeer = null } }
}

/**
 * Okno namescene aplikacije (SafeerDom.oknoNamescene) in povzetek za okno odprtega vira; z ozadja (disk, PackageManager).
 * Kandidati so viri, katerih kazalo na disku paket ima - tudi ce katalog v pomnilniku se ni nalozen.
 */
private fun oknoNamescene(
    context: android.content.Context,
    paket: String,
    jeSafeer: Boolean,
    google: Boolean
): Pair<SafeerDom.IzbiraOkna, KatalogDatoteka.Povzetek?> {
    if (jeSafeer) return SafeerDom.IzbiraOkna(Okno.SAFEER) to null
    val podrobnosti = FDroidVir.VIRI.mapNotNull { r ->
        try {
            FDroidVir.podrobnosti(context, r, paket)?.let { r.id to it }
        } catch (_: Exception) {
            null
        }
    }.toMap()
    val podpisi = FDroidVir.podpisnikiNamescene(context, paket)
    val izbira = SafeerDom.oknoNamescene(
        false,
        podrobnosti.keys.toList(),
        SafeerViriNamestitev.vir(context, paket),
        google
    ) { v ->
        val izKazala = podrobnosti[v]?.podpisniki
        izKazala != null && OdprtiViriPravila.podpisPosodobitve(podpisi, izKazala)
    }
    val a = izbira.vir?.let { podrobnosti[it] } ?: return izbira to null
    return izbira to KatalogDatoteka.Povzetek(
        a.paket,
        a.ime,
        a.zvrsti,
        a.ikona,
        a.posodobljeno,
        a.dodano,
        izbira.vir
    )
}

/** Odprti viri brez dvojnikov; [viri] = vsi viri paketa, ki je v obeh kazalih; [namescenIz] = vir namestitve. */
private class Zdruzene(
    val aplikacije: List<KatalogDatoteka.Povzetek> = emptyList(),
    val viri: Map<String, List<KatalogDatoteka.Povzetek>> = emptyMap(),
    val namescenIz: Map<String, String> = emptyMap()
)

/**
 * Isti paket v F-Droid in IzzyOnDroid je v mrezi ena kartica (lastnik 4. 11. 2026): iz vira, iz katerega je
 * namescen (zapis te trgovine ali podpis), sicer F-Droid. Drug vir se izbere v oknu aplikacije (N6).
 */
private fun zdruzi(
    context: android.content.Context,
    katalogF: FDroidVir.Katalog?,
    katalogI: FDroidVir.Katalog?
): Zdruzene {
    val vse = katalogF?.aplikacije.orEmpty() + katalogI?.aplikacije.orEmpty()
    val viri = HashMap<String, List<KatalogDatoteka.Povzetek>>()
    val namescen = HashMap<String, String>()
    val aplikacije = vse.groupBy { it.paket }.values.map { skupina ->
        if (skupina.size == 1) return@map skupina[0]
        val paket = skupina[0].paket
        viri[paket] = skupina
        val kandidati = skupina.map { it.vir }
        val podpisi = FDroidVir.podpisnikiNamescene(context, paket)
        val iz = SafeerDom.namescenIz(
            kandidati,
            podpisi.isNotEmpty(),
            SafeerViriNamestitev.vir(context, paket)
        ) { v ->
            FDroidVir.podrobnosti(context, FDroidVir.repo(v), paket)
                ?.let { OdprtiViriPravila.podpisPosodobitve(podpisi, it.podpisniki) } == true
        }
        if (iz != null) namescen[paket] = iz
        val vir = SafeerDom.virKartice(kandidati, iz)
        skupina.firstOrNull { it.vir == vir } ?: skupina[0]
    }.sortedByDescending { it.posodobljeno }
    return Zdruzene(aplikacije, viri, namescen)
}

/**
 * Postavka menija: izbrana ima polnilo in robni pas levo; okvir fokusa narise SafeerFokusOkvir (en okvir, TV 4. 11.
 * 2026).
 */
@Composable
private fun PostavkaMenija(
    p: Postavka,
    izbrana: Boolean,
    fokusIzbere: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val interakcija = remember { MutableInteractionSource() }
    val fokus by interakcija.collectIsFocusedAsState()
    // Fokus izbere postavko z zamikom (hitro listanje ne nalaga vsake vsebine).
    LaunchedEffect(fokus) {
        if (fokus && !izbrana && fokusIzbere) {
            delay(250)
            onClick()
        }
    }
    // Videz samo, ce ima okno fokus (ne za odprtim oknom); izbira z zamikom ostane na pravem fokusu.
    val viden = fokus && LocalWindowInfo.current.isWindowFocused
    val oblika = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(oblika)
            .background(
                when {
                    viden -> SafeerMeta.copy(alpha = 0.24f)
                    izbrana -> SafeerMeta.copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
            )
            .clickable(interactionSource = interakcija, indication = null, onClick = onClick)
            // Opis na vozliscu clickable (s fokusom), TV 5. 11. 2026.
            .opisElementa(p.oznaka, izbrana),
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
            color = if (viden || izbrana) Color.White else Color(0xCCFFFFFF),
            fontSize = 16.sp,
            fontWeight = if (izbrana || viden) FontWeight.Bold else FontWeight.Normal,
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

/** Moje aplikacije: namescene uporabnikove aplikacije; OK odpre podrobnosti. */
@Composable
private fun Moje(
    vmT: SafeerTvViewModel,
    mreza: SafeerMreza,
    levo: FocusRequester,
    google: Boolean,
    prijava: () -> Unit,
    odpri: (String) -> Unit
) {
    val izGoogla by vmT.izGooglePlay.collectAsStateWithLifecycle()
    val context = LocalContext.current.applicationContext
    val seznam by vmT.moje.collectAsStateWithLifecycle()
    val namescenih by SafeerIzdaje.namestitve.collectAsStateWithLifecycle()
    var vrnitev by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vrnitev++ }
    LaunchedEffect(namescenih, vrnitev) { vmT.naloziMoje(context) }
    val vrstice = remember(seznam, mreza.stolpci) { seznam.orEmpty().chunked(mreza.stolpci) }
    val kljuci = remember(vrstice) { vrstice.map { v -> v.map { it.paket } } }
    val fokusMreze = remember { FokusMreze() }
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
        if (!google && izGoogla > 0) item { PrijavaGoogle(izGoogla, levo, prijava) }
        items(vrstice.size, key = { "m$it" }) { i ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                vrstice[i].forEachIndexed { j, a ->
                    key(a.paket) {
                        KarticaNaprave(
                            a,
                            mreza.sirina,
                            fokusMreze.celica(kljuci, i, j, levo)
                        ) { odpri(a.paket) }
                    }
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
    val fokus = videnFokus(interakcija)
    val oblika = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .width(sirina)
            .clip(oblika)
            .background(if (fokus) Color(0x332DD4BF) else Color(0x28FFFFFF))
            .border(robKartice(fokus), oblika)
            .clickable(interactionSource = interakcija, indication = null, onClick = onClick)
            // Opis na vozliscu clickable (s fokusom), TV 5. 11. 2026.
            .opisElementa(a.ime)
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

private fun elementOdprt(
    p: KatalogDatoteka.Povzetek,
    priljubljene: Set<String>,
    namescenIz: String?,
    odpri: (KatalogDatoteka.Povzetek) -> Unit
) = ElementMreze(
    kljuc = SafeerZvrsti.kljuc(p.vir, p.paket),
    vir = p.vir,
    ime = p.ime,
    ikona = FDroidVir.ikonaUrl(p.vir, p.ikona),
    paket = p.paket,
    posodobljeno = p.posodobljeno,
    dodano = p.dodano,
    priljubljen = SafeerZvrsti.priljubljenaOdprta(priljubljene, p.paket),
    oznaka = namescenIz?.let { FDroidVir.repo(it).ime }
) { odpri(p) }

private fun elementGoogle(g: GoogleZadetek, priljubljen: Boolean, odpri: (String) -> Unit) =
    ElementMreze(
        kljuc = SafeerZvrsti.kljuc(SafeerDom.VIR_GOOGLE, g.paket),
        vir = SafeerDom.VIR_GOOGLE,
        ime = g.ime,
        ikona = g.ikona,
        paket = g.paket,
        posodobljeno = g.posodobljeno,
        priljubljen = priljubljen
    ) { odpri(g.paket) }

/** Aplikacije z Googlove domace strani (vse skupine v eno navpicno mrezo, vsaka enkrat). */
@Composable
private fun googleAplikacije(
    vm: StreamViewModel,
    vrsta: Int,
    nalozi: Boolean
): Pair<List<GoogleZadetek>, Boolean> {
    val kategorija = category(vrsta)
    val stanje by vm.liveData.observeAsState()
    LaunchedEffect(kategorija, nalozi) {
        if (nalozi) vm.getStreamBundle(kategorija, StreamContract.Type.HOME)
    }

    @Suppress("UNCHECKED_CAST")
    val svezenj = ((stanje as? ViewState.Success<*>)?.data as? HomeStash)?.get(kategorija)
    val aplikacije = remember(svezenj) {
        svezenj?.streamClusters?.values?.flatMap { it.clusterAppList }.orEmpty()
            .distinctBy { it.packageName }
            .map {
                GoogleZadetek(
                    it.packageName,
                    it.displayName,
                    it.iconArtwork.url,
                    SafeerDom.datumGoogle(it.updatedOn)
                )
            }
    }
    return aplikacije to (svezenj?.hasNext() == true)
}

@Composable
private fun imeFiltra(f: SafeerDom.Filter): String = when (f) {
    SafeerDom.Filter.PRILJUBLJENE -> stringResource(R.string.safeer_filter_favourites)
    SafeerDom.Filter.NEDAVNO -> stringResource(R.string.safeer_filter_recent)
    SafeerDom.Filter.NOVE -> stringResource(R.string.safeer_filter_new)
    SafeerDom.Filter.SAFEER -> "Safeer"
    SafeerDom.Filter.FDROID -> FDroidVir.FDROID.ime
    SafeerDom.Filter.IZZY -> FDroidVir.IZZY.ime
    SafeerDom.Filter.GOOGLE -> stringResource(R.string.safeer_source_google)
}

/**
 * Dom (lastnik 4. 11. 2026, 04:41): ena vrstica filtrov (Priljubljene, Nedavno posodobljene, Nove, viri; Google Play
 * samo s prijavo) in pod njo ena navpicna mreza. Kazali F-Droid in IzzyOnDroid nimata stevila prenosov, Google v
 * seznamih ne pove datuma objave - to pise pri filtru. Daljinec: DOL iz filtrov na prvo kartico, GOR iz prve vrste na
 * izbrani filter, LEVO na meni.
 */
@Composable
private fun Dom(
    filterFokus: FocusRequester,
    odprte: List<KatalogDatoteka.Povzetek>,
    namescenIz: Map<String, String>,
    safeer: List<SafeerViewModel.Vrstica>,
    google: Boolean,
    vmG: SafeerGoogleViewModel,
    stream: StreamViewModel,
    mreza: SafeerMreza,
    levo: FocusRequester,
    odpri: (KatalogDatoteka.Povzetek) -> Unit,
    odpriGoogle: (String) -> Unit,
    odpriSafeer: (String) -> Unit
) {
    val priljubljene by SafeerPriljubljene.seznam.collectAsStateWithLifecycle()
    val googlePriljubljene by vmG.priljubljene.collectAsStateWithLifecycle()
    val (googleDom, _) = googleAplikacije(stream, 0, google)
    var izbran by rememberSaveable { mutableStateOf<String?>(null) }
    val filtri = SafeerDom.filtri(google)
    val filter = izbran?.let { n -> filtri.firstOrNull { it.name == n } }
        ?: SafeerDom.privzeti(
            priljubljene.isNotEmpty() || (google && googlePriljubljene.isNotEmpty())
        )
    val elementi = remember(
        odprte,
        namescenIz,
        safeer,
        priljubljene,
        googlePriljubljene,
        googleDom,
        google
    ) {
        buildList {
            odprte.forEach { add(elementOdprt(it, priljubljene, namescenIz[it.paket], odpri)) }
            safeer.forEach { v ->
                add(
                    ElementMreze(
                        kljuc = SafeerZvrsti.kljuc(SafeerDom.VIR_SAFEER, v.paket.paket),
                        vir = SafeerDom.VIR_SAFEER,
                        ime = v.paket.ime,
                        ikona = null,
                        paket = v.paket.paket
                    ) { odpriSafeer(v.paket.paket) }
                )
            }
            if (google) {
                val pg = googlePriljubljene.map { it.packageName }.toSet()
                googlePriljubljene.forEach {
                    add(
                        elementGoogle(
                            GoogleZadetek(it.packageName, it.displayName, it.iconURL),
                            true,
                            odpriGoogle
                        )
                    )
                }
                googleDom.forEach { add(elementGoogle(it, it.paket in pg, odpriGoogle)) }
            }
        }
    }
    val vse = remember(filter, elementi) {
        SafeerDom.izberi(
            filter,
            elementi,
            { it.vir },
            { it.posodobljeno },
            { it.dodano },
            { it.priljubljen },
            { it.kljuc },
            Int.MAX_VALUE
        )
    }
    var prikazano by rememberSaveable(filter) { mutableIntStateOf(SafeerDom.NA_STRAN) }
    val seznam = remember(vse, prikazano) { SafeerDom.stran(vse, prikazano) }
    // Nov filter zacne na vrhu (WP28 S 4. 11. 2026: po »Pokazi vec« je naslednji filter ostal na dnu).
    val drsenje = rememberLazyListState()
    LaunchedEffect(filter) { drsenje.scrollToItem(0) }
    val prvi = remember { FocusRequester() }
    Column(Modifier.fillMaxSize()) {
        Naslov("🏠  " + stringResource(R.string.safeer_tv_home))
        // Ena vrstica, ki se nikoli ne prelomi (TV 4. 11. 2026: FlowRow je Google Play prelomil v drugo vrsto);
        // na ozkem zaslonu se vodoravno pomakne do filtra s fokusom. Notranji rob v drsenju: povecan gumb s
        // fokusom ni odrezan.
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filtri.forEachIndexed { i, f ->
                val izbranFilter = f == filter
                var m: Modifier = Modifier
                if (izbranFilter) m = m.focusRequester(filterFokus)
                // DOL iz katerega koli filtra na prvo kartico, LEVO s prvega na meni.
                m = m.focusProperties {
                    if (seznam.isNotEmpty()) down = prvi
                    if (i == 0) left = levo
                }
                SafeerGumb(imeFiltra(f), izbranFilter, m) { izbran = f.name }
            }
        }
        val opomba = when {
            filter == SafeerDom.Filter.PRILJUBLJENE && seznam.isEmpty() ->
                stringResource(R.string.safeer_home_favourites_empty)
            filter == SafeerDom.Filter.NEDAVNO && google ->
                stringResource(R.string.safeer_dom_note_google_recent)
            filter == SafeerDom.Filter.NOVE && google ->
                stringResource(R.string.safeer_dom_note_google_new)
            filter == SafeerDom.Filter.NEDAVNO || filter == SafeerDom.Filter.NOVE ->
                stringResource(R.string.safeer_home_note)
            seznam.isEmpty() -> stringResource(R.string.safeer_search_loading)
            else -> null
        }
        opomba?.let {
            Text(
                it,
                color = Color(0xB3FFFFFF),
                fontSize = 15.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        Box(Modifier.weight(1f)) {
            MrezaElementov(
                seznam,
                mreza,
                levo,
                gor = filterFokus,
                prvi = prvi,
                stanje = drsenje,
                noga = {
                    if (vse.size > seznam.size) {
                        item(key = "vec") {
                            Row(Modifier.padding(horizontal = 16.dp)) {
                                SafeerGumb(
                                    stringResource(
                                        R.string.safeer_show_more,
                                        seznam.size,
                                        vse.size
                                    ),
                                    true,
                                    Modifier.focusProperties { left = levo }
                                ) { prikazano = SafeerDom.vec(prikazano) }
                            }
                        }
                    }
                }
            )
        }
    }
}

/** Google Play: aplikacije ali igre kot navpicna mreza (vse skupine domace strani, vsaka aplikacija enkrat). */
@Composable
private fun GoogleVsebina(
    vrsta: Int,
    naslov: String,
    vm: StreamViewModel,
    mreza: SafeerMreza,
    levo: FocusRequester,
    odpri: (String) -> Unit
) {
    val (aplikacije, imaNaprej) = googleAplikacije(vm, vrsta, true)
    val stanje = rememberLazyListState()
    val vrstic = (aplikacije.size + mreza.stolpci - 1) / maxOf(1, mreza.stolpci)
    LaunchedEffect(stanje, vrstic, imaNaprej) {
        snapshotFlow { stanje.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { zadnja ->
                if (imaNaprej && vrstic > 0 && zadnja >= vrstic - 1) {
                    vm.observe(category(vrsta), StreamContract.Type.HOME)
                }
            }
    }
    MrezaElementov(
        aplikacije.map { elementGoogle(it, false, odpri) },
        mreza,
        levo,
        stanje = stanje
    ) {
        item {
            Naslov(
                naslov,
                if (aplikacije.isEmpty()) {
                    stringResource(R.string.safeer_search_loading)
                } else {
                    stringResource(R.string.safeer_tv_count, aplikacije.size)
                }
            )
        }
    }
}

/** Ena vrstica za aplikacije iz Google Play brez seje (lastnik 4. 11. 2026, 04:43): opomba in gumb za prijavo. */
@Composable
private fun PrijavaGoogle(stevilo: Int, levo: FocusRequester, prijava: () -> Unit) {
    // Opomba se prelomi, gumb ostane kratek (WP28 S 4. 11. 2026: v enem gumbu je bilo besedilo odrezano).
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(R.string.safeer_google_updates_login, stevilo),
            color = Color(0xCCFFFFFF),
            fontSize = 15.sp
        )
        SafeerGumb(
            stringResource(R.string.safeer_sign_in_google),
            false,
            Modifier.focusProperties { left = levo },
            prijava
        )
    }
}

/** Google Play brez prijave: kratka razlaga in gumb (lastnik 4. 11. 2026, 04:43). */
@Composable
private fun GooglePrijava(levo: FocusRequester, prijava: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(vertical = 8.dp)) {
        Naslov("▶️  " + stringResource(R.string.safeer_source_google))
        Text(
            stringResource(R.string.safeer_google_needs_login),
            color = Color(0xCCFFFFFF),
            fontSize = 16.sp,
            modifier = Modifier.padding(16.dp)
        )
        Row(Modifier.padding(horizontal = 16.dp)) {
            SafeerGumb(
                stringResource(R.string.safeer_sign_in_google),
                true,
                Modifier.focusProperties { left = levo },
                prijava
            )
        }
    }
}

/**
 * En seznam posodobitev: Safeer, F-Droid, IzzyOnDroid (novejsa koda, isti podpis) in Google Play (s prijavo; isti
 * postopek kot prej v Aurori: opozorilo o sledilcih, dostop do shrambe za OBB).
 */
@Composable
private fun Posodobitve(
    vmT: SafeerTvViewModel,
    vmS: SafeerViewModel,
    stanjeS: SafeerViewModel.Stanje,
    google: Boolean,
    googlePosodobitve: List<Update>,
    googlePrenosi: Set<String>,
    levo: FocusRequester,
    odpri: (KatalogDatoteka.Povzetek) -> Unit,
    prijava: () -> Unit,
    posodobiGoogle: (Update) -> Unit
) {
    val context = LocalContext.current.applicationContext
    val izGoogla by vmT.izGooglePlay.collectAsStateWithLifecycle()
    val seznam by vmT.posodobitve.collectAsStateWithLifecycle()
    val sporocila by SafeerIzdaje.sporocila.collectAsStateWithLifecycle()
    val namescenih by SafeerIzdaje.namestitve.collectAsStateWithLifecycle()
    LaunchedEffect(stanjeS, namescenih) {
        vmT.naloziPosodobitve(
            context,
            (stanjeS as? SafeerViewModel.Stanje.Seznam)?.vrstice.orEmpty()
        )
    }
    val g = if (google) {
        googlePosodobitve.filter { u ->
            seznam.orEmpty().none {
                it.paket ==
                    u.packageName
            }
        }
    } else {
        emptyList()
    }
    val prenasam = stringResource(R.string.safeer_downloading, 0)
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
                    s.isEmpty() && g.isEmpty() -> stringResource(R.string.safeer_updates_none)
                    else -> stringResource(R.string.safeer_tv_count, s.size + g.size)
                }
            )
        }
        if (!google && izGoogla > 0) item { PrijavaGoogle(izGoogla, levo, prijava) }
        items(s.orEmpty(), key = { it.vir + it.paket }) { p ->
            Row(Modifier.padding(horizontal = 16.dp)) {
                SafeerKartica(
                    modifier = Modifier.focusProperties { left = levo },
                    naslov = p.ime,
                    opis = stringResource(R.string.safeer_updates_row, p.vir, p.namesceno, p.novo),
                    stanje = if (p.lePokazi) {
                        stringResource(R.string.safeer_not_ours_short)
                    } else {
                        sporocila[p.paket]
                    },
                    desno = stringResource(
                        if (p.lePokazi) R.string.safeer_more else R.string.safeer_update
                    ),
                    poudarek = !p.lePokazi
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
        items(g, key = { "g" + it.packageName }) { u ->
            val namesceno = remember(u) {
                PackageUtil.getInstalledVersionName(context, u.packageName)
            }
            Row(Modifier.padding(horizontal = 16.dp)) {
                SafeerKartica(
                    modifier = Modifier.focusProperties { left = levo },
                    naslov = u.displayName,
                    opis = stringResource(
                        R.string.safeer_updates_row,
                        stringResource(R.string.safeer_source_google),
                        namesceno,
                        u.versionName
                    ),
                    stanje = if (u.packageName in googlePrenosi) prenasam else null,
                    desno = stringResource(R.string.safeer_update)
                ) { if (u.packageName !in googlePrenosi) posodobiGoogle(u) }
            }
        }
    }
}
