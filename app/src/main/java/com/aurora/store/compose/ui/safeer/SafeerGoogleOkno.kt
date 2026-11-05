/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.safeer

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.extensions.requiresObbDir
import com.aurora.gplayapi.data.models.App
import com.aurora.store.R
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.data.installer.AppInstaller
import com.aurora.store.data.model.AppState
import com.aurora.store.data.model.PermissionType
import com.aurora.store.data.providers.PermissionProvider.Companion.isGranted
import com.aurora.store.data.safeer.SafeerDom
import com.aurora.store.data.safeer.SafeerGoogle
import com.aurora.store.data.safeer.SafeerGoogle.Dejanje
import com.aurora.store.data.safeer.SafeerTelefon
import com.aurora.store.util.PackageUtil
import com.aurora.store.viewmodel.details.AppDetailsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun stanje(s: AppState, nalozeno: Boolean): SafeerGoogle.Stanje = when (s) {
    is AppState.Error -> SafeerGoogle.Stanje.NAPAKA
    is AppState.Loading -> SafeerGoogle.Stanje.NALAGAM
    is AppState.Installed -> SafeerGoogle.Stanje.NAMESCENA
    is AppState.Updatable -> SafeerGoogle.Stanje.POSODOBITEV
    is AppState.Unavailable, is AppState.Archived -> SafeerGoogle.Stanje.NI
    is AppState.Downloading, is AppState.Queued, is AppState.Purchasing ->
        SafeerGoogle.Stanje.PRENOS
    is AppState.Verifying, is AppState.Installing -> SafeerGoogle.Stanje.NAMESCAM
}.let { if (!nalozeno && it != SafeerGoogle.Stanje.NAPAKA) SafeerGoogle.Stanje.NALAGAM else it }

/**
 * Okno aplikacije Google Play v slogu Safeer (lastnik 3. 11. 2026, 19:25 in 20:30): isto okno kot F-Droid in
 * IzzyOnDroid. Zaledje je Aurorin AppDetailsViewModel (podrobnosti, prenos, namestitev, napake), zaslon je nas.
 * Placljive aplikacije so oznacene in jih ne ponudimo; za OBB najprej dostop do shrambe; napaka namestitve je v oknu.
 */
