package com.aurora.store.data.safeer

import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.InetSocketAddress
import java.net.URL
import java.security.CodeSigner
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Najdbe 1, 2, 3, 6 in 7 napadalskega pregleda prenosa in namestitve APK (15. 11. 2026). */
class VarnostPrenosaTest {

    // Najdba 1 ------------------------------------------------------------------------------------

    private fun potrdilo(pem: String): X509Certificate = CertificateFactory.getInstance(
        "X.509"
    ).generateCertificate(pem.byteInputStream()) as X509Certificate

    private fun sha256(c: X509Certificate) =
        MessageDigest.getInstance("SHA-256").digest(c.encoded).joinToString("") {
            "%02x".format(it)
        }

    private fun podpisnik(vararg veriga: X509Certificate) =
        CodeSigner(CertificateFactory.getInstance("X.509").generateCertPath(veriga.toList()), null)

    /** "Pravi" kljuc repozitorija (v preizkusu namesto F-Droidovega; njegov odtis je pripet). */
    private val pravi = potrdilo(PRAVI_PEM)

    /** List napadalca: izdajatelj ima isto ime (DN) kot pravi kljuc, podpisal pa ga je napadalcev kljuc. */
    private val napadalec = potrdilo(LIST_PEM)

    private fun sprejeto(podpisniki: Array<CodeSigner>?): Boolean = try {
        VarnostPrenosa.preveriPodpisnikaVnosa(podpisniki, sha256(pravi))
        true
    } catch (_: SecurityException) {
        false
    }

    @Test
    fun preverbaVnosaSprejmePraviKljuc() {
        assertTrue(sprejeto(arrayOf(podpisnik(pravi))))
    }

    @Test
    fun preverbaVnosaZavrneVerigoZVstavljenimCa() {
        // JarVerifier zgradi verigo [list, CA] po imenu izdajatelja in je ne preveri.
        assertEquals(pravi.subjectX500Principal, napadalec.issuerX500Principal)
        assertFalse(sprejeto(arrayOf(podpisnik(napadalec, pravi))))
    }

    @Test
    fun preverbaVnosaZavrneVecPodpisnikov() {
        assertFalse(sprejeto(arrayOf(podpisnik(pravi), podpisnik(napadalec))))
    }

    @Test
    fun preverbaVnosaZavrneNepodpisan() {
        assertFalse(sprejeto(null))
        assertFalse(sprejeto(emptyArray()))
    }

    // Najdba 2 ------------------------------------------------------------------------------------

    private val vsota = "a".repeat(64)

    @Test
    fun preverbaVsoteZavrneManjkajocoVsoto() {
        for (pricakovana in listOf(null, "", "abc")) {
            try {
                VarnostPrenosa.preveriVsoto(vsota, pricakovana)
                fail("sprejeto brez veljavne vsote: $pricakovana")
            } catch (_: SecurityException) {
            }
        }
    }

    @Test
    fun preverbaVsoteSprejmeUjemanjeInZavrneNeujemanje() {
        VarnostPrenosa.preveriVsoto(vsota, vsota)
        try {
            VarnostPrenosa.preveriVsoto(vsota, "b".repeat(64))
            fail("sprejeta napacna vsota")
        } catch (_: SecurityException) {
        }
    }

    @Test
    fun digestSamoSha256() {
        assertEquals(vsota, VarnostPrenosa.sha256IzDigest("sha256:" + "A".repeat(64)))
        assertNull(VarnostPrenosa.sha256IzDigest(null))
        assertNull(VarnostPrenosa.sha256IzDigest(""))
        assertNull(VarnostPrenosa.sha256IzDigest("sha1:" + "a".repeat(40)))
        assertNull(VarnostPrenosa.sha256IzDigest("sha256:zz"))
    }

    // Najdba 3 ------------------------------------------------------------------------------------

    private val repo = "safeerOS/Android-tv"
    private val ime = "safeer-play-store-4.8.6.apk"
    private val dobro = "https://github.com/safeerOS/Android-tv/releases/download/v4.8.6/$ime"

    @Test
    fun urlIzdajeSprejmePravega() {
        assertEquals(dobro, VarnostPrenosa.preveriUrlIzdaje(dobro, repo, ime))
    }

