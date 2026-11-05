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

    /** Stanje aplikacije Google v oknu Safeer (iz AppState zaledja Aurora). */
    enum class Stanje { NALAGAM, NAPAKA, NI, NAMESCENA, POSODOBITEV, PRENOS, NAMESCAM }

    enum class Dejanje {
        NAMESTI,
        POSODOBI,
        ODPRI,
        ODSTRANI,
        PREKLICI,
        DOVOLI_SHRAMBO,
        PONOVI,
        ZAPRI
    }

    /**
     * Gumbi okna Google (lastnik 3. 11. 2026, 19:25: isto okno kot F-Droid). Placljive aplikacije in nakupov v trgovini
     * ni, zato jih ne ponudimo za namestitev ali posodobitev (okno to pove). Igra z dodatnimi datotekami (OBB) najprej
     * prosi za dostop do shrambe. Namescena: isti gumbi kot v drugih oknih (SafeerOknoGumbi, lastnik 4. 11. 2026) -
     * Odpri prvi, Odstrani nikoli prvi. Napaka pri namesceni aplikaciji (npr. ni v Google Play) ohrani Odpri in
     * Odstrani poleg Poskusi znova.
     */
    fun dejanja(
        stanje: Stanje,
        brezplacna: Boolean,
        potrebujeShrambo: Boolean,
        odpre: Boolean,
        namescena: Boolean = false
    ): List<Dejanje> {
        val namesti = when {
            !brezplacna -> null
            potrebujeShrambo -> Dejanje.DOVOLI_SHRAMBO
            else -> null
        }
        return when (stanje) {
            Stanje.NALAGAM, Stanje.NAMESCAM -> emptyList()
            Stanje.NAPAKA -> if (namescena) {
                listOfNotNull(Dejanje.ODPRI.takeIf { odpre }, Dejanje.PONOVI, Dejanje.ODSTRANI)
            } else {
                listOf(Dejanje.PONOVI)
            }
            Stanje.PRENOS -> listOf(Dejanje.PREKLICI)
            Stanje.NI -> listOfNotNull(namesti ?: Dejanje.NAMESTI.takeIf { brezplacna })
            Stanje.POSODOBITEV, Stanje.NAMESCENA -> SafeerOknoGumbi.gumbi(
                namescena = true,
                posodobitev = stanje == Stanje.POSODOBITEV && brezplacna,
                mozenNamestiti = false,
                odpre = odpre,
                lastna = false
            ).map {
                when (it) {
                    SafeerOknoGumbi.Gumb.POSODOBI -> namesti ?: Dejanje.POSODOBI
                    SafeerOknoGumbi.Gumb.ODPRI -> Dejanje.ODPRI
                    SafeerOknoGumbi.Gumb.ODSTRANI -> Dejanje.ODSTRANI
                    SafeerOknoGumbi.Gumb.NAMESTI -> Dejanje.NAMESTI
                    SafeerOknoGumbi.Gumb.ZAPRI -> Dejanje.ZAPRI
                }
            }
        }
    }

    /**
     * Dejanje, ki ga en nenameren OK ne sme sproziti s prvim fokusom (TV 5. 11. 2026, SafeerOknoGumbi.nevaren):
     * Namesti, Odstrani in Preklici (dvojni OK na Namesti bi prenos takoj preklical).
     */
    fun nevarno(d: Dejanje): Boolean =
        d == Dejanje.NAMESTI || d == Dejanje.ODSTRANI || d == Dejanje.PREKLICI

    /** Odtis potrdila iz Google Play (SHA-256, base64 URL) v sestnajstiski zapis kot pri F-Droid; null, ce ni veljaven. */
    fun podpisHex(base64: String?): String? = try {
        base64?.takeIf { it.isNotBlank() }?.let { b ->
            java.util.Base64.getUrlDecoder().decode(b.trim().trimEnd('='))
                .joinToString("") { "%02x".format(it) }
        }
    } catch (_: IllegalArgumentException) {
        null
    }
}
