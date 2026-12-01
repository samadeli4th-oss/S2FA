package com.s2fa.wear.sync

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import com.s2fa.shared.sync.WatchSyncCodec
import com.s2fa.shared.sync.WearSyncPaths
import com.s2fa.wear.data.WatchAccountStore

class WatchSyncListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearSyncPaths.WATCH_ACCOUNTS_PATH
            ) {
                val payload = DataMapItem.fromDataItem(event.dataItem)
                    .dataMap
                    .getString(WearSyncPaths.KEY_PAYLOAD)
                    .orEmpty()
                val decoded = WatchSyncCodec.decodeAccounts(payload)
                WatchAccountStore.saveAccounts(applicationContext, decoded)
            }
        }
    }
}
