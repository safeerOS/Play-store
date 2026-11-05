/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

/**
 * Gumbi okna aplikacije za vse vire (F-Droid, IzzyOnDroid, Safeer, Google Play). Lastnik 4. 11. 2026 (TV, MovieFlix
 * 2.3 = 2.3): okno namescene aplikacije je ponudilo »Najnovejsa« - ponovno namestitev iste verzije, ki je sprozila
 * sistemsko okno brez potrebe. Ciste funkcije (SafeerOknoGumbiTest).
 */
object SafeerOknoGumbi {

    enum class Gumb { NAMESTI, POSODOBI, ODPRI, ODSTRANI, ZAPRI }

    /**
     * Nenamescena: Namesti (ce jo smemo namestiti) in Zapri. Namescena: Odpri (samo z zagonskim intentom), Posodobi
     * (samo z novejso verzijo) in Odstrani (ne za to trgovino). Prvi gumb dobi fokus: Odstrani nikoli ni prvi - ce
     * pred njim ni nicesar, je prvi Zapri. [izPosodobitev] (okno odprto iz »Posodobitve«, lastnik 4. 11. 2026): z
     * novejso verzijo je prvi Posodobi - uporabnik je prisel posodobit; drugod je prvi Odpri.
     */
    fun gumbi(
        namescena: Boolean,
        posodobitev: Boolean,
        mozenNamestiti: Boolean,
        odpre: Boolean,
        lastna: Boolean,
        izPosodobitev: Boolean = false
    ): List<Gumb> {
        if (!namescena) return listOfNotNull(Gumb.NAMESTI.takeIf { mozenNamestiti }, Gumb.ZAPRI)
        val odpri = Gumb.ODPRI.takeIf { odpre }
        val posodobi = Gumb.POSODOBI.takeIf { posodobitev }
        val vrsta = if (izPosodobitev) listOf(posodobi, odpri) else listOf(odpri, posodobi)
        val spredaj = vrsta.filterNotNull().ifEmpty { listOf(Gumb.ZAPRI) }
        return if (lastna) spredaj else spredaj + Gumb.ODSTRANI
    }

    /**
     * Gumb, ki ga en nenameren OK ob prihodu v okno ne sme sproziti (TV 5. 11. 2026: prvi fokus na »Namesti« iz
     * kartice na Domu): Namesti nove aplikacije in Odstrani. Posodobi je lahko prvi (aplikacija je ze namescena,
     * lastnik 4. 11. 2026: iz »Posodobitve« je prvi Posodobi).
     */
    fun nevaren(g: Gumb): Boolean = g == Gumb.NAMESTI || g == Gumb.ODSTRANI

    /** Indeks gumba s prvim fokusom: prvi, ki ni nevaren; -1, ce takega ni (okno takrat doda Zapri s fokusom). */
    fun prviFokus(nevarni: List<Boolean>): Int = nevarni.indexOfFirst { !it }
}
