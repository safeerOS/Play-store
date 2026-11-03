/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Katalog odprtega vira na disku (lastnik 3. 11. 2026, zunanji pregled: ~6000 aplikacij z vsemi podatki ni sodilo v
 * pomnilnik). Ena vrstica JSON na aplikacijo; prva vrstica je glava. V pomnilniku ostane samo [Povzetek] (ime, ikona,
 * zvrsti, datumi), podrobnosti za okno, namestitev in posodobitve se preberejo z diska ([najdi]). Ciste funkcije
 * (KatalogDatotekaTest).
 */
object KatalogDatoteka {

    const val RAZLICICA = 2

    @Serializable
    data class Glava(
        val razlicica: Int = RAZLICICA,
        val zig: Long,
        val zvrsti: Map<String, String> = emptyMap(),
        val opozorila: Map<String, String> = emptyMap()
    )

    /** Vse o aplikaciji; »p« mora biti prvi kljuc (iskanje po zacetku vrstice). */
    @Serializable
    data class Aplikacija(
        @SerialName("p") val paket: String,
        @SerialName("i") val ime: String,
        @SerialName("o") val opis: String = "",
        @SerialName("z") val zvrsti: List<String> = emptyList(),
        @SerialName("k") val ikona: String? = null,
        @SerialName("t") val posodobljeno: Long = 0,
        @SerialName("n") val dodano: Long = 0,
        @SerialName("v") val verzija: String = "",
        @SerialName("c") val verzijaKoda: Long = 0,
        @SerialName("d") val datoteka: String = "",
        @SerialName("s") val sha256: String = "",
        @SerialName("b") val velikost: Long = 0,
        @SerialName("g") val podpisniki: List<String> = emptyList(),
        @SerialName("a") val opozorila: List<String> = emptyList(),
        @SerialName("r") val vir: String = "fdroid"
    )

    /** Kar je v pomnilniku za mrezo, lupo in Domov. */
    @Serializable
    data class Povzetek(
        @SerialName("p") val paket: String,
        @SerialName("i") val ime: String,
        @SerialName("z") val zvrsti: List<String> = emptyList(),
        @SerialName("k") val ikona: String? = null,
        @SerialName("t") val posodobljeno: Long = 0,
        @SerialName("n") val dodano: Long = 0,
        @SerialName("r") val vir: String = "fdroid"
    )

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun glava(g: Glava): String = json.encodeToString(Glava.serializer(), g)
    fun vrstica(a: Aplikacija): String = json.encodeToString(Aplikacija.serializer(), a)
    fun preberiGlavo(vrstica: String): Glava = json.decodeFromString(Glava.serializer(), vrstica)
    fun preberiPovzetek(vrstica: String): Povzetek =
        json.decodeFromString(Povzetek.serializer(), vrstica)
    fun preberiAplikacijo(vrstica: String): Aplikacija =
        json.decodeFromString(Aplikacija.serializer(), vrstica)

    /** Paket vrstice brez razclembe celega JSON (null, ce vrstica ni aplikacija). */
    fun paket(vrstica: String): String? {
        if (!vrstica.startsWith(ZACETEK)) return null
        val konec = vrstica.indexOf('"', ZACETEK.length)
        return if (konec > ZACETEK.length) vrstica.substring(ZACETEK.length, konec) else null
    }

    private const val ZACETEK = "{\"p\":\""

    /**
     * Vrstica, ki je ni mogoce razcleniti (pokvarjena datoteka), se preskoci - prej je SerializationException sesul
     * trgovino ob odprtju okna (neodvisni pregled 3. 11. 2026, N1).
     */
    private fun <T> varno(vrstica: String, beri: (String) -> T): T? = try {
        beri(vrstica)
    } catch (_: IllegalArgumentException) {
        null
    }

    /** Aplikacija [paket] iz vrstic kataloga (prva vrstica je glava). */
    fun najdi(vrstice: Sequence<String>, paket: String): Aplikacija? = vrstice
        .filter { paket(it) == paket }
        .firstNotNullOfOrNull { varno(it, ::preberiAplikacijo) }

    /** Aplikacije iz vrstic, ki jih je mogoce razcleniti. */
    fun aplikacije(vrstice: Sequence<String>, sprejmi: (String) -> Boolean): List<Aplikacija> =
        vrstice.filter { v -> paket(v)?.let(sprejmi) == true }
            .mapNotNull { varno(it, ::preberiAplikacijo) }
            .toList()

    /** Povzetki vseh aplikacij, zvrsti si delijo iste nize (manj pomnilnika). */
    fun povzetki(vrstice: Sequence<String>): List<Povzetek> {
        val nizi = HashMap<String, String>()
        return vrstice.filter { paket(it) != null }.mapNotNull { v ->
            varno(v, ::preberiPovzetek)?.let { p ->
                p.copy(zvrsti = p.zvrsti.map { z -> nizi.getOrPut(z) { z } })
            }
        }.toList()
    }
}
