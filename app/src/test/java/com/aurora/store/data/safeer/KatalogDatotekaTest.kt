/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Katalog na disku: vrstica na aplikacijo, v pomnilniku samo povzetki (3. 11. 2026). */
class KatalogDatotekaTest {

    private val vlc = KatalogDatoteka.Aplikacija(
        paket = "org.videolan.vlc",
        ime = "VLC",
        opis = "Predvajalnik",
        zvrsti = listOf("Multimedia", "Local Media Player"),
        ikona = "/org.videolan.vlc/icon.png",
        posodobljeno = 20,
        dodano = 10,
        verzija = "3.7.2",
        verzijaKoda = 13070200,
        datoteka = "/org.videolan.vlc_13070200.apk",
        sha256 = "ab",
        velikost = 47,
        podpisniki = listOf("cd"),
        opozorila = listOf("NonFreeNet"),
        vir = "izzy"
    )

    private fun vrstice() = sequenceOf(
        KatalogDatoteka.glava(KatalogDatoteka.Glava(zig = 5, zvrsti = mapOf("Games" to "Igre"))),
        KatalogDatoteka.vrstica(vlc),
        KatalogDatoteka.vrstica(vlc.copy(paket = "org.xbmc.kodi", ime = "Kodi"))
    )

    @Test
    fun vrsticaZacnePaketomInSePrebereNazaj() {
        val v = KatalogDatoteka.vrstica(vlc)
        assertThat(KatalogDatoteka.paket(v)).isEqualTo("org.videolan.vlc")
        assertThat(KatalogDatoteka.preberiAplikacijo(v)).isEqualTo(vlc)
        assertThat(
            KatalogDatoteka.paket(KatalogDatoteka.glava(KatalogDatoteka.Glava(zig = 1)))
        ).isNull()
    }

    @Test
    fun povzetkiBrezPodrobnostiInGlave() {
        val p = KatalogDatoteka.povzetki(vrstice())
        assertThat(
            p.map {
                it.paket
            }
        ).containsExactly("org.videolan.vlc", "org.xbmc.kodi").inOrder()
        assertThat(p[0]).isEqualTo(
            KatalogDatoteka.Povzetek(
                "org.videolan.vlc",
                "VLC",
                vlc.zvrsti,
                vlc.ikona,
                20,
                10,
                "izzy"
            )
        )
        // Iste zvrsti so en niz v pomnilniku.
        assertThat(p[0].zvrsti[0]).isSameInstanceAs(p[1].zvrsti[0])
        assertThat(
            KatalogDatoteka.preberiGlavo(vrstice().first()).zvrsti
        ).containsEntry("Games", "Igre")
    }

    @Test
    fun najdiPrebereSamoIskanoAplikacijo() {
        assertThat(KatalogDatoteka.najdi(vrstice(), "org.xbmc.kodi")?.ime).isEqualTo("Kodi")
        assertThat(KatalogDatoteka.najdi(vrstice(), "org.xbmc")).isNull()
    }

    @Test
    fun pokvarjenaVrsticaSePreskoci() {
        // N1: vzporedno pisanje je pustilo odrezano vrstico; prej je SerializationException sesul trgovino.
        val vrstice = vrstice() + sequenceOf("{\"p\":\"org.videolan.vlc\",\"i\":\"VL")
        assertThat(KatalogDatoteka.povzetki(vrstice).map { it.paket })
            .containsExactly("org.videolan.vlc", "org.xbmc.kodi")
        val odrezana = sequenceOf("{\"p\":\"org.videolan.vlc\",\"i")
        assertThat(KatalogDatoteka.najdi(odrezana, "org.videolan.vlc")).isNull()
        assertThat(KatalogDatoteka.aplikacije(vrstice) { it == "org.videolan.vlc" }).hasSize(1)
    }
}
