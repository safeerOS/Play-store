/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.aurora.store.data.safeer.SafeerZvrsti.Skupina
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Skupine stranske vrstice iz zvrsti kazala (zvrsti F-Droid in IzzyOnDroid izmerjene 3. 11. 2026). */
class SafeerZvrstiTest {

    @Test
    fun skupineIzZvrsti() {
        assertThat(
            SafeerZvrsti.skupine(listOf("Online Media Player"))
        ).containsExactly(Skupina.VIDEO)
        assertThat(
            SafeerZvrsti.skupine(listOf("Multimedia", "Radio"))
        ).containsExactly(Skupina.GLASBA)
        // IzzyOnDroid ima samo splosno Multimedia.
        assertThat(SafeerZvrsti.skupine(listOf("Multimedia")))
            .containsExactly(Skupina.VIDEO, Skupina.GLASBA)
        assertThat(SafeerZvrsti.skupine(listOf("Puzzle Game"))).containsExactly(Skupina.IGRE)
        assertThat(SafeerZvrsti.skupine(listOf("Games"))).containsExactly(Skupina.IGRE)
        assertThat(SafeerZvrsti.skupine(listOf("Educational Game")))
            .containsExactly(Skupina.IZOBRAZEVANJE, Skupina.IGRE)
        assertThat(SafeerZvrsti.skupine(listOf("Password & 2FA"))).containsExactly(Skupina.VARNOST)
        // Brez znane zvrsti je aplikacija pod Orodja (vsaka je dosegljiva).
        assertThat(SafeerZvrsti.skupine(emptyList())).containsExactly(Skupina.ORODJA)
        assertThat(SafeerZvrsti.skupine(listOf("System"))).containsExactly(Skupina.ORODJA)
    }

    @Test
    fun najnovejseBrezPonovitevInBrezDatuma() {
        val s = listOf("a" to 1L, "b" to 3L, "a" to 5L, "c" to 0L, "d" to 2L)
        assertThat(SafeerZvrsti.najnovejse(s, 3, { it.second }, { it.first }).map { it.first })
            .containsExactly("a", "b", "d").inOrder()
    }

    @Test
    fun priljubljenePreklop() {
        val k = SafeerZvrsti.kljuc("izzy", "org.videolan.vlc")
        assertThat(k).isEqualTo("izzy:org.videolan.vlc")
        val z = SafeerZvrsti.preklopi(emptySet(), k)
        assertThat(z).containsExactly(k)
        assertThat(SafeerZvrsti.preklopi(z, k)).isEmpty()
    }

    @Test
    fun posodobitevSamoNovejsaInIzIstegaVira() {
        assertThat(SafeerZvrsti.jePosodobitev(10, 11, true)).isTrue()
        assertThat(SafeerZvrsti.jePosodobitev(11, 11, true)).isFalse()
        assertThat(SafeerZvrsti.jePosodobitev(10, 11, false)).isFalse()
        assertThat(SafeerZvrsti.jePosodobitev(null, 11, true)).isFalse()
    }
}
