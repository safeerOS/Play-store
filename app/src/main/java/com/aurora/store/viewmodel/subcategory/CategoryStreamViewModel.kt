/*
 * SPDX-FileCopyrightText: 2024 Aurora OSS
 * SPDX-FileCopyrightText: 2021 Rahul Kumar Patel <whyorean@gmail.com>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.viewmodel.subcategory

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.extensions.TAG
import com.aurora.gplayapi.data.models.StreamBundle
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.helpers.contracts.CategoryStreamContract
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.gplayapi.helpers.web.WebCategoryStreamHelper
import com.aurora.store.data.cache.SafeerStoreCache
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.paging.StraniPravila
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = CategoryStreamViewModel.Factory::class)
class CategoryStreamViewModel @AssistedInject constructor(
    @Assisted val browseUrl: String,
    private val webCategoryStreamHelper: WebCategoryStreamHelper
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(browseUrl: String): CategoryStreamViewModel
    }

    private val _viewState = MutableStateFlow<ViewState>(ViewState.Loading)
    val viewState: StateFlow<ViewState> = _viewState.asStateFlow()

    private val categoryStreamContract: CategoryStreamContract
        get() = webCategoryStreamHelper

    private var streamBundle = StreamBundle.EMPTY

    @Volatile private var svezaPrva = false

    @Volatile private var nalagam = false
    private var cakanje: kotlinx.coroutines.Job? = null

    // Naslovi, ki smo jih ze zahtevali (zvrst in posamezne skupine): ponovljen naslov (A->A, A->B->A) ali
    // stran brez novega = konec, sicer se isti plakati nalagajo v nedogled (StraniPravila)
    private val videniNaslovi: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val videniSkupin = ConcurrentHashMap<Int, MutableSet<String>>()

    init {
        fetch()
    }

    fun fetch() {
        if (!streamBundle.hasCluster()) {
            _viewState.value = ViewState.Loading
            cakanje?.cancel()
            cakanje = viewModelScope.launch {
                kotlinx.coroutines.delay(15_000L)
                if (!streamBundle.hasCluster()) _viewState.value = ViewState.Error(null)
            }
        }
        if (nalagam) return
        nalagam = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Predpomnjen pogled z diska (branje in JSON na IO niti, ne na glavni).
                if (!streamBundle.hasCluster()) {
                    val predpomnjen = SafeerStoreCache.beriCategoryBundle(browseUrl)
                    if (predpomnjen.hasCluster() && !streamBundle.hasCluster()) {
                        streamBundle = predpomnjen
                        _viewState.value = ViewState.Success(predpomnjen)
                    }
                }
                val naslovZvrsti = streamBundle.streamNextPageUrl
                if (!svezaPrva || StraniPravila.naslovNov(naslovZvrsti, videniNaslovi)) {
                    // Prva stran zvrsti vedno sveza iz Trgovine (predpomnjena je samo za takojsen prikaz);
                    // pozen odgovor ne zavrzemo - pokaze se, ko pride.
                    val prva = !svezaPrva
                    val newBundle = if (prva) {
                        categoryStreamContract.fetch(browseUrl)
                    } else {
                        categoryStreamContract.nextStreamBundle(
                            streamBundle.id,
                            StreamContract.Category.NONE,
                            streamBundle.streamNextPageUrl
                        )
                    }

                    if (!prva) videniNaslovi.add(naslovZvrsti)
                    if (newBundle.hasCluster()) {
                        streamBundle = if (prva) {
                            newBundle
                        } else {
                            val novih = newBundle.streamClusters.keys.count {
                                it !in streamBundle.streamClusters
                            }
                            streamBundle.copy(
                                streamClusters =
                                streamBundle.streamClusters + newBundle.streamClusters,
                                streamNextPageUrl = StraniPravila.naslednjiNaslov(
                                    newBundle.streamNextPageUrl,
                                    videniNaslovi,
                                    novih
                                )
                            )
                        }
                        if (prva) {
                            // sveza prva stran zamenja predpomnjeno: njeni naslovi se zacnejo znova
                            videniNaslovi.clear()
                            videniSkupin.clear()
                        }
                        svezaPrva = true
                        cakanje?.cancel()
                        SafeerStoreCache.shraniCategoryBundle(browseUrl, streamBundle)
                        _viewState.value = ViewState.Success(streamBundle)
                    }
                } else {
                    Log.i(TAG, "End of Bundle")
                }
            } catch (e: Exception) {
                if (!streamBundle.hasCluster()) {
                    cakanje?.cancel()
                    _viewState.value = ViewState.Error(e.message)
                }
            } finally {
                nalagam = false
            }
        }
    }

    fun fetchNextCluster(streamCluster: StreamCluster) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val naslov = streamCluster.clusterNextPageUrl
                val videni = videniSkupin.computeIfAbsent(streamCluster.id) {
                    ConcurrentHashMap.newKeySet()
                }
                // add pred zahtevo: vzporedni klic za isto skupino ob drsenju ne nalozi iste strani se enkrat
                if (streamCluster.hasNext() && videni.add(naslov)) {
                    val newCluster = try {
                        categoryStreamContract.nextStreamCluster(streamCluster.id, naslov)
                    } catch (e: Exception) {
                        videni.remove(naslov) // napaka omrezja: naslednji poskus znova
                        throw e
                    }
                    // pripnemo na trenutno skupino v svezenju (ne na morda zastarelo iz klica)
                    val trenutna = streamBundle.streamClusters[streamCluster.id] ?: streamCluster
                    val novi = StraniPravila.samoNovi(
                        newCluster.clusterAppList,
                        trenutna.clusterAppList.mapTo(HashSet()) { it.packageName }
                    ) { it.packageName }
                    val mergedCluster = trenutna.copy(
                        clusterNextPageUrl = StraniPravila.naslednjiNaslov(
                            newCluster.clusterNextPageUrl,
                            videni,
                            novi.size
                        ),
                        clusterAppList = trenutna.clusterAppList + novi
                    )

                    val newClusters = streamBundle.streamClusters.toMutableMap().apply {
                        this[streamCluster.id] = mergedCluster
                    }
                    streamBundle = streamBundle.copy(streamClusters = newClusters)
                    _viewState.value = ViewState.Success(streamBundle)
                } else {
                    Log.i(TAG, "End of cluster")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch next cluster", e)
            }
        }
    }
}
