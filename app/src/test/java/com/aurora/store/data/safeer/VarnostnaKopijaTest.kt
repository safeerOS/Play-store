/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.google.common.truth.Truth.assertThat
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Test
import org.w3c.dom.Element

/**
 * Neodvisni pregled 4. 11. 2026: Googlov zeton (AuthProvider: nastavitve in baza) ne sme v varnostno kopijo ali na
 * drugo napravo, kljuc Exodus ne v git. Preizkus bere datoteke modula (delovna mapa preizkusov je app/).
 */
class VarnostnaKopijaTest {

    private fun xml(pot: String) =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(pot)).documentElement

    private fun izlocene(e: Element): Set<String> {
        val izid = mutableSetOf<String>()
        val seznam = e.getElementsByTagName("exclude")
        for (i in 0 until seznam.length) izid += (seznam.item(i) as Element).getAttribute("domain")
        return izid
    }

    @Test
    fun brezVarnostneKopije() {
        val app = xml(
            "src/main/AndroidManifest.xml"
        ).getElementsByTagName("application").item(0) as Element
        assertThat(app.getAttribute("android:allowBackup")).isEqualTo("false")
    }

    @Test
    fun zetonNiVKopijiNiPrenosu() {
        val pravila = xml("src/main/res/xml/backup_rules.xml")
        for (del in listOf("cloud-backup", "device-transfer")) {
            val e = pravila.getElementsByTagName(del).item(0) as Element
            assertThat(izlocene(e)).containsAtLeast("sharedpref", "database", "file", "root")
        }
        assertThat(izlocene(xml("src/main/res/xml/backup_rules_legacy.xml")))
            .containsAtLeast("sharedpref", "database", "file", "root")
    }

    @Test
    fun kljucExodusNiVGitu() {
        val gradnja = File("build.gradle.kts").readText()
        // Samo da/ne: izpis neuspeha ne sme pokazati vsebine datoteke (kljuca).
        assertThat(gradnja.contains("EXODUS_API_KEY\", \"\\\"\${exodusKljuc()}")).isTrue()
        assertThat(Regex("[0-9a-f]{40}").containsMatchIn(gradnja)).isFalse()
    }
}