    @Test
    fun urlIzdajeZavrneDotSegmenteInTrike() {
        val p = "https://github.com/safeerOS/Android-tv/releases/download/"
        val slabi = listOf(
            "$p../../../../napadalec/repo/releases/download/v1/$ime",
            "${p}v1/../../../../napadalec/repo/releases/download/v1/$ime",
            "$p%2e%2e/%2e%2e/%2e%2e/%2e%2e/napadalec/repo/releases/download/v1/$ime",
            "$p..%2f..%2f..%2f..%2fnapadalec/repo/releases/download/v1/$ime",
            "$p.\\..\\..\\napadalec/$ime",
            "${p}v1/./$ime",
            "http://github.com/safeerOS/Android-tv/releases/download/v1/$ime",
            "https://github.com.napadalec.si/safeerOS/Android-tv/releases/download/v1/$ime",
            "https://github.com@napadalec.si/safeerOS/Android-tv/releases/download/v1/$ime",
            "https://github.com:8443/safeerOS/Android-tv/releases/download/v1/$ime",
            "https://napadalec.si/safeerOS/Android-tv/releases/download/v1/$ime",
            "${p}v1/$ime?x=1",
            "${p}v1/$ime#x",
            "${p}v1/drugo-ime.apk",
            "${p}v1/a/$ime",
            "https://github.com/safeerOS/Android-tvX/releases/download/v1/$ime"
        )
        for (u in slabi) assertNull(u, VarnostPrenosa.preveriUrlIzdaje(u, repo, ime))
    }

    // Najdba 6 ------------------------------------------------------------------------------------

    @Test
    fun preusmeritevSamoNaHttpsInDovoljeneHoste() {
        val zdaj = URL("https://github.com/safeerOS/Android-tv/releases/download/v1/a.apk")
        val g = VarnostPrenosa.GITHUB
        assertNotNull(
            VarnostPrenosa.naslednjiUrl(zdaj, "https://release-assets.githubusercontent.com/x", g)
        )
        assertNotNull(VarnostPrenosa.naslednjiUrl(zdaj, "/safeerOS/Android-tv/x", g))
        assertNull(VarnostPrenosa.naslednjiUrl(zdaj, "http://objects.githubusercontent.com/x", g))
        assertNull(VarnostPrenosa.naslednjiUrl(zdaj, "https://napadalec.si/x.apk", g))
        assertNull(
            VarnostPrenosa.naslednjiUrl(zdaj, "https://githubusercontent.com.napadalec.si/x", g)
        )
        assertNull(VarnostPrenosa.naslednjiUrl(zdaj, "https://x@napadalec.si/x", g))
        assertNull(VarnostPrenosa.naslednjiUrl(zdaj, null, g))
        assertNull(
            VarnostPrenosa.naslednjiUrl(
                URL("https://f-droid.org/repo/a.apk"),
                "http://f-droid.org/a",
                VarnostPrenosa.FDROID
            )
        )
    }

    /** Pravi HttpURLConnection proti lokalnemu strezniku: 127.0.0.1 je dovoljen, localhost (drug host) ne. */
    @Test
    fun povezavaNeSlediPreusmeritviNaDrugHost() {
        val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val vrata = s.address.port
        s.createContext("/na-drug-host") { x ->
            x.responseHeaders.add("Location", "http://localhost:$vrata/zlonamerno.apk")
            x.sendResponseHeaders(302, -1)
            x.close()
        }
        s.createContext("/na-isti-host") { x ->
            x.responseHeaders.add("Location", "/pravo.apk")
            x.sendResponseHeaders(302, -1)
            x.close()
        }
        for (pot in listOf("/zlonamerno.apk", "/pravo.apk")) {
            s.createContext(pot) { x ->
                val b = pot.toByteArray()
                x.sendResponseHeaders(200, b.size.toLong())
                x.responseBody.use { it.write(b) }
            }
        }
        s.start()
        try {
            val politika = VarnostPrenosa.Politika(
                hosti = setOf("127.0.0.1"),
                sheme = setOf("http")
            )
            try {
                val c = VarnostPrenosa.odpri("http://127.0.0.1:$vrata/na-drug-host", politika)
                val telo = c.inputStream.use { String(it.readBytes()) }
                fail("sledil preusmeritvi na drug host: ${c.responseCode} $telo")
            } catch (_: IOException) {
            }
            val c = VarnostPrenosa.odpri("http://127.0.0.1:$vrata/na-isti-host", politika)
            assertEquals(200, c.responseCode)
            assertEquals("/pravo.apk", c.inputStream.use { String(it.readBytes()) })
        } finally {
            s.stop(0)
        }
    }

    // Najdba 7 ------------------------------------------------------------------------------------

