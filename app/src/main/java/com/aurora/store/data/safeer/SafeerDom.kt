/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Zaslon Dom (lastnik 4. 11. 2026, 04:41): ena vrstica filtrov in pod njo ena navpicna mreza, nikjer vodoravnega
 * brskanja. Ciste funkcije (SafeerDomTest).
 */
object SafeerDom {

    enum class Filter { PRILJUBLJENE, NEDAVNO, NOVE, SAFEER, FDROID, IZZY, GOOGLE }

    const val VIR_SAFEER = "safeer"
    const val VIR_GOOGLE = "google"

    /**
     * Filtri po vrsti; Google Play samo s prijavo. Brez filtra Safeer (lastnik 4. 11. 2026, TV: vrstica se je prelomila
     * in Google Play je padel v drugo vrsto); Safeer aplikacije so v Nedavno, Nove, Priljubljene, iskanju in meniju.
     */
    fun filtri(google: Boolean): List<Filter> =
        Filter.entries.filter { it != Filter.SAFEER && (it != Filter.GOOGLE || google) }

    /** Vir, ki ga pokaze filter vira (null za filtre, ki niso vir). */
    fun vir(filter: Filter): String? = when (filter) {
        Filter.SAFEER -> VIR_SAFEER
        Filter.FDROID -> FDroidVir.FDROID.id
        Filter.IZZY -> FDroidVir.IZZY.id
        Filter.GOOGLE -> VIR_GOOGLE
        else -> null
    }

    /** Privzeti filter: priljubljene, ce jih uporabnik ima, sicer nedavno posodobljene. */
    fun privzeti(imaPriljubljene: Boolean): Filter =
        if (imaPriljubljene) Filter.PRILJUBLJENE else Filter.NEDAVNO

    /**
     * Elementi za filter: priljubljene; nedavno posodobljene in nove po datumu (brez datuma ne stejejo - nicesar ne
     * izmisljujemo); vir po datumu posodobitve. [najvec] velja za nedavno in nove.
     */
    fun <T> izberi(
        filter: Filter,
        seznam: List<T>,
        vir: (T) -> String,
        posodobljeno: (T) -> Long,
        dodano: (T) -> Long,
        priljubljen: (T) -> Boolean,
        kljuc: (T) -> String,
        najvec: Int
    ): List<T> = when (filter) {
        Filter.PRILJUBLJENE -> seznam.filter(priljubljen).distinctBy(kljuc)
        Filter.NEDAVNO -> SafeerZvrsti.najnovejse(seznam, najvec, posodobljeno, kljuc)
        Filter.NOVE -> SafeerZvrsti.najnovejse(seznam, najvec, dodano, kljuc)
        else -> seznam.filter { vir(it) == SafeerDom.vir(filter) }
            .sortedByDescending(posodobljeno).distinctBy(kljuc)
    }

    /**
     * Vir kartice za paket, ki je v F-Droid in IzzyOnDroid (lastnik 4. 11. 2026): v mrezi ena kartica - vir, iz
     * katerega je aplikacija namescena, sicer F-Droid, sicer prvi.
     */
    fun virKartice(kandidati: List<String>, namescenIz: String?): String? =
        namescenIz?.takeIf { it in kandidati }
            ?: kandidati.firstOrNull { it == FDroidVir.FDROID.id }
            ?: kandidati.firstOrNull()

    /**
     * Iz katerega vira je aplikacija namescena: zapisan vir namestitve te trgovine, sicer vir z enakim podpisom.
     * Null, ce ni namescena ali vira ni mogoce dolociti (npr. namescena iz Google Play) - nicesar ne ugibamo.
     */
    fun namescenIz(
        kandidati: List<String>,
        jeNamescena: Boolean,
        zapisan: String?,
        ujemaPodpis: (String) -> Boolean
    ): String? {
        if (!jeNamescena) return null
        return kandidati.firstOrNull { it == zapisan } ?: kandidati.firstOrNull(ujemaPodpis)
    }

    /**
     * Najvec kartic na zaslonu Dom naenkrat (neodvisni pregled 4. 11. 2026): filtra F-Droid in IzzyOnDroid sta
     * prej pokazala celo kazalo (tisoce kartic), z daljincem neuporabno. Vec z gumbom »Pokazi vec«.
     */
    const val NA_STRAN = 60

    /** Prikazani del seznama; [prikazano] raste po [NA_STRAN]. */
    fun <T> stran(seznam: List<T>, prikazano: Int): List<T> =
        seznam.take(prikazano.coerceAtLeast(NA_STRAN))

    /** Koliko po pritisku »Pokazi vec«. */
    fun vec(prikazano: Int): Int = prikazano.coerceAtLeast(NA_STRAN) + NA_STRAN

