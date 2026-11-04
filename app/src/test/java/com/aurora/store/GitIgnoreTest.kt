/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store

import com.google.common.truth.Truth.assertThat
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Pregled 4. 11. 2026: vzorci build/, bin/ in gen/ v .gitignore veljajo v vsem drevesu -
 * sredstvo v taki mapi pod app/src bi tiho izpadlo iz repozitorija (gradnja na drugem
 * racunalniku ga ne bi imela). Brez gita (izvorni arhiv) se preizkus preskoci.
 */
class GitIgnoreTest {

    private fun git(vararg argumenti: String): Pair<Int, String>? = try {
        val p = ProcessBuilder(listOf("git") + argumenti)
            .directory(File("."))
            .redirectErrorStream(true)
            .start()
        val izhod = p.inputStream.bufferedReader().readText()
        if (!p.waitFor(30, TimeUnit.SECONDS)) {
            p.destroy()
            null
        } else {
            p.exitValue() to izhod
        }
    } catch (_: Exception) {
        null
    }

    private fun vGitu(): Boolean =
        git("rev-parse", "--is-inside-work-tree")?.second?.trim() == "true"

    @Test
    fun mapeBuildBinGenPodSrcNisoPrezrte() {
        assumeTrue(vGitu())
        val poti = listOf(
            "src/main/assets/build/x.json",
            "src/main/assets/bin/x.json",
            "src/main/res/raw/gen/x.txt",
            "src/test/resources/build/x.txt"
        )
        for (pot in poti) {
            // check-ignore preveri tudi pot, ki je ni: izhod 1 = ni prezrta.
            assertThat(git("check-ignore", "-q", "--no-index", pot)?.first).isEqualTo(1)
        }
        // Gradbeni izdelki modula ostanejo prezrti.
        val apk = git("check-ignore", "-q", "--no-index", "build/outputs/x.apk")
        assertThat(apk?.first).isEqualTo(0)
    }

    @Test
    fun podSrcNiPrezrtihDatotek() {
        assumeTrue(vGitu())
        val prezrte = git("ls-files", "-oi", "--exclude-standard", "--", "src")
        assertThat(prezrte?.first).isEqualTo(0)
        assertThat(prezrte?.second?.trim().orEmpty()).isEmpty()
    }
}
