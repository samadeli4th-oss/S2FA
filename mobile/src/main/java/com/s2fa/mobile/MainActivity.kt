package com.s2fa.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.s2fa.mobile.data.MobileRepository
import com.s2fa.mobile.sync.WatchSyncStatus
import com.s2fa.mobile.sync.WearSyncManager
import com.s2fa.mobile.ui.screens.AddAccountSheet
import com.s2fa.mobile.ui.screens.EditAccountScreen
import com.s2fa.mobile.ui.screens.HomeScreen
import com.s2fa.mobile.ui.screens.SettingsScreen
import com.s2fa.mobile.ui.theme.S2faMobileTheme

private sealed interface MobileRoute {
    data object Home : MobileRoute
    data object Settings : MobileRoute
    data class Edit(val accountId: String) : MobileRoute
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = MobileRepository(applicationContext)
        val syncManager = WearSyncManager(applicationContext)

        setContent {
            val uiState by repository.uiState.collectAsState()
            var currentRoute by remember { mutableStateOf<MobileRoute>(MobileRoute.Home) }
            var showAddSheet by remember { mutableStateOf(false) }
            var syncStatus by remember { mutableStateOf<WatchSyncStatus>(WatchSyncStatus.Idle) }

            // Automatically sync ordered watch accounts whenever the watch selection or order changes.
            LaunchedEffect(uiState.orderedWatchAccounts) {
                syncManager.syncWatchAccounts(uiState.orderedWatchAccounts) { status ->
                    syncStatus = status
                }
            }

            BackHandler(enabled = currentRoute != MobileRoute.Home) {
                currentRoute = MobileRoute.Home
            }

            S2faMobileTheme(themeMode = uiState.themeMode) {
                when (val route = currentRoute) {
                    MobileRoute.Home -> {
                        HomeScreen(
                            accounts = uiState.accounts,
                            watchOrderIds = uiState.watchOrderIds,
                            accountNameFirst = uiState.accountNameFirst,
                            onOpenSettings = { currentRoute = MobileRoute.Settings },
                            onOpenAddAccount = { showAddSheet = true },
                            onEditAccount = { acc -> currentRoute = MobileRoute.Edit(acc.id) },
                            onReorderAccounts = { orderedIds -> repository.reorderAccounts(orderedIds) }
                        )
                    }

                    MobileRoute.Settings -> {
                        SettingsScreen(
                            accounts = uiState.accounts,
                            watchOrderIds = uiState.watchOrderIds,
                            themeMode = uiState.themeMode,
                            accountNameFirst = uiState.accountNameFirst,
                            syncStatus = syncStatus,
                            onBack = { currentRoute = MobileRoute.Home },
                            onAddAccountToWatch = { id -> repository.addAccountToWatch(id) },
                            onRemoveAccountFromWatch = { id -> repository.removeAccountFromWatch(id) },
                            onMoveWatchAccountUp = { index -> repository.moveWatchAccountUp(index) },
                            onMoveWatchAccountDown = { index -> repository.moveWatchAccountDown(index) },
                            onReorderWatchAccounts = { orderedIds -> repository.reorderWatchAccounts(orderedIds) },
                            onSyncNow = {
                                syncManager.syncWatchAccounts(uiState.orderedWatchAccounts) { status ->
                                    syncStatus = status
                                }
                            },
                            onChangeThemeMode = { mode -> repository.setThemeMode(mode) },
                            onToggleAccountNameFirst = { enabled -> repository.setAccountNameFirst(enabled) }
                        )
                    }

                    is MobileRoute.Edit -> {
                        val targetAccount = uiState.accounts.firstOrNull { it.id == route.accountId }
                        if (targetAccount == null) {
                            LaunchedEffect(route.accountId) {
                                currentRoute = MobileRoute.Home
                            }
                        } else {
                            EditAccountScreen(
                                account = targetAccount,
                                accountNameFirst = uiState.accountNameFirst,
                                onBack = { currentRoute = MobileRoute.Home },
                                onSave = { newIssuer, newAccountName, newColorHex ->
                                    repository.updateAccount(
                                        accountId = targetAccount.id,
                                        issuer = newIssuer,
                                        accountName = newAccountName,
                                        colorHex = newColorHex
                                    )
                                    currentRoute = MobileRoute.Home
                                },
                                onDelete = {
                                    repository.deleteAccount(targetAccount.id)
                                    currentRoute = MobileRoute.Home
                                }
                            )
                        }
                    }
                }

                if (showAddSheet) {
                    AddAccountSheet(
                        onDismiss = { showAddSheet = false },
                        onSaveAccount = { newAccount ->
                            repository.addAccount(newAccount)
                            showAddSheet = false
                        }
                    )
                }
            }
        }
    }
}
