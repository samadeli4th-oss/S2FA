package com.s2fa.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.s2fa.mobile.data.ThemeMode
import com.s2fa.mobile.sync.WatchSyncStatus
import com.s2fa.shared.model.TotpAccount
import com.s2fa.shared.theme.S2faThemeTokens

@Composable
fun SettingsScreen(
    accounts: List<TotpAccount>,
    watchOrderIds: List<String>,
    themeMode: ThemeMode,
    accountNameFirst: Boolean,
    syncStatus: WatchSyncStatus,
    onBack: () -> Unit,
    onAddAccountToWatch: (String) -> Unit,
    onRemoveAccountFromWatch: (String) -> Unit,
    onMoveWatchAccountUp: (Int) -> Unit,
    onMoveWatchAccountDown: (Int) -> Unit,
    onReorderWatchAccounts: (List<String>) -> Unit,
    onSyncNow: () -> Unit,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onToggleAccountNameFirst: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val byId = accounts.associateBy { it.id }
    val orderedWatchAccounts = watchOrderIds.mapNotNull { byId[it] }
    val unselectedAccounts = accounts.filterNot { it.id in watchOrderIds }

    var localOrdered by remember { mutableStateOf(orderedWatchAccounts) }
    var draggedWatchId by remember { mutableStateOf<String?>(null) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    val rowBounds = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    val currentOnReorderWatch by rememberUpdatedState(onReorderWatchAccounts)

    LaunchedEffect(orderedWatchAccounts, draggedWatchId) {
        if (draggedWatchId == null) {
            localOrdered = orderedWatchAccounts
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            userScrollEnabled = draggedWatchId == null,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(S2faThemeTokens.BrandRed.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Watch,
                                    contentDescription = null,
                                    tint = S2faThemeTokens.BrandRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Watch Accounts & Order (Wear OS)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Choose accounts and set their display order. Selected accounts sync to your watch for offline full-screen vertical swipe.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        SyncStatusBanner(syncStatus = syncStatus, onSyncNow = onSyncNow)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Display Order on Watch",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (localOrdered.size > 1) {
                                    Text(
                                        text = "Hold and drag a card to reorder",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "${localOrdered.size} selected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (localOrdered.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "No accounts selected for the watch yet. Add from the list below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
                                )
                            }
                        } else {
                            val spacingPx = with(density) { 8.dp.toPx() }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(Unit) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val longPress = awaitLongPressOrCancellation(down.id)
                                                ?: return@awaitEachGesture

                                            val hitAccount = localOrdered.firstOrNull { acc ->
                                                val bounds = rowBounds[acc.id] ?: return@firstOrNull false
                                                longPress.position.y >= bounds.first &&
                                                    longPress.position.y <= bounds.first + bounds.second
                                            } ?: return@awaitEachGesture

                                            val activeId = hitAccount.id
                                            val initialOrder = localOrdered.map { it.id }
                                            draggedWatchId = activeId
                                            dragDeltaY = 0f
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                            try {
                                                while (true) {
                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                    val change = event.changes.firstOrNull { it.id == longPress.id }
                                                        ?: break
                                                    if (!change.pressed) {
                                                        change.consume()
                                                        break
                                                    }
                                                    val dy = change.position.y - change.previousPosition.y
                                                    change.consume()
                                                    if (dy == 0f) continue
                                                    dragDeltaY += dy

                                                    val idx = localOrdered.indexOfFirst { it.id == activeId }
                                                    if (idx == -1) continue
                                                    val (curTop, curHeight) = rowBounds[activeId] ?: continue
                                                    val draggedCenter = curTop + dragDeltaY + curHeight / 2f

                                                    if (idx < localOrdered.lastIndex) {
                                                        val nextId = localOrdered[idx + 1].id
                                                        val (nextTop, nextHeight) = rowBounds[nextId] ?: continue
                                                        if (draggedCenter > nextTop + nextHeight / 2f) {
                                                            val mutable = localOrdered.toMutableList()
                                                            val moved = mutable.removeAt(idx)
                                                            mutable.add(idx + 1, moved)
                                                            localOrdered = mutable

                                                            val newNextTop = curTop
                                                            val newCurTop = curTop + nextHeight + spacingPx
                                                            rowBounds[nextId] = newNextTop to nextHeight
                                                            rowBounds[activeId] = newCurTop to curHeight
                                                            dragDeltaY -= (newCurTop - curTop)
                                                            continue
                                                        }
                                                    }

                                                    if (idx > 0) {
                                                        val prevId = localOrdered[idx - 1].id
                                                        val (prevTop, prevHeight) = rowBounds[prevId] ?: continue
                                                        if (draggedCenter < prevTop + prevHeight / 2f) {
                                                            val mutable = localOrdered.toMutableList()
                                                            val moved = mutable.removeAt(idx)
                                                            mutable.add(idx - 1, moved)
                                                            localOrdered = mutable

                                                            val newCurTop = prevTop
                                                            val newPrevTop = prevTop + curHeight + spacingPx
                                                            rowBounds[activeId] = newCurTop to curHeight
                                                            rowBounds[prevId] = newPrevTop to prevHeight
                                                            dragDeltaY += (curTop - newCurTop)
                                                        }
                                                    }
                                                }
                                            } finally {
                                                val newOrder = localOrdered.map { it.id }
                                                if (newOrder != initialOrder) {
                                                    currentOnReorderWatch(newOrder)
                                                }
                                                draggedWatchId = null
                                                dragDeltaY = 0f
                                            }
                                        }
                                    }
                            ) {
                                localOrdered.forEachIndexed { index, account ->
                                    val isDragged = account.id == draggedWatchId
                                    OrderedWatchRow(
                                        orderNumber = index + 1,
                                        account = account,
                                        accountNameFirst = accountNameFirst,
                                        canMoveUp = index > 0,
                                        canMoveDown = index < localOrdered.lastIndex,
                                        isDragged = isDragged,
                                        dragTranslationY = if (isDragged) dragDeltaY else 0f,
                                        modifier = Modifier.onGloballyPositioned { coords ->
                                            if (draggedWatchId == null) {
                                                rowBounds[account.id] = coords.positionInParent().y to coords.size.height.toFloat()
                                            }
                                        },
                                        onMoveUp = { onMoveWatchAccountUp(index) },
                                        onMoveDown = { onMoveWatchAccountDown(index) },
                                        onRemove = { onRemoveAccountFromWatch(account.id) }
                                    )
                                }
                            }
                        }

                        if (unselectedAccounts.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = "Add Account to Watch",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                unselectedAccounts.forEach { account ->
                                    UnselectedWatchRow(
                                        account = account,
                                        accountNameFirst = accountNameFirst,
                                        onAdd = { onAddAccountToWatch(account.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Appearance card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = themeMode == mode
                                val label = when (mode) {
                                    ThemeMode.SYSTEM -> "System"
                                    ThemeMode.LIGHT -> "Light"
                                    ThemeMode.DARK -> "Dark"
                                }
                                Surface(
                                    onClick = { onChangeThemeMode(mode) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) S2faThemeTokens.BrandRed else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Show Account Name First",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (accountNameFirst) {
                                        "Account name is primary (bold), service name below"
                                    } else {
                                        "Service name is primary (bold), account name below"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = accountNameFirst,
                                onCheckedChange = onToggleAccountNameFirst,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = S2faThemeTokens.BrandRed
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncStatusBanner(
    syncStatus: WatchSyncStatus,
    onSyncNow: () -> Unit
) {
    val (dotColor, message) = when (syncStatus) {
        is WatchSyncStatus.Idle -> Color(0xFF6B7280) to "Ready to sync with paired watch"
        is WatchSyncStatus.Syncing -> Color(0xFFF59E0B) to "Syncing watch accounts..."
        is WatchSyncStatus.Synced -> {
            val watchNames = syncStatus.connectedNodes.joinToString(", ")
            Color(0xFF22C55E) to "Synced ${syncStatus.accountCount} account(s) to $watchNames"
        }
        is WatchSyncStatus.QueuedOffline ->
            Color(0xFFF59E0B) to "Queued (${syncStatus.accountCount}). Watch will update when connected."
        is WatchSyncStatus.Failed ->
            S2faThemeTokens.BrandRed to "Sync failed: ${syncStatus.reason}"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onSyncNow) {
                Text("Sync", color = S2faThemeTokens.BrandRed)
            }
        }
    }
}

@Composable
private fun OrderedWatchRow(
    orderNumber: Int,
    account: TotpAccount,
    accountNameFirst: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isDragged: Boolean,
    dragTranslationY: Float,
    modifier: Modifier = Modifier,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragged) 1f else 0f)
            .graphicsLayer {
                translationY = dragTranslationY
                scaleX = if (isDragged) 1.02f else 1f
                scaleY = if (isDragged) 1.02f else 1f
            },
        shape = RoundedCornerShape(14.dp),
        color = if (isDragged) MaterialTheme.colorScheme.surface else S2faThemeTokens.BrandRed.copy(alpha = 0.08f),
        shadowElevation = if (isDragged) 6.dp else 0.dp,
        border = BorderStroke(
            width = if (isDragged) 1.5.dp else 1.dp,
            color = if (isDragged) S2faThemeTokens.BrandRed else S2faThemeTokens.BrandRed.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "Hold to reorder",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(S2faThemeTokens.BrandRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = orderNumber.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(account.colorHex)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = account.issuer.take(1).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val primaryText = if (accountNameFirst) account.accountName else account.issuer
                    val secondaryText = if (accountNameFirst) account.issuer else account.accountName
                    Text(
                        text = primaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = secondaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowUpward,
                        contentDescription = "Move Up",
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowDownward,
                        contentDescription = "Move Down",
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove from Watch",
                        tint = S2faThemeTokens.BrandRed,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UnselectedWatchRow(
    account: TotpAccount,
    accountNameFirst: Boolean,
    onAdd: () -> Unit
) {
    Surface(
        onClick = onAdd,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(account.colorHex)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = account.issuer.take(1).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val primaryText = if (accountNameFirst) account.accountName else account.issuer
                    val secondaryText = if (accountNameFirst) account.issuer else account.accountName
                    Text(
                        text = primaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = secondaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = S2faThemeTokens.BrandRed.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = S2faThemeTokens.BrandRed,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "Add",
                        style = MaterialTheme.typography.labelSmall,
                        color = S2faThemeTokens.BrandRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
