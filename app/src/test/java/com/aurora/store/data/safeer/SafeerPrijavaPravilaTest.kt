/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

import com.aurora.store.data.safeer.SafeerPrijavaPravila.Navigacija
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Test

/** Prijava Google: zeton samo z accounts.google.com, navigacija samo po Googlu (pregled 5. 11. 2026, S1). */
class SafeerPrijavaPravilaTest {

    @Test
    fun zetonSamoZGoogla() {
        for (url in listOf(
            "https://accounts.google.com/EmbeddedSetup",
            "https://ACCOUNTS.google.com/signin/continue?x=1",
            "https://accounts.google.com:443/"
        )) {
            assertThat(SafeerPrijavaPravila.zetonDovoljen(url)).isTrue()
        }
    }

    @Test
    fun tujaStranNePodtakneZetona() {
        for (url in listOf(
            "https://napadalec.example/prijava",
            "https://accounts.google.com.napadalec.example/",
            "https://napadalec.example/accounts.google.com",
            "https://accounts.google.com@napadalec.example/",
            "https://x@accounts.google.com/",
            "http://accounts.google.com/EmbeddedSetup",
            "https://accounts.google.com:8443/",
            "https://myaccount.google.com/",
            "https://evilaccounts.google.com/",
            "javascript:alert(1)",
            "",
            null
        )) {
            assertThat(SafeerPrijavaPravila.zetonDovoljen(url)).isFalse()
        }
    }

    @Test
    fun googleOstaneVPrijavi() {
        for (url in listOf(
            "https://accounts.google.com/v3/signin/challenge/pwd",
            "https://www.google.com/accounts/SetSID",
            "https://accounts.google.si/accounts/SetSID",
            "https://www.google.co.uk/",
            "https://www.google.com.au/",
            "https://support.google.com/accounts/answer/1",
            "https://accounts.youtube.com/accounts/SetSID"
        )) {
            assertThat(SafeerPrijavaPravila.navigacija(url)).isEqualTo(Navigacija.V_PRIJAVI)
        }
    }

    @Test
    fun drugaSpletnaStranZunaj() {
        for (url in listOf(
            "https://napadalec.example/",
            "https://google.com.napadalec.example/",
            "https://notgoogle.com/",
            "https://www.youtube.com/",
            "http://accounts.google.com/",
            "http://napadalec.example/"
        )) {
            assertThat(SafeerPrijavaPravila.navigacija(url)).isEqualTo(Navigacija.ZUNAJ)
        }
    }

    @Test
    fun drugeShemeZavrnjene() {
        for (url in listOf(
            "intent://x#Intent;scheme=market;end",
            "javascript:alert(1)",
            "file:///sdcard/x.html",
            "data:text/html,x",
            "market://details?id=x",
            "https://x@accounts.google.com/",
            "ni naslov",
            null
        )) {
            assertThat(SafeerPrijavaPravila.navigacija(url)).isEqualTo(Navigacija.ZAVRNI)
        }
    }

    /** Zaslon prijave uporablja pravila: zeton se preveri pred branjem piskotka, navigacija gre skozi pravila. */
    @Test
    fun zaslonPrijaveUporabljaPravila() {
        val pot = "src/main/java/com/aurora/store/compose/ui/accounts/GoogleLoginScreen.kt"
        val koda = File(pot).readText()
        val konec = koda.substringAfter("override fun onPageFinished(")
        val preverba = konec.indexOf("SafeerPrijavaPravila.zetonDovoljen(url)")
        assertThat(preverba).isAtLeast(0)
        assertThat(preverba).isLessThan(konec.indexOf("getCookie("))
        assertThat(preverba).isLessThan(konec.indexOf("JS_PROFILE_EMAIL"))
        assertThat(koda).contains("override fun shouldOverrideUrlLoading(")
        assertThat(koda).contains("SafeerPrijavaPravila.navigacija(url)")
    }
}
