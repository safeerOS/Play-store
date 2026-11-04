/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.aurora.store.data.safeer.SafeerDom.Filter
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Dom: filtri in vir seznama (lastnik 4. 11. 2026). */
class SafeerDomTest {

    private data class E(
        val k: String,
        val vir: String,
        val t: Long,
        val n: Long,
        val pr: Boolean = false
    )

    private val vse = listOf(
        E("vlc", "fdroid", 30, 5, pr = true),
        E("pulse", "izzy", 50, 40),
        E("claude", "google", 40, 0, pr = true),
        E("os", "safeer", 10, 0),
        E("brez", "google", 0, 0)
    )

    private fun izberi(f: Filter, s: List<E> = vse) =
        SafeerDom.izberi(f, s, { it.vir }, { it.t }, { it.n }, { it.pr }, { it.k }, 10).map { it.k }

    @Test
    fun filtriSGooglomInBrez() {
        assertThat(SafeerDom.filtri(false)).doesNotContain(Filter.GOOGLE)
        assertThat(SafeerDom.filtri(true).last()).isEqualTo(Filter.GOOGLE)
        assertThat(SafeerDom.filtri(true).take(3))
            .containsExactly(Filter.PRILJUBLJENE, Filter.NEDAVNO, Filter.NOVE).inOrder()
        assertThat(SafeerDom.privzeti(true)).isEqualTo(Filter.PRILJUBLJENE)
        assertThat(SafeerDom.privzeti(false)).isEqualTo(Filter.NEDAVNO)
    }

    @Test
    fun seznamPoFiltru() {
        assertThat(izberi(Filter.PRILJUBLJENE)).containsExactly("vlc", "claude")
        // Nedavno: Google steje, ce ima datum; brez datuma ne (nic izmisljenega).
        assertThat(izberi(Filter.NEDAVNO)).containsExactly("pulse", "claude", "vlc", "os").inOrder()
        assertThat(izberi(Filter.NOVE)).containsExactly("pulse", "vlc").inOrder()
        assertThat(izberi(Filter.GOOGLE)).containsExactly("claude", "brez").inOrder()
        assertThat(izberi(Filter.IZZY)).containsExactly("pulse")
        assertThat(izberi(Filter.SAFEER)).containsExactly("os")
        // Brez prijave ni elementov Google: stetje samo odprtih virov in Safeer.
        val brezGoogla = vse.filter { it.vir != "google" }
        assertThat(
            izberi(Filter.NEDAVNO, brezGoogla)
        ).containsExactly("pulse", "vlc", "os").inOrder()
    }

    @Test
    fun datumIzGooglePlay() {
        assertThat(SafeerDom.datumGoogle("Oct 3, 2026")).isGreaterThan(0L)
        assertThat(SafeerDom.datumGoogle("")).isEqualTo(0L)
        assertThat(SafeerDom.datumGoogle(null)).isEqualTo(0L)
        assertThat(SafeerDom.datumGoogle("vceraj")).isEqualTo(0L)
    }

    @Test
    fun steviloIzGooglePlay() {
        // Opomba o prijavi samo za aplikacije, ki jih je namestil Google Play (ne F-Droid, ne adb).
        assertThat(
            SafeerDom.izGooglePlay(
                listOf("com.android.vending", null, "org.fdroid.fdroid", "com.android.vending")
            )
        ).isEqualTo(2)
        assertThat(SafeerDom.izGooglePlay(listOf(null, "com.android.shell"))).isEqualTo(0)
    }

    @Test
    fun enaKarticaZaDvojnika() {
        val oba = listOf("izzy", "fdroid")
        // Ni namescena: F-Droid ima prednost ne glede na vrstni red.
        assertThat(SafeerDom.virKartice(oba, null)).isEqualTo("fdroid")
        // Namescena iz IzzyOnDroid: kartica kaze ta vir.
        assertThat(SafeerDom.virKartice(oba, "izzy")).isEqualTo("izzy")
        // Vir, ki ga ni med kandidati, ne velja.
        assertThat(SafeerDom.virKartice(oba, "google")).isEqualTo("fdroid")
        assertThat(SafeerDom.virKartice(listOf("izzy"), null)).isEqualTo("izzy")
    }

