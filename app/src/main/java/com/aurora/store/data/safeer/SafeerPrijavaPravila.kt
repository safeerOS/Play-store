/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import java.net.URI
import java.util.Locale

/**
 * Prijava Google v WebView (napadalski pregled 5. 11. 2026, S1): izvirni Aurora Store v onPageFinished za
 * KATERIKOLI naslov prebere piskotek oauth_token tega naslova in e-naslov iz DOM, WebView pa sledi vsaki povezavi.
 * Tuja stran, do katere uporabnik pride iz prijave, bi zato lahko podtaknila svoj zeton in e-naslov (prijava v
 * racun napadalca, login CSRF). Zeton in e-naslov zdaj beremo samo na https://accounts.google.com, glavni okvir
 * ostane na gostiteljih Googla, druge spletne strani odpremo zunaj (brez varnega brskanja in brez vrstice naslova
 * jih uporabnik v prijavi ne bi mogel preveriti). Ciste funkcije (SafeerPrijavaPravilaTest).
 */
object SafeerPrijavaPravila {

    /** Gostitelj, ki postavi piskotek oauth_token po prijavi v EmbeddedSetup. */
    const val GOSTITELJ_ZETONA = "accounts.google.com"

    enum class Navigacija { V_PRIJAVI, ZUNAJ, ZAVRNI }

    // google.com, google.si, google.co.uk, google.com.au in njihove poddomene (nastavitev seje po drzavi).
    private val googleDomena =
        Regex("^([a-z0-9-]+\\.)*google\\.(com|[a-z]{2}|co\\.[a-z]{2}|com\\.[a-z]{2})$")

    private fun razcleni(url: String?): URI? = try {
        url?.let { URI(it.trim()) }
    } catch (_: Exception) {
        null
    }

    private fun gostitelj(u: URI): String = (u.host ?: "").lowercase(Locale.ROOT).trimEnd('.')

    /** Zeton in e-naslov smemo prebrati samo s strani https://accounts.google.com (privzeta vrata). */
    fun zetonDovoljen(url: String?): Boolean {
        val u = razcleni(url) ?: return false
        if (!u.scheme.equals("https", ignoreCase = true) || u.rawUserInfo != null) return false
        if (u.port != -1 && u.port != 443) return false
        return gostitelj(u) == GOSTITELJ_ZETONA
    }

    /** Gostitelji Googla, ki jih prijava uporablja v glavnem okviru (tudi accounts.youtube.com za sejo). */
    fun gostiteljGoogla(host: String): Boolean {
        val h = host.lowercase(Locale.ROOT).trimEnd('.')
        return googleDomena.matches(h) || h == "accounts.youtube.com"
    }

    /** Kam gre navigacija glavnega okvirja: Google ostane v prijavi, druga spletna stran zunaj, ostalo nikamor. */
    fun navigacija(url: String?): Navigacija {
        val u = razcleni(url) ?: return Navigacija.ZAVRNI
        val shema = (u.scheme ?: "").lowercase(Locale.ROOT)
        if (shema != "https" && shema != "http") return Navigacija.ZAVRNI
        val h = gostitelj(u)
        if (h.isEmpty() || u.rawUserInfo != null) return Navigacija.ZAVRNI
        if (shema == "https" && gostiteljGoogla(h)) return Navigacija.V_PRIJAVI
        return Navigacija.ZUNAJ
    }
}
