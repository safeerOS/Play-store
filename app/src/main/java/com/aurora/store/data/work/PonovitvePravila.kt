/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.work

import androidx.work.ListenableWorker.Result

/**
 * Meja ponovitev (pregled »zanka brez meje«, 5. 11. 2026): ExodusTrackerWorker in UpdateWorker sta ob napaki
 * vracala Result.retry() brez stevca, zato je WorkManager ob trajni napaki (streznik, neveljavna prijava)
 * delo ponavljal brez konca; UpdateWorker pri vsakem poskusu (AuthWorker.doWork) znova prijavlja racun pri
 * Googlu. DownloadWorker ze ima mejo (MAX_DOWNLOAD_RETRIES = 5).
 *
 * NAJVEC_PONOVITEV = 3: privzeti eksponentni zamik WorkManagerja (30 s, 60 s, 120 s) pokrije ~3,5 min
 * prehodne napake; omejitev NetworkType.CONNECTED pomeni, da poskus tece sele z omrezjem, zato je napaka
 * po treh ponovitvah trajna. Periodicno delo (UpdateHelper) po failure() tece spet v naslednjem obdobju,
 * ExodusTrackerWorker pa ob naslednjem zagonu (SplashScreen). Cista funkcija (PonovitvePravilaTest).
 */
object PonovitvePravila {

    const val NAJVEC_PONOVITEV = 3

    /** retry(), dokler poskusov (runAttemptCount, prvi tek = 0) ni NAJVEC_PONOVITEV, nato failure(). */
    fun poNapaki(runAttemptCount: Int, najvec: Int = NAJVEC_PONOVITEV): Result =
        if (runAttemptCount < najvec) Result.retry() else Result.failure()
}
