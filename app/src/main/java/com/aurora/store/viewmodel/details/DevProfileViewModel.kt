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

package com.aurora.store.viewmodel.details

import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.extensions.TAG
import com.aurora.gplayapi.data.models.StreamBundle
import com.aurora.gplayapi.data.models.StreamCluster
import com.aurora.gplayapi.data.models.details.DevStream
import com.aurora.gplayapi.exceptions.GooglePlayException
import com.aurora.gplayapi.helpers.AppDetailsHelper
import com.aurora.gplayapi.helpers.StreamHelper
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.store.AuroraApp
import com.aurora.store.data.event.AuthEvent
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.paging.StraniPravila
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@HiltViewModel
class DevProfileViewModel @Inject constructor(
    private val appDetailsHelper: AppDetailsHelper,
    private val streamHelper: StreamHelper
) : ViewModel() {

    val liveData: MutableLiveData<ViewState> = MutableLiveData()
    var devStream: DevStream = DevStream.EMPTY
    var streamBundle: StreamBundle = StreamBundle.EMPTY

    lateinit var type: StreamContract.Type
    lateinit var category: StreamContract.Category

    // Ze zahtevani naslovi po skupini: ponovljen naslov (A->A, A->B->A) ali stran brez novih aplikacij = konec,
    // sicer se iste aplikacije pripenjajo v nedogled (StraniPravila)
    private val videniSkupin = ConcurrentHashMap<Int, MutableSet<String>>()

    fun getStreamBundle(devId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                devStream = appDetailsHelper.getDeveloperStream(devId)
                videniSkupin.clear()
                streamBundle = devStream.streamBundle
                liveData.postValue(ViewState.Success(devStream))
            } catch (e: GooglePlayException.AuthException) {
                Log.w(TAG, "Developer stream fetch returned ${e.code}, redirecting to Splash")
                AuroraApp.events.send(AuthEvent.SessionExpired())
            } catch (e: Exception) {
                liveData.postValue(ViewState.Error(e.message))
            }
        }
    }

    fun observeCluster(streamCluster: StreamCluster) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val naslov = streamCluster.clusterNextPageUrl
                val videni = videniSkupin.computeIfAbsent(streamCluster.id) {
                    ConcurrentHashMap.newKeySet()
                }
                // add pred zahtevo: vzporedni klic za isto skupino ob drsenju ne nalozi iste strani se enkrat
                if (streamCluster.hasNext() && videni.add(naslov)) {
                    val newCluster = try {
                        streamHelper.getNextStreamCluster(streamCluster.id, naslov)
                    } catch (e: Exception) {
                        videni.remove(naslov) // napaka omrezja: naslednji poskus znova
                        throw e
                    }
                    updateCluster(newCluster, videni)
                    devStream = devStream.copy(streamBundle = streamBundle)
                    liveData.postValue(ViewState.Success(devStream))
                } else {
                    Log.i(TAG, "End of cluster")
                }
            } catch (e: Exception) {
                liveData.postValue(ViewState.Error(e.message))
            }
        }
    }

    private fun updateCluster(newCluster: StreamCluster, videni: Set<String>) {
        streamBundle.streamClusters[newCluster.id]?.let { oldCluster ->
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

            val newStreamClusters = streamBundle.streamClusters.toMutableMap().apply {
                this[newCluster.id] = mergedCluster
            }

            streamBundle = streamBundle.copy(streamClusters = newStreamClusters)
        }
    }
}