    @Test
    fun namescenIzPoZapisuInPodpisu() {
        val oba = listOf("fdroid", "izzy")
        assertThat(SafeerDom.namescenIz(oba, false, "izzy") { true }).isNull()
        assertThat(SafeerDom.namescenIz(oba, true, "izzy") { it == "fdroid" }).isEqualTo("izzy")
        assertThat(SafeerDom.namescenIz(oba, true, null) { it == "izzy" }).isEqualTo("izzy")
        // Namescena, a podpis ne ustreza nobenemu viru (npr. iz Google Play): vira ne ugibamo.
        assertThat(SafeerDom.namescenIz(oba, true, null) { false }).isNull()
    }

    @Test
    fun vrstniRedIkon() {
        // URL iz vira, ce se nalozi.
        assertThat(SafeerDom.ikona(true, false, true, true)).isEqualTo(SafeerDom.Ikona.URL)
        // URL pade: ikona namescenega paketa (prej Drawable v Coil -> napaka -> crka).
        assertThat(SafeerDom.ikona(true, true, true, false)).isEqualTo(SafeerDom.Ikona.PAKET)
        // Safeer aplikacija brez URL (Dom), namescena: ikona paketa.
        assertThat(SafeerDom.ikona(false, false, true, true)).isEqualTo(SafeerDom.Ikona.PAKET)
        assertThat(SafeerDom.ikona(false, false, false, true)).isEqualTo(SafeerDom.Ikona.SAFEER)
        assertThat(SafeerDom.ikona(false, false, false, false)).isEqualTo(SafeerDom.Ikona.CRKA)
        assertThat(SafeerDom.ikona(true, true, false, false)).isEqualTo(SafeerDom.Ikona.CRKA)
    }

    @Test
    fun kljucVrsticePoVsebini() {
        // Ista vrstica (indeks 0) z drugimi aplikacijami mora imeti drug kljuc, sicer fokus ostane na mestu.
        assertThat(SafeerDom.kljucVrstice(listOf("fdroid:a", "fdroid:b")))
            .isNotEqualTo(SafeerDom.kljucVrstice(listOf("izzy:c", "izzy:d")))
        val ena = listOf("fdroid:a")
        assertThat(SafeerDom.kljucVrstice(ena)).isEqualTo(SafeerDom.kljucVrstice(ena))
    }

    @Test
    fun stranFiltra() {
        val vse = (1..4500).toList()
        // Filter vira (F-Droid ~4500 aplikacij) pokaze najprej 60, nato po 60 vec.
        assertThat(SafeerDom.stran(vse, SafeerDom.NA_STRAN)).hasSize(60)
        assertThat(SafeerDom.stran(vse, SafeerDom.vec(SafeerDom.NA_STRAN))).hasSize(120)
        assertThat(SafeerDom.stran(vse, 0)).hasSize(60)
        assertThat(SafeerDom.stran((1..10).toList(), SafeerDom.NA_STRAN)).hasSize(10)
    }

    @Test
    fun opozoriloSamoZaDrugPodpis() {
        assertThat(SafeerDom.drugPodpis(listOf("AA11"), listOf("bb22"))).isTrue()
        // Isti podpis razvijalca v obeh virih (npr. Podcini.A): brez opozorila.
        assertThat(SafeerDom.drugPodpis(listOf("AA11"), listOf("aa11"))).isFalse()
        assertThat(SafeerDom.drugPodpis(emptyList(), listOf("bb22"))).isFalse()
    }

    @Test
    fun posodobitevIzViraNamestitve() {
        // Namesceno iz IzzyOnDroid, novejse v obeh: ponudi se IzzyOnDroid (prej F-Droid, le pokazi).
        val k = listOf("fdroid" to 2, "izzy" to 3)
        val izbran = OdprtiViriPravila.izberiPosodobitev(k, { it.first }, "izzy") { true }
        assertThat(izbran?.first).isEqualTo("izzy")
        assertThat(OdprtiViriPravila.posodobitev("izzy", izbran!!.first))
            .isEqualTo(OdprtiViriPravila.Posodobitev.PONUDI)
        // Ni zapisa: vir z ujemajocim podpisom; brez ujemanja posodobitve ni (neodvisni pregled 4. 11. 2026 09:10).
        val pravila = OdprtiViriPravila
        val poPodpisu = pravila.izberiPosodobitev(k, { it.first }, null) { it.first == "izzy" }
        assertThat(poPodpisu?.first).isEqualTo("izzy")
        assertThat(OdprtiViriPravila.izberiPosodobitev(k, { it.first }, null) { false }).isNull()
        val prazno = emptyList<Pair<String, Int>>()
        assertThat(pravila.izberiPosodobitev(prazno, { it.first }, null) { true }).isNull()
    }

