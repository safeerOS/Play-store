package com.aurora.store.compose.ui.safeer

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aurora.store.R
import com.aurora.store.compose.composable.SafeerGumb
import com.aurora.store.compose.composable.SafeerMreza
import com.aurora.store.compose.composable.opisElementa
import com.aurora.store.compose.composable.rememberSafeerMreza
import com.aurora.store.compose.composable.robKartice
import com.aurora.store.compose.composable.videnFokus
import com.aurora.store.data.safeer.SafeerDom
import com.aurora.store.data.safeer.SafeerIzdaje
import com.aurora.store.data.safeer.SafeerOknoGumbi
import com.aurora.store.util.PackageUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Meta = Color(0xFF7EDCAB)

class SafeerViewModel : ViewModel() {

    data class Vrstica(val paket: SafeerIzdaje.Paket, val namesceno: String?) {
        val posodobitev: Boolean get() = namesceno != null &&
            SafeerIzdaje.novejsa(paket.verzija, namesceno)
        val potrebno: Boolean get() = namesceno == null || posodobitev
    }

    sealed interface Stanje {
        data object Nalagam : Stanje
        data class Napaka(val besedilo: String) : Stanje
        data class Seznam(val vrstice: List<Vrstica>) : Stanje
    }

    private val _stanje = MutableStateFlow<Stanje>(Stanje.Nalagam)
    val stanje: StateFlow<Stanje> = _stanje.asStateFlow()
    private val vTeku = mutableSetOf<String>()

    fun nalozi(context: Context, sveze: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val paketi = SafeerIzdaje.nalozi(context, SafeerIzdaje.naprava(context), sveze)
                _stanje.value =
                    Stanje.Seznam(
                        paketi.map {
                            Vrstica(it, SafeerIzdaje.namescena(context, it.paket))
                        }
                    )
            } catch (e: Exception) {
                if (_stanje.value !is Stanje.Seznam) {
                    _stanje.value =
                        Stanje.Napaka(
                            context.getString(R.string.safeer_releases_unavailable)
                        )
                }
            }
        }
    }

    fun namesti(context: Context, v: Vrstica) {
        val p = v.paket
        synchronized(vTeku) { if (!vTeku.add(p.paket)) return }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                SafeerIzdaje.sporoci(p.paket, context.getString(R.string.safeer_downloading, 0))
                val f = SafeerIzdaje.prenesiInPreveri(context, p) {
                    SafeerIzdaje.sporoci(
                        p.paket,
                        context.getString(R.string.safeer_downloading, it)
                    )
                }
                SafeerIzdaje.sporoci(
                    p.paket,
                    context.getString(R.string.safeer_verified_installing)
                )
                SafeerIzdaje.namesti(context, f, p.paket)
            } catch (e: SecurityException) {
                SafeerIzdaje.sporoci(
                    p.paket,
                    context.getString(R.string.safeer_rejected, e.message.orEmpty())
                )
            } catch (e: Exception) {
                SafeerIzdaje.sporoci(p.paket, context.getString(R.string.safeer_download_failed))
            } finally {
                synchronized(vTeku) { vTeku.remove(p.paket) }
            }
        }
    }
}

/**
 * Safeer aplikacije kot kartice z ikono in imenom (lastnik 4. 11. 2026: kot v »Moje aplikacije«); OK odpre okno
 * Safeer (verzija, velikost, vir, paket, Namesti/Posodobi). Ikona: izdaje je nimajo, zato namescena, sicer znak.
 */
@Composable
fun SafeerScreen(
    vm: SafeerViewModel = viewModel(),
    mreza: SafeerMreza = rememberSafeerMreza(),
    levo: FocusRequester? = null
) {
    val context = LocalContext.current.applicationContext
    val stanje by vm.stanje.collectAsStateWithLifecycle()
    // Ob odprtju in po vsaki koncani namestitvi osvezimo namescene razlicice.
    val namescenih by SafeerIzdaje.namestitve.collectAsStateWithLifecycle()
    LaunchedEffect(namescenih) { vm.nalozi(context) }
    var izbrana by remember { mutableStateOf<String?>(null) }
    val vrstice = (stanje as? SafeerViewModel.Stanje.Seznam)?.vrstice.orEmpty()
    val elementi = vrstice.map { v ->
        ElementMreze(
            kljuc = "safeer:" + v.paket.paket,
            vir = SafeerDom.VIR_SAFEER,
            ime = v.paket.ime,
            ikona = null,
            paket = v.paket.paket
        ) { izbrana = v.paket.paket }
    }
    MrezaElementov(elementi, mreza, levo) {
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    stringResource(R.string.safeer_apps_title),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    when (val s = stanje) {
                        is SafeerViewModel.Stanje.Nalagam ->
                            stringResource(R.string.safeer_loading_releases)
                        is SafeerViewModel.Stanje.Napaka -> s.besedilo
                        is SafeerViewModel.Stanje.Seznam -> if (s.vrstice.isEmpty()) {
                            stringResource(R.string.safeer_no_releases)
                        } else {
                            stringResource(R.string.safeer_apps_desc)
                        }
                    },
                    color = Color(0xB3FFFFFF),
                    fontSize = 15.sp
                )
            }
        }
        if (stanje is SafeerViewModel.Stanje.Napaka) {
            item {
                Row(Modifier.padding(horizontal = 16.dp)) {
                    SafeerGumb(stringResource(R.string.safeer_retry), true) {
                        vm.nalozi(context, sveze = true)
                    }
                }
            }
        }
    }
    vrstice.firstOrNull { it.paket.paket == izbrana }?.let { v ->
        SafeerIzdajaOkno(v, vm) { izbrana = null }
    }
}

