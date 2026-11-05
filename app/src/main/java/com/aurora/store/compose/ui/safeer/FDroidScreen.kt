package com.aurora.store.compose.ui.safeer

import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.aurora.store.R
import com.aurora.store.compose.composable.SafeerGumb
import com.aurora.store.compose.composable.SafeerMreza
import com.aurora.store.compose.composable.opisElementa
import com.aurora.store.compose.composable.rememberSafeerMreza
import com.aurora.store.compose.composable.robKartice
import com.aurora.store.compose.composable.safeerMreza
import com.aurora.store.compose.composable.videnFokus
import com.aurora.store.data.safeer.FDroidVir
import com.aurora.store.data.safeer.KatalogDatoteka
import com.aurora.store.data.safeer.OdprtiViriPravila
import com.aurora.store.data.safeer.SafeerDom
import com.aurora.store.data.safeer.SafeerIzdaje
import com.aurora.store.data.safeer.SafeerOknoGumbi
import com.aurora.store.data.safeer.SafeerPriljubljene
import com.aurora.store.data.safeer.SafeerViriNamestitev
import com.aurora.store.data.safeer.SafeerZvrsti
import com.aurora.store.util.PackageUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Meta = Color(0xFF7EDCAB)

/** Besedila vira (F-Droid ali IzzyOnDroid) v vseh jezikih trgovine. */
internal class BesedilaVira(
    val opis: Int,
    val nalagam: Int,
    val prenasam: Int,
    val podpis: Int,
    val nedosegljiv: Int,
    val preverjeno: Int
)

internal fun besedila(vir: FDroidVir.Repo): BesedilaVira = if (vir.id == FDroidVir.IZZY.id) {
    BesedilaVira(
        R.string.safeer_izzy_desc,
        R.string.safeer_izzy_loading,
        R.string.safeer_izzy_downloading_index,
        R.string.safeer_izzy_sig_failed,
        R.string.safeer_izzy_unavailable,
        R.string.safeer_izzy_verified_installing
    )
} else {
    BesedilaVira(
        R.string.safeer_fdroid_desc,
        R.string.safeer_fdroid_loading,
        R.string.safeer_fdroid_downloading_index,
        R.string.safeer_fdroid_sig_failed,
        R.string.safeer_fdroid_unavailable,
        R.string.safeer_fdroid_verified_installing
    )
}

class FDroidViewModel : ViewModel() {

    sealed interface Stanje {
        data class Nalagam(val odstotek: Int) : Stanje
        data class Napaka(val besedilo: String) : Stanje
        data class Pripravljen(val katalog: FDroidVir.Katalog) : Stanje
    }

    private val _stanje = MutableStateFlow<Stanje>(Stanje.Nalagam(0))
    val stanje: StateFlow<Stanje> = _stanje.asStateFlow()
    private var zacetek = false
    private val vTeku = mutableSetOf<String>()

    fun nalozi(context: Context, sveze: Boolean = false, vir: FDroidVir.Repo = FDroidVir.FDROID) {
        if (zacetek && !sveze) return
        zacetek = true
        val b = besedila(vir)
        viewModelScope.launch(Dispatchers.IO) {
            // Shranjen katalog takoj (po vzoru posterjev), nov z vira v ozadju.
            FDroidVir.shranjen(context, vir)?.let { _stanje.value = Stanje.Pripravljen(it) }
            try {
                val k = FDroidVir.osvezi(context, vir) { o ->
                    if (_stanje.value !is Stanje.Pripravljen) _stanje.value = Stanje.Nalagam(o)
                }
                _stanje.value = Stanje.Pripravljen(k)
            } catch (e: SecurityException) {
                if (_stanje.value !is Stanje.Pripravljen) {
                    _stanje.value =
                        Stanje.Napaka(context.getString(b.podpis))
                }
            } catch (e: Exception) {
                if (_stanje.value !is Stanje.Pripravljen) {
                    _stanje.value =
                        Stanje.Napaka(context.getString(b.nedosegljiv))
                }
            }
        }
    }