    @Test
    fun priljubljenaPoPaketu() {
        // Star zapis »fdroid:vlc« velja tudi, ko kartica kaze IzzyOnDroid.
        val stari = setOf("fdroid:org.videolan.vlc")
        assertThat(SafeerZvrsti.priljubljenaOdprta(stari, "org.videolan.vlc")).isTrue()
        assertThat(SafeerZvrsti.priljubljenaOdprta(stari, "org.videolan")).isFalse()
        // Odstranitev pobrise vse oblike, dodajanje zapise samo paket.
        val oba = stari + "izzy:org.videolan.vlc"
        assertThat(SafeerZvrsti.preklopiOdprto(oba, "org.videolan.vlc")).isEmpty()
        assertThat(SafeerZvrsti.preklopiOdprto(emptySet(), "a.b")).containsExactly("a.b")
    }

    @Test
    fun filtriBrezSafeer() {
        // TV 4. 11. 2026: brez filtra Safeer je Google Play v isti vrstici kot Priljubljene.
        assertThat(SafeerDom.filtri(false)).doesNotContain(Filter.SAFEER)
        assertThat(SafeerDom.filtri(true)).doesNotContain(Filter.SAFEER)
        assertThat(SafeerDom.filtri(true)).containsExactly(
            Filter.PRILJUBLJENE,
            Filter.NEDAVNO,
            Filter.NOVE,
            Filter.FDROID,
            Filter.IZZY,
            Filter.GOOGLE
        ).inOrder()
    }

    @Test
    fun oknoNamesceneAplikacije() {
        val ok = SafeerDom.Okno.ODPRT
        // MovieFlix: zapis te trgovine F-Droid -> okno F-Droid, tudi s prijavo v Google.
        assertThat(SafeerDom.oknoNamescene(false, listOf("fdroid"), "fdroid", true) { false })
            .isEqualTo(SafeerDom.IzbiraOkna(ok, "fdroid"))
        // Brez zapisa: vir z ujemajocim podpisom.
        val oba = listOf("fdroid", "izzy")
        assertThat(SafeerDom.oknoNamescene(false, oba, null, true) { it == "izzy" })
            .isEqualTo(SafeerDom.IzbiraOkna(ok, "izzy"))
        // Safeer izdaja ima prednost.
        assertThat(SafeerDom.oknoNamescene(true, listOf("fdroid"), "fdroid", true) { true }.okno)
            .isEqualTo(SafeerDom.Okno.SAFEER)
        // Paket je v kazalu, podpis pa drug in ni zapisa: ne ugibamo odprtega vira.
        assertThat(SafeerDom.oknoNamescene(false, listOf("fdroid"), null, true) { false }.okno)
            .isEqualTo(SafeerDom.Okno.GOOGLE)
        assertThat(SafeerDom.oknoNamescene(false, listOf("fdroid"), null, false) { false }.okno)
            .isEqualTo(SafeerDom.Okno.NAPRAVA)
        // Zapisan vir, ki paketa nima vec v kazalu, ne velja.
        assertThat(SafeerDom.oknoNamescene(false, emptyList(), "izzy", false) { true }.okno)
            .isEqualTo(SafeerDom.Okno.NAPRAVA)
    }

    @Test
    fun velikostBrezNicle() {
        assertThat(SafeerDom.megabajti(0)).isNull()
        assertThat(SafeerDom.megabajti(-1)).isNull()
        assertThat(SafeerDom.megabajti(500_000)).isEqualTo("< 1 MB")
        assertThat(SafeerDom.megabajti(93L * 1024 * 1024)).isEqualTo("93 MB")
    }
}
