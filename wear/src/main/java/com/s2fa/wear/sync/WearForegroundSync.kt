package com.s2fa.wear.sync

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.s2fa.shared.sync.WatchSyncCodec
import com.s2fa.shared.sync.WearSyncPaths
import com.s2fa.wear.data.WatchAccountStore

class WearForegroundSync(context: Context) {

    private val appContext = context.applicationContext
    private val dataClient = Wearable.getDataClient(appContext)

    private val listener = DataClient.OnDataChangedListener { events ->
        for (event in events) {
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearSyncPaths.WATCH_ACCOUNTS_PATH
            ) {
                val payload = DataMapItem.fromDataItem(event.dataItem)
                    .dataMap
                    .getString(WearSyncPaths.KEY_PAYLOAD)
                    .orEmpty()
                WatchAccountStore.saveAccounts(appContext, WatchSyncCodec.decodeAccounts(payload))
            }
        }
    }

    fun start() {
        refreshFromDataLayer()
        dataClient.addListener(
            listener,
            Uri.parse("wear://*${WearSyncPaths.WATCH_ACCOUNTS_PATH}"),
            DataClient.FILTER_PREFIX
        )
    }

    fun stop() {
        dataClient.removeListener(listener)
    }

    private fun refreshFromDataLayer() {
        dataClient.getDataItems(
            Uri.parse("wear://*${WearSyncPaths.WATCH_ACCOUNTS_PATH}"),
            DataClient.FILTER_PREFIX
        ).addOnSuccessListener { buffer ->
            try {
                for (item in buffer) {
                    if (item.uri.path == WearSyncPaths.WATCH_ACCOUNTS_PATH) {
                        val payload = DataMapItem.fromDataItem(item)
                            .dataMap
                            .getString(WearSyncPaths.KEY_PAYLOAD)
                            .orEmpty()
                        WatchAccountStore.saveAccounts(appContext, WatchSyncCodec.decodeAccounts(payload))
                    }
                }
            } finally {
                buffer.release()
            }
        }
    }
}
