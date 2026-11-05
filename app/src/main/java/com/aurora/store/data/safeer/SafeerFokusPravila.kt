/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

/**
 * En pokazatelj fokusa na element (lastnik 5. 11. 2026, TV: gumb »Nove« je imel zunanji zeleni obroc
 * SafeerFokusOkvir in svoj bel rob s polnilom - dva okvirja). Elementi z lastnim slogom fokusa (SafeerGumb,
 * iskalno polje) se prijavijo, okvir trgovine okrog njih ne rise. Ciste funkcije (SafeerFokusPravilaTest).
 */
object SafeerFokusPravila {

    /** Delez sirine zaslona, nad katerim okvir ne rise (vsebnik cez skoraj ves zaslon ni element). */
    const val NAJVEC_SIRINE = 0.90f

    /**
     * Ali okvir trgovine narise obroc: samo pri upravljanju s tipkami, ko ima okno fokus (za odprtim oknom
     * aplikacije ne, lastnik 4. 11. 2026), ko fokusa nima noben element z lastnim
     * pokazateljem, in za element razumne velikosti.
     */
    fun risiOkvir(
        tipke: Boolean,
        oknoZFokusom: Boolean,
        lastnihSFokusom: Int,
        sirina: Float,
        visina: Float,
        sirinaZaslona: Float,
        najmanj: Float
    ): Boolean = tipke &&
        oknoZFokusom &&
        lastnihSFokusom <= 0 &&
        sirina < sirinaZaslona * NAJVEC_SIRINE &&
        sirina >= najmanj &&
        visina >= najmanj

    /**
     * Celica nad celico [i], [j] v mrezi z dolzinami vrstic [dolzine]: isti stolpec v vrsti nad, ce je ta krajsa,
     * njen zadnji element; null v prvi vrsti. TV 5. 11. 2026: GOR iz druge vrste je skocil na »Vec« zgoraj desno.
     */
    fun zgoraj(dolzine: List<Int>, i: Int, j: Int): Pair<Int, Int>? {
        if (i <= 0 || i - 1 >= dolzine.size) return null
        val n = dolzine[i - 1]
        if (n <= 0) return null
        return (i - 1) to minOf(j, n - 1)
    }

    /** Stevec elementov z lastnim fokusom ob spremembi fokusa enega od njih (nikoli pod 0). */
    fun stevec(stevec: Int, prej: Boolean, zdaj: Boolean): Int = when {
        prej == zdaj -> stevec
        zdaj -> stevec + 1
        else -> (stevec - 1).coerceAtLeast(0)
    }
}
