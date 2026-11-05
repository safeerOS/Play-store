/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.accounts

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.gplayapi.helpers.AuthHelper
import com.aurora.store.AuroraApp
import com.aurora.store.R
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.data.event.AuthEvent
import com.aurora.store.data.model.AuthState
import com.aurora.store.data.safeer.SafeerPrijavaPravila
import com.aurora.store.util.AC2DMUtil
import com.aurora.store.util.Preferences
import com.aurora.store.util.RestartUtil
import com.aurora.store.viewmodel.auth.AuthViewModel

private const val EMBEDDED_SETUP_URL = "https://accounts.google.com/EmbeddedSetup"
private const val AUTH_TOKEN = "oauth_token"

// Google's EmbeddedSetup post-login page renders the account as e.g.
// <div data-profile-identifier data-email="user@gmail.com">...</div>;
// the legacy id="profileIdentifier" selector no longer matches.
private const val JS_PROFILE_EMAIL = """
    (function() {
        var el = document.querySelector('[data-profile-identifier][data-email]');
        return el ? el.getAttribute('data-email') : null;
    })();
"""

/**
 * Daljinec v prijavi Google (lastnik 3. 11. 2026). Izmerjeno na testnem telefonu s tipkami DPAD in TAB: WebView ima
 * fokus, Chromium pa puscic ne pretvori v premik fokusa (brez prostorske navigacije) in fokus ni viden. Skript doda
 * vidno obrobo fokusa, GOR/DOL (in LEVO/DESNO zunaj polja) premakne fokus na prejsnji/naslednji vidni element
 * obrazca, prvo polje dobi fokus. Ne bere in ne posilja vsebine polj; OK in tipkovnica ostaneta kot v WebView.
 */
private const val JS_DALJINEC = """
    (function() {
        if (window.__safeerDaljinec) return;
        window.__safeerDaljinec = true;
        var slog = document.createElement('style');
        slog.textContent = ':focus{outline:3px solid #2DD4BF !important;outline-offset:2px !important}';
        (document.head || document.documentElement).appendChild(slog);
        var IZBOR = 'input:not([type=hidden]),button,a[href],select,textarea,[role=button],' +
            '[role=link],[role=checkbox],[role=radio],[tabindex]:not([tabindex="-1"])';
        function vidni() {
            return Array.prototype.filter.call(document.querySelectorAll(IZBOR), function(e) {
                if (e.disabled) return false;
                var r = e.getBoundingClientRect();
                var s = getComputedStyle(e);
                return r.width > 0 && r.height > 0 && s.visibility != 'hidden' && s.display != 'none';
            });
        }
        function premakni(k) {
            var l = vidni();
            if (!l.length) return false;
            var i = l.indexOf(document.activeElement);
            var n = i < 0 ? 0 : i + k;
            if (n < 0 || n >= l.length) return false;
            l[n].focus();
            l[n].scrollIntoView({block: 'center'});
            return true;
        }
        document.addEventListener('keydown', function(e) {
            var a = document.activeElement;
            // N5: izbirni seznam, urejevalno polje in seznam z vlogo listbox/option puscice potrebujejo sami.
            if (a && (a.tagName == 'SELECT' || a.isContentEditable ||
                    (a.closest && a.closest('[role=listbox],[role=option],[contenteditable]')))) return;
            var vnos = a && (a.tagName == 'INPUT' || a.tagName == 'TEXTAREA');
            var k = 0;
            if (e.key == 'ArrowDown') k = 1;
            else if (e.key == 'ArrowUp') k = -1;
            else if (!vnos && e.key == 'ArrowRight') k = 1;
            else if (!vnos && e.key == 'ArrowLeft') k = -1;
            if (k && premakni(k)) { e.preventDefault(); e.stopPropagation(); }
        }, true);
        if (!document.activeElement || document.activeElement == document.body) {
            var polje = vidni().filter(function(e) { return e.tagName == 'INPUT'; })[0];
            if (polje) polje.focus(); else premakni(1);
        }
    })();
"""

