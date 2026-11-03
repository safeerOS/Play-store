/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

/**
 * Ena preverba seje Google (lastnik 3. 11. 2026, TV 4.8.5): brez prijave z lastnim racunom je AuthData samo nadomestek
 * »BOGUS« brez podatkov naprave in gplayapi pade z NullPointerException v HeaderProvider.getDefaultHeaders (izmerjeno v
 * logcatu 16:21:50 ob kliku na aplikacijo v »Moje aplikacije in igre«). Zato se brez seje gplayapi ne klice. Ciste funkcije
 * (SafeerGoogleTest).
 */
object SafeerGoogle {

    /**
     * Seja Google obstaja, ce ima privzeti racun shranjene podatke prijave (JSON AuthData) in ni anonimen: anonimne
     * prijave (delilnik zetonov) v Safeer ni (lastnik 1. 11. 2026), star anonimen racun bi ob prvem klicu padel.
     */
    fun imaSejo(authDataJson: String?, anonimen: Boolean = false): Boolean =
        !anonimen && !authDataJson.isNullOrBlank()

    /** Glava racuna v meniju: brez seje ponudi prijavo, nikoli »Anonimno / Ni na voljo« (lastnik 3. 11. 2026, 19:26). */
    enum class Glava { RACUN, PRIJAVA }

    fun glava(imaSejo: Boolean): Glava = if (imaSejo) Glava.RACUN else Glava.PRIJAVA

    /** Kaj pokaze zaslon podrobnosti aplikacije. */
    enum class Podrobnosti { GOOGLE, NAPRAVA, PRIJAVA }

    /**
     * S sejo podrobnosti iz Google Play; brez nje namescena aplikacija pokaze podatke z naprave (ime, ikona, verzija,
     * Odpri/Odstrani), nenamescena pa samo poziv k prijavi.
     */
    fun podrobnosti(imaSejo: Boolean, namescena: Boolean): Podrobnosti = when {
        imaSejo -> Podrobnosti.GOOGLE
        namescena -> Podrobnosti.NAPRAVA
        else -> Podrobnosti.PRIJAVA
    }
}
