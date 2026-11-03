package com.aurora.store.compose.ui.safeer

import android.content.Context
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.aurora.store.R
import com.aurora.store.compose.composable.SafeerGumb
import com.aurora.store.compose.composable.SafeerMreza
import com.aurora.store.compose.composable.rememberSafeerMreza
import com.aurora.store.compose.composable.safeerMreza
import com.aurora.store.data.safeer.FDroidVir
import com.aurora.store.data.safeer.KatalogDatoteka
import com.aurora.store.data.safeer.SafeerIzdaje
import com.aurora.store.data.safeer.SafeerPriljubljene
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
                    vrsticaZvrsti = {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(gumbi, key = { it.first }) { (id, oznaka) ->
                                SafeerGumb(oznaka, zvrst == id) { zvrst = id }
                            }
                        }
                    }
                ) { izbrana = it }
            }
        }
    }

    izbrana?.let { a -> FDroidPodrobnosti(a, vm) { izbrana = null } }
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
    zapri: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val vir = FDroidVir.repo(p.vir)
    val a by produceState<KatalogDatoteka.Aplikacija?>(null, p) {
        value = withContext(Dispatchers.IO) { FDroidVir.podrobnosti(context, vir, p.paket) }
    }
    val aplikacija = a
    if (aplikacija == null) {
        AlertDialog(
            onDismissRequest = zapri,
            containerColor = Color(0xFF141C1E),
            title = { Text(p.ime, color = Meta, fontSize = 22.sp, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.safeer_loading_details), color = Color.White) },
            confirmButton = {}
        )
        return
    }
    FDroidOkno(aplikacija, vm, zapri)
}

@Composable
private fun FDroidOkno(a: KatalogDatoteka.Aplikacija, vm: FDroidViewModel, zapri: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val sporocila by SafeerIzdaje.sporocila.collectAsStateWithLifecycle()
    val priljubljene by SafeerPriljubljene.seznam.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SafeerPriljubljene.nalozi(context) }
    val namescena = remember(a, sporocila) { SafeerIzdaje.namescena(context, a.paket) }
    val namescenaKoda = remember(a, sporocila) { SafeerIzdaje.namescenaKoda(context, a.paket) }
    val vir = FDroidVir.repo(a.vir)
    // Posodobitev samo iz istega vira: namescena z drugim podpisom (drug vir) se ne ponudi (lastnik 3. 11. 2026).
    val istiVir = remember(a, sporocila) {
        FDroidVir.istiPodpis(FDroidVir.podpisnikiNamescene(context, a.paket), a.podpisniki)
    }
    val potrebno = istiVir &&
        (namescena == null || SafeerZvrsti.jePosodobitev(namescenaKoda, a.verzijaKoda, true))
    val priljubljena = SafeerZvrsti.kljuc(a.vir, a.paket) in priljubljene
    val prviGumb = remember { FocusRequester() }
    // Zunanji pregled 3. 11. 2026: okno je imelo prazen confirmButton in fokus ni bil na gumbu.
    LaunchedEffect(Unit) {
        try {
            prviGumb.requestFocus()
        } catch (_: Exception) {}
    }
    AlertDialog(
        onDismissRequest = zapri,
        containerColor = Color(0xFF141C1E),
        title = { Text(a.ime, color = Meta, fontSize = 22.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(a.opis, color = Color.White, fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                val nameBesedilo = if (namescena != null) {
                    stringResource(R.string.safeer_installed_version, namescena) + "  ·  "
                } else {
                    ""
                }
                Text(
                    nameBesedilo +
                        stringResource(R.string.safeer_available_version, a.verzija) +
                        "  ·  ${a.velikost / (1024 * 1024)} MB",
                    color = Color(0xCCFFFFFF),
                    fontSize = 14.sp
                )
                // Pred namestitvijo tudi paket in vir (zunanji pregled 3. 11. 2026).
                Text("${vir.ime}  ·  ${a.paket}", color = Color(0xCCFFFFFF), fontSize = 14.sp)
                // Prstni odtis podpisnika iz kazala (SHA-256), s katerim se paket preveri pred namestitvijo.
                a.podpisniki.firstOrNull()?.let { podpis ->
                    Text(
                        stringResource(R.string.safeer_signer, podpis.chunked(2).joinToString(":")),
                        color = Color(0x99FFFFFF),
                        fontSize = 12.sp
                    )
                }
                // Oznake iz kazala: oglasi, sledenje, neprosti deli (zunanji pregled 3. 11. 2026).
                if (a.opozorila.isNotEmpty()) {
                    val imena = a.opozorila.map { opozorilo(it) }.joinToString(", ")
                    Text(
                        stringResource(R.string.safeer_antifeatures, imena),
                        color = Color(0xFFFFC870),
                        fontSize = 14.sp
                    )
                }
                if (!istiVir) {
                    Text(
                        stringResource(R.string.safeer_other_source),
                        color = Meta,
                        fontSize = 14.sp
                    )
                }
                sporocila[a.paket]?.let { Text(it, color = Meta, fontSize = 13.sp) }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SafeerGumb(
                        when {
                            !istiVir -> stringResource(R.string.safeer_close)
                            namescena == null -> stringResource(R.string.safeer_install)
                            potrebno -> stringResource(R.string.safeer_update)
                            else -> stringResource(R.string.safeer_latest)
                        },
                        potrebno,
                        Modifier.focusRequester(prviGumb)
                    ) {
                        if (potrebno) {
                            vm.namesti(context, a)
                        } else if (!istiVir) {
                            zapri()
                        }
                    }
                    if (istiVir) {
                        SafeerGumb(stringResource(R.string.safeer_close), false, onClick = zapri)
                    }
                }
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
                    false
                ) { SafeerPriljubljene.preklopi(context, a.vir, a.paket) }
            }
        },
        confirmButton = {}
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
    val fokus by interakcija.collectIsFocusedAsState()
    val oblika = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .width(sirina)
            .clip(oblika)
            .background(if (fokus) Color(0x332DD4BF) else Color(0x28FFFFFF))
            .border(
                BorderStroke(if (fokus) 3.dp else 1.dp, if (fokus) Meta else Color(0x22FFFFFF)),
                oblika
            )
            .clickable(interactionSource = interakcija, indication = null, onClick = onClick)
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
