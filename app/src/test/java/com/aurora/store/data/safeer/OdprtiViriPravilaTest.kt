/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayInputStream
import java.io.IOException
import org.junit.Assert.assertThrows
import org.junit.Test

/** Varnostna pravila odprtih virov (neodvisni pregled 3. 11. 2026, N2, N3, N4, N6). */
class OdprtiViriPravilaTest {

    @Test
    fun starejsiVnosJeZavrnjen() {
        assertThat(OdprtiViriPravila.sprejmiZig(100, null)).isTrue()
        assertThat(OdprtiViriPravila.sprejmiZig(100, 100)).isTrue()
        assertThat(OdprtiViriPravila.sprejmiZig(101, 100)).isTrue()
        assertThat(OdprtiViriPravila.sprejmiZig(99, 100)).isFalse()
    }

    @Test
    fun prenosVecjiOdPricakovanegaSePrekine() {
        val ok = OmejenTok(ByteArrayInputStream(ByteArray(10)), 10)
        assertThat(ok.readBytes().size).isEqualTo(10)
        val prevec = OmejenTok(ByteArrayInputStream(ByteArray(11)), 10)
        assertThrows(IOException::class.java) { prevec.readBytes() }
        val enPoEn = OmejenTok(ByteArrayInputStream(ByteArray(3)), 2)
        enPoEn.read()
        enPoEn.read()
        assertThrows(IOException::class.java) { enPoEn.read() }
        // Brez znane velikosti ni omejitve.
        assertThat(OmejenTok(ByteArrayInputStream(ByteArray(50)), 0).readBytes().size).isEqualTo(50)
    }

    @Test
    fun posodobitevSamoIzVira() {
        assertThat(OdprtiViriPravila.posodobitev("izzy", "izzy"))
            .isEqualTo(OdprtiViriPravila.Posodobitev.PONUDI)
        assertThat(OdprtiViriPravila.posodobitev("fdroid", "izzy"))
            .isEqualTo(OdprtiViriPravila.Posodobitev.LE_POKAZI)
        // Ni namestila ta trgovina: samo pokazemo.
        assertThat(OdprtiViriPravila.posodobitev(null, "fdroid"))
            .isEqualTo(OdprtiViriPravila.Posodobitev.LE_POKAZI)
    }

    @Test
    fun virPriIstemPaketu() {
        val viri = listOf("fdroid", "izzy")
        assertThat(OdprtiViriPravila.izberiVir(viri, "izzy") { false }).isEqualTo("izzy")
        assertThat(OdprtiViriPravila.izberiVir(viri, null) { it == "izzy" }).isEqualTo("izzy")
        assertThat(OdprtiViriPravila.izberiVir(viri, null) { false }).isEqualTo("fdroid")
        assertThat(OdprtiViriPravila.izberiVir(emptyList(), null) { true }).isNull()
    }

    @Test
    fun posodobitevSamoZIstimPodpisom() {
        // Neodvisni pregled 4. 11. 2026 09:10: zapisan vir namestitve s tujim podpisom ne zmaga - vzame se vir z
        // ujemajocim podpisom, brez ujemanja pa posodobitve ni (prej: prvi vir ne glede na podpis).
        val k = listOf("fdroid" to "aa11", "izzy" to "bb22")
        val namescena = setOf("AA11")
        val podpis: (Pair<String, String>) -> Boolean = {
            OdprtiViriPravila.podpisPosodobitve(namescena, listOf(it.second))
        }
        assertThat(OdprtiViriPravila.izberiPosodobitev(k, { it.first }, "izzy", podpis)?.first)
            .isEqualTo("fdroid")
        assertThat(OdprtiViriPravila.izberiPosodobitev(k, { it.first }, "izzy") { false }).isNull()
        assertThat(OdprtiViriPravila.izberiPosodobitev(k, { it.first }, null) { false }).isNull()
        assertThat(OdprtiViriPravila.podpisPosodobitve(setOf("AA11"), listOf("x", "aa11"))).isTrue()
        assertThat(OdprtiViriPravila.podpisPosodobitve(setOf("AA11"), listOf("bb22"))).isFalse()
        // Podpisa namescene aplikacije ni bilo mogoce prebrati: »ne vem« ni ujemanje.
        assertThat(OdprtiViriPravila.podpisPosodobitve(emptySet(), listOf("aa11"))).isFalse()
    }

    @Test
    fun oknoSamoIzIstegaVira() {
        // Tedenski pregled 4. 11. 2026: prej je prazen nabor podpisov namescene aplikacije stel kot ujemanje.
        val izKazala = listOf("aa11", "BB22")
        assertThat(OdprtiViriPravila.istiVir(false, emptySet(), izKazala)).isTrue()
        assertThat(OdprtiViriPravila.istiVir(true, setOf("bb22"), izKazala)).isTrue()
        assertThat(OdprtiViriPravila.istiVir(true, setOf("cc33"), izKazala)).isFalse()
        // Namescena, podpisa ni bilo mogoce prebrati: ni ujemanje.
        assertThat(OdprtiViriPravila.istiVir(true, emptySet(), izKazala)).isFalse()
        // Kazalo brez podpisnikov: ni ujemanje.
        assertThat(OdprtiViriPravila.istiVir(true, setOf("aa11"), emptyList())).isFalse()
    }
}
