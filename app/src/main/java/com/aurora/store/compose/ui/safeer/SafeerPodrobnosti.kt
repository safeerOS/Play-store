/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.safeer

import android.content.ActivityNotFoundException
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.aurora.store.R
import com.aurora.store.compose.composable.SafeerGumb
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.data.installer.AppInstaller
import com.aurora.store.util.PackageUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class PodatkiNaprave(
    val ime: String,
    val verzija: String?,
    val ikona: ImageBitmap?,
    val odpri: Boolean
)

private fun podatki(context: Context, paket: String): PodatkiNaprave? = try {
    val pm = context.packageManager
    val info = pm.getApplicationInfo(paket, 0)
    PodatkiNaprave(
        ime = pm.getApplicationLabel(info).toString(),
        verzija = pm.getPackageInfo(paket, 0).versionName,
        ikona = try {
            pm.getApplicationIcon(info).toBitmap(192, 192).asImageBitmap()
        } catch (_: Exception) {
            null
        },
        odpri = PackageUtil.getLaunchIntent(context, paket) != null
    )
} catch (_: Exception) {
    null
}

/**
 * Podrobnosti brez seje Google (lastnik 3. 11. 2026): namescena aplikacija pokaze podatke z naprave (ime, ikona, verzija,
 * Odpri, Odstrani), sicer samo paket; v obeh primerih besedilo, da so podrobnosti iz Google Play na voljo po prijavi z
 * lastnim racunom, in gumb Prijava. Nikoli surovo besedilo izjeme (prej: »Attempt to invoke virtual method ...«).
 */
@Composable
fun SafeerPodrobnostiNaprave(packageName: String, onNavigateTo: (Destination) -> Unit) {
    val context = LocalContext.current
    var osvezi by remember { mutableIntStateOf(0) }
    // Po Odstrani se uporabnik vrne iz sistemskega okna: podatke preberemo znova.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { osvezi++ }
    // PackageManager in ikona z ozadja (neodvisni pregled 3. 11. 2026).
    val prebrano by produceState<Pair<Boolean, PodatkiNaprave?>>(
        false to null,
        packageName,
        osvezi
    ) {
        value = true to withContext(Dispatchers.IO) { podatki(context, packageName) }
    }
    if (!prebrano.first) {
        Box(Modifier.fillMaxSize().background(Color(0xFF0D1214)))
        return
    }
    val p = prebrano.second
    val prviGumb = remember { FocusRequester() }
    LaunchedEffect(p != null) {
        try {
            prviGumb.requestFocus()
        } catch (_: Exception) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1214))
            .safeDrawingPadding()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        p?.ikona?.let {
            Image(bitmap = it, contentDescription = null, modifier = Modifier.size(96.dp))
            Spacer(Modifier.height(12.dp))
        }
        Text(
            p?.ime ?: packageName,
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            if (p != null) {
                stringResource(R.string.safeer_installed_version, p.verzija.orEmpty()) +
                    "  ·  " + packageName
            } else {
                stringResource(R.string.safeer_not_installed) + "  ·  " + packageName
            },
            color = Color(0xCCFFFFFF),
            fontSize = 14.sp
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.safeer_details_need_google),
            color = Color(0xCCFFFFFF),
            fontSize = 15.sp,
            modifier = Modifier.widthIn(max = 560.dp)
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (p != null && p.odpri) {
                SafeerGumb(
                    stringResource(R.string.safeer_open),
                    true,
                    Modifier.focusRequester(prviGumb)
                ) {
                    try {
                        context.startActivity(PackageUtil.getLaunchIntent(context, packageName))
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, R.string.unable_to_open, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            if (p != null) {
                // Odstrani nikoli ni prvi fokus (lastnik 4. 11. 2026); brez Odpri ima fokus Prijava.
                SafeerGumb(
                    stringResource(R.string.safeer_uninstall),
                    false
                ) { AppInstaller.uninstall(context, packageName) }
            }
            SafeerGumb(
                stringResource(R.string.safeer_sign_in_google),
                p == null,
                if (p == null || !p.odpri) Modifier.focusRequester(prviGumb) else Modifier
            ) { onNavigateTo(Destination.GoogleLogin()) }
        }
    }
}
