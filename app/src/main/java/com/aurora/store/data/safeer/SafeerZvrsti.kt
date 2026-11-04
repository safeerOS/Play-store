/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.safeer

/**
 * Zvrsti stranske vrstice na TV (lastnik 3. 11. 2026, 17:48: kot Medijski center - Video, Glasba, Igre, Novice ...).
 * Skupina se doloci iz zvrsti v kazalu (F-Droid ima ~115 podrobnih, IzzyOnDroid 25 splosnih), ne rocno po aplikaciji.
 * Zvrsti izmerjene v kazalih 3. 11. 2026. Ciste funkcije (SafeerZvrstiTest).
 */
object SafeerZvrsti {

    enum class Skupina {
        VIDEO,
        GLASBA,
        IGRE,
        NOVICE,
        KOMUNIKACIJA,
        IZOBRAZEVANJE,
        SPORT,
        INTERNET,
        VARNOST,
        ORODJA
    }

    private val PRESLIKAVA: Map<String, List<Skupina>> = buildMap {
        fun daj(s: Skupina, vararg z: String) = z.forEach { put(it, (get(it) ?: emptyList()) + s) }
        daj(Skupina.VIDEO, "Online Media Player", "Local Media Player", "Cast", "Gallery", "Camera")
        daj(
            Skupina.GLASBA,
            "Local Media Player",
            "Music Practice Tool",
            "Radio",
            "Podcast",
            "Lyrics",
            "Ambient Sound"
        )
        daj(Skupina.IGRE, "Games", "Dice", "Emulator", "Game Helper", "Visual Novel")
        daj(Skupina.NOVICE, "News", "Reading", "Ebook Reader", "Forum", "Audiobook")
        daj(
            Skupina.KOMUNIKACIJA,
            "Messaging",
            "Phone & SMS",
            "Email",
            "Voice & Video Chat",
            "Social Network",
            "Contact",
            "Push"
        )
        daj(
            Skupina.IZOBRAZEVANJE,
            "Science & Education",
            "Translation & Dictionary",
            "Educational Game"
        )
        daj(
            Skupina.SPORT,
            "Sports & Health", "Workout", "Health Manager", "Diet", "Medication", "Meditation",
            "Mental Health", "Habit Tracker", "Sport Game"
        )
        daj(
            Skupina.INTERNET,
            "Internet", "Browser", "Download", "Cloud Storage & File Sync", "File Transfer",
            "Bookmark", "VPN & Proxy", "DNS & Hosts", "Remote Access", "Network Analyzer",
            "Connectivity", "AI Chat"
        )
        daj(
            Skupina.VARNOST,
            "Security",
            "Password & 2FA",
            "Firewall",
            "File Encryption & Vault",
            "Text Encryption"
        )
    }

    private val VIDEO_ALI_GLASBA = setOf(Skupina.VIDEO, Skupina.GLASBA)

    /**
     * Skupine aplikacije z zvrstmi [zvrsti]. »… Game« je vedno Igre. Splosna »Multimedia« (IzzyOnDroid nima podrobnejse)
     * gre pod Video in Glasba, ce aplikacija nima natancnejse; brez znane zvrsti je Orodja, da je vsaka aplikacija
     * dosegljiva.
     */
    fun skupine(zvrsti: List<String>): Set<Skupina> {
        val izid = LinkedHashSet<Skupina>()
        for (z in zvrsti) {
            PRESLIKAVA[z]?.let { izid += it }
            if (z.endsWith(" Game")) izid += Skupina.IGRE
        }
        if ("Multimedia" in zvrsti && izid.none { it in VIDEO_ALI_GLASBA }) izid += VIDEO_ALI_GLASBA
        if (izid.isEmpty()) izid += Skupina.ORODJA
        return izid
    }

    /** Najnovejsi po [cas], vsak paket enkrat, najvec [n] (Domov: nedavno posodobljene, nove). */
    fun <T> najnovejse(seznam: List<T>, n: Int, cas: (T) -> Long, paket: (T) -> String): List<T> =
        seznam.filter { cas(it) > 0 }.sortedByDescending(cas).distinctBy(paket).take(n)

    /** Priljubljene so na napravi kot »vir:paket«. */
    fun kljuc(vir: String, paket: String): String = "$vir:$paket"

    /**
     * Priljubljena aplikacija odprtega vira je vezana na paket, ne na vir (neodvisni pregled 4. 11. 2026: zdruzena
     * kartica je zamenjala vir in priljubljena je izginila). Velja tudi star zapis »vir:paket« - brez izgube.
     */
    fun priljubljenaOdprta(priljubljene: Set<String>, paket: String): Boolean =
        priljubljene.any { it == paket || it.substringAfter(':', "") == paket }

    /** Preklop po paketu: doda »paket«, odstrani paket in vse stare zapise »vir:paket«. */
    fun preklopiOdprto(priljubljene: Set<String>, paket: String): Set<String> =
        if (priljubljenaOdprta(priljubljene, paket)) {
            priljubljene.filterNot { it == paket || it.substringAfter(':', "") == paket }.toSet()
        } else {
            priljubljene + paket
        }

    fun preklopi(priljubljene: Set<String>, kljuc: String): Set<String> =
        if (kljuc in priljubljene) priljubljene - kljuc else priljubljene + kljuc

    /** Posodobitev iz odprtega vira: novejsa koda v kazalu in isti podpis (iz istega vira). */
    fun jePosodobitev(namescenaKoda: Long?, kodaKazala: Long, istiPodpis: Boolean): Boolean =
        namescenaKoda != null && kodaKazala > namescenaKoda && istiPodpis
}
