/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Brez seje Google se gplayapi ne klice (TV 3. 11. 2026: NullPointerException v HeaderProvider). */
class SafeerGoogleTest {

    @Test
    fun sejaSamoSPodatkiPrijave() {
        assertThat(SafeerGoogle.imaSejo(null)).isFalse()
        assertThat(SafeerGoogle.imaSejo("")).isFalse()
        assertThat(SafeerGoogle.imaSejo("  ")).isFalse()
        assertThat(SafeerGoogle.imaSejo("{\"email\":\"x\"}")).isTrue()
        // Star anonimen racun (delilnik zetonov) ni seja: anonimne prijave v Safeer ni.
        assertThat(SafeerGoogle.imaSejo("{\"email\":\"x\"}", anonimen = true)).isFalse()
    }

    @Test
    fun brezSejeMeniPonudiPrijavoNeAnonimno() {
        // Lastnik 3. 11. 2026, 19:26: »Anonimno / Ni na voljo« se ne pokaze.
        assertThat(SafeerGoogle.glava(false)).isEqualTo(SafeerGoogle.Glava.PRIJAVA)
        assertThat(SafeerGoogle.glava(true)).isEqualTo(SafeerGoogle.Glava.RACUN)
    }

    @Test
    fun googleNamestiNimaPrvegaFokusa() {
        // TV 5. 11. 2026: nenamescena brezplacna aplikacija ima samo Namesti - fokus dobi Zapri, ki ga doda okno.
        val ni = SafeerGoogle.dejanja(SafeerGoogle.Stanje.NI, true, false, false)
        assertThat(ni).containsExactly(SafeerGoogle.Dejanje.NAMESTI)
        assertThat(SafeerOknoGumbi.prviFokus(ni.map { SafeerGoogle.nevarno(it) })).isEqualTo(-1)
        // Dvojni OK med prenosom ne preklice prenosa.
        assertThat(SafeerGoogle.nevarno(SafeerGoogle.Dejanje.PREKLICI)).isTrue()
        assertThat(SafeerGoogle.nevarno(SafeerGoogle.Dejanje.ODSTRANI)).isTrue()
        assertThat(SafeerGoogle.nevarno(SafeerGoogle.Dejanje.ODPRI)).isFalse()
        assertThat(SafeerGoogle.nevarno(SafeerGoogle.Dejanje.ZAPRI)).isFalse()
    }

    @Test
    fun podrobnostiBrezSeje() {
        assertThat(SafeerGoogle.podrobnosti(imaSejo = false, namescena = true))
            .isEqualTo(SafeerGoogle.Podrobnosti.NAPRAVA)
        assertThat(SafeerGoogle.podrobnosti(imaSejo = false, namescena = false))
            .isEqualTo(SafeerGoogle.Podrobnosti.PRIJAVA)
        assertThat(SafeerGoogle.podrobnosti(imaSejo = true, namescena = true))
            .isEqualTo(SafeerGoogle.Podrobnosti.GOOGLE)
    }
}

/** Gumbi okna Google Play v slogu Safeer (3. 11. 2026). */
class SafeerGoogleOknoTest {

    private fun dejanja(
        st: SafeerGoogle.Stanje,
        brezplacna: Boolean,
        shramba: Boolean,
        odpre: Boolean
    ) = SafeerGoogle.dejanja(st, brezplacna, shramba, odpre)

    @Test
    fun placljivaSeNePonudi() {
        assertThat(dejanja(SafeerGoogle.Stanje.NI, false, false, true)).isEmpty()
        assertThat(dejanja(SafeerGoogle.Stanje.POSODOBITEV, false, false, true))
            .containsExactly(SafeerGoogle.Dejanje.ODPRI, SafeerGoogle.Dejanje.ODSTRANI).inOrder()
    }

    @Test
    fun namestitevInShramba() {
        assertThat(dejanja(SafeerGoogle.Stanje.NI, true, false, true))
            .containsExactly(SafeerGoogle.Dejanje.NAMESTI)
        assertThat(dejanja(SafeerGoogle.Stanje.NI, true, true, true))
            .containsExactly(SafeerGoogle.Dejanje.DOVOLI_SHRAMBO)
        assertThat(dejanja(SafeerGoogle.Stanje.POSODOBITEV, true, false, false))
            .containsExactly(SafeerGoogle.Dejanje.POSODOBI, SafeerGoogle.Dejanje.ODSTRANI).inOrder()
        assertThat(dejanja(SafeerGoogle.Stanje.NAMESCENA, true, false, true))
            .containsExactly(SafeerGoogle.Dejanje.ODPRI, SafeerGoogle.Dejanje.ODSTRANI).inOrder()
        assertThat(dejanja(SafeerGoogle.Stanje.PRENOS, true, false, true))
            .containsExactly(SafeerGoogle.Dejanje.PREKLICI)
        assertThat(dejanja(SafeerGoogle.Stanje.NAPAKA, true, false, true))
            .containsExactly(SafeerGoogle.Dejanje.PONOVI)
        assertThat(dejanja(SafeerGoogle.Stanje.NAMESCAM, true, false, true)).isEmpty()
    }

    @Test
    fun namescenaOdpriPrviOdstraniNikoliPrvi() {
        // Lastnik 4. 11. 2026: Odpri je prvi (fokus), Odstrani nikoli prvi.
        assertThat(dejanja(SafeerGoogle.Stanje.POSODOBITEV, true, false, true)).containsExactly(
            SafeerGoogle.Dejanje.ODPRI,
            SafeerGoogle.Dejanje.POSODOBI,
            SafeerGoogle.Dejanje.ODSTRANI
        ).inOrder()
        assertThat(dejanja(SafeerGoogle.Stanje.NAMESCENA, true, false, false))
            .containsExactly(SafeerGoogle.Dejanje.ZAPRI, SafeerGoogle.Dejanje.ODSTRANI).inOrder()
        // Igra z OBB: namesto posodobitve najprej dostop do shrambe.
        assertThat(dejanja(SafeerGoogle.Stanje.POSODOBITEV, true, true, true)).containsExactly(
            SafeerGoogle.Dejanje.ODPRI,
            SafeerGoogle.Dejanje.DOVOLI_SHRAMBO,
            SafeerGoogle.Dejanje.ODSTRANI
        ).inOrder()
    }

    @Test
    fun napakaPriNamesceniOhraniOdpriInOdstrani() {
        // TV 4. 11. 2026: aplikacija ni v Google Play - okno ni le »Poskusi znova«.
        assertThat(
            SafeerGoogle.dejanja(SafeerGoogle.Stanje.NAPAKA, true, false, true, namescena = true)
        ).containsExactly(
            SafeerGoogle.Dejanje.ODPRI,
            SafeerGoogle.Dejanje.PONOVI,
            SafeerGoogle.Dejanje.ODSTRANI
        ).inOrder()
        assertThat(
            SafeerGoogle.dejanja(SafeerGoogle.Stanje.NAPAKA, true, false, false, namescena = true)
                .first()
        ).isEqualTo(SafeerGoogle.Dejanje.PONOVI)
    }

    @Test
    fun podpisIzBase64() {
        // SHA-256 iz 32 bajtov 0x01..0x20, base64 URL brez polnila.
        val b = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString(ByteArray(32) { (it + 1).toByte() })
        assertThat(SafeerGoogle.podpisHex(b))
            .isEqualTo((1..32).joinToString("") { "%02x".format(it) })
        assertThat(SafeerGoogle.podpisHex(null)).isNull()
        assertThat(SafeerGoogle.podpisHex("!!")).isNull()
    }
}