@Composable
fun GoogleLoginScreen(
    onNavigateTo: (Destination) -> Unit,
    addAccount: Boolean = false,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    var progress by remember { mutableFloatStateOf(0f) }
    var isIndeterminate by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(true) }
    var spletni by remember { mutableStateOf<WebView?>(null) }
    var nazajVSpletu by remember { mutableStateOf(false) }

    // Nazaj na daljincu: najprej korak nazaj v prijavi Google (npr. z gesla na e-posto), sele nato zapre prijavo.
    BackHandler(enabled = nazajVSpletu) { spletni?.goBack() }

    LaunchedEffect(Unit) {
        AuroraApp.events.authEvent.collect { event ->
            if (event is AuthEvent.GoogleLogin) {
                if (event.success) {
                    if (addAccount) {
                        viewModel.addGoogleAuthData(event.email, event.token)
                    } else {
                        viewModel.buildGoogleAuthData(
                            event.email,
                            event.token,
                            AuthHelper.Token.AAS
                        )
                    }
                } else {
                    Toast.makeText(context, R.string.toast_aas_token_failed, Toast.LENGTH_LONG)
                        .show()
                    onNavigateTo(if (addAccount) Destination.Accounts else Destination.Splash())
                }
            }
        }
    }

    // In add-account mode the user is already signed in (authState is Valid), so don't let the
    // authState effect bounce to Main. Navigate back to the account screen once the add completes.
    if (addAccount) {
        LaunchedEffect(Unit) {
            viewModel.accountAdded.collect { ok ->
                if (!ok) {
                    Toast.makeText(context, R.string.toast_aas_token_failed, Toast.LENGTH_LONG)
                        .show()
                }
                onNavigateTo(Destination.Accounts)
            }
        }
    } else {
        LaunchedEffect(authState) {
            when (authState) {
                // Prva prijava: pomocniki gplayapi so @Singleton z AuthData ob nastanku (brez seje BOGUS, ze ob
                // zaslonu Safeer/F-Droid), zato po prijavi proces znova zazenemo kot pri preklopu racuna (RestartUtil),
                // sicer bi trgovina Google do ponovnega zagona padala (lastnik 3. 11. 2026).
                AuthState.SignedIn -> RestartUtil.restart(context)
                AuthState.Valid -> onNavigateTo(
                    Destination.Main(
                        Preferences.getInteger(context, Preferences.PREFERENCE_DEFAULT_SELECTED_TAB)
                    )
                )
                is AuthState.Failed -> onNavigateTo(Destination.Splash())
                else -> Unit
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isLoading) {
            if (isIndeterminate) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val cookieManager = CookieManager.getInstance()
                WebView(ctx).apply {
                    // TV 3. 11. 2026: fokus daljinca je ostal v Compose in ni prisel v stran prijave. WebView mora
                    // biti fokusabilen in fokus dobi takoj ter po vsaki nalozeni strani (DPAD med polji in gumbi).
                    isFocusable = true
                    isFocusableInTouchMode = true
                    spletni = this
                    cookieManager.removeAllCookies(null)
                    cookieManager.acceptThirdPartyCookies(this)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            super.onProgressChanged(view, newProgress)
                            if (newProgress != 0) {
                                isIndeterminate = false
                                progress = newProgress / 100f
                                isLoading = newProgress < 100
                            } else {
                                isIndeterminate = true
                                isLoading = true
                            }
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun doUpdateVisitedHistory(
                            view: WebView,
                            url: String?,
                            isReload: Boolean
                        ) {
                            nazajVSpletu = view.canGoBack()
                        }

                        // S1 (5. 11. 2026): glavni okvir samo po Googlu; druga spletna stran zunaj, druge sheme nikamor.
                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: WebResourceRequest
                        ): Boolean {
                            if (!request.isForMainFrame) return false
                            return preusmeriIzPrijave(ctx, request.url.toString())
                        }

                        @Deprecated("Android 6 nima WebResourceRequest")
                        override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean =
                            preusmeriIzPrijave(ctx, url)

                        override fun onPageFinished(view: WebView, url: String) {
                            nazajVSpletu = view.canGoBack()
                            if (!view.hasFocus()) view.requestFocus(View.FOCUS_DOWN)
                            view.evaluateJavascript(JS_DALJINEC, null)
                            // S1: zeton in e-naslov samo s strani accounts.google.com, ne s tuje strani (login CSRF).
                            if (!SafeerPrijavaPravila.zetonDovoljen(url)) return
                            val cookies = CookieManager.getInstance().getCookie(url) ?: return
                            val cookieMap = AC2DMUtil.parseCookieString(cookies)
                            val oauthToken = cookieMap[AUTH_TOKEN] ?: return
                            view.evaluateJavascript(JS_PROFILE_EMAIL) { result ->
                                val email = result.trim('"')
                                viewModel.buildAuthData(view.context, email, oauthToken)
                            }
                        }
                    }

                    settings.apply {
                        allowContentAccess = true
                        domStorageEnabled = true
                        javaScriptEnabled = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            safeBrowsingEnabled = false
                        }
                    }

                    loadUrl(EMBEDDED_SETUP_URL)
                    requestFocus(View.FOCUS_DOWN)
                }
            }
        )
    }
}

/**
 * Navigacija iz prijave (S1, 5. 11. 2026): true pomeni, da WebView strani NE nalozi. Google ostane v prijavi,
 * druga spletna stran se odpre v brskalniku (tam jo uporabnik vidi z naslovom), druge sheme se zavrnejo.
 */
private fun preusmeriIzPrijave(context: Context, url: String): Boolean =
    when (SafeerPrijavaPravila.navigacija(url)) {
        SafeerPrijavaPravila.Navigacija.V_PRIJAVI -> false
        SafeerPrijavaPravila.Navigacija.ZUNAJ -> {
            try {
                val namera = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                namera.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(namera)
            } catch (_: ActivityNotFoundException) {
                // Brez brskalnika (TV): strani ne odpremo nikjer, prijava ostane na Googlu.
            }
            true
        }
        SafeerPrijavaPravila.Navigacija.ZAVRNI -> true
    }
