package com.aurora.store.data.safeer

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URISyntaxException
import java.net.URL
import java.security.CodeSigner
import java.security.MessageDigest

/**
 * Varnostno kriticna logika prenosa in namestitve (Safeer izdaje, F-Droid), brez odvisnosti od Androida,
 * da jo lahko preizkusimo na JVM (app/src/test/.../VarnostPrenosaTest.kt).
 */
object VarnostPrenosa {

    private val HEX64 = Regex("^[0-9a-f]{64}$")

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    /**
     * entry.jar F-Droida: sprejmemo samo natanko enega podpisnika, katerega potrdilo LISTA
     * (certificates[0]) ima SHA-256 enak [pin]. Ostala potrdila v verigi niso preverjena
     * (JarVerifier verige ne preveri), zato jih ne smemo upostevati.
     */
    fun preveriPodpisnikaVnosa(podpisniki: Array<out CodeSigner>?, pin: String) {
        if (podpisniki == null || podpisniki.isEmpty()) {
            throw SecurityException("entry.json ni podpisan")
        }
        if (podpisniki.size != 1) throw SecurityException("entry.json ima vec podpisnikov")
        val list = podpisniki[0].signerCertPath.certificates.firstOrNull()
            ?: throw SecurityException("entry.json nima potrdila")
        if (hex(MessageDigest.getInstance("SHA-256").digest(list.encoded)) != pin.lowercase()) {
            throw SecurityException("entry.jar ni podpisan s kljucem F-Droid")
        }
    }

    /** Polje `digest` iz GitHub API (`sha256:<64 hex>`) v male crke; null, ce ga ni ali ni veljavno. */
    fun sha256IzDigest(digest: String?): String? {
        if (digest == null || !digest.startsWith("sha256:")) return null
        return digest.removePrefix("sha256:").lowercase().takeIf { HEX64.matches(it) }
    }

    /** Vsota prenesene datoteke se mora ujemati s pricakovano; brez pricakovane vsote ni namestitve. */
    fun preveriVsoto(izracunana: String, pricakovana: String?) {
        if (pricakovana.isNullOrBlank() || !HEX64.matches(pricakovana)) {
            throw SecurityException("izdaja nima kontrolne vsote SHA-256")
        }
        if (izracunana.lowercase() != pricakovana) {
            throw SecurityException("kontrolna vsota se ne ujema z izdajo")
        }
    }

    private val SEGMENT = Regex("^[A-Za-z0-9._-]+$")

    /**
     * Preveri `browser_download_url` Safeer izdaje: samo
     * https://github.com/<lastnik>/<repo>/releases/download/<oznaka>/<ime>, brez uporabnika, vrat,
     * poizvedbe, fragmenta, kodiranih znakov (%), poševnice nazaj in segmentov . ali ..
     * Zadnji segment mora biti natanko ime sredstva [ime]. Vrne URL ali null.
     */
    fun preveriUrlIzdaje(url: String, lastnikRepo: String, ime: String): String? {
        if (url.any { it == '%' || it == '\\' || it.isWhitespace() || it.code < 0x20 }) return null
        val uri = try {
            URI(url)
        } catch (_: URISyntaxException) {
            return null
        }
        if (!uri.isAbsolute || uri.isOpaque) return null
        if (uri.scheme != "https") return null
        if (uri.rawUserInfo != null || uri.port != -1) return null
        if (uri.host != "github.com") return null
        if (uri.rawQuery != null || uri.rawFragment != null) return null
        val pot = uri.rawPath ?: return null
        val predpona = "/$lastnikRepo/releases/download/"
        if (!pot.startsWith(predpona)) return null
        val ostanek = pot.removePrefix(predpona).split('/')
        if (ostanek.size != 2) return null
        if (ostanek.any { it == "." || it == ".." || !SEGMENT.matches(it) }) return null
        if (ostanek[1] != ime) return null
        if (uri.normalize() != uri) return null
        return uri.toString()
    }

