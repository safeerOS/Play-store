package com.aurora.store.util

import java.io.File
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Najdbi 4 (RootInstaller, ukaz lupine) in 5 (PathUtil, ime datoteke s streznika). */
class VarnaPotTest {

    // Najdba 5 ------------------------------------------------------------------------------------

    @Test
    fun getLocalFileZavrneTraversal() {
        val koren = Files.createTempDirectory("safeer-pot").toFile()
        try {
            val mapa = File(koren, "cache/Downloads/com.primer/1").apply { mkdirs() }
            File(koren, "files").mkdirs()
            for (ime in listOf(
                "../../../../files/fdroid-katalog.json",
                "../base.apk",
                "a/b.apk",
                "..",
                ".",
                "",
                "a\\..\\b.apk",
                "a\u0000.apk"
            )) {
                try {
                    val f = VarnaPot.podrejenaDatoteka(mapa, ime)
                    fail("sprejeto '$ime' -> ${f.canonicalPath}")
                } catch (_: SecurityException) {
                }
            }
            assertEquals(File(mapa, "base.apk"), VarnaPot.podrejenaDatoteka(mapa, "base.apk"))
            assertEquals(
                File(mapa, "config.arm64_v8a.apk"),
                VarnaPot.podrejenaDatoteka(mapa, "config.arm64_v8a.apk")
            )
        } finally {
            koren.deleteRecursively()
        }
    }

    // Najdba 4 ------------------------------------------------------------------------------------

    /** Ukaz izvedemo v pravi /bin/sh z laznim `pm`; vsebina imena se ne sme izvesti. */
    @Test
    fun rootUkazNeIzvedeVsebineImena() {
        val sh = File("/bin/sh")
        assumeTrue("potrebuje /bin/sh", sh.canExecute())
        val delo = Files.createTempDirectory("safeer-root").toFile()
        try {
            val bin = File(delo, "bin").apply { mkdirs() }
            val argumenti = File(delo, "argumenti.txt")
            File(bin, "pm").apply {
                writeText(
                    "#!/bin/sh\ncat > /dev/null\nprintf '%s\\n' \"\$@\" > '${argumenti.path}'\n"
                )
                setExecutable(true)
            }
            val dokaz = File(delo, "VDRL")
            for (ime in listOf(
                "split\$(touch VDRL).apk",
                "split`touch VDRL`.apk",
                "split\";touch VDRL;\".apk",
                "split';touch VDRL;'.apk"
            )) {
                val apk = File(delo, "apk-mapa").apply { mkdirs() }
                val datoteka = File(apk, ime).apply { writeText("APK") }
                val ukaz = VarnaPot.ukazInstallWrite(
                    datoteka.absolutePath,
                    datoteka.length(),
                    7,
                    datoteka.name
                )
                // Ime ne sme vsebovati '/', zato vbrizgani ukaz ustvari VDRL v delovni mapi.
                val p = ProcessBuilder(sh.path, "-c", ukaz)
                    .directory(delo)
                    .apply { environment()["PATH"] = bin.path + ":/usr/bin:/bin" }
                    .redirectErrorStream(true)
                    .start()
                p.inputStream.readBytes()
                p.waitFor(20, TimeUnit.SECONDS)
                assertFalse("vbrizgan ukaz izveden za ime: $ime", dokaz.exists())
                assertEquals(listOf("install-write", "-S", "3", "7", ime), argumenti.readLines())
                datoteka.delete()
            }
        } finally {
            delo.deleteRecursively()
        }
    }

    @Test
    fun imePaketaZavrneNapadalnaImena() {
        val slaba = listOf(
            "", ".", "..", "../x", "../../x", "a/b", "a\\b", "a b", "a\u0000b", "a\nb"
        )
        for (ime in slaba) {
            try {
                VarnaPot.imePaketa(ime)
                org.junit.Assert.fail("sprejeto ime: $ime")
            } catch (_: SecurityException) {
            }
        }
        assertEquals("si.safeer.trgovina", VarnaPot.imePaketa("si.safeer.trgovina"))
        assertEquals(
            "com.google.android.trichromelibrary_1",
            VarnaPot.imePaketa("com.google.android.trichromelibrary_1")
        )
    }
}
