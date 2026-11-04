/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store

import com.google.common.truth.Truth.assertThat
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Test
import org.w3c.dom.Element

/** Zaslon (Screen) v ComposeActivity samo skozi neizvozen NotranjiVstop (4. 11. 2026). */
class NotranjiVstopTest {

    private val glavni = File("src/main")
    private val android = "http://schemas.android.com/apk/res/android"

    @Test
    fun zaslonSamoSkoziAlias() {
        assertThat(NotranjiVstop.zaslonDovoljen(NotranjiVstop.ALIAS)).isTrue()
        assertThat(NotranjiVstop.zaslonDovoljen("com.aurora.store.ComposeActivity")).isFalse()
        val tuj = "si.safeer.trgovina.ComposeNotranjiVstop"
        assertThat(NotranjiVstop.zaslonDovoljen(tuj)).isFalse()
        assertThat(NotranjiVstop.zaslonDovoljen(null)).isFalse()
    }

    @Test
    fun aliasVManifestuNiIzvozen() {
        val f = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val dok = f.newDocumentBuilder().parse(File(glavni, "AndroidManifest.xml"))
        val aliasi = dok.getElementsByTagName("activity-alias")
        val nas = (0 until aliasi.length)
            .map { aliasi.item(it) as Element }
            .filter {
                "com.aurora.store" + it.getAttributeNS(android, "name") == NotranjiVstop.ALIAS
            }
        assertThat(nas).hasSize(1)
        assertThat(nas[0].getAttributeNS(android, "exported")).isEqualTo("false")
        assertThat(nas[0].getAttributeNS(android, "targetActivity"))
            .isEqualTo(".ComposeActivity")
        assertThat(nas[0].getElementsByTagName("intent-filter").length).isEqualTo(0)
    }

    @Test
    fun composeActivityBereZaslonSamoPoPreverbi() {
        val koda = File(glavni, "java/com/aurora/store/ComposeActivity.kt").readText()
        val preverba = koda.indexOf("NotranjiVstop.zaslonDovoljen(intent.component?.className)")
        val branje = koda.indexOf("Screen.PARCEL_KEY")
        assertThat(preverba).isAtLeast(0)
        assertThat(branje).isGreaterThan(preverba)
        assertThat(koda.indexOf("Screen.PARCEL_KEY", branje + 1)).isEqualTo(-1)
    }

    @Test
    fun nasaKodaPosljeZaslonSkoziAlias() {
        val posiljatelji = File(glavni, "java").walkTopDown()
            .filter { it.extension == "kt" }
            .filter { "putExtra(Screen.PARCEL_KEY" in it.readText() }
            .toList()
        assertThat(posiljatelji).isNotEmpty()
        for (f in posiljatelji) {
            assertThat(f.readText()).doesNotContain("ComposeActivity::class.java")
        }
    }
}
