/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Priljubljene aplikacije uporabnika (lastnik 3. 11. 2026, 17:48: sam jih oznaci, shranjene samo na napravi).
 * Kljuc »vir:paket« ([SafeerZvrsti.kljuc]); Domov jih pokaze.
 */
object SafeerPriljubljene {
    private const val NASTAVITVE = "safeer_priljubljene"
    private const val KLJUC = "seznam"

    private val _seznam = MutableStateFlow<Set<String>>(emptySet())
    val seznam: StateFlow<Set<String>> = _seznam.asStateFlow()
    private var nalozeno = false

    fun nalozi(context: Context): Set<String> {
        if (!nalozeno) {
            _seznam.value = context.getSharedPreferences(NASTAVITVE, Context.MODE_PRIVATE)
                .getStringSet(KLJUC, emptySet()).orEmpty().toSet()
            nalozeno = true
        }
        return _seznam.value
    }

    /** Preklop po paketu ([SafeerZvrsti.preklopiOdprto]); vir ni vec del kljuca. */
    fun preklopi(context: Context, paket: String) {
        val nov = SafeerZvrsti.preklopiOdprto(nalozi(context), paket)
        context.getSharedPreferences(NASTAVITVE, Context.MODE_PRIVATE).edit()
            .putStringSet(KLJUC, nov).apply()
        _seznam.value = nov
    }
}
