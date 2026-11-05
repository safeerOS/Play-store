/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.paging

import com.aurora.store.data.PageResult
import java.util.concurrent.ConcurrentHashMap

/**
 * Meja ostranjevanja (pregled »zanka brez meje«, 5. 11. 2026): PageResult.hasMore je bil samo
 * items.isNotEmpty(), zato je nalaganje koncalo le ob prazni strani. Ce Trgovina vrne naslednji naslov,
 * ki je enak trenutnemu (A->A) ali se vrti (A->B->A), so se isti plakati nalagali v nedogled in pomnilnik
 * na TV je rasel; seznami s kljucem (ReviewScreen: commentId) pa se ob dvojniku sesujejo.
 * Pravilo: naslov, ki smo ga ze zahtevali, je konec; stran brez nobenega novega kljuca je konec;
 * dvojnike med stranmi odstranimo. Ciste funkcije (StraniPravilaTest).
 */
object StraniPravila {

    /** Naslednjo stran zahtevamo samo, ce naslov ni prazen in ga v tem nalaganju se nismo zahtevali. */
    fun naslovNov(naslov: String?, videniNaslovi: Set<String>): Boolean =
        !naslov.isNullOrBlank() && naslov !in videniNaslovi

    /** Elementi strani brez dvojnikov znotraj strani in brez tistih, ki so ze bili na prejsnjih straneh. */
    fun <T, K> samoNovi(elementi: List<T>, videniKljuci: Set<K>, kljuc: (T) -> K): List<T> =
        elementi.distinctBy(kljuc).filter { kljuc(it) !in videniKljuci }

    /**
     * Naslov za naslednje nalaganje skupine (cluster/bundle), ki se pripenja na obstojeco: prazen niz (konec),
     * ce zadnja stran ni prinesla nic novega ali je naslov ze bil zahtevan.
     */
    fun naslednjiNaslov(naslednji: String?, videniNaslovi: Set<String>, novih: Int): String =
        if (novih > 0 && naslovNov(naslednji, videniNaslovi)) naslednji!! else ""
}

/**
 * Stanje enega ostranjevanja (en primerek na en manualPager). Paging nalaga strani zaporedno, a na
 * Dispatchers.IO (razlicne niti), zato sistemske mnozice z varnim dostopom.
 */
class SledilnikStrani<T, K>(private val kljuc: (T) -> K) {

    private val videniNaslovi: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val videniKljuci: MutableSet<K> = ConcurrentHashMap.newKeySet()

    /** Stran 1 (tudi ob osvezitvi pagerja) zacne znova. */
    fun ponastavi() {
        videniNaslovi.clear()
        videniKljuci.clear()
    }

    /** true, ce naslov ni prazen in ga v tem ostranjevanju se nismo uspesno nalozili. */
    fun naslovNov(naslov: String?): Boolean = StraniPravila.naslovNov(naslov, videniNaslovi)

    /**
     * Naslov je nalozen. Oznacimo sele po uspesnem odgovoru: ob napaki omrezja ga ponoven poskus
     * (LoadResult.Error -> retry) zahteva znova, namesto da bi seznam koncal.
     */
    fun oznaciNaslov(naslov: String?) {
        if (!naslov.isNullOrBlank()) videniNaslovi.add(naslov)
    }

    /** Stran brez dvojnikov; stran brez nobenega novega kljuca konca ostranjevanje. */
    @Synchronized
    fun stran(elementi: List<T>): PageResult<T> {
        val novi = StraniPravila.samoNovi(elementi, videniKljuci, kljuc)
        novi.mapTo(videniKljuci, kljuc)
        return PageResult(novi, hasMore = novi.isNotEmpty())
    }
}