    /** Dovoljeni hosti za povezave in preusmeritve: natancna imena in pripone (".githubusercontent.com"). */
    data class Politika(
        val hosti: Set<String>,
        val pripone: Set<String> = emptySet(),
        val sheme: Set<String> = setOf("https"),
        val najvecPreusmeritev: Int = 5
    ) {
        fun dovoli(url: URL): Boolean {
            val host = url.host?.lowercase() ?: return false
            if (url.protocol !in sheme) return false
            if (url.userInfo != null) return false
            // EEE9: samo privzeta vrata https (preusmeritev na drugo vrata ni dovoljena).
            if (url.protocol == "https" && url.port != -1 && url.port != 443) return false
            return host in hosti || pripone.any { host.endsWith(it) && host.length > it.length }
        }
    }

    val GITHUB = Politika(
        hosti = setOf("api.github.com", "github.com"),
        pripone = setOf(".githubusercontent.com")
    )

    val FDROID = Politika(hosti = setOf("f-droid.org"), pripone = setOf(".f-droid.org"))

    /**
     * Politika za vir iz naslova, ki ga sestavimo sami (konstante virov): natancen gostitelj tega naslova;
     * F-Droid ohrani se svoje pripone. Izzy in druga zrcala tako ne odpovejo (pregled EEE1).
     */
    fun politikaVira(url: String): Politika {
        val host = URL(url).host?.lowercase().orEmpty()
        return if (host in FDROID.hosti) FDROID else Politika(hosti = setOf(host))
    }

    /** URL po preusmeritvi (relativen Location razresimo glede na [trenutni]); null, ce ni dovoljen. */
    fun naslednjiUrl(trenutni: URL, lokacija: String?, politika: Politika): URL? {
        if (lokacija.isNullOrBlank()) return null
        val nov = try {
            trenutni.toURI().resolve(lokacija.trim()).toURL()
        } catch (_: Exception) {
            return null
        }
        return nov.takeIf { politika.dovoli(it) }
    }

    /**
     * Odpre povezavo brez samodejnih preusmeritev: vsako preusmeritev rocno preverimo s [politika]
     * (samo https in dovoljeni hosti). Vrne povezavo s koncnim (ne-preusmeritvenim) odgovorom.
     */
    fun odpri(
        url: String,
        politika: Politika,
        glave: Map<String, String> = emptyMap(),
        connectTimeout: Int = 15_000,
        readTimeout: Int = 30_000
    ): HttpURLConnection {
        var trenutni = URL(url)
        if (!politika.dovoli(trenutni)) throw IOException("nedovoljen naslov: ${trenutni.host}")
        repeat(politika.najvecPreusmeritev + 1) {
            val c = (trenutni.openConnection() as HttpURLConnection).apply {
                this.connectTimeout = connectTimeout
                this.readTimeout = readTimeout
                instanceFollowRedirects = false
                glave.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            val koda = c.responseCode
            if (koda !in 300..399 || koda == 304) return c
            val lokacija = c.getHeaderField("Location")
            c.disconnect()
            trenutni = naslednjiUrl(trenutni, lokacija, politika)
                ?: throw IOException("nedovoljena preusmeritev ($koda)")
        }
        throw IOException("prevec preusmeritev")
    }

    /** Intent.FLAG_GRANT_*_URI_PERMISSION (1, 2, 64, 128); namera potrditve jih ne potrebuje. */
    const val ZASTAVICE_DOVOLJENJ_URI = 0x1 or 0x2 or 0x40 or 0x80

    /**
     * Ali smemo zagnati namero iz EXTRA_INTENT (potrditev namestitve): razresi se v sistemsko
     * aplikacijo in izrecni paket/komponenta (ce je nastavljena) je isti kot razreseni.
     */
    fun jeVarnaPotrditev(
        izrecniPaket: String?,
        paketKomponente: String?,
        razreseniPaket: String?,
        razresenSistemski: Boolean,
        lastniPaket: String? = null
    ): Boolean {
        if (razreseniPaket.isNullOrEmpty() || !razresenSistemski) return false
        // Izbirnik ("android") pomeni vec ciljev, lastni paket ni namescevalnik (pregled EEE2/EEE3).
        if (razreseniPaket == "android" || razreseniPaket == lastniPaket) return false
        if (izrecniPaket != null && izrecniPaket != razreseniPaket) return false
        if (paketKomponente != null && paketKomponente != razreseniPaket) return false
        return true
    }
}