/** Okno Safeer izdaje: isto okno kot pri F-Droid in Google Play. */
@Composable
internal fun SafeerIzdajaOkno(v: SafeerViewModel.Vrstica, vm: SafeerViewModel, zapri: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val sporocila by SafeerIzdaje.sporocila.collectAsStateWithLifecycle()
    val p = v.paket
    // Namescenost preberemo sami ob odprtju in po vrnitvi iz sistemske odstranitve (lastnik 4. 11. 2026), ne le
    // iz seznama izdaj; PackageManager z ozadja.
    var vrnitev by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vrnitev++ }
    val naprava by produceState<Pair<String?, Boolean>?>(null, p.paket, vrnitev) {
        value = withContext(Dispatchers.IO) {
            val ime = SafeerIzdaje.namescena(context, p.paket)
            ime to (ime != null && PackageUtil.getLaunchIntent(context, p.paket) != null)
        }
    }
    val zdaj = naprava?.let { v.copy(namesceno = it.first) }
    // ImageBitmap namesto Drawable: Coil Drawable ne nalozi (neodvisni pregled 4. 11. 2026).
    val ikona by produceState<Any?>(null, p.paket) {
        value = withContext(Dispatchers.IO) { ikonaPaketa(context, p.paket) ?: znakSafeer(context) }
    }
    SafeerOkno(
        ime = p.ime,
        ikona = ikona,
        opis = stringResource(R.string.safeer_apps_desc),
        podatki = listOfNotNull(
            zdaj?.namesceno?.let { stringResource(R.string.safeer_installed_version, it) },
            stringResource(R.string.safeer_available_version, p.verzija) +
                if (p.velikost > 0) "  ·  ${p.velikost / (1024 * 1024)} MB" else "",
            "Safeer  ·  ${p.paket}"
        ),
        podpisnik = null,
        opozorilo = null,
        opomba = null,
        stanje = sporocila[p.paket],
        gumbi = if (zdaj == null) {
            emptyList()
        } else {
            gumbiOkna(
                SafeerOknoGumbi.gumbi(
                    namescena = zdaj.namesceno != null,
                    posodobitev = zdaj.posodobitev,
                    mozenNamestiti = true,
                    odpre = naprava?.second == true,
                    // Trgovina sama sebe ne odstrani (je tudi med izdajami Safeer).
                    lastna = p.paket == context.packageName
                ),
                p.paket,
                namesti = { vm.namesti(context, zdaj) },
                zapri = zapri
            )
        },
        priljubljena = null,
        preklopiPriljubljeno = {},
        zapri = zapri
    )
}

@Composable
internal fun SafeerKartica(
    modifier: Modifier = Modifier,
    naslov: String,
    opis: String,
    desno: String,
    stanje: String? = null,
    poudarek: Boolean = true,
    onClick: () -> Unit
) {
    val interakcija = remember { MutableInteractionSource() }
    val fokus = videnFokus(interakcija)
    val oblika = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(oblika)
            .background(if (fokus) Meta.copy(alpha = 0.22f) else Color(0x28FFFFFF))
            .border(robKartice(fokus, Color(0x33FFFFFF)), oblika)
            .clickable(interactionSource = interakcija, indication = null, onClick = onClick)
            // Opis na vozliscu clickable (s fokusom), TV 5. 11. 2026.
            // Otroci so iz semantike izbrisani: opis pove vse, kar kartica pokaze.
            .opisElementa(
                listOf(naslov, opis, stanje.orEmpty(), desno)
                    .filter { it.isNotEmpty() }
                    .joinToString(", ")
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                naslov,
                color = if (fokus) Meta else Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            if (opis.isNotEmpty()) Text(opis, color = Color(0xCCFFFFFF), fontSize = 13.sp)
            if (!stanje.isNullOrEmpty()) Text(stanje, color = Meta, fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            desno,
            color = if (poudarek) Meta else Color(0x99FFFFFF),
            fontSize = 15.sp,
            fontWeight = if (poudarek) FontWeight.Bold else FontWeight.Normal
        )
    }
}
