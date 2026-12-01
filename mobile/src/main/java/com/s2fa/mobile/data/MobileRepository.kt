package com.s2fa.mobile.data

import android.content.Context
import com.s2fa.shared.model.TotpAccount
import com.s2fa.shared.storage.SecurePrefsFactory
import com.s2fa.shared.sync.WatchSyncCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class MobileUiState(
    val accounts: List<TotpAccount> = emptyList(),
    val watchOrderIds: List<String> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accountNameFirst: Boolean = false
) {
    val orderedWatchAccounts: List<TotpAccount>
        get() {
            val byId = accounts.associateBy { it.id }
            return watchOrderIds.mapNotNull { byId[it] }
        }
}

class MobileRepository(context: Context) {

    private val prefs = SecurePrefsFactory.create(context.applicationContext, PREFS_NAME)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<MobileUiState> = _uiState.asStateFlow()

    fun addAccount(account: TotpAccount) {
        _uiState.update { current ->
            val updatedAccounts = current.accounts + account
            persistAccounts(updatedAccounts)
            current.copy(accounts = updatedAccounts)
        }
    }

    fun updateAccount(
        accountId: String,
        issuer: String,
        accountName: String,
        colorHex: Long
    ) {
        _uiState.update { current ->
            val updatedAccounts = current.accounts.map { acc ->
                if (acc.id == accountId) {
                    acc.copy(
                        issuer = issuer,
                        accountName = accountName,
                        colorHex = colorHex
                    )
                } else {
                    acc
                }
            }
            persistAccounts(updatedAccounts)
            current.copy(accounts = updatedAccounts)
        }
    }

    fun deleteAccount(accountId: String) {
        _uiState.update { current ->
            val updatedAccounts = current.accounts.filterNot { it.id == accountId }
            val updatedWatchOrder = current.watchOrderIds.filterNot { it == accountId }
            persistAccounts(updatedAccounts)
            persistWatchOrder(updatedWatchOrder)
            current.copy(
                accounts = updatedAccounts,
                watchOrderIds = updatedWatchOrder
            )
        }
    }

    fun reorderAccounts(orderedIds: List<String>) {
        _uiState.update { current ->
            val byId = current.accounts.associateBy { it.id }
            val seen = HashSet<String>(orderedIds.size)
            val reordered = ArrayList<TotpAccount>(current.accounts.size)
            for (id in orderedIds) {
                val acc = byId[id]
                if (acc != null && seen.add(id)) {
                    reordered.add(acc)
                }
            }
            for (acc in current.accounts) {
                if (seen.add(acc.id)) {
                    reordered.add(acc)
                }
            }
            persistAccounts(reordered)
            current.copy(accounts = reordered)
        }
    }

    fun reorderWatchAccounts(orderedIds: List<String>) {
        _uiState.update { current ->
            val validIds = current.accounts.map { it.id }.toSet()
            val validOrder = orderedIds.filter { it in validIds }.distinct()
            persistWatchOrder(validOrder)
            current.copy(watchOrderIds = validOrder)
        }
    }

    fun addAccountToWatch(accountId: String) {
        _uiState.update { current ->
            if (accountId in current.watchOrderIds || current.accounts.none { it.id == accountId }) {
                return@update current
            }
            val updatedOrder = current.watchOrderIds + accountId
            persistWatchOrder(updatedOrder)
            current.copy(watchOrderIds = updatedOrder)
        }
    }

    fun removeAccountFromWatch(accountId: String) {
        _uiState.update { current ->
            val updatedOrder = current.watchOrderIds.filterNot { it == accountId }
            persistWatchOrder(updatedOrder)
            current.copy(watchOrderIds = updatedOrder)
        }
    }

    fun moveWatchAccountUp(index: Int) {
        _uiState.update { current ->
            if (index <= 0 || index >= current.watchOrderIds.size) return@update current
            val mutable = current.watchOrderIds.toMutableList()
            val tmp = mutable[index - 1]
            mutable[index - 1] = mutable[index]
            mutable[index] = tmp
            persistWatchOrder(mutable)
            current.copy(watchOrderIds = mutable)
        }
    }

    fun moveWatchAccountDown(index: Int) {
        _uiState.update { current ->
            if (index < 0 || index >= current.watchOrderIds.size - 1) return@update current
            val mutable = current.watchOrderIds.toMutableList()
            val tmp = mutable[index + 1]
            mutable[index + 1] = mutable[index]
            mutable[index] = tmp
            persistWatchOrder(mutable)
            current.copy(watchOrderIds = mutable)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setAccountNameFirst(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ACCOUNT_NAME_FIRST, enabled).apply()
        _uiState.update { it.copy(accountNameFirst = enabled) }
    }

    private fun loadInitialState(): MobileUiState {
        val accounts = WatchSyncCodec.decodeAccounts(prefs.getString(KEY_ACCOUNTS_JSON, "").orEmpty())
        val validIds = accounts.map { it.id }.toSet()
        val rawOrder = prefs.getString(KEY_WATCH_ORDER_IDS, "").orEmpty()
        val watchOrder = rawOrder
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it in validIds }
            .distinct()

        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val themeMode = runCatching { ThemeMode.valueOf(themeName ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
        val accountNameFirst = prefs.getBoolean(KEY_ACCOUNT_NAME_FIRST, false)

        return MobileUiState(
            accounts = accounts,
            watchOrderIds = watchOrder,
            themeMode = themeMode,
            accountNameFirst = accountNameFirst
        )
    }

    private fun persistAccounts(accounts: List<TotpAccount>) {
        prefs.edit().putString(KEY_ACCOUNTS_JSON, WatchSyncCodec.encodeAccounts(accounts)).apply()
    }

    private fun persistWatchOrder(ids: List<String>) {
        prefs.edit().putString(KEY_WATCH_ORDER_IDS, ids.joinToString(",")).apply()
    }

    private companion object {
        const val PREFS_NAME = "s2fa_mobile_vault"
        const val KEY_ACCOUNTS_JSON = "accounts_json"
        const val KEY_WATCH_ORDER_IDS = "watch_order_ids"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_ACCOUNT_NAME_FIRST = "account_name_first"
    }
}