    fun namesti(context: Context, a: KatalogDatoteka.Aplikacija) {
        synchronized(vTeku) { if (!vTeku.add(a.paket)) return }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                SafeerIzdaje.sporoci(a.paket, context.getString(R.string.safeer_downloading, 0))
                val f = FDroidVir.prenesiInPreveri(context, a) {
                    SafeerIzdaje.sporoci(
                        a.paket,
                        context.getString(R.string.safeer_downloading, it)
                    )
                }
                SafeerIzdaje.sporoci(
                    a.paket,
                    context.getString(besedila(FDroidVir.repo(a.vir)).preverjeno)
                )
                SafeerViriNamestitev.zacni(context, a.paket, a.vir)
                SafeerIzdaje.namesti(context, f, a.paket)
            } catch (e: SecurityException) {
                SafeerIzdaje.sporoci(
                    a.paket,
                    context.getString(R.string.safeer_rejected, e.message.orEmpty())
                )
            } catch (e: Exception) {
                SafeerIzdaje.sporoci(a.paket, context.getString(R.string.safeer_download_failed))
            } finally {
                synchronized(vTeku) { vTeku.remove(a.paket) }
            }
        }
    }
}

private const val VSE = ""

/** Sirina stranske vrstice zvrsti na TV (dp). */
private const val SIRINA_VRSTICE = 240

@Composable
fun FDroidScreen(
    vir: FDroidVir.Repo = FDroidVir.FDROID,
    vm: FDroidViewModel = viewModel(key = "vir_" + vir.id)
) {
    val context = LocalContext.current.applicationContext
    val stanje by vm.stanje.collectAsStateWithLifecycle()
    var zvrst by rememberSaveable { mutableStateOf(VSE) }
    var izbrana by remember { mutableStateOf<KatalogDatoteka.Povzetek?>(null) }
    // Lastnik 3. 11. 2026: na TV je bila vodoravna vrsta zvrsti predolga za daljinec (v nedogled levo/desno). Na TV so
    // zvrsti v stranski vrstici: GOR/DOL po zvrsteh (fokus izbere zvrst), DESNO v mrezo, LEVO nazaj na izbrano zvrst.
    // Telefon in tablica (dotik) ostaneta pri vodoravni vrsti.
    val tv = remember { PackageUtil.isTv(context) }
    val b = besedila(vir)
    LaunchedEffect(Unit) { vm.nalozi(context, vir = vir) }

    when (val s = stanje) {
        is FDroidViewModel.Stanje.Nalagam -> Sredina(
            if (s.odstotek > 0) {
                stringResource(b.prenasam, s.odstotek)
            } else {
                stringResource(b.nalagam)
            }
        )
        is FDroidViewModel.Stanje.Napaka -> Column(Modifier.padding(16.dp)) {
            Text(s.besedilo, color = Color.White, fontSize = 16.sp)
            Spacer(Modifier.height(10.dp))
            SafeerGumb(stringResource(R.string.safeer_retry), true) {
                vm.nalozi(context, sveze = true, vir = vir)
            }
        }
        is FDroidViewModel.Stanje.Pripravljen -> {
            val k = s.katalog
            val stevila =
                remember(k) { k.aplikacije.flatMap { it.zvrsti }.groupingBy { it }.eachCount() }
            val zvrsti =
                remember(k) {
                    k.zvrsti.filterKeys { (stevila[it] ?: 0) > 0 }.entries.sortedBy { it.value }
                }
            val vidne = remember(k, zvrst) {
                if (zvrst == VSE) k.aplikacije else k.aplikacije.filter { zvrst in it.zvrsti }
            }
            val vse = stringResource(R.string.action_filter_all)
            val gumbi = remember(zvrsti, stevila, vse) {
                listOf(VSE to vse) + zvrsti.map { (id, ime) -> id to "$ime · ${stevila[id] ?: 0}" }
            }
            if (tv) {
                val sirinaZaslona = LocalConfiguration.current.screenWidthDp
                val mreza = remember(sirinaZaslona) {
                    safeerMreza(sirinaZaslona - SIRINA_VRSTICE - 8)
                }
                val izbranaFokus = remember { FocusRequester() }
                Row(Modifier.fillMaxSize()) {
                    StranskaVrstica(gumbi, zvrst, izbranaFokus) { zvrst = it }
                    Mreza(
                        vir = vir,
                        k = k,
                        vidne = vidne,
                        zvrst = zvrst,
                        mreza = mreza,
                        levo = izbranaFokus,
                        modifier = Modifier.weight(1f),
                        vrsticaZvrsti = null
                    ) { izbrana = it }
                }
            } else {
                Mreza(
                    vir = vir,
                    k = k,
                    vidne = vidne,
                    zvrst = zvrst,
                    mreza = rememberSafeerMreza(),
                    levo = null,
                    modifier = Modifier.fillMaxSize(),
                    vrsticaZvrsti = { IzbiraZvrsti(gumbi, zvrst) { zvrst = it } }
                ) { izbrana = it }
            }
        }
    }

    izbrana?.let { a -> FDroidPodrobnosti(a, vm) { izbrana = null } }
}

