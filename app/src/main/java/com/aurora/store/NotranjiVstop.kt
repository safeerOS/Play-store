/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store

import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Notranji vstop v ComposeActivity z izbranim zaslonom (Screen.PARCEL_KEY).
 *
 * Pregled 4. 11. 2026: ComposeActivity je izvozena (zaganjalnik, SEND, SHOW_APP_INFO) in je
 * zaslon sprejela iz katerekoli namere - tuja aplikacija je tako obsla potrditveno okno
 * DeepLinkConfirmActivity. Zaslon zdaj velja samo, ce je namera prisla skozi neizvozen
 * activity-alias (AndroidManifest.xml): do njega druga aplikacija ne more, sistem pa v
 * nameri pusti ime aliasa.
 */
object NotranjiVstop {
    /** Polno ime aliasa (namespace com.aurora.store, ne applicationId). */
    const val ALIAS = "com.aurora.store.ComposeNotranjiVstop"

    /** Namera nase kode za ComposeActivity z zaslonom (obvestila, potrditev, navigate). */
    fun namera(context: Context): Intent =
        Intent().setComponent(ComponentName(context.packageName, ALIAS))

    /** Ali ComposeActivity sme brati Screen iz te namere: samo skozi neizvozen alias. */
    fun zaslonDovoljen(komponenta: String?): Boolean = komponenta == ALIAS
}
