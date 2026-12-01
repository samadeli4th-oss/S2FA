package com.s2fa.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.s2fa.mobile.ui.components.QrScannerView
import com.s2fa.shared.model.TotpAccount
import com.s2fa.shared.theme.S2faThemeTokens
import com.s2fa.shared.totp.Base32
import com.s2fa.shared.totp.OtpAuthUriParser
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAccountSheet(
    onDismiss: () -> Unit,
    onSaveAccount: (TotpAccount) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboardManager = LocalClipboardManager.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Scan QR (default), 1 = Manual Entry
    var issuer by remember { mutableStateOf("") }
    var accountName by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add TOTP Account",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Tab switcher: Scan QR first (default), Manual Entry second
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TabPillButton(
                        label = "Scan QR",
                        selected = selectedTab == 0,
                        onClick = {
                            selectedTab = 0
                            errorMessage = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TabPillButton(
                        label = "Manual Entry",
                        selected = selectedTab == 1,
                        onClick = {
                            selectedTab = 1
                            errorMessage = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (selectedTab == 0) {
                QrScannerView(
                    onQrCodeDetected = { rawQr ->
                        val parsed = OtpAuthUriParser.parse(rawQr)
                        if (parsed != null) {
                            onSaveAccount(parsed)
                        } else {
                            errorMessage = "Unsupported QR code. Expected otpauth://totp/..."
                        }
                    }
                )

                Text(
                    text = "Point your camera at a standard authenticator QR code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = S2faThemeTokens.BrandRed
                    )
                }

                OutlinedButton(
                    onClick = {
                        selectedTab = 1
                        errorMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Switch to Manual Entry")
                }
            } else {
                OutlinedTextField(
                    value = issuer,
                    onValueChange = {
                        issuer = it
                        errorMessage = null
                    },
                    label = { Text("Service Name (e.g. GitHub)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = accountName,
                    onValueChange = {
                        accountName = it
                        errorMessage = null
                    },
                    label = { Text("Account / Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = secret,
                    onValueChange = {
                        secret = it
                        errorMessage = null
                    },
                    label = { Text("Base32 Secret Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            val clipText = clipboardManager.getText()?.text.orEmpty()
                            val parsed = OtpAuthUriParser.parse(clipText)
                            if (parsed != null) {
                                issuer = parsed.issuer
                                accountName = parsed.accountName
                                secret = parsed.secret
                                errorMessage = null
                            } else {
                                errorMessage = "Clipboard does not contain a valid otpauth://totp/ URI."
                            }
                        }
                    ) {
                        Text("Paste otpauth:// URI", color = S2faThemeTokens.BrandRed)
                    }
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = S2faThemeTokens.BrandRed
                    )
                }

                Button(
                    onClick = {
                        val cleanIssuer = issuer.trim()
                        val cleanAccount = accountName.trim()
                        val cleanSecret = Base32.normalize(secret)

                        when {
                            cleanIssuer.isEmpty() -> errorMessage = "Please enter a service name."
                            cleanAccount.isEmpty() -> errorMessage = "Please enter an account name or email."
                            !Base32.isValid(cleanSecret) -> errorMessage = "Invalid Base32 secret key."
                            else -> {
                                onSaveAccount(
                                    TotpAccount(
                                        id = UUID.randomUUID().toString(),
                                        issuer = cleanIssuer,
                                        accountName = cleanAccount,
                                        secret = cleanSecret,
                                        colorHex = S2faThemeTokens.pickAccountColor(cleanIssuer)
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = S2faThemeTokens.BrandRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Save Account", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun TabPillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) S2faThemeTokens.BrandRed else Color.Transparent
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
            textAlign = TextAlign.Center
        )
    }
}
