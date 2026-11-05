package com.aurora.store.compose.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.onFocusedBoundsChanged
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.aurora.store.data.safeer.SafeerFokusPravila

private val FokusBarva = Color(0xFF7EDCAB)

/** Koliko elementov z lastnim pokazateljem fokusa ima trenutno fokus (SafeerFokusPravila.stevec). */
class LastniFokus {
    var stevilo by mutableIntStateOf(0)
}

val LocalLastniFokus = staticCompositionLocalOf { LastniFokus() }

private class ImaFokus(var ima: Boolean = false)

/**
 * Fokus, ki ga element pokaze: samo, ce ima okno fokus. Lastnik 4. 11. 2026, 23:14: ob odprtem oknu aplikacije
 * (MovieFlix, fokus na »Odpri«) je kartica za oknom se kazala fokus - dva fokusa hkrati. Okno (AlertDialog) je
 * locen window; ob zaprtju se fokus in slog vrneta na kartico.
 */
@Composable
fun videnFokus(interakcija: MutableInteractionSource): Boolean {
    val fokus by interakcija.collectIsFocusedAsState()
    return fokus && LocalWindowInfo.current.isWindowFocused
}

/**
 * Element ima svoj pokazatelj fokusa (SafeerGumb, iskalno polje): SafeerFokusOkvir okrog njega ne rise (lastnik
 * 5. 11. 2026: en okvir na element). Postavi pred clickable/focusable, da opazuje njegov fokus.
 */
fun Modifier.lastenFokus(): Modifier = composed {
    val stanje = LocalLastniFokus.current
    val ta = remember { ImaFokus() }
    DisposableEffect(stanje) {
        onDispose {
            stanje.stevilo = SafeerFokusPravila.stevec(stanje.stevilo, ta.ima, false)
            ta.ima = false
        }
    }
    onFocusChanged { f ->
        stanje.stevilo = SafeerFokusPravila.stevec(stanje.stevilo, ta.ima, f.hasFocus)
        ta.ima = f.hasFocus
    }
}

/**
 * Opis elementa za bralnik zaslona in orodja (uiautomator): kartice in postavke menija so bile v drevesu
 * dostopnosti brez besedila (fokus-straza na TV 5. 11. 2026, View ''). [izbran] = izbrana postavka menija.
 * Postavi ZA clickable. clearAndSet: Compose UI (SemanticsNode.emitFakeNodes) vozliscu, ki zdruzuje potomce in
 * ima otroke, opis in vlogo prestavi na umetna otroska vozlisca - fokusirano vozlisce je imelo content-desc ""
 * (dom5 in dom6). Brez otrok v semantiki opis ostane na vozliscu s fokusom; besedila otrok so v opisu.
 */
fun Modifier.opisElementa(opis: String, izbran: Boolean? = null): Modifier = clearAndSetSemantics {
    contentDescription = opis
    role = Role.Button
    if (izbran != null) selected = izbran
}

/**
 * Rob kartice in postavke menija: ob fokusu brez lastnega okvirja, ker ga narise ta okvir (en vir). TV 4. 11. 2026,
 * 23:16: kartica Gridlink Mail je imela dva zelena okvirja (lasten rob 3 dp znotraj in ta okvir zunaj, vmes temna
 * reza).
 */
fun robKartice(fokus: Boolean, mirovanje: Color = Color(0x22FFFFFF)): BorderStroke =
    BorderStroke(1.dp, if (fokus) Color.Transparent else mirovanje)

/**
 * Safeer fokus okvir za vso Trgovino (daljinec): okoli elementa s fokusom narise jasen okvir v barvi Safeer.
 * Material gumbi, ikone in seznami (npr. podrobnosti aplikacije: Namesti, Rocni prenos) imajo sicer le
 * komaj viden poudarek (lastnik 30. 10. 2026: »fokus je slabo viden« na strani TikTok).
 * Okvir se rise le pri upravljanju s tipkami (daljinec, tipkovnica), na dotik ne.
 */
@Composable
fun SafeerFokusOkvir(content: @Composable () -> Unit) {
    val nacin = LocalInputModeManager.current
    val okno = LocalWindowInfo.current
    var meje by remember { mutableStateOf<Rect?>(null) }
    val lastni = remember { LastniFokus() }
    CompositionLocalProvider(LocalLastniFokus provides lastni) {
        Okvir(
            { nacin.inputMode == InputMode.Keyboard },
            { okno.isWindowFocused },
            lastni,
            { meje },
            { meje = it },
            content
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Okvir(
    tipke: () -> Boolean,
    oknoZFokusom: () -> Boolean,
    lastni: LastniFokus,
    meje: () -> Rect?,
    noveMeje: (Rect?) -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onFocusedBoundsChanged { c -> noveMeje(c?.takeIf { it.isAttached }?.boundsInRoot()) }
            .drawWithContent {
                drawContent()
                val r = meje() ?: return@drawWithContent
                // Samo s tipkami, ko ima okno fokus (ne za odprtim oknom aplikacije), brez elementa z lastnim
                // fokusom, ne cez skoraj ves zaslon (glava).
                val risi = SafeerFokusPravila.risiOkvir(
                    tipke(),
                    oknoZFokusom(),
                    lastni.stevilo,
                    r.width,
                    r.height,
                    size.width,
                    4f
                )
                if (!risi) return@drawWithContent
                val odmik = 3.dp.toPx()
                val debelina = 3.dp.toPx()
                val radijZunanji = if (r.height <= 64.dp.toPx() && r.width >= 120.dp.toPx()) {
                    CornerRadius(28.dp.toPx())
                } else {
                    CornerRadius(14.dp.toPx())
                }
                val radijNotranji = if (r.height <= 64.dp.toPx() && r.width >= 120.dp.toPx()) {
                    CornerRadius(26.dp.toPx())
                } else {
                    CornerRadius(12.dp.toPx())
                }
                drawRoundRect(
                    color = FokusBarva,
                    topLeft = Offset(r.left - odmik, r.top - odmik),
                    size = Size(r.width + 2 * odmik, r.height + 2 * odmik),
                    cornerRadius = radijZunanji,
                    style = Stroke(width = debelina)
                )
                // Tanka bela notranja crta: okvir je viden tudi na mint gumbih (npr. Namesti).
                val notranji = odmik - debelina / 2f
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(r.left - notranji + 1f, r.top - notranji + 1f),
                    size = Size(r.width + 2 * notranji - 2f, r.height + 2 * notranji - 2f),
                    cornerRadius = radijNotranji,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
    ) {
        content()
    }
}