    /** Katero okno odpre namescena aplikacija v »Moje aplikacije«. */
    enum class Okno { SAFEER, ODPRT, GOOGLE, NAPRAVA }

    data class IzbiraOkna(val okno: Okno, val vir: String? = null)

    /**
     * Okno namescene aplikacije po viru namestitve (lastnik 4. 11. 2026, TV: MovieFlix iz F-Droida je odprl Googlove
     * podrobnosti s »Nalagam« in napako hkrati). Safeer izdaja; odprt vir po zapisu te trgovine ali podpisu
     * ([kandidati] = viri, ki paket imajo); Google samo s prijavo; sicer podatki z naprave (Odpri, Odstrani).
     */
    fun oknoNamescene(
        jeSafeer: Boolean,
        kandidati: List<String>,
        zapisan: String?,
        google: Boolean,
        ujemaPodpis: (String) -> Boolean
    ): IzbiraOkna {
        if (jeSafeer) return IzbiraOkna(Okno.SAFEER)
        namescenIz(kandidati, true, zapisan, ujemaPodpis)?.let { return IzbiraOkna(Okno.ODPRT, it) }
        return IzbiraOkna(if (google) Okno.GOOGLE else Okno.NAPRAVA)
    }

    /** Velikost v MB za prikaz; null, ce je ni ali je 0 (Google je za nekatere aplikacije ne pove). */
    fun megabajti(bajti: Long): String? = when {
        bajti <= 0 -> null
        bajti < 1024 * 1024 -> "< 1 MB"
        else -> "${bajti / (1024 * 1024)} MB"
    }

    /** Kljuc vrstice mreze po vsebini (kljuci elementov), ne po indeksu. */
    fun kljucVrstice(kljuci: List<String>): String = "v:" + kljuci.joinToString("|")

    /** Kaj kartica pokaze: slika iz vira, ikona namescenega paketa, znak Safeer (samo nase) ali zacetnica. */
    enum class Ikona { URL, PAKET, SAFEER, CRKA }

    /**
     * Vrstni red ikon (neodvisni pregled 4. 11. 2026): URL iz vira, ce se nalozi; sicer ikona namescenega paketa;
     * sicer znak Safeer za nase aplikacije, za tuje zacetnica.
     */
    fun ikona(imaUrl: Boolean, urlNapaka: Boolean, imaPaket: Boolean, nasa: Boolean): Ikona = when {
        imaUrl && !urlNapaka -> Ikona.URL
        imaPaket -> Ikona.PAKET
        nasa -> Ikona.SAFEER
        else -> Ikona.CRKA
    }

    /**
     * Ali ima drug vir drug podpis (opozorilo v oknu). WP28 S 4. 11. 2026: Podcini.A ima v F-Droid in IzzyOnDroid
     * isti podpis razvijalca - tam opozorilo ne bi bilo res. Prazen seznam = ne vemo, ne opozarjamo.
     */
    fun drugPodpis(ta: List<String>, drug: List<String>): Boolean {
        if (ta.isEmpty() || drug.isEmpty()) return false
        val a = ta.map { it.lowercase() }.toSet()
        return drug.none { it.lowercase() in a }
    }

    /** Namescevalec Google Play: te aplikacije posodobi samo Google (s prijavo). */
    const val NAMESCEVALEC_GOOGLE = "com.android.vending"

    /** Koliko namescenih aplikacij je namestil Google Play (za opombo o prijavi v Moje in Posodobitve). */
    fun izGooglePlay(namescevalci: List<String?>): Int = namescevalci.count {
        it ==
            NAMESCEVALEC_GOOGLE
    }

    private val OBLIKE = listOf(
        "MMM d, yyyy" to Locale.US,
        "d MMM yyyy" to Locale.US,
        "d. MMM yyyy" to Locale.getDefault(),
        "d. MM. yyyy" to Locale.getDefault()
    )

    /**
     * Datum posodobitve, kot ga v besedilu pove Google Play (npr. »Oct 3, 2026«), v ms; 0, ce ga ni ali ga ni mogoce
     * prebrati. Brez datuma aplikacija Google ne steje med nedavno posodobljene (napis pri filtru to pove).
     */
    fun datumGoogle(besedilo: String?): Long {
        val b = besedilo?.trim().orEmpty()
        if (b.isEmpty()) return 0
        for ((oblika, jezik) in OBLIKE) {
            try {
                val f = SimpleDateFormat(oblika, jezik).apply { isLenient = false }
                return f.parse(b)?.time ?: continue
            } catch (_: java.text.ParseException) {}
        }
        return 0
    }
}