/**
 * Zvrst na telefonu: gumb z izbrano zvrstjo odpre navpicen seznam (lastnik 4. 11. 2026: nikjer vodoravnega
 * brskanja).
 */
@Composable
private fun IzbiraZvrsti(
    gumbi: List<Pair<String, String>>,
    zvrst: String,
    izberi: (String) -> Unit
) {
    var odprto by remember { mutableStateOf(false) }
    val izbrana = gumbi.firstOrNull { it.first == zvrst }?.second.orEmpty()
    Row(Modifier.padding(horizontal = 16.dp)) {
        SafeerGumb(stringResource(R.string.safeer_category_choose) + ": " + izbrana + "  ▾", true) {
            odprto = true
        }
    }
    if (odprto) {
        AlertDialog(
            onDismissRequest = { odprto = false },
            confirmButton = {},
            dismissButton = {
                SafeerGumb(stringResource(R.string.action_close), false) { odprto = false }
            },
            title = { Text(stringResource(R.string.safeer_category_choose)) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(gumbi, key = { it.first }) { (id, oznaka) ->
                        SafeerGumb(oznaka, zvrst == id, Modifier.fillMaxWidth()) {
                            izberi(id)
                            odprto = false
                        }
                    }
                }
            }
        )
    }
}

/**
 * Stranska vrstica zvrsti (TV): Column z drsenjem, ne LazyColumn - vsi gumbi so sestavljeni, zato je izbrana zvrst vedno
 * dosegljiva cilju LEVO iz mreze ([izbranaFokus]); zvrsti je nekaj deset.
 */
@Composable
private fun StranskaVrstica(
    gumbi: List<Pair<String, String>>,
    zvrst: String,
    izbranaFokus: FocusRequester,
    izberi: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .width(SIRINA_VRSTICE.dp)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for ((id, oznaka) in gumbi) {
            SafeerGumb(
                oznaka,
                zvrst == id,
                Modifier
                    .fillMaxWidth()
                    .then(if (zvrst == id) Modifier.focusRequester(izbranaFokus) else Modifier)
                    .onFocusChanged { if (it.isFocused && zvrst != id) izberi(id) }
            ) { izberi(id) }
        }
    }
}

@Composable
private fun Mreza(
    vir: FDroidVir.Repo,
    k: FDroidVir.Katalog,
    vidne: List<KatalogDatoteka.Povzetek>,
    zvrst: String,
    mreza: SafeerMreza,
    levo: FocusRequester?,
    modifier: Modifier,
    vrsticaZvrsti: (@Composable () -> Unit)?,
    odpri: (KatalogDatoteka.Povzetek) -> Unit
) {
    val vrstice = remember(vidne, mreza.stolpci) { vidne.chunked(mreza.stolpci) }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    vir.ime,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(besedila(vir).opis, k.aplikacije.size),
                    color = Color(0xB3FFFFFF),
                    fontSize = 13.sp
                )
            }
        }
        if (vrsticaZvrsti != null) item { vrsticaZvrsti() }
        items(vrstice.size, key = { "fd_$zvrst$it" }) { i ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                vrstice[i].forEachIndexed { j, a ->
                    Kartica(
                        a,
                        mreza.sirina,
                        if (j == 0 && levo != null) {
                            Modifier.focusProperties { left = levo }
                        } else {
                            Modifier
                        }
                    ) { odpri(a) }
                }
            }
        }
    }
}

/** Oznaka antiFeatures iz kazala v jeziku trgovine; neznana ostane, kot jo pove kazalo. */
@Composable
private fun opozorilo(id: String): String = when (id) {
    "Ads" -> stringResource(R.string.safeer_af_ads)
    "Tracking" -> stringResource(R.string.safeer_af_tracking)
    "NonFreeNet" -> stringResource(R.string.safeer_af_nonfreenet)
    "NonFreeAdd" -> stringResource(R.string.safeer_af_nonfreeadd)
    "NonFreeDep" -> stringResource(R.string.safeer_af_nonfreedep)
    "NonFreeAssets" -> stringResource(R.string.safeer_af_nonfreeassets)
    "NonFreeComp" -> stringResource(R.string.safeer_af_nonfreecomp)
    "UpstreamNonFree" -> stringResource(R.string.safeer_af_upstreamnonfree)
    "KnownVuln" -> stringResource(R.string.safeer_af_knownvuln)
    "NSFW" -> stringResource(R.string.safeer_af_nsfw)
    "TetheredNet" -> stringResource(R.string.safeer_af_tetherednet)
    "NoSourceSince" -> stringResource(R.string.safeer_af_nosourcesince)
    "SourceArchived" -> stringResource(R.string.safeer_af_sourcearchived)
    "DisabledAlgorithm" -> stringResource(R.string.safeer_af_disabledalgorithm)
    "ApplicationDebuggable" -> stringResource(R.string.safeer_af_debuggable)
    else -> id
}

