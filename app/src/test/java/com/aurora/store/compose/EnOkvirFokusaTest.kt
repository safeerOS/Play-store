/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose

import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * En okvir fokusa na element (lastnik 4. in 5. 11. 2026, TV): kartice in meni nimajo svojega zelenega roba ob
 * fokusu (okvir narise SafeerFokusOkvir), elementi z lastnim slogom fokusa (debelejsi rob ali obris ob fokusu) pa
 * se prijavijo z lastenFokus(), da okvir trgovine okrog njih ne rise. Pregled izvorne kode Safeer.
 */
class EnOkvirFokusaTest {

    private val mape = listOf(
        "src/main/java/com/aurora/store/compose/ui/safeer",
        "src/main/java/com/aurora/store/compose/composable"
    )

    /** Lasten pokazatelj fokusa: rob, ki se ob fokusu odebeli, ali obris polja ob fokusu. */
    private val lastenSlog = Regex(
        """if \((fokus|isFocused)\) [0-9.]+\.dp|focusedBorderColor|if \((fokus|isFocused)\) \{\s*BorderStroke"""
    )

    private fun datoteke(): List<File> = mape.map { File(it) }
        .filter { it.isDirectory }
        .flatMap { d -> d.listFiles { f -> f.extension == "kt" }.orEmpty().toList() }

    @Test
    fun elementZLastnimFokusomJePrijavljen() {
        val vse = datoteke()
        assumeTrue("izvorna koda ni dosegljiva", vse.isNotEmpty())
        val brezPrijave = vse.filter { f ->
            val besedilo = f.readText()
            lastenSlog.containsMatchIn(besedilo) && !besedilo.contains(".lastenFokus()")
        }.map { it.name }
        assertThat(brezPrijave).isEmpty()
        // SafeerGumb je en vir za vse gumbe in cipe: mora biti prijavljen.
        assertThat(vse.first { it.name == "SafeerGumb.kt" }.readText()).contains(".lastenFokus()")
    }

    @Test
    fun vstopVMeniNaIzbranoPostavko() {
        // TV 5. 11. 2026: iz vsebine je fokus pristal na geometrijsko najblizji postavki (Komunikacija) in jo
        // izbral. Vsak vstop fokusa v meni gre na izbrano postavko.
        val f = File("src/main/java/com/aurora/store/compose/ui/safeer/SafeerTrgovina.kt")
        assumeTrue("izvorna koda ni dosegljiva", f.isFile)
        val t = f.readText()
        assertThat(t).contains("onEnter = {")
        assertThat(t).contains("izbranaFokus.requestFocus()")
        assertThat(t).contains(".focusGroup()")
        // DOL na dnu menija ne gre v mrezo (TV 5. 11. 2026).
        assertThat(t).contains("FocusDirection.Down) cancelFocusChange()")
    }

    @Test
    fun karticeInMeniImajoOpis() {
        // Fokus-straza 5. 11. 2026: kartice in postavke menija v drevesu dostopnosti brez besedila.
        val brez = datoteke().filter { f ->
            val t = f.readText()
            t.contains("clickable(interactionSource = interakcija") &&
                f.name != "SafeerGumb.kt" &&
                !t.contains(".opisElementa(")
        }.map { it.name }
        assertThat(brez).isEmpty()
        // Opis takoj za clickable (isto, fokusirano vozlisce), ne pred njim (uiautomator 5. 11. 2026).
        val klik = Regex("""\.clickable\(interactionSource = interakcija[^\n]*\n""")
        val zaKlikom = Regex(
            """\.clickable\(interactionSource = interakcija[^\n]*\n(\s*//[^\n]*\n)*\s*\.opisElementa\("""
        )
        val narobe = datoteke().filter { it.name != "SafeerGumb.kt" }.filter { f ->
            val t = f.readText()
            klik.findAll(t).count() != zaKlikom.findAll(t).count()
        }.map { it.name }
        assertThat(narobe).isEmpty()
        // Opis brez otrok v semantiki: sicer ga Compose prestavi na umetno otrosko vozlisce brez fokusa
        // (uiautomator dom6: focused=true z content-desc "", otrok z opisom).
        val okvir = File(mape[1], "SafeerFokusOkvir.kt").readText()
        assertThat(okvir).containsMatch(
            """fun Modifier\.opisElementa\([^)]*\): Modifier = clearAndSetSemantics"""
        )
        // Klicatelji ne dodajo svojega cilja fokusa (focusable, selectable, toggleable): en cilj na element.
        val drugCilj = Regex("""\.(focusable|selectable|toggleable)\(""")
        val zDrugim = datoteke().filter { drugCilj.containsMatchIn(it.readText()) }.map { it.name }
        assertThat(zDrugim).isEmpty()
    }

    @Test
    fun oknoAplikacijeFokusNaVarenGumb() {
        // TV 5. 11. 2026: okno aplikacije je dalo fokus prvemu gumbu (»Namesti«) - en nenameren OK je namestil.
        val okno = File(mape[0], "SafeerOkno.kt")
        assumeTrue("izvorna koda ni dosegljiva", okno.isFile)
        val t = okno.readText()
        assertThat(t).contains("SafeerOknoGumbi.prviFokus(gumbi.map { it.nevaren })")
        assertThat(t).contains("if (i == prvi) Modifier.focusRequester(prviGumb)")
        assertThat(t).doesNotContain("if (i == 0) Modifier.focusRequester(prviGumb)")
        // Brez varnega gumba okno doda Zapri s fokusom.
        assertThat(t).contains("if (prvi < 0) {")
        // Gumbi iz skupne logike in Google povedo, kateri je nevaren.
        assertThat(t).contains("val n = SafeerOknoGumbi.nevaren(g)")
        val google = File(mape[0], "SafeerGoogleOkno.kt").readText()
        assertThat(google).contains("SafeerGoogle.nevarno(d)")
        assertThat(google).contains("R.string.safeer_download_tablet), true, nevaren = true)")
    }

    @Test
    fun karticeBrezLastnegaZelenegaRoba() {
        // Kartice in meni: rob iz robKartice (ob fokusu brez roba), ne SafeerMeta/Meta ob fokusu.
        val zelenRob = Regex(
            """if \(fokus\) (SafeerMeta|Meta) else Color\(0x[0-9A-F]+\)\s*\)?\s*,?\s*oblika"""
        )
        val z = datoteke().filter { zelenRob.containsMatchIn(it.readText()) }.map { it.name }
        assertThat(z).isEmpty()
    }
}
