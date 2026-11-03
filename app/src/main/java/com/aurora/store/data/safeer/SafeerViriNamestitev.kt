/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import android.content.Context
import android.os.Build

/**
 * Iz katerega odprtega vira je ta trgovina namestila aplikacijo (neodvisni pregled 3. 11. 2026, N2): posodobitev se
 * ponudi samo iz tega vira. Zapis ob zacetku namestitve je »cakajoc«, ob uspehu (SafeerNamestitevReceiver) postane
 * veljaven. SharedPreferences: DataStore v projektu ni odvisnost in za en slovar paket -> vir ni potreben.
 */
object SafeerViriNamestitev {
    private const val NASTAVITVE = "safeer_viri_namestitev"

    private fun shramba(context: Context) =
        context.getSharedPreferences(NASTAVITVE, Context.MODE_PRIVATE)

    fun zacni(context: Context, paket: String, vir: String) {
        shramba(context).edit().putString("cakajoce_$paket", vir).apply()
    }

    fun uspela(context: Context, paket: String) {
        val s = shramba(context)
        val vir = s.getString("cakajoce_$paket", null) ?: return
        s.edit().putString("vir_$paket", vir).remove("cakajoce_$paket").apply()
    }

    /**
     * Vir namestitve ali null. Ce je aplikacijo pozneje namestil kdo drug (Android 11+: getInstallSourceInfo), zapis
     * ne velja vec - posodobitve iz nasih virov taki aplikaciji ne ponudimo samodejno.
     */
    fun vir(context: Context, paket: String): String? {
        val zapisan = shramba(context).getString("vir_$paket", null) ?: return null
        if (Build.VERSION.SDK_INT >= 30) {
            val namestil = try {
                context.packageManager.getInstallSourceInfo(paket).installingPackageName
            } catch (_: Exception) {
                null
            }
            if (namestil != context.packageName) return null
        }
        return zapisan
    }
}
