/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import java.text.Normalizer

/**
 * Lupa Safeer Play Store: iskanje aplikacij po IMENU v virih Safeer in F-Droid (lastnik 3. 11. 2026). Ista pravila kot
 * lupa Safeer OS (LupaPravila v Android-tv, lupa.js v Safeer-linux): ujemanje po zacetku imena ali besede, brez naglasov
 * in velikih crk, zgodovina brez smeti. Primeri so ISTA datoteka lupa-vektorji.json (app/src/test/resources), da se
 * pravila ne razidejo. Ciste funkcije (SafeerLupaTest).
 */
object SafeerLupa {
    const val NAJVEC_ZGODOVINE = 5

    fun kljuc(beseda: String): String =
        Normalizer.normalize(beseda.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
            .replace("đ", "d").replace("ł", "l").replace("ø", "o").replace("ß", "ss")
            .replace(Regex("[^\\p{L}\\p{N}]+"), "")

    private fun besede(niz: String): List<String> =
        niz.trim().split(Regex("\\s+")).filter { it.isNotBlank() }

    /**
     * 3 = ime se zacne s poizvedbo, 2 = beseda v imenu se zacne z njo, 1 = ime brez presledkov se zacne s poizvedbo
     * brez presledkov (sele od 4 znakov), 0 = ne ujema.
     */
    fun ujemanje(ime: String, poizvedba: String): Int {
        val q = besede(poizvedba).joinToString(" ") { kljuc(it) }.trim()
        if (q.isEmpty()) return 0
        val i = besede(ime).joinToString(" ") { kljuc(it) }
        val qs = q.replace(" ", "")
        return when {
            i.startsWith(q) -> 3
            i.split(' ').any { it.startsWith(q) } -> 2
            qs.length >= 4 && i.replace(" ", "").startsWith(qs) -> 1
            else -> 0
        }
    }

    /** Najboljsi zadetki: po ujemanju, nato po imenu; brez neujemajocih; najvec [najvec]. */
    fun <T> najboljsi(
        seznam: List<T>,
        poizvedba: String,
        najvec: Int,
        ime: (T) -> String
    ): List<T> = seznam.map { it to ujemanje(ime(it), poizvedba) }.filter { it.second > 0 }
        .sortedWith(
            compareByDescending<Pair<T, Int>> { it.second }.thenBy { ime(it.first).lowercase() }
        )
        .take(najvec).map { it.first }

    private val SAMO_LOCILA = Regex("^[^\\p{L}\\p{N}&+#@\\-–]+$")
    private val NAREKOVAJ_V_BESEDI =
        Regex("[\\p{L}\\p{N}][„“”«»‚‘\"][\\p{L}\\p{N}]")
    private val VEJICA_MED_CRKAMA = Regex("\\p{L},\\p{L}")
    private val PONOVLJENA_CRKA = Regex("(\\p{L})\\1{3,}")

    /** Iskanje, ki gre v zgodovino, ali null (napol natipkano, sama locila, ponovljena crka). */
    fun zaZgodovino(niz: String): String? {
        val q = niz.trim().replace(Regex("\\s+"), " ")
        val znaki = q.filter { !it.isWhitespace() }
        val crke = znaki.count { it.isLetterOrDigit() }
        if (crke < 2 || crke * 10 < znaki.length * 6) return null
        if (q.split(' ').any { SAMO_LOCILA.matches(it) }) return null
        if (NAREKOVAJ_V_BESEDI.containsMatchIn(q) ||
            VEJICA_MED_CRKAMA.containsMatchIn(q) ||
            PONOVLJENA_CRKA.containsMatchIn(q)
        ) {
            return null
        }
        return q.take(120)
    }

    private fun kljucIskanja(q: String): String = besede(q).joinToString(" ") { kljuc(it) }

    /** Zgodovina (najnovejse prvo) brez smeti, ponovitev in zacetkov istega iskanja; najvec [najvec]. */
    fun ocistiZgodovino(seznam: List<String>, najvec: Int = NAJVEC_ZGODOVINE): List<String> {
        val ciste = seznam.mapNotNull { zaZgodovino(it) }.distinctBy { kljucIskanja(it) }
        return ciste.filter { e ->
            val k = kljucIskanja(e)
            ciste.none { f -> f !== e && kljucIskanja(f).let { it != k && it.startsWith(k) } }
        }.take(najvec)
    }

    /** Novo iskanje na vrh zgodovine; smeti se ne shranijo. */
    fun dodajVZgodovino(
        seznam: List<String>,
        niz: String,
        najvec: Int = NAJVEC_ZGODOVINE
    ): List<String> = ocistiZgodovino(listOfNotNull(zaZgodovino(niz)) + seznam, najvec)
}
