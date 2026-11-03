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