/**
 * Okno aplikacije odprtega vira (namestitev, posodobitev, priljubljene); iz mreze, lupe in Domov. Podrobnosti se
 * preberejo z diska ([FDroidVir.podrobnosti]), v pomnilniku je samo povzetek.
 */
@Composable
internal fun FDroidPodrobnosti(
    p: KatalogDatoteka.Povzetek,
    vm: FDroidViewModel,
    drugi: List<KatalogDatoteka.Povzetek> = emptyList(),
    zamenjaj: (KatalogDatoteka.Povzetek) -> Unit = {},
    /** Odprto iz »Posodobitve«: prvi fokus na Posodobi (lastnik 4. 11. 2026). */
    izPosodobitev: Boolean = false,
    zapri: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val vir = FDroidVir.repo(p.vir)
    // N7 (neodvisni pregled 3. 11. 2026): »Nalagam« in »ni vec v katalogu« sta locena; branje z diska ne sesuje.
    val a by produceState<Branje>(Branje.Nalagam, p) {
        value = withContext(Dispatchers.IO) {
            try {
                FDroidVir.podrobnosti(context, vir, p.paket)?.let { Branje.Ima(it) } ?: Branje.Ni
            } catch (_: Exception) {
                Branje.Ni
            }
        }
    }
    when (val b = a) {
        is Branje.Ima -> FDroidOkno(b.aplikacija, vm, drugi, zamenjaj, izPosodobitev, zapri)
        else -> SafeerOkno(
            ime = p.ime,
            ikona = FDroidVir.ikonaUrl(p.vir, p.ikona),
            opis = "",
            podatki = listOf(
                stringResource(
                    if (b == Branje.Nalagam) {
                        R.string.safeer_loading_details
                    } else {
                        R.string.safeer_not_in_catalog
                    }
                )
            ),
            podpisnik = null,
            opozorilo = null,
            opomba = null,
            stanje = null,
            gumbi = emptyList(),
            priljubljena = null,
            preklopiPriljubljeno = {},
            zapri = zapri
        )
    }
}

private sealed interface Branje {
    data object Nalagam : Branje
    data object Ni : Branje
    data class Ima(val aplikacija: KatalogDatoteka.Aplikacija) : Branje
}

/** Stanje namescene aplikacije (z ozadja: PackageManager ne na glavni niti). */
private class Namestitev(
    val ime: String?,
    val koda: Long?,
    val istiPodpis: Boolean,
    val posodobitev: OdprtiViriPravila.Posodobitev,
    /** Ima zagonski intent (TV: leanback) - gumb Odpri samo takrat. */
    val odpre: Boolean
)

