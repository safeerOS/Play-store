/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.paging

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Meja ostranjevanja: ponovljen naslov ali stran brez novih elementov konca nalaganje (pregled 5. 11. 2026). */
class StraniPravilaTest {

    /** Stran Trgovine: elementi in naslov naslednje strani. */
    private data class Stran(val elementi: List<String>, val naslednji: String)

    /**
     * Nalaganje, kot ga delajo StreamBrowseViewModel, ExpandedStreamBrowseViewModel in ReviewViewModel:
     * stran 1, nato naslednji naslov, dokler je hasMore. Meja 100 strani ujame zanko brez konca.
     */
    private fun nalozi(prva: Stran, viri: Map<String, Stran>): Pair<List<String>, Int> {
        val sledilnik = SledilnikStrani<String, String> { it }
        var naslov = ""
        val vsi = mutableListOf<String>()
        var stevilka = 1
        while (stevilka <= MEJA) {
            val elementi = if (stevilka == 1) {
                sledilnik.ponastavi()
                naslov = prva.naslednji
                prva.elementi
            } else if (sledilnik.naslovNov(naslov)) {
                val stran = viri.getValue(naslov)
                sledilnik.oznaciNaslov(naslov)
                naslov = stran.naslednji
                stran.elementi
            } else {
                emptyList()
            }
            val rezultat = sledilnik.stran(elementi)
            vsi += rezultat.items
            if (!rezultat.hasMore) break
            stevilka++
        }
        return vsi to stevilka
    }

    @Test
    fun naslovEnakTrenutnemu() {
        // A -> A: Trgovina za stran A vrne spet naslov A
        val (vsi, strani) = nalozi(
            Stran(listOf("p1", "p2"), "A"),
            mapOf("A" to Stran(listOf("p3", "p4"), "A"))
        )
        assertThat(strani).isLessThan(MEJA)
        assertThat(vsi).containsExactly("p1", "p2", "p3", "p4").inOrder()
    }

    @Test
    fun krogNaslovov() {
        // A -> B -> A
        val (vsi, strani) = nalozi(
            Stran(listOf("p1"), "A"),
            mapOf(
                "A" to Stran(listOf("p2"), "B"),
                "B" to Stran(listOf("p3"), "A")
            )
        )
        assertThat(strani).isLessThan(MEJA)
        assertThat(vsi).containsExactly("p1", "p2", "p3").inOrder()
    }

    @Test
    fun stranBrezNovihJeKonec() {
        // vsak naslov je nov, vsebina pa vedno ista: brez meje bi bil seznam neskoncen
        val viri = (1..MEJA + 5).associate { "N$it" to Stran(listOf("p1", "p2"), "N${it + 1}") }
        val (vsi, strani) = nalozi(Stran(listOf("p1", "p2"), "N1"), viri)
        assertThat(strani).isLessThan(MEJA)
        assertThat(vsi).containsExactly("p1", "p2").inOrder()
    }

    @Test
    fun dvojnikiMedStranmiOdstranjeni() {
        // ReviewScreen ima kljuc commentId: dvojnik v seznamu bi ga sesul
        val (vsi, _) = nalozi(
            Stran(listOf("p1", "p2"), "A"),
            mapOf("A" to Stran(listOf("p2", "p3", "p3"), ""))
        )
        assertThat(vsi).containsExactly("p1", "p2", "p3").inOrder()
    }

    @Test
    fun obicajnoOstranjevanjeNespremenjeno() {
        val (vsi, _) = nalozi(
            Stran(listOf("p1"), "A"),
            mapOf("A" to Stran(listOf("p2"), "B"), "B" to Stran(listOf("p3"), ""))
        )
        assertThat(vsi).containsExactly("p1", "p2", "p3").inOrder()
    }

    @Test
    fun napakaNeOznaciNaslova() {
        // naslov oznacimo sele po uspesnem odgovoru: ponoven poskus po napaki omrezja ga zahteva znova
        val sledilnik = SledilnikStrani<String, String> { it }
        assertThat(sledilnik.naslovNov("A")).isTrue()
        assertThat(sledilnik.naslovNov("A")).isTrue()
        sledilnik.oznaciNaslov("A")
        assertThat(sledilnik.naslovNov("A")).isFalse()
        assertThat(sledilnik.naslovNov("")).isFalse()
        assertThat(sledilnik.naslovNov(null)).isFalse()
    }

    @Test
    fun naslednjiNaslovSkupine() {
        // skupine (cluster), ki se pripenjajo: CategoryStream, DevProfile, Stream, TopChart, AppDetails
        assertThat(StraniPravila.naslednjiNaslov("B", setOf("A"), 2)).isEqualTo("B")
        assertThat(StraniPravila.naslednjiNaslov("A", setOf("A"), 2)).isEmpty()
        assertThat(StraniPravila.naslednjiNaslov("A", setOf("A", "B"), 1)).isEmpty()
        assertThat(StraniPravila.naslednjiNaslov("C", setOf("A"), 0)).isEmpty()
        assertThat(StraniPravila.naslednjiNaslov(null, emptySet(), 3)).isEmpty()
        assertThat(StraniPravila.samoNovi(listOf("a", "b", "b", "c"), setOf("a")) { it })
            .containsExactly("b", "c").inOrder()
    }

    private companion object {
        const val MEJA = 100
    }
}
