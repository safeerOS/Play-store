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

    /** Filtri po vrsti; Google Play samo s prijavo. */
    fun filtri(google: Boolean): List<Filter> =
        Filter.entries.filter { it != Filter.GOOGLE || google }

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
