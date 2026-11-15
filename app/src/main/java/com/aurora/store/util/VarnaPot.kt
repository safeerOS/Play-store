package com.aurora.store.util

import java.io.File

/** Varno sestavljanje poti in ukazov lupine iz imen, ki pridejo s streznika (brez odvisnosti od Androida). */
object VarnaPot {

    /**
     * Datoteka [ime] neposredno v mapi [mapa]. Zavrne prazno ime, ".", "..", locila poti (/ ali \),
     * znak NUL in vsako ime, katerega kanonicna pot ne lezi neposredno v kanonicni [mapa].
     */
    fun podrejenaDatoteka(mapa: File, ime: String): File {
        if (ime.isEmpty() ||
            ime == "." ||
            ime == ".." ||
            ime.any { it == '/' || it == '\\' || it == '\u0000' }
        ) {
            throw SecurityException("neveljavno ime datoteke")
        }
        val datoteka = File(mapa, ime)
        if (datoteka.canonicalFile.parentFile != mapa.canonicalFile) {
            throw SecurityException("datoteka zunaj mape za prenose")
        }
        return datoteka
    }

    private val IME_PAKETA = Regex("[A-Za-z0-9._-]+")

    /** Ime paketa ali knjiznice s streznika kot ena sestavina poti: samo [A-Za-z0-9._-], ne "." in "..". */
    fun imePaketa(ime: String): String {
        if (!IME_PAKETA.matches(ime) || ime == "." || ime == "..") {
            throw SecurityException("neveljavno ime paketa")
        }
        return ime
    }

    /** Niz v enojnih narekovajih za POSIX lupino (sh): ' zamenjamo z '\'' . */
    fun narekovaji(s: String): String = "'" + s.replace("'", "'\\''") + "'"

    /** Ukaz za `pm install-write`; vsi argumenti iz poti in imen so v enojnih narekovajih. */
    fun ukazInstallWrite(pot: String, velikost: Long, sejaId: Int, ime: String): String =
        "cat ${narekovaji(pot)} | pm install-write -S $velikost $sejaId ${narekovaji(ime)}"
}
