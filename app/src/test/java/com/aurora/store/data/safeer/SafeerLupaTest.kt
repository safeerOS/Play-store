/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test

/**
 * Lupa Safeer Play Store proti skupnim primerom lupa-vektorji.json (ista datoteka kot Android-tv in Safeer-linux,
 * 3. 11. 2026): ujemanje po imenu in zgodovina.
 */
class SafeerLupaTest {

    private val v: JsonObject = Json.parseToJsonElement(
        javaClass.classLoader!!.getResource("lupa-vektorji.json")!!.readText()
    ).jsonObject

    private fun primeri(k: String): List<JsonObject> = v[k]!!.jsonArray.map { it.jsonObject }
    private fun niz(e: JsonElement?): String? =
        if (e == null || e is JsonNull) null else e.jsonPrimitive.content
    private fun nizi(e: JsonElement?): List<String> = (e as JsonArray).map { niz(it)!! }

    @Test
    fun ujemanjeKotLupaSafeerOs() {
        val p = primeri("ujemanje")
        assertThat(p).isNotEmpty()
        for (o in p) {
            val ime = niz(o["ime"])!!
            val q = niz(o["q"])!!
            assertWithMessage("$ime / $q").that(SafeerLupa.ujemanje(ime, q))
                .isEqualTo(o["ocena"]!!.jsonPrimitive.int)
        }
    }

    @Test
    fun zgodovinaKotLupaSafeerOs() {
        for (o in primeri("za_zgodovino")) {
            assertThat(SafeerLupa.zaZgodovino(niz(o["niz"])!!)).isEqualTo(niz(o["izid"]))
        }
        for (o in primeri("ocisti_zgodovino")) {
            assertThat(
                SafeerLupa.ocistiZgodovino(nizi(o["vhod"]), o["najvec"]!!.jsonPrimitive.int)
            ).isEqualTo(nizi(o["izid"]))
        }
        for (o in primeri("dodaj_v_zgodovino")) {
            assertThat(SafeerLupa.dodajVZgodovino(nizi(o["seznam"]), niz(o["niz"])!!))
                .isEqualTo(nizi(o["izid"]))
        }
    }

    @Test
    fun iskanjePoImenuNajdeVlc() {
        // Izmerjeno na TV 3. 11. 2026: lupe brez seje Google ni bilo, »VLC« ni nasel nicesar.
        val imena = listOf("Reverb", "VLC", "Podcini", "AgePony: Encrypt & Sign", "Since Us")
        assertThat(SafeerLupa.najboljsi(imena, "vlc", 10) { it }).containsExactly("VLC")
        assertThat(SafeerLupa.najboljsi(imena, "enc", 10) { it })
            .containsExactly("AgePony: Encrypt & Sign")
        assertThat(SafeerLupa.najboljsi(imena, "", 10) { it }).isEmpty()
    }

    @Test
    fun kljuciImenEnakoKotUjemanje() {
        // N8: kljuci imen, izracunani enkrat, dajo isto oceno kot ujemanje za vse skupne primere.
        for (o in primeri("ujemanje")) {
            val ime = niz(o["ime"])!!
            val q = niz(o["q"])!!
            assertThat(SafeerLupa.ujemanjeKljuca(SafeerLupa.kljucImena(ime), q))
                .isEqualTo(SafeerLupa.ujemanje(ime, q))
        }
        val imena = listOf("VLC", "Reverb", "VlcFreemote")
        assertThat(
            SafeerLupa.najboljsiPoKljucih(
                imena,
                imena.map {
                    SafeerLupa.kljucImena(it)
                },
                "vlc",
                5
            ) { it }
        ).containsExactly("VLC", "VlcFreemote").inOrder()
    }
}
