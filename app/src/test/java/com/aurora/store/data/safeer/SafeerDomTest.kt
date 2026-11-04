/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.aurora.store.data.safeer.SafeerDom.Filter
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Dom: filtri in vir seznama (lastnik 4. 11. 2026). */
class SafeerDomTest {

    private data class E(
        val k: String,
        val vir: String,
        val t: Long,
        val n: Long,
        val pr: Boolean = false
    )

    private val vse = listOf(
        E("vlc", "fdroid", 30, 5, pr = true),
        E("pulse", "izzy", 50, 40),
        E("claude", "google", 40, 0, pr = true),
        E("os", "safeer", 10, 0),
        E("brez", "google", 0, 0)
    )

    private fun izberi(f: Filter, s: List<E> = vse) =
        SafeerDom.izberi(f, s, { it.vir }, { it.t }, { it.n }, { it.pr }, { it.k }, 10).map { it.k }

    @Test
    fun filtriSGooglomInBrez() {
        assertThat(SafeerDom.filtri(false)).doesNotContain(Filter.GOOGLE)
        assertThat(SafeerDom.filtri(true).last()).isEqualTo(Filter.GOOGLE)
        assertThat(SafeerDom.filtri(true).take(3))
            .containsExactly(Filter.PRILJUBLJENE, Filter.NEDAVNO, Filter.NOVE).inOrder()
        assertThat(SafeerDom.privzeti(true)).isEqualTo(Filter.PRILJUBLJENE)
        assertThat(SafeerDom.privzeti(false)).isEqualTo(Filter.NEDAVNO)
    }

    @Test
    fun seznamPoFiltru() {
        assertThat(izberi(Filter.PRILJUBLJENE)).containsExactly("vlc", "claude")
        // Nedavno: Google steje, ce ima datum; brez datuma ne (nic izmisljenega).
        assertThat(izberi(Filter.NEDAVNO)).containsExactly("pulse", "claude", "vlc", "os").inOrder()
        assertThat(izberi(Filter.NOVE)).containsExactly("pulse", "vlc").inOrder()
        assertThat(izberi(Filter.GOOGLE)).containsExactly("claude", "brez").inOrder()
        assertThat(izberi(Filter.IZZY)).containsExactly("pulse")
        assertThat(izberi(Filter.SAFEER)).containsExactly("os")
        // Brez prijave ni elementov Google: stetje samo odprtih virov in Safeer.
        val brezGoogla = vse.filter { it.vir != "google" }
        assertThat(
            izberi(Filter.NEDAVNO, brezGoogla)
        ).containsExactly("pulse", "vlc", "os").inOrder()
    }

    @Test
    fun datumIzGooglePlay() {
        assertThat(SafeerDom.datumGoogle("Oct 3, 2026")).isGreaterThan(0L)
        assertThat(SafeerDom.datumGoogle("")).isEqualTo(0L)
        assertThat(SafeerDom.datumGoogle(null)).isEqualTo(0L)
        assertThat(SafeerDom.datumGoogle("vceraj")).isEqualTo(0L)
    }

    @Test
    fun steviloIzGooglePlay() {
        // Opomba o prijavi samo za aplikacije, ki jih je namestil Google Play (ne F-Droid, ne adb).
        assertThat(
            SafeerDom.izGooglePlay(
                listOf("com.android.vending", null, "org.fdroid.fdroid", "com.android.vending")
            )
        ).isEqualTo(2)
        assertThat(SafeerDom.izGooglePlay(listOf(null, "com.android.shell"))).isEqualTo(0)
    }
}
