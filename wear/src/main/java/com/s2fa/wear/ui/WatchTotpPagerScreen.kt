package com.s2fa.wear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.pager.VerticalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AnimatedPage
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.VerticalPagerScaffold
import com.s2fa.shared.model.TotpAccount
import com.s2fa.shared.theme.S2faThemeTokens
import com.s2fa.shared.totp.TotpGenerator
import kotlinx.coroutines.delay

@Composable
fun WatchTotpPagerScreen(accounts: List<TotpAccount>) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(100L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (accounts.isEmpty()) {
            EmptyWatchState()
        } else {
            val pagerState = rememberPagerState(pageCount = { accounts.size })

            LaunchedEffect(accounts.size) {
                if (pagerState.currentPage >= accounts.size) {
                    pagerState.scrollToPage((accounts.size - 1).coerceAtLeast(0))
                }
            }

            VerticalPagerScaffold(pagerState = pagerState) {
                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    AnimatedPage(pageIndex = page, pagerState = pagerState) {
                        FullScreenWatchTotpPage(
                            account = accounts[page],
                            pageIndex = page,
                            totalCount = accounts.size,
                            nowMillis = nowMillis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenWatchTotpPage(
    account: TotpAccount,
    pageIndex: Int,
    totalCount: Int,
    nowMillis: Long
) {
    val rawCode = TotpGenerator.generateCode(account, nowMillis)
    val formattedCode = TotpGenerator.formatCode(rawCode)
    val remainingSec = TotpGenerator.remainingSeconds(account.periodSeconds, nowMillis)
    val progress = TotpGenerator.progressFraction(account.periodSeconds, nowMillis)
    val isUrgent = remainingSec <= 5
    val ringColor = if (isUrgent) S2faThemeTokens.BrandRed else S2faThemeTokens.TimerGreen

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        // Full-perimeter circular countdown ring along inner bezel edge
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
        ) {
            val stroke = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Subtle offline-ready pill + page counter
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.1f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(S2faThemeTokens.TimerGreen)
                )
                Spacer(modifier = Modifier.width(5.dp))
                val pillLabel = if (totalCount > 1) {
                    "Offline • ${pageIndex + 1}/$totalCount"
                } else {
                    "Offline Ready"
                }
                Text(
                    text = pillLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFE5E7EB)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Service monogram + Issuer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(7.dp))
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
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = account.issuer,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 120.dp)
                )
            }

            Text(
                text = account.accountName,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9CA3AF),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .widthIn(max = 148.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Giant high-contrast TOTP code
            Text(
                text = formattedCode,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 38.sp,
                    letterSpacing = 2.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isUrgent) S2faThemeTokens.BrandRed else Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${remainingSec}s",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = if (isUrgent) S2faThemeTokens.BrandRed else Color(0xFFD1D5DB),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EmptyWatchState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(S2faThemeTokens.BrandRed),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "S",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "No Watch Accounts",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Select accounts in S2FA Settings on your phone.",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF9CA3AF),
            textAlign = TextAlign.Center
        )
    }
}
