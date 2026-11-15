package com.aurora.store.res

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Najdbi 9 (FileProvider paths.xml) in 12 (varnostne kopije): staticen pregled virov.
 * Gradle zazene enotske preizkuse v mapi modula (app/).
 */
class VarnostViriTest {

    private fun xml(pot: String): Element {
        val f = listOf(File(pot), File("app", pot)).first { it.isFile }
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f).documentElement
    }

    private fun Element.otroci(): List<Element> = (0 until childNodes.length)
        .map { childNodes.item(it) }
        .filterIsInstance<Element>()

    @Test
    fun fileProviderIzpostaviSamoMapoPrenosov() {
        val poti = xml("src/main/res/xml/paths.xml").otroci()
            .map { it.tagName to it.getAttribute("path").trimEnd('/') }
        assertEquals(listOf("cache-path" to "Downloads"), poti)
    }

    @Test
    fun varnostnaKopijaIzkljuciFDroidKatalog() {
        val pravila = xml("src/main/res/xml/backup_rules.xml")
        for (del in pravila.otroci()) {
            assertTrue(
                del.tagName,
                del.otroci().any {
                    it.tagName == "exclude" &&
                        it.getAttribute("domain") == "file" &&
                        it.getAttribute("path") == "fdroid-katalog.json"
                }
            )
        }
        assertTrue(
            xml("src/main/res/xml/backup_rules_legacy.xml").otroci().any {
                it.tagName == "exclude" &&
                    it.getAttribute("domain") == "file" &&
                    it.getAttribute("path") == "fdroid-katalog.json"
            }
        )
    }
}
