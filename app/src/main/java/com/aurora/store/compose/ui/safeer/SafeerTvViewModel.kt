/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.safeer

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.store.data.safeer.FDroidVir
import com.aurora.store.data.safeer.KatalogDatoteka
import com.aurora.store.data.safeer.KatalogDatoteka.Aplikacija
import com.aurora.store.data.safeer.OdprtiViriPravila
import com.aurora.store.data.safeer.SafeerDom
import com.aurora.store.data.safeer.SafeerViriNamestitev
import com.aurora.store.data.safeer.SafeerZvrsti
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Podatki TV trgovine: moje aplikacije in en seznam posodobitev iz vseh virov (lastnik 3. 11. 2026). */
class SafeerTvViewModel : ViewModel() {

    data class Moja(val paket: String, val ime: String)

    /** Posodobitev iz odprtega vira (okno F-Droid) ali Safeer (vrstica izdaj). */
    data class Posodobitev(
        val paket: String,
        val ime: String,
        val vir: String,
        val namesceno: String,
        val novo: String,
        val odprt: KatalogDatoteka.Aplikacija? = null,
        val safeer: SafeerViewModel.Vrstica? = null,
        /** N2: aplikacije ni iz tega vira namestila ta trgovina - samo pokazemo, od kod bi bila. */
        val lePokazi: Boolean = false
    )

    private val _moje = MutableStateFlow<List<Moja>?>(null)
    val moje: StateFlow<List<Moja>?> = _moje.asStateFlow()

    private val _izGooglePlay = MutableStateFlow(0)

    /** Aplikacije, ki jih je namestil Google Play: brez seje jih ne posodobimo, zato opomba s prijavo. */
    val izGooglePlay: StateFlow<Int> = _izGooglePlay.asStateFlow()

    private val _posodobitve = MutableStateFlow<List<Posodobitev>?>(null)
    val posodobitve: StateFlow<List<Posodobitev>?> = _posodobitve.asStateFlow()

    /** Uporabnikove aplikacije (brez sistemskih, razen posodobljenih) in ta trgovina ne. */
    private fun namescene(context: Context): List<ApplicationInfo> =
        context.packageManager.getInstalledApplications(0).filter {
            it.packageName != context.packageName &&
                (
                    it.flags and ApplicationInfo.FLAG_SYSTEM == 0 ||
                        it.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0
                    )
        }

    private fun namescevalec(context: Context, paket: String): String? = try {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            context.packageManager.getInstallSourceInfo(paket).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getInstallerPackageName(paket)
        }
    } catch (_: Exception) {
        null
    }

    fun naloziMoje(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val pm = context.packageManager
            val vse = namescene(context)
            _izGooglePlay.value =
                SafeerDom.izGooglePlay(vse.map { namescevalec(context, it.packageName) })
            _moje.value = vse
                .map { Moja(it.packageName, pm.getApplicationLabel(it).toString()) }
                .sortedBy { it.ime.lowercase() }
        }
    }

    fun naloziPosodobitve(context: Context, safeer: List<SafeerViewModel.Vrstica>) {
        viewModelScope.launch(Dispatchers.IO) {
            // N1: pokvarjen katalog ali napaka PackageManagerja ne sme sesuti trgovine (prej brez try).
            try {
                _izGooglePlay.value = SafeerDom.izGooglePlay(
                    namescene(context).map { namescevalec(context, it.packageName) }
                )
                _posodobitve.value = posodobitve(context, safeer)
            } catch (e: Exception) {
                android.util.Log.w("SafeerTrgovina", "Posodobitve: ${e.javaClass.simpleName}")
                if (_posodobitve.value == null) _posodobitve.value = emptyList()
            }
        }
    }

    private fun posodobitve(
        context: Context,
        safeer: List<SafeerViewModel.Vrstica>
    ): List<Posodobitev> {
        val pm = context.packageManager
        val kode = HashMap<String, Long>()
        val imena = HashMap<String, String>()
        for (a in namescene(context)) {
            try {
                val info = pm.getPackageInfo(a.packageName, 0)
                kode[a.packageName] = PackageInfoCompat.getLongVersionCode(info)
                imena[a.packageName] = info.versionName ?: "?"
            } catch (_: Exception) {}
        }
        val izid = mutableListOf<Posodobitev>()
        safeer.filter { it.posodobitev }.forEach {
            izid += Posodobitev(
                it.paket.paket,
                it.paket.ime,
                "Safeer",
                it.namesceno.orEmpty(),
                it.paket.verzija,
                safeer = it
            )
        }
        // Vsi viri z novejso razlicico za paket, nato en izbor (prej je zmagal prvi vir v zanki).
        val kandidati = LinkedHashMap<String, MutableList<Pair<FDroidVir.Repo, Aplikacija>>>()
        for (vir in FDroidVir.VIRI) {
            for (a in FDroidVir.novejse(context, vir, kode)) {
                if (izid.any { it.paket == a.paket }) continue
                if (SafeerZvrsti.jePosodobitev(kode[a.paket], a.verzijaKoda, istiPodpis = true)) {
                    kandidati.getOrPut(a.paket) { mutableListOf() } += vir to a
                }
            }
        }
        for ((paket, k) in kandidati) {
            // N2: samodejno samo, ce je aplikacijo iz tega vira namestila ta trgovina.
            val zapisan = SafeerViriNamestitev.vir(context, paket)
            // Neodvisni pregled 4. 11. 2026 09:10: podpis vira proti podpisu namescene aplikacije (ne { true }).
            val namescena = FDroidVir.podpisnikiNamescene(context, paket)
            val (vir, a) = OdprtiViriPravila.izberiPosodobitev(k, { it.first.id }, zapisan) {
                OdprtiViriPravila.podpisPosodobitve(namescena, it.second.podpisniki)
            } ?: continue
            izid += Posodobitev(
                a.paket,
                a.ime,
                vir.ime,
                imena[a.paket].orEmpty(),
                a.verzija,
                odprt = a,
                lePokazi = OdprtiViriPravila.posodobitev(zapisan, vir.id) !=
                    OdprtiViriPravila.Posodobitev.PONUDI
            )
        }
        return izid.sortedBy { it.ime.lowercase() }
    }
}
