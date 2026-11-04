/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

/**
 * Varnostna pravila odprtih virov (neodvisni pregled 3. 11. 2026). Ciste funkcije (OdprtiViriPravilaTest).
 */
object OdprtiViriPravila {

    /**
     * N3: podpisan vnos (entry.json) s casovnim zigom, starejsim od zadnjega sprejetega, je vrnitev na star katalog
     * (napadalec ali zrcalo poda star, a veljavno podpisan vnos s staro ranljivo razlicico) - zavrnemo ga.
     */
    fun sprejmiZig(nov: Long, zadnji: Long?): Boolean = zadnji == null || nov >= zadnji

    /** N2: posodobitev iz vira samo, ce je aplikacijo iz tega vira namestila ta trgovina. */
    enum class Posodobitev { PONUDI, LE_POKAZI }

    fun posodobitev(zapisanVir: String?, virKataloga: String): Posodobitev =
        if (zapisanVir == virKataloga) Posodobitev.PONUDI else Posodobitev.LE_POKAZI

    /**
     * N6: isti paket v vec virih - zapisan vir namestitve, sicer vir, cigar podpis se ujema z namesceno aplikacijo,
     * sicer prvi (vrstni red virov).
     */
    fun izberiVir(
        kandidati: List<String>,
        zapisan: String?,
        ujemaPodpis: (String) -> Boolean
    ): String? = kandidati.firstOrNull { it == zapisan } ?: kandidati.firstOrNull(ujemaPodpis)
        ?: kandidati.firstOrNull()

    /**
     * Posodobitev paketa, ki je novejsi v vec virih (neodvisni pregled 4. 11. 2026): prej je zanka obdrzala prvi
     * vir (F-Droid, le pokazi) in preskocila IzzyOnDroid, iz katerega je bila aplikacija namescena. Zdaj izbira po
     * [izberiVir] - zapisan vir namestitve (PONUDI) zmaga nad drugimi (LE_POKAZI).
     * Neodvisni pregled 4. 11. 2026 09:10: klicatelj je podal { true } in izberiVir ob neujemanju vrne prvi vir. Zdaj
     * pridejo v izbor SAMO viri, katerih podpis se ujema z namesceno aplikacijo ([podpisPosodobitve]) - tudi zapisan
     * vir namestitve s tujim podpisom ne (zamenjan kljuc ali podtaknjen vnos); ce se ne ujema noben, posodobitve ni.
     */
    fun <T> izberiPosodobitev(
        kandidati: List<T>,
        vir: (T) -> String,
        zapisan: String?,
        ujemaPodpis: (T) -> Boolean
    ): T? {
        val ujemajoci = kandidati.filter(ujemaPodpis)
        val izbran = izberiVir(ujemajoci.map(vir), zapisan) { true } ?: return null
        return ujemajoci.firstOrNull { vir(it) == izbran }
    }

    /**
     * Ali posodobitev iz kazala ([izKazala], SHA-256 potrdil podpisnikov) podpise isti kljuc kot namesceno aplikacijo
     * ([namescena]). Prazen nabor podpisov namescene aplikacije pomeni »ne vem« - to ni ujemanje.
     */
    fun podpisPosodobitve(namescena: Set<String>, izKazala: List<String>): Boolean {
        val kazalo = izKazala.map { it.lowercase() }.toSet()
        return namescena.any { it.lowercase() in kazalo }
    }

    /**
     * Ali okno aplikacije iz odprtega vira ponudi namestitev ali posodobitev (tedenski pregled 4. 11. 2026): prej je
     * FDroidVir.istiPodpis prazen nabor podpisov stel kot ujemanje - namescena aplikacija, katere podpisa ni bilo
     * mogoce prebrati, je dobila posodobitev iz poljubnega vira. Nenamescena aplikacija ([jeNamescena] = false) se
     * lahko namesti; namescena samo, ce se podpis ujema ([podpisPosodobitve], neznan podpis ni ujemanje).
     */
    fun istiVir(jeNamescena: Boolean, namescena: Set<String>, izKazala: List<String>): Boolean =
        !jeNamescena || podpisPosodobitve(namescena, izKazala)
}

/**
 * N4: tok, ki prekine branje, ko je prebranih vec kot [najvec] bajtov (kazalo ali APK vecji od velikosti iz
 * podpisanega vnosa - zrcalo bi sicer lahko napolnilo disk). [najvec] <= 0 pomeni brez omejitve.
 */
class OmejenTok(vhod: InputStream, private val najvec: Long) : FilterInputStream(vhod) {
    var prebrano = 0L
        private set

    private fun steje(n: Int): Int {
        if (n > 0) {
            prebrano += n
            if (najvec > 0 && prebrano > najvec) {
                throw IOException("preneseno vec od pricakovane velikosti ($najvec B)")
            }
        }
        return n
    }

    override fun read(): Int {
        val b = super.read()
        if (b >= 0) steje(1)
        return b
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int = steje(super.read(b, off, len))
}
