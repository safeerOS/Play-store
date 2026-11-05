/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.work

import androidx.work.ListenableWorker.Result
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Test

/** ExodusTrackerWorker in UpdateWorker: retry() z mejo, nato failure() (pregled 5. 11. 2026). */
class PonovitvePravilaTest {

    @Test
    fun ponoviDoMeje() {
        for (poskus in 0 until PonovitvePravila.NAJVEC_PONOVITEV) {
            assertThat(PonovitvePravila.poNapaki(poskus)).isEqualTo(Result.retry())
        }
    }

    @Test
    fun poMejiKonec() {
        for (poskus in PonovitvePravila.NAJVEC_PONOVITEV..PonovitvePravila.NAJVEC_PONOVITEV + 50) {
            assertThat(PonovitvePravila.poNapaki(poskus)).isEqualTo(Result.failure())
        }
    }

    @Test
    fun workerjaUporabljataMejo() {
        // brez stevca bi ob trajni napaki WorkManager delo ponavljal brez konca
        for (ime in listOf("ExodusTrackerWorker.kt", "UpdateWorker.kt")) {
            val izvor = File("src/main/java/com/aurora/store/data/work", ime).readText()
            assertThat(izvor).doesNotContain("Result.retry()")
            assertThat(izvor).contains("PonovitvePravila.poNapaki(runAttemptCount)")
        }
    }
}