    @Test
    fun potrditevSamoSistemskiNamescevalnik() {
        val pi = "com.google.android.packageinstaller"
        assertTrue(VarnostPrenosa.jeVarnaPotrditev(pi, null, pi, true))
        assertTrue(VarnostPrenosa.jeVarnaPotrditev(null, pi, pi, true))
        assertFalse(VarnostPrenosa.jeVarnaPotrditev(null, null, "si.napadalec", false))
        assertFalse(VarnostPrenosa.jeVarnaPotrditev(pi, null, null, false))
        assertFalse(VarnostPrenosa.jeVarnaPotrditev("si.napadalec", null, pi, true))
        assertFalse(VarnostPrenosa.jeVarnaPotrditev(null, "si.napadalec", pi, true))
        // EEE2/EEE3: izbirnik in lastni paket nista namescevalnik.
        assertFalse(VarnostPrenosa.jeVarnaPotrditev(null, null, "android", true))
        assertFalse(
            VarnostPrenosa.jeVarnaPotrditev(
                null,
                null,
                "si.safeer.trgovina",
                true,
                "si.safeer.trgovina"
            )
        )
        assertTrue(VarnostPrenosa.jeVarnaPotrditev(null, null, pi, true, "si.safeer.trgovina"))
    }

    private companion object {
        const val LIST_PEM = """
-----BEGIN CERTIFICATE-----
MIIBeTCCAR+gAwIBAgIINkDhLlm1y/0wCgYIKoZIzj0EAwIwKzETMBEGA1UEChMK
ZmRyb2lkLm9yZzEUMBIGA1UEAxMLRkRyb2lkIFJlcG8wIBcNMjYxMTE1MTUzODE3
WhgPMjEyNjEwMjIxNTM4MTdaMBQxEjAQBgNVBAMTCU5hcGFkYWxlYzBZMBMGByqG
SM49AgEGCCqGSM49AwEHA0IABEv0UQ1hE7tPV52OdQs5pGqc9EdOLjrosT/Xi+nj
4aGgFCzwJcU0aXJ7MCjBAUROa7dnRHbB2YIR1Vo4kuVFbySjQjBAMB0GA1UdDgQW
BBSspGsspdxiut5U7dt5b4WuS+21QzAfBgNVHSMEGDAWgBRzFhZvh0c+oROzgdiK
MEhQeouGQDAKBggqhkjOPQQDAgNIADBFAiBmiKRM0odZN9RjVlRSu9kuVErkdwoC
GUVShRJ7EbAq+QIhAKTjzRGOMqmmgUFhgv4fdZNIu54TEqtqMgIRuAf0qR5M
-----END CERTIFICATE-----
"""
        const val PRAVI_PEM = """
-----BEGIN CERTIFICATE-----
MIIBcTCCARagAwIBAgIJAKxiYI4mJOAdMAoGCCqGSM49BAMCMCsxEzARBgNVBAoT
CmZkcm9pZC5vcmcxFDASBgNVBAMTC0ZEcm9pZCBSZXBvMCAXDTI2MTExNTE1Mzgx
NloYDzIxMjYxMDIyMTUzODE2WjArMRMwEQYDVQQKEwpmZHJvaWQub3JnMRQwEgYD
VQQDEwtGRHJvaWQgUmVwbzBZMBMGByqGSM49AgEGCCqGSM49AwEHA0IABBb9r/m+
Y6QnWULSARA/rUAQDZBOmPz06RdmbMKsZ/518dETJ1/JdoSUUrPHT9ozOZIKIgFO
EhfCR/VO/SMaXkCjITAfMB0GA1UdDgQWBBT4sNT8gPIGJcjmakVMJH0WW+/P4DAK
BggqhkjOPQQDAgNJADBGAiEA1RaMoul8ETuAKE764KmGdVehTkpfbaFHg0bRFmK7
a4QCIQDOWrRCgLyDQWsXPgLG/p5Dkb0ip6Vin8D5WLLtzg3WRg==
-----END CERTIFICATE-----
"""
    }

    @Test
    fun politikaViraDovoliGostiteljaVsakegaVira() {
        for (vir in com.aurora.store.data.safeer.FDroidVir.VIRI) {
            val p = VarnostPrenosa.politikaVira("${vir.url}/entry.jar")
            org.junit.Assert.assertTrue(vir.id, p.dovoli(java.net.URL("${vir.url}/entry.jar")))
            org.junit.Assert.assertFalse(
                vir.id,
                p.dovoli(java.net.URL("https://evil.example/entry.jar"))
            )
        }
        val izzy = VarnostPrenosa.politikaVira("https://apt.izzysoft.de/fdroid/repo/entry.jar")
        org.junit.Assert.assertFalse(izzy.dovoli(java.net.URL("https://f-droid.org/repo/x")))
    }

    @Test
    fun politikaZavrneDrugaVrata() {
        val p = VarnostPrenosa.politikaVira("https://f-droid.org/repo")
        org.junit.Assert.assertTrue(p.dovoli(java.net.URL("https://f-droid.org:443/repo")))
        org.junit.Assert.assertFalse(p.dovoli(java.net.URL("https://f-droid.org:8443/repo")))
    }
}
