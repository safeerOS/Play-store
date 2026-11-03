/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Odprti viri F-Droid in IzzyOnDroid (lastnik 3. 11. 2026): pripeta kljuca, posodobitev samo iz istega vira. */
class OdprtiViriTest {

    @Test
    fun pripetaKljuca() {
        // IzzyOnDroid: uradna stran apt.izzysoft.de/fdroid/index/info in keytool na entry.jar, 3. 11. 2026.
        assertThat(FDroidVir.IZZY.kljuc)
            .isEqualTo("3bf0d6abfeae2f401707b6d966be743bf0eee49c2561b9ba39073711f628937a")
        assertThat(FDroidVir.IZZY.url).isEqualTo("https://apt.izzysoft.de/fdroid/repo")
        assertThat(FDroidVir.FDROID.kljuc).isEqualTo(FDroidVir.FDROID_KLJUC)
        assertThat(FDroidVir.VIRI.map { it.datoteke }.toSet()).hasSize(FDroidVir.VIRI.size)
        assertThat(FDroidVir.repo("izzy")).isEqualTo(FDroidVir.IZZY)
        assertThat(FDroidVir.repo("neznan")).isEqualTo(FDroidVir.FDROID)
    }

    @Test
    fun posodobitevSamoIzIstegaVira() {
        val izKazala = listOf("aa11", "BB22")
        assertThat(FDroidVir.istiPodpis(emptySet(), izKazala)).isTrue()
        assertThat(FDroidVir.istiPodpis(setOf("bb22"), izKazala)).isTrue()
        assertThat(FDroidVir.istiPodpis(setOf("cc33"), izKazala)).isFalse()
    }
}
