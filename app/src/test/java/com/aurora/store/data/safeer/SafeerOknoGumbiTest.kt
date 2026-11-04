/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.aurora.store.data.safeer.SafeerOknoGumbi.Gumb
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Gumbi okna aplikacije (lastnik 4. 11. 2026, TV: namescena enaka verzija ne ponudi ponovne namestitve). */
class SafeerOknoGumbiTest {

    private fun g(
        nam: Boolean,
        pos: Boolean = false,
        moze: Boolean = true,
        odpre: Boolean = true,
        lastna: Boolean = false
    ) = SafeerOknoGumbi.gumbi(nam, pos, moze, odpre, lastna)

    @Test
    fun nenamescena() {
        assertThat(g(false)).containsExactly(Gumb.NAMESTI, Gumb.ZAPRI).inOrder()
        assertThat(g(false, moze = false)).containsExactly(Gumb.ZAPRI)
    }

    @Test
    fun enakaVerzijaBrezPonovneNamestitve() {
        // MovieFlix 2.3 namescena, 2.3 na voljo: Odpri in Odstrani, nic za namestitev.
        assertThat(g(true)).containsExactly(Gumb.ODPRI, Gumb.ODSTRANI).inOrder()
        assertThat(g(true)).doesNotContain(Gumb.NAMESTI)
        assertThat(g(true)).doesNotContain(Gumb.POSODOBI)
    }

    @Test
    fun novejsaVerzija() {
        assertThat(g(true, pos = true))
            .containsExactly(Gumb.ODPRI, Gumb.POSODOBI, Gumb.ODSTRANI).inOrder()
        assertThat(g(true, pos = true, odpre = false))
            .containsExactly(Gumb.POSODOBI, Gumb.ODSTRANI).inOrder()
    }

    @Test
    fun odstraniNikoliPrvi() {
        for (pos in listOf(false, true)) {
            for (odpre in listOf(false, true)) {
                assertThat(g(true, pos = pos, odpre = odpre).first()).isNotEqualTo(Gumb.ODSTRANI)
            }
        }
        assertThat(g(true, odpre = false)).containsExactly(Gumb.ZAPRI, Gumb.ODSTRANI).inOrder()
    }

    @Test
    fun izPosodobitevPrviPosodobi() {
        // Okno iz »Posodobitve« z novejso verzijo: prvi Posodobi; drugod prvi Odpri.
        assertThat(SafeerOknoGumbi.gumbi(true, true, true, true, false, izPosodobitev = true))
            .containsExactly(Gumb.POSODOBI, Gumb.ODPRI, Gumb.ODSTRANI).inOrder()
        assertThat(SafeerOknoGumbi.gumbi(true, true, true, true, false).first())
            .isEqualTo(Gumb.ODPRI)
        // Brez novejse verzije iz Posodobitve ostane Odpri prvi.
        assertThat(SafeerOknoGumbi.gumbi(true, false, true, true, false, izPosodobitev = true))
            .containsExactly(Gumb.ODPRI, Gumb.ODSTRANI).inOrder()
    }

    @Test
    fun lastneTrgovineNeOdstranimo() {
        assertThat(g(true, lastna = true)).containsExactly(Gumb.ODPRI)
        assertThat(g(true, odpre = false, lastna = true)).containsExactly(Gumb.ZAPRI)
        assertThat(g(true, pos = true, lastna = true)).doesNotContain(Gumb.ODSTRANI)
    }
}
