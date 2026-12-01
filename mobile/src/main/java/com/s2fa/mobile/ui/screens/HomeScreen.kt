package com.s2fa.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.s2fa.shared.model.TotpAccount
import com.s2fa.shared.theme.S2faThemeTokens
import com.s2fa.shared.totp.TotpGenerator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    accounts: List<TotpAccount>,
    watchOrderIds: List<String>,
    accountNameFirst: Boolean,
    onOpenSettings: () -> Unit,
    onOpenAddAccount: () -> Unit,
    onEditAccount: (TotpAccount) -> Unit,
    onReorderAccounts: (List<String>) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val lazyListState = rememberLazyListState()
    var localAccounts by remember { mutableStateOf(accounts) }
    var draggedAccountId by remember { mutableStateOf<String?>(null) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    var lastPointerY by remember { mutableStateOf<Float?>(null) }

    val currentOnReorder by rememberUpdatedState(onReorderAccounts)

    LaunchedEffect(accounts, draggedAccountId) {
        if (draggedAccountId == null) {
            localAccounts = accounts
        }
    }

    LaunchedEffect(draggedAccountId) {
        if (draggedAccountId == null) return@LaunchedEffect
        val edgePx = with(density) { 72.dp.toPx() }
        val maxScrollStep = with(density) { 14.dp.toPx() }
        while (draggedAccountId != null) {
            val pointerY = lastPointerY
            if (pointerY != null) {
                val layoutInfo = lazyListState.layoutInfo
                val topThreshold = edgePx
                val bottomThreshold = (layoutInfo.viewportSize.height - edgePx).coerceAtLeast(edgePx)
                val scrollAmount = when {
                    pointerY < topThreshold -> -maxScrollStep * ((topThreshold - pointerY) / edgePx).coerceIn(0.2f, 1f)
                    pointerY > bottomThreshold -> maxScrollStep * ((pointerY - bottomThreshold) / edgePx).coerceIn(0.2f, 1f)
                    else -> 0f
                }
                if (scrollAmount != 0f) {
                    val consumed = lazyListState.scrollBy(scrollAmount)
                    if (consumed != 0f) {
                        dragDeltaY += consumed
                    }
                }
            }
            delay(16L)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(100L)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(S2faThemeTokens.BrandRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "S2FA",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            val countLabel = if (localAccounts.size == 1) "1 account" else "${localAccounts.size} accounts"
                            Text(
                                text = countLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenAddAccount,
                containerColor = S2faThemeTokens.BrandRed,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add Account"
                )
            }
        }
    ) { innerPadding ->
        if (localAccounts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(S2faThemeTokens.BrandRed.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = S2faThemeTokens.BrandRed,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No TOTP accounts yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap the + button to add an account manually or scan a QR code.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                state = lazyListState,
                userScrollEnabled = draggedAccountId == null,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture

                            val layoutInfo = lazyListState.layoutInfo
                            val pointerInContent = longPress.position.y + layoutInfo.viewportStartOffset
                            val hitItem = layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                pointerInContent >= item.offset && pointerInContent <= item.offset + item.size
                            } ?: return@awaitEachGesture

                            val activeId = hitItem.key as? String ?: return@awaitEachGesture
                            val initialOrder = localAccounts.map { it.id }
                            draggedAccountId = activeId
                            dragDeltaY = 0f
                            lastPointerY = longPress.position.y
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                            try {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == longPress.id } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    val dy = change.position.y - change.previousPosition.y
                                    change.consume()
                                    if (dy == 0f) continue
                                    dragDeltaY += dy
                                    lastPointerY = change.position.y

                                    val visible = lazyListState.layoutInfo.visibleItemsInfo
                                    val currentItem = visible.firstOrNull { it.key == activeId }
                                        ?: continue
                                    val currentListIdx = localAccounts.indexOfFirst { it.id == activeId }
                                    if (currentListIdx == -1 || currentItem.index != currentListIdx) continue

                                    val draggedCenterY = currentItem.offset + dragDeltaY + currentItem.size / 2f
                                    val nextItem = visible.firstOrNull { it.index == currentItem.index + 1 }
                                    val prevItem = visible.firstOrNull { it.index == currentItem.index - 1 }

                                    val targetIdx = when {
                                        nextItem != null &&
                                            currentListIdx < localAccounts.lastIndex &&
                                            draggedCenterY > nextItem.offset + nextItem.size / 2f -> currentListIdx + 1
                                        prevItem != null &&
                                            currentListIdx > 0 &&
                                            draggedCenterY < prevItem.offset + prevItem.size / 2f -> currentListIdx - 1
                                        else -> null
                                    }

                                    if (targetIdx != null) {
                                        val deltaOffset = if (targetIdx > currentListIdx) {
                                            nextItem!!.offset - currentItem.offset
                                        } else {
                                            prevItem!!.offset - currentItem.offset
                                        }
                                        val keepFirstIdx = lazyListState.firstVisibleItemIndex
                                        val keepFirstOffset = lazyListState.firstVisibleItemScrollOffset

                                        val mutable = localAccounts.toMutableList()
                                        val moved = mutable.removeAt(currentListIdx)
                                        mutable.add(targetIdx, moved)
                                        localAccounts = mutable
                                        dragDeltaY -= deltaOffset

                                        if (currentListIdx == 0 || targetIdx == 0) {
                                            scope.launch {
                                                lazyListState.scrollToItem(keepFirstIdx, keepFirstOffset)
                                            }
                                        }
                                    }
                                }
                            } finally {
                                val newOrder = localAccounts.map { it.id }
                                if (newOrder != initialOrder) {
                                    currentOnReorder(newOrder)
                                }
                                draggedAccountId = null
                                dragDeltaY = 0f
                                lastPointerY = null
                            }
                        }
                    },
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(localAccounts, key = { it.id }) { account ->
                    val watchPosition = watchOrderIds.indexOf(account.id).takeIf { it >= 0 }?.plus(1)
                    val isDragged = account.id == draggedAccountId
                    TotpAccountCard(
                        account = account,
                        accountNameFirst = accountNameFirst,
                        watchPosition = watchPosition,
                        nowMillis = nowMillis,
                        isDragged = isDragged,
                        dragTranslationY = if (isDragged) dragDeltaY else 0f,
                        modifier = if (isDragged) Modifier else Modifier.animateItem(),
                        onCopyCode = { rawCode ->
                            if (draggedAccountId == null) {
                                clipboardManager.setText(AnnotatedString(rawCode))
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar("Copied ${TotpGenerator.formatCode(rawCode)}")
                                }
                            }
                        },
                        onEditClick = { onEditAccount(account) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TotpAccountCard(
    account: TotpAccount,
    accountNameFirst: Boolean,
    watchPosition: Int?,
    nowMillis: Long,
    isDragged: Boolean,
    dragTranslationY: Float,
    modifier: Modifier = Modifier,
    onCopyCode: (String) -> Unit,
    onEditClick: () -> Unit
) {
    val rawCode = TotpGenerator.generateCode(account, nowMillis)
    val formattedCode = TotpGenerator.formatCode(rawCode)
    val remainingSec = TotpGenerator.remainingSeconds(account.periodSeconds, nowMillis)
    val progress = TotpGenerator.progressFraction(account.periodSeconds, nowMillis)
    val isUrgent = remainingSec <= 5
    val accentColor = if (isUrgent) S2faThemeTokens.BrandRed else S2faThemeTokens.TimerGreen

    val iconColor = Color(account.colorHex)
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cardBackground = iconColor
        .copy(alpha = if (isDarkSurface) 0.14f else 0.08f)
        .compositeOver(MaterialTheme.colorScheme.surface)
    val cardBorderColor = if (isDragged) {
        iconColor.copy(alpha = 0.85f)
    } else {
        iconColor
            .copy(alpha = if (isDarkSurface) 0.30f else 0.24f)
            .compositeOver(MaterialTheme.colorScheme.outline)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragged) 1f else 0f)
            .graphicsLayer {
                translationY = dragTranslationY
                scaleX = if (isDragged) 1.02f else 1f
                scaleY = if (isDragged) 1.02f else 1f
            }
            .clip(RoundedCornerShape(20.dp))
            .clickable { onCopyCode(rawCode) },
        shape = RoundedCornerShape(20.dp),
        color = cardBackground,
        shadowElevation = if (isDragged) 8.dp else 0.dp,
        border = BorderStroke(
            width = if (isDragged) 1.5.dp else 1.dp,
            color = cardBorderColor
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(account.colorHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = account.issuer.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val primaryText = if (accountNameFirst) account.accountName else account.issuer
                        val secondaryText = if (accountNameFirst) account.issuer else account.accountName
                        Text(
                            text = primaryText,
                            style = MaterialTheme.typography.titleMedium,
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
                    if (watchPosition != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = S2faThemeTokens.BrandRed.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Watch,
                                    contentDescription = null,
                                    tint = S2faThemeTokens.BrandRed,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Watch #$watchPosition",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = S2faThemeTokens.BrandRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit Account",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formattedCode,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 32.sp,
                        letterSpacing = 2.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isUrgent) S2faThemeTokens.BrandRed else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )

                CountdownRing(
                    remainingSeconds = remainingSec,
                    progress = progress,
                    ringColor = accentColor
                )
            }
        }
    }
}

@Composable
private fun CountdownRing(
    remainingSeconds: Int,
    progress: Float,
    ringColor: Color
) {
    val trackColor = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier.size(40.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = stroke
            )
        }
        Text(
            text = remainingSeconds.toString(),
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold
        )
    }
}
