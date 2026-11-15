package com.aurora.store.data.safeer

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Najdbi 2 in 3: SafeerIzdaje.razberi (odgovor GitHub releases/latest). */
class SafeerIzdajeRazberiTest {

    private val ime = "safeer-play-store-4.8.6.apk"
    private val url = "https://github.com/safeerOS/Android-tv/releases/download/v4.8.6/$ime"
    private val vsota = "0123456789abcdef".repeat(4)

    private fun izdaja(vararg sredstva: JSONObject) =
        JSONObject().put("assets", JSONArray(sredstva.toList())).toString()

    private fun sredstvo(u: String = url, digest: String? = "sha256:$vsota") = JSONObject()
        .put("name", ime)
        .put("browser_download_url", u)
        .put("size", 1234)
        .apply { if (digest != null) put("digest", digest) }

    @Test
    fun razberiSprejmeVeljavnoSredstvo() {
        val p = SafeerIzdaje.razberi(izdaja(sredstvo()), SafeerIzdaje.Naprava.TV).single()
        assertEquals("si.safeer.trgovina", p.paket)
        assertEquals(url, p.url)
        assertEquals(vsota, p.sha256)
    }

    @Test
    fun razberiZavrneSredstvoBrezDigest() {
        assertTrue(
            SafeerIzdaje.razberi(izdaja(sredstvo(digest = null)), SafeerIzdaje.Naprava.TV).isEmpty()
        )
        assertTrue(
            SafeerIzdaje.razberi(izdaja(sredstvo(digest = "")), SafeerIzdaje.Naprava.TV).isEmpty()
        )
        assertTrue(
            SafeerIzdaje.razberi(
                izdaja(sredstvo(digest = "sha1:abc")),
                SafeerIzdaje.Naprava.TV
            ).isEmpty()
        )
    }

    @Test
    fun razberiZavrneUrlZDotSegmenti() {
        val p = "https://github.com/safeerOS/Android-tv/releases/download/"
        for (u in listOf(
            "$p../../../../napadalec/repo/releases/download/v1/$ime",
            "$p%2e%2e/%2e%2e/%2e%2e/%2e%2e/napadalec/repo/releases/download/v1/$ime"
        )) {
            assertTrue(
                u,
                SafeerIzdaje.razberi(izdaja(sredstvo(u = u)), SafeerIzdaje.Naprava.TV).isEmpty()
            )
        }
    }
}
