/*
 * SPDX-FileCopyrightText: 2026 Safeer OS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.safeer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import com.aurora.store.compose.composable.SafeerMeta
import com.aurora.store.data.room.favourite.FavouriteDao
import com.aurora.store.viewmodel.search.SearchViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

/** Zadetek Google Play v lupi Safeer (kartica kot pri odprtih virih). */
data class GoogleZadetek(
    val paket: String,
    val ime: String,
    val ikona: String?,
    /** Datum posodobitve, ce ga Google Play pove (SafeerDom.datumGoogle), sicer 0. */
    val posodobljeno: Long = 0
)

/** Najvec zadetkov Google Play v lupi; vec jih pokaze »Isci v Google Play«. */
private const val NAJVEC_GOOGLE = 21

/**
 * Zadetki Google Play za lupo Safeer (lastnik 3. 11. 2026, 19:25: po prijavi isti vmesnik, Google je vir v njem).
 * Klic samo s sejo in od treh znakov, z zamikom med tipkanjem (vsaka crka ne gre Googlu).
 */
@Composable
internal fun googleZadetki(q: String, vm: SearchViewModel = hiltViewModel()): List<GoogleZadetek> {
    val zadetki = vm.apps.collectAsLazyPagingItems()
    var iskano by remember { mutableStateOf("") }
    LaunchedEffect(q) {
        val p = q.trim()
        if (p.length < 3) {
            iskano = ""
            return@LaunchedEffect
        }
        delay(700)
        if (p != iskano) {
            iskano = p
            vm.search(p)
        }
    }
    if (iskano.isEmpty() || q.trim() != iskano) return emptyList()
    return (0 until minOf(zadetki.itemCount, NAJVEC_GOOGLE)).mapNotNull { i ->
        zadetki.peek(i)?.let { GoogleZadetek(it.packageName, it.displayName, it.iconArtwork.url) }
    }
}

@Composable
internal fun GoogleKartica(
    a: GoogleZadetek,
    sirina: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interakcija = remember { MutableInteractionSource() }
    val fokus by interakcija.collectIsFocusedAsState()
    val oblika = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .width(sirina)
            .clip(oblika)
            .background(if (fokus) Color(0x332DD4BF) else Color(0x28FFFFFF))
            .border(
                BorderStroke(
                    if (fokus) 3.dp else 1.dp,
                    if (fokus) SafeerMeta else Color(0x22FFFFFF)
                ),
                oblika
            )
            .clickable(interactionSource = interakcija, indication = null, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x33000000)),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = a.ikona,
                contentDescription = a.ime,
                modifier = Modifier.size(sirina - 24.dp),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            a.ime,
            modifier = Modifier.fillMaxWidth(),
            color = if (fokus) SafeerMeta else Color.White,
            fontSize = 12.sp,
            fontWeight = if (fokus) FontWeight.Bold else FontWeight.Medium,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp
        )
    }
}

/** Priljubljene Google Play (Aurorin seznam priljubljenih, isti kot gumb v oknu aplikacije) za Domov. */
@HiltViewModel
class SafeerGoogleViewModel @Inject constructor(favouriteDao: FavouriteDao) : ViewModel() {
    val priljubljene = favouriteDao.favourites()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
}
