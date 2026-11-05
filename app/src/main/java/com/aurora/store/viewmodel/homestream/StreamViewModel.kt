/*
 * Aurora Store
 *  Copyright (C) 2021, Rahul Kumar Patel <whyorean@gmail.com>
 *
 *  Aurora Store is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 2 of the License, or
 *  (at your option) any later version.
 *
 *  Aurora Store is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with Aurora Store.  If not, see <http://www.gnu.org/licenses/>.
 *
 */

package com.aurora.store.viewmodel.homestream

import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.extensions.TAG
import com.aurora.gplayapi.data.models.StreamBundle
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.gplayapi.helpers.web.WebStreamHelper
import com.aurora.store.HomeStash
import com.aurora.store.data.cache.SafeerStoreCache
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.paging.StraniPravila
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
class StreamViewModel @Inject constructor(
    private val webStreamHelper: WebStreamHelper
) : ViewModel() {

    val liveData: MutableLiveData<ViewState> = MutableLiveData()

    private val stash: HomeStash = mutableMapOf()

    private val streamContract: StreamContract
        get() = webStreamHelper

    // Mutex to protect stash access for thread safety
    private val stashMutex = Mutex()

    // Ze nalozeni naslovi (svezenj po kategoriji, skupina po kategoriji in id): ponovljen naslov
    // (A->A, A->B->A) ali stran brez novega = konec, sicer se isti plakati nalagajo v nedogled (StraniPravila)
    private val videniNaslovi = ConcurrentHashMap<String, MutableSet<String>>()

    private fun videni(kljuc: String): MutableSet<String> =
        videniNaslovi.computeIfAbsent(kljuc) { ConcurrentHashMap.newKeySet() }

    /** Kategorije, katerih prva stran je v tej seji ze prisla z omrezja (shranjena je samo za takojsen prikaz). */
    private val svezePrve = java.util.Collections.synchronizedSet(
        mutableSetOf<StreamContract.Category>()
    )

    fun getStreamBundle(category: StreamContract.Category, type: StreamContract.Type) {
        // Enaka logika kot pri filmih in serijah:
        // 1. Če imamo pogled v RAM, ga prikažemo takoj; disk in JSON beremo na IO niti.
        val vRam = stash[category]
        if (vRam != null && vRam.hasCluster()) {
            liveData.postValue(ViewState.Success(stash.toMap()))
            // 2. V ozadju pridobimo sveže podatke z omrežja
            observe(category, type)
            return
        }
        liveData.postValue(ViewState.Loading)
        viewModelScope.launch(Dispatchers.IO) {
            val zDiska = SafeerStoreCache.beriHomeBundle(category)
            if (zDiska != null && zDiska.hasCluster()) {
                stashMutex.withLock {
                    if (stash[category]?.hasCluster() != true) {
                        stash[category] = zDiska
                        liveData.postValue(ViewState.Success(stash.toMap()))
                    }
                }
            }
            // 2. V ozadju pridobimo sveže podatke z omrežja
            observe(category, type)
        }
    }

    fun observe(category: StreamContract.Category, type: StreamContract.Type) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                stashMutex.withLock {
                    val bundle = targetBundle(category)

                    // Post existing data if any clusters exist
                    if (bundle.hasCluster()) {
                        liveData.postValue(ViewState.Success(stash.toMap()))
                    }

                    val prva = category !in svezePrve
                    val videniSvezenj = videni("svezenj:${category.name}")
                    val naprej = StraniPravila.naslovNov(bundle.streamNextPageUrl, videniSvezenj)
                    if (prva || !bundle.hasCluster() || naprej) {
                        // Fetch new stream bundle
                        val newBundle = if (!prva && bundle.hasCluster()) {
                            streamContract.nextStreamBundle(
                                bundle.id,
                                category,
                                bundle.streamNextPageUrl
                            ).also { videniSvezenj.add(bundle.streamNextPageUrl) }
                        } else {
                            streamContract.fetch(type, category)
                        }

                        if (prva && !newBundle.hasCluster()) return@withLock
                        val mergedBundle = if (prva) {
                            newBundle
                        } else {
                            val novih = newBundle.streamClusters.keys.count {
                                it !in bundle.streamClusters
                            }
                            bundle.copy(
                                streamClusters = bundle.streamClusters + newBundle.streamClusters,
                                streamNextPageUrl = StraniPravila.naslednjiNaslov(
                                    newBundle.streamNextPageUrl,
                                    videniSvezenj,
                                    novih
                                )
                            )
                        }
                        if (prva) {
                            // sveza prva stran zamenja predpomnjeno: njeni naslovi se zacnejo znova
                            videniNaslovi.keys.removeIf {
                                it == "svezenj:${category.name}" ||
                                    it.startsWith("skupina:${category.name}:")
                            }
                        }
                        svezePrve.add(category)
                        stash[category] = mergedBundle
                        SafeerStoreCache.shraniHomeBundle(category, mergedBundle)

                        // Post updated to UI
                        liveData.postValue(ViewState.Success(stash.toMap()))
                    } else {
                        Log.i(TAG, "End of Bundle")
                    }
                }
            } catch (e: Exception) {
                // Če imamo že naložene podatke z diska, ob izgubi omrežja pogled ostane nemoten
                if (!targetBundle(category).hasCluster()) {
                    liveData.postValue(ViewState.Error(e.message))
                }
            }
        }
    }

    fun observeCluster(category: StreamContract.Category, streamCluster: StreamCluster) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val naslov = streamCluster.clusterNextPageUrl
                val videniSkupine = videni("skupina:${category.name}:${streamCluster.id}")
                // add pred zahtevo: ta stran je ze nalozena ali se nalaga (vzporeden klic ob drsenju)
                if (streamCluster.hasNext() && !videniSkupine.add(naslov)) return@launch
                if (streamCluster.hasNext()) {
                    val newCluster = try {
                        streamContract.nextStreamCluster(streamCluster.id, naslov)
                    } catch (e: Exception) {
                        videniSkupine.remove(naslov) // napaka omrezja: naslednji poskus znova
                        throw e
                    }

                    stashMutex.withLock {
                        updateCluster(category, streamCluster.id, newCluster, videniSkupine)
                    }

                    liveData.postValue(ViewState.Success(stash.toMap()))
                } else {
                    stashMutex.withLock {
                        postClusterEnd(category, streamCluster.id)
                    }

                    liveData.postValue(ViewState.Success(stash.toMap()))
                }
            } catch (e: Exception) {
                liveData.postValue(ViewState.Error(e.message))
            }
        }
    }

    private fun updateCluster(
        category: StreamContract.Category,
        clusterID: Int,
        newCluster: StreamCluster,
        videni: Set<String>
    ) {
        val bundle = stash[category] ?: return
        val oldCluster = bundle.streamClusters[clusterID] ?: return

        val novi = StraniPravila.samoNovi(
            newCluster.clusterAppList,
            oldCluster.clusterAppList.mapTo(HashSet()) { it.packageName }
        ) { it.packageName }
        val mergedCluster = oldCluster.copy(
            clusterNextPageUrl = StraniPravila.naslednjiNaslov(
                newCluster.clusterNextPageUrl,
                videni,
                novi.size
            ),
            clusterAppList = oldCluster.clusterAppList + novi
        )

        val updatedClusters = bundle.streamClusters.toMutableMap().apply {
            this[clusterID] = mergedCluster
        }

        stash[category] = bundle.copy(streamClusters = updatedClusters)
    }

    private fun postClusterEnd(category: StreamContract.Category, clusterID: Int) {
        val bundle = stash[category] ?: return
        val oldCluster = bundle.streamClusters[clusterID] ?: return

        val updatedCluster = oldCluster.copy(clusterNextPageUrl = "")
        val updatedClusters = bundle.streamClusters.toMutableMap().apply {
            this[clusterID] = updatedCluster
        }

        stash[category] = bundle.copy(streamClusters = updatedClusters)
    }

    private fun targetBundle(category: StreamContract.Category): StreamBundle =
        stash.getOrPut(category) {
            StreamBundle(id = category.value.hashCode())
        }
}