@Composable
fun SafeerGoogleOkno(
    packageName: String,
    onNavigateTo: (Destination) -> Unit,
    viewModel: AppDetailsViewModel
) {
    val context = LocalContext.current
    val nazaj = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val app by viewModel.app.collectAsStateWithLifecycle()
    val st by viewModel.state.collectAsStateWithLifecycle()
    val napaka by viewModel.installError.collectAsStateWithLifecycle()
    val priljubljena by viewModel.favourite.collectAsStateWithLifecycle()
    LaunchedEffect(packageName) { viewModel.fetchAppDetails(packageName) }

    val a = app
    val s = stanje(st, a != null)
    val shramba = a != null &&
        a.fileList.requiresObbDir() &&
        !isGranted(context, PermissionType.STORAGE_MANAGER)
    // PackageManager z ozadja (neodvisni pregled 3. 11. 2026); znova po vsaki spremembi stanja (namestitev).
    // Ime in ikona z naprave: ce Google aplikacije ne pozna (TV 4. 11. 2026, MovieFlix iz F-Droida), okno pokaze
    // namesceno aplikacijo in ne »Nalagam« skupaj z napako.
    var vrnitev by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vrnitev++ }
    val naprava by produceState(PodatkiGoogleNaprave(), packageName, st, vrnitev) {
        value = withContext(Dispatchers.IO) { podatkiNaprave(context, packageName) }
    }
    val odpre = naprava.odpre
    val namescena = naprava.namescena
    val dejanja = SafeerGoogle.dejanja(s, a?.isFree != false, shramba, odpre, namescena)
    val zapri: () -> Unit = { nazaj?.onBackPressed() }

    val besedila = mapOf(
        Dejanje.NAMESTI to stringResource(R.string.safeer_install),
        Dejanje.POSODOBI to stringResource(R.string.safeer_update),
        Dejanje.ODPRI to stringResource(R.string.safeer_open),
        Dejanje.ODSTRANI to stringResource(R.string.safeer_uninstall),
        Dejanje.PREKLICI to stringResource(R.string.action_cancel),
        Dejanje.DOVOLI_SHRAMBO to stringResource(R.string.safeer_allow_storage),
        Dejanje.PONOVI to stringResource(R.string.safeer_retry),
        Dejanje.ZAPRI to stringResource(R.string.safeer_close)
    )
    val gumbi = dejanja.map { d ->
        GumbOkna(
            besedila.getValue(d),
            d == Dejanje.NAMESTI || d == Dejanje.POSODOBI,
            SafeerGoogle.nevarno(d)
        ) {
            when (d) {
                Dejanje.NAMESTI, Dejanje.POSODOBI -> a?.let { viewModel.enqueueDownload(it) }
                Dejanje.ODPRI -> try {
                    context.startActivity(PackageUtil.getLaunchIntent(context, packageName))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.unable_to_open, Toast.LENGTH_SHORT).show()
                }
                Dejanje.ODSTRANI -> AppInstaller.uninstall(context, packageName)
                Dejanje.PREKLICI -> a?.let { viewModel.cancelDownload(it) }
                Dejanje.DOVOLI_SHRAMBO -> onNavigateTo(
                    Destination.PermissionRationale(setOf(PermissionType.STORAGE_MANAGER))
                )
                Dejanje.PONOVI -> viewModel.fetchAppDetails(packageName)
                Dejanje.ZAPRI -> zapri()
            }
        }
    }.toMutableList()
    // TV: aplikacija, ki je Google ne ponudi za TV, se lahko namesti s profilom tablice (kot v 4.8.5).
    val err = napaka
    val tablicaIzbrana = remember(err, packageName) {
        SafeerTelefon.dovoljeno(context, packageName)
    }
    if (a != null &&
        err != null &&
        SafeerTelefon.ponudiTablico(
            SafeerTelefon.jeTelevizor(context),
            SafeerTelefon.niPodprto(err.error),
            tablicaIzbrana
        )
    ) {
        gumbi.add(
            0,
            GumbOkna(stringResource(R.string.safeer_download_tablet), true, nevaren = true) {
                SafeerTelefon.dovoli(context, a.packageName)
                viewModel.dismissInstallError()
                viewModel.enqueueDownload(a)
            }
        )
    }

    val stanjeBesedilo = when (val x = st) {
        is AppState.Downloading -> stringResource(R.string.safeer_downloading, x.progress.toInt())
        is AppState.Queued, is AppState.Purchasing -> stringResource(R.string.safeer_downloading, 0)
        is AppState.Verifying, is AppState.Installing -> stringResource(R.string.safeer_installing)
        else -> null
    }
    val opomba = when {
        s == SafeerGoogle.Stanje.NAPAKA -> stringResource(R.string.safeer_details_error)
        err != null -> if (SafeerTelefon.niPodprto(err.error) && tablicaIzbrana) {
            stringResource(R.string.safeer_not_offered_tablet)
        } else if (SafeerTelefon.niPodprto(err.error)) {
            stringResource(R.string.safeer_not_offered_tv) + " " +
                stringResource(R.string.safeer_tablet_hint)
        } else {
            stringResource(R.string.safeer_install_failed) + (err.error?.let { ": $it" } ?: "")
        }
        a != null && !a.isFree -> stringResource(R.string.safeer_paid_app, a.price)
        shramba -> stringResource(R.string.safeer_needs_storage)
        else -> null
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0D1214))) {
        SafeerOkno(
            ime = a?.displayName ?: naprava.ime ?: packageName,
            ikona = a?.iconArtwork?.url ?: naprava.ikona,
            opis = a?.shortDescription.orEmpty(),
            podatki = if (a == null && s == SafeerGoogle.Stanje.NAPAKA) {
                // Napaka brez podatkov Google: samo, kar ve naprava (nikoli hkrati »Nalagam«).
                listOfNotNull(
                    naprava.verzija.takeIf { it.isNotBlank() }?.let {
                        stringResource(R.string.safeer_installed_version, it)
                    },
                    packageName
                )
            } else if (a == null) {
                listOf(stringResource(R.string.safeer_loading_details))
            } else {
                listOfNotNull(
                    naprava.verzija.takeIf { it.isNotBlank() }?.let {
                        stringResource(R.string.safeer_installed_version, it)
                    },
                    // Brez »0 MB« (TV 4. 11. 2026, Yahoo Mail): velikost samo, ce jo Google pove.
                    stringResource(R.string.safeer_available_version, a.versionName) +
                        velikostGoogle(a).let { if (it == null) "" else "  ·  $it" },
                    stringResource(R.string.safeer_source_google) + "  ·  " + a.packageName,
                    a.developerName.takeIf { it.isNotBlank() }
                )
            },
            // Odtis, kot ga navaja Google Play - ni nasa preverba (neodvisni pregled 3. 11. 2026).
            podpisnikOznaka = R.string.safeer_signer_google,
            podpisnik = a?.certificateSetList?.firstOrNull()?.certificateSet
                ?.let { SafeerGoogle.podpisHex(it) }?.let { podpisZDvopicji(it) },
            opozorilo = null,
            opomba = opomba,
            stanje = stanjeBesedilo,
            gumbi = gumbi,
            priljubljena = if (a != null) priljubljena else null,
            preklopiPriljubljeno = { a?.let { viewModel.toggleFavourite(it) } },
            zapri = zapri
        )
    }
}

/** Kar o paketu ve naprava. */
private class PodatkiGoogleNaprave(
    val namescena: Boolean = false,
    val odpre: Boolean = false,
    val verzija: String = "",
    val ime: String? = null,
    val ikona: ImageBitmap? = null
)

private fun podatkiNaprave(context: android.content.Context, paket: String): PodatkiGoogleNaprave {
    if (!PackageUtil.isInstalled(context, paket)) return PodatkiGoogleNaprave()
    val verzija = PackageUtil.getInstalledVersionName(context, paket)
    val pm = context.packageManager
    val info = try {
        pm.getApplicationInfo(paket, 0)
    } catch (_: Exception) {
        null
    }
    return PodatkiGoogleNaprave(
        namescena = true,
        odpre = PackageUtil.getLaunchIntent(context, paket) != null,
        verzija = verzija,
        ime = info?.let { pm.getApplicationLabel(it).toString() },
        ikona = try {
            info?.let { pm.getApplicationIcon(it).toBitmap(192, 192).asImageBitmap() }
        } catch (_: Exception) {
            null
        }
    )
}

/** Velikost aplikacije Google Play; brez nicle (velikost ali vsota datotek, sicer nic). */
private fun velikostGoogle(a: App): String? =
    SafeerDom.megabajti(a.size.takeIf { it > 0 } ?: a.fileList.sumOf { it.size })