@Composable
private fun FDroidOkno(
    a: KatalogDatoteka.Aplikacija,
    vm: FDroidViewModel,
    drugi: List<KatalogDatoteka.Povzetek>,
    zamenjaj: (KatalogDatoteka.Povzetek) -> Unit,
    izPosodobitev: Boolean,
    zapri: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val sporocila by SafeerIzdaje.sporocila.collectAsStateWithLifecycle()
    val priljubljene by SafeerPriljubljene.seznam.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SafeerPriljubljene.nalozi(context) }
    val namescenih by SafeerIzdaje.namestitve.collectAsStateWithLifecycle()
    val vir = FDroidVir.repo(a.vir)
    // Po vrnitvi iz sistemske odstranitve stanje preberemo znova (lastnik 4. 11. 2026).
    var vrnitev by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vrnitev++ }
    // PackageManager z ozadja (neodvisni pregled 3. 11. 2026); osvezi se po vsaki koncani namestitvi.
    val nam by produceState<Namestitev?>(null, a, namescenih, vrnitev) {
        value = withContext(Dispatchers.IO) {
            val ime = SafeerIzdaje.namescena(context, a.paket)
            Namestitev(
                ime,
                SafeerIzdaje.namescenaKoda(context, a.paket),
                // Posodobitev samo iz istega vira (lastnik 3. 11. 2026); neznan podpis namescene ni ujemanje.
                OdprtiViriPravila.istiVir(
                    ime != null,
                    FDroidVir.podpisnikiNamescene(context, a.paket),
                    a.podpisniki
                ),
                OdprtiViriPravila.posodobitev(SafeerViriNamestitev.vir(context, a.paket), a.vir),
                ime != null && PackageUtil.getLaunchIntent(context, a.paket) != null
            )
        }
    }
    val n = nam
    val namescena = n?.ime
    // Posodobitev samo iz istega vira (N2): isti podpis IN to aplikacijo je iz tega vira namestila ta trgovina.
    val istiVir = n?.istiPodpis != false
    val novejsa = n != null &&
        namescena != null &&
        SafeerZvrsti.jePosodobitev(n.koda, a.verzijaKoda, istiVir)
    val izTegaVira = n?.posodobitev == OdprtiViriPravila.Posodobitev.PONUDI
    val potrebno = n != null && istiVir && (namescena == null || (novejsa && izTegaVira))
    val nameBesedilo = if (namescena != null) {
        stringResource(R.string.safeer_installed_version, namescena) + "  ·  "
    } else {
        ""
    }
    // Skupni gumbi oken (lastnik 4. 11. 2026): namescena Odpri/Odstrani, Posodobi samo z novejso kodo.
    val gumbi = if (n == null) {
        emptyList()
    } else {
        gumbiOkna(
            SafeerOknoGumbi.gumbi(
                namescena = namescena != null,
                posodobitev = namescena != null && potrebno,
                mozenNamestiti = potrebno,
                odpre = n.odpre,
                lastna = a.paket == context.packageName,
                izPosodobitev = izPosodobitev
            ),
            a.paket,
            namesti = { vm.namesti(context, a) },
            zapri = zapri
        )
    }
    // Podpisi drugih virov z ozadja: opozorilo samo, ce je podpis res drug.
    val drugPodpis by produceState(false, a.paket, drugi) {
        value = withContext(Dispatchers.IO) {
            drugi.any { d ->
                val p = try {
                    FDroidVir.podrobnosti(context, FDroidVir.repo(d.vir), d.paket)?.podpisniki
                } catch (_: Exception) {
                    null
                }
                SafeerDom.drugPodpis(a.podpisniki, p.orEmpty())
            }
        }
    }
    // Oznake iz kazala: oglasi, sledenje, neprosti deli (zunanji pregled 3. 11. 2026).
    val opozorila = a.opozorila.map { opozorilo(it) }.joinToString(", ")
    SafeerOkno(
        ime = a.ime,
        ikona = FDroidVir.ikonaUrl(a.vir, a.ikona),
        opis = a.opis,
        podatki = listOf(
            nameBesedilo + stringResource(R.string.safeer_available_version, a.verzija) +
                "  ·  ${a.velikost / (1024 * 1024)} MB",
            "${vir.ime}  ·  ${a.paket}"
        ),
        podpisnik = a.podpisniki.firstOrNull()?.let { podpisZDvopicji(it) },
        opozorilo = if (opozorila.isNotEmpty()) {
            stringResource(R.string.safeer_antifeatures, opozorila)
        } else {
            null
        },
        opomba = listOfNotNull(
            when {
                !istiVir -> stringResource(R.string.safeer_other_source)
                novejsa && !izTegaVira -> stringResource(
                    R.string.safeer_not_our_install,
                    vir.ime,
                    a.verzija
                )
                else -> null
            },
            // Izbira vira (lastnik 4. 11. 2026): vsak vir podpisuje s svojim kljucem.
            if (drugPodpis) stringResource(R.string.safeer_source_signature_note) else null
        ).joinToString("\n").ifEmpty { null },
        viri = drugi.map { d ->
            val ime = FDroidVir.repo(d.vir).ime
            GumbOkna(stringResource(R.string.safeer_source_from, ime), false) { zamenjaj(d) }
        },
        stanje = sporocila[a.paket],
        gumbi = gumbi,
        priljubljena = SafeerZvrsti.priljubljenaOdprta(priljubljene, a.paket),
        preklopiPriljubljeno = { SafeerPriljubljene.preklopi(context, a.paket) },
        zapri = zapri
    )
}

@Composable
private fun Sredina(besedilo: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(besedilo, color = Color(0xCCFFFFFF), fontSize = 15.sp)
    }
}

@Composable
internal fun Kartica(
    a: KatalogDatoteka.Povzetek,
    sirina: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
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
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x33000000)),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = FDroidVir.ikonaUrl(a.vir, a.ikona),
                contentDescription = a.ime,
                modifier = Modifier.size(sirina - 24.dp),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            a.ime,
            modifier = Modifier.fillMaxWidth(),
            color = if (fokus) Meta else Color.White,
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
