package com.s2fa.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.s2fa.wear.data.WatchAccountStore
import com.s2fa.wear.sync.WearForegroundSync
import com.s2fa.wear.ui.WatchTotpPagerScreen
import com.s2fa.wear.ui.theme.S2faWearTheme

class WearMainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WatchAccountStore.ensureInitialized(applicationContext)

        setContent {
            val accounts by WatchAccountStore.accounts.collectAsState()
            val foregroundSync = remember { WearForegroundSync(applicationContext) }

            DisposableEffect(Unit) {
                foregroundSync.start()
                onDispose { foregroundSync.stop() }
            }

            S2faWearTheme {
                WatchTotpPagerScreen(accounts = accounts)
            }
        }
    }
}
