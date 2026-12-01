package com.s2fa.mobile.sync

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.s2fa.shared.model.TotpAccount
import com.s2fa.shared.sync.WatchSyncCodec
import com.s2fa.shared.sync.WearSyncPaths

sealed class WatchSyncStatus {
    data object Idle : WatchSyncStatus()
    data object Syncing : WatchSyncStatus()
    data class Synced(val accountCount: Int, val connectedNodes: List<String>) : WatchSyncStatus()
    data class QueuedOffline(val accountCount: Int) : WatchSyncStatus()
    data class Failed(val reason: String) : WatchSyncStatus()
}

class WearSyncManager(context: Context) {

    private val appContext = context.applicationContext
    private val dataClient by lazy { Wearable.getDataClient(appContext) }
    private val nodeClient by lazy { Wearable.getNodeClient(appContext) }

    fun syncWatchAccounts(
        orderedAccounts: List<TotpAccount>,
        onStatus: (WatchSyncStatus) -> Unit
    ) {
        onStatus(WatchSyncStatus.Syncing)
        val payload = WatchSyncCodec.encodeAccounts(orderedAccounts)
        val request = PutDataMapRequest.create(WearSyncPaths.WATCH_ACCOUNTS_PATH).apply {
            dataMap.putString(WearSyncPaths.KEY_PAYLOAD, payload)
            dataMap.putLong(WearSyncPaths.KEY_UPDATED_AT, System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()

        dataClient.putDataItem(request)
            .addOnSuccessListener {
                checkConnectedNodes { nodes ->
                    if (nodes.isEmpty()) {
                        onStatus(WatchSyncStatus.QueuedOffline(orderedAccounts.size))
                    } else {
                        onStatus(WatchSyncStatus.Synced(orderedAccounts.size, nodes))
                    }
                }
            }
            .addOnFailureListener { error ->
                onStatus(WatchSyncStatus.Failed(error.localizedMessage ?: "Wear sync unavailable"))
            }
    }

    fun checkConnectedNodes(onResult: (List<String>) -> Unit) {
        nodeClient.connectedNodes
            .addOnSuccessListener { nodes ->
                onResult(nodes.map { it.displayName })
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }
}
