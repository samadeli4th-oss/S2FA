package com.s2fa.wear.data

import android.content.Context
import com.s2fa.shared.model.TotpAccount
import com.s2fa.shared.storage.SecurePrefsFactory
import com.s2fa.shared.sync.WatchSyncCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Encrypted offline store for the ordered TOTP accounts synced from the phone.
 */
object WatchAccountStore {
    private const val PREFS_NAME = "s2fa_watch_store"
    private const val KEY_ACCOUNTS_JSON = "watch_accounts_json"

    @Volatile
    private var initialized = false

    private val _accounts = MutableStateFlow<List<TotpAccount>>(emptyList())
    val accounts: StateFlow<List<TotpAccount>> = _accounts.asStateFlow()

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = SecurePrefsFactory.create(context.applicationContext, PREFS_NAME)
            val raw = prefs.getString(KEY_ACCOUNTS_JSON, "").orEmpty()
            _accounts.value = WatchSyncCodec.decodeAccounts(raw)
            initialized = true
        }
    }

    fun saveAccounts(context: Context, updated: List<TotpAccount>) {
        synchronized(this) {
            val prefs = SecurePrefsFactory.create(context.applicationContext, PREFS_NAME)
            prefs.edit().putString(KEY_ACCOUNTS_JSON, WatchSyncCodec.encodeAccounts(updated)).apply()
            _accounts.value = updated
            initialized = true
        }
    }
}
