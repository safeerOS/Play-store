/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** En pokazatelj fokusa na element (lastnik 5. 11. 2026, TV: dvojni okvir na gumbu »Nove«). */
class SafeerFokusPravilaTest {

    private fun risi(
        tipke: Boolean = true,
        okno: Boolean = true,
        lastnih: Int = 0,
        sirina: Float = 200f
    ) = SafeerFokusPravila.risiOkvir(tipke, okno, lastnih, sirina, 80f, 1920f, 4f)

    @Test
    fun okvirSamoBrezLastnegaFokusa() {
        assertThat(risi()).isTrue()
        // Gumb z lastnim slogom ima fokus: okvir trgovine ne rise.
        assertThat(risi(lastnih = 1)).isFalse()
        // Dotik: brez okvirja.
        assertThat(risi(tipke = false)).isFalse()
        // Vsebnik cez skoraj ves zaslon in premajhen element: brez okvirja.
        assertThat(risi(sirina = 1800f)).isFalse()
        assertThat(SafeerFokusPravila.risiOkvir(true, true, 0, 2f, 80f, 1920f, 4f)).isFalse()
        // Odprto okno aplikacije: kartica za njim ne kaze okvirja (TV 4. 11. 2026, 23:14).
        assertThat(risi(okno = false)).isFalse()
    }

    @Test
    fun stevecPrehodovFokusa() {
        // Fokus z gumba na gumb: prvi izgubi (1 -> 0), drugi dobi (0 -> 1).
        var s = SafeerFokusPravila.stevec(0, false, true)
        assertThat(s).isEqualTo(1)
        s = SafeerFokusPravila.stevec(s, true, false)
        s = SafeerFokusPravila.stevec(s, false, true)
        assertThat(s).isEqualTo(1)
        // Brez spremembe ostane; nikoli pod 0 (npr. odstranjen element brez fokusa).
        assertThat(SafeerFokusPravila.stevec(1, true, true)).isEqualTo(1)
        assertThat(SafeerFokusPravila.stevec(0, true, false)).isEqualTo(0)
    }
}
