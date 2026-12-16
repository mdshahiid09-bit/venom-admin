package com.venomai.admin.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venomai.admin.R
import com.venomai.admin.ui.components.VcGradientPillButton
import com.venomai.admin.ui.components.VcIcon
import com.venomai.admin.ui.components.VcMiniCard
import com.venomai.admin.ui.components.VcSectionCard
import com.venomai.admin.ui.theme.LocalVcColors
import com.venomai.admin.ui.theme.VenomAdminDimens
import com.venomai.admin.viewmodel.AdminUiState

@Composable
fun AdminGoogleSignInScreen(
    state: AdminUiState,
    onGoogleSignIn: () -> Unit,
    onContinueOfflinePreview: () -> Unit
) {
    val c = LocalVcColors.current
    val context = LocalContext.current
    val report = state.integrityReport

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bgGradient)
            .verticalScroll(rememberScrollState())
            .padding(VenomAdminDimens.ScreenPadding),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Venom AI Signature Neon Shield Hero Emblem
        Surface(
            shape = CircleShape,
            color = c.glassFill,
            border = BorderStroke(2.dp, c.neonBorderGradient),
            shadowElevation = 12.dp,
            modifier = Modifier.size(86.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                VcIcon(R.drawable.ic_vc_shield, "Venom Command", tint = c.accent, size = 40.dp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "VENOM COMMAND",
            color = c.textPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.6.sp
        )
        Text(
            text = "Master Admin Control • Obsidian-Neon Engine",
            color = c.textSecondary,
            fontSize = 12.5.sp
        )
        Spacer(Modifier.height(20.dp))

        VcSectionCard(
            title = "Exclusive Admin Gate",
            iconRes = R.drawable.ic_vc_lock,
            subtitle = "Strict 1 Device • 1 Admin Account Authentication Only"
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VcMiniCard(modifier = Modifier.weight(1f), highlightBorder = true) {
                    VcIcon(R.drawable.ic_vc_lock, "1 Device", tint = c.accent, size = 18.dp)
                    Spacer(Modifier.height(6.dp))
                    Text("1 Device Only", color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Hardware ID lock", color = c.textSecondary, fontSize = 11.sp)
                }
                VcMiniCard(modifier = Modifier.weight(1f), highlightBorder = true) {
                    VcIcon(R.drawable.ic_vc_users, "1 Admin", tint = c.accentSecondary, size = 18.dp)
                    Spacer(Modifier.height(6.dp))
                    Text("1 Admin Account", color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Owner Google UID", color = c.textSecondary, fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(12.dp))
            VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (state.firebaseConfigured) "Firebase RTDB Connected (venom-ai-pro)" else "Firebase google-services.json Pending",
                    color = if (state.firebaseConfigured) c.success else c.warning,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Device: ${report?.deviceModel ?: "Unknown"}\nHardware ID: ${report?.deviceId ?: "Unknown"}",
                    color = c.textSecondary,
                    fontSize = 11.5.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Admin Hardware ID", report?.deviceId.orEmpty()))
                    },
                    shape = RoundedCornerShape(VenomAdminDimens.PillRadius)
                ) {
                    VcIcon(R.drawable.ic_vc_copy, "Copy", tint = c.accent, size = 14.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Hardware Device ID", color = c.accent, fontSize = 12.sp)
                }
            }

            if (state.authStatusMessage.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                VcMiniCard(modifier = Modifier.fillMaxWidth(), highlightBorder = true) {
                    Text(state.authStatusMessage, color = c.warning, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(16.dp))
            VcGradientPillButton(
                text = "Authenticate Owner Google Account",
                iconRes = R.drawable.ic_vc_shield,
                enabled = state.firebaseConfigured,
                onClick = onGoogleSignIn
            )

            if (!state.firebaseConfigured) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onContinueOfflinePreview,
                    shape = RoundedCornerShape(VenomAdminDimens.PillRadius),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Preview UI Shell (Firebase Not Linked Yet)", color = c.textSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun AdminPinLockScreen(
    state: AdminUiState,
    onSetupPin: (String) -> Unit,
    onSubmitPin: (String) -> Unit,
    onBiometricClick: () -> Unit,
    onForgotPinClick: () -> Unit
) {
    val c = LocalVcColors.current
    var pinInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bgGradient)
            .padding(VenomAdminDimens.ScreenPadding),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = c.glassFill,
            border = BorderStroke(2.dp, c.neonBorderGradient),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                VcIcon(R.drawable.ic_vc_lock, "Vault Lock", tint = c.accent, size = 32.dp)
            }
        }
        Spacer(Modifier.height(16.dp))

        VcSectionCard(
            title = if (state.isPinConfigured) "Admin Vault Locked" else "Create Admin Security PIN",
            iconRes = R.drawable.ic_vc_lock,
            subtitle = "Android Keystore AES-256 • 5-Try Brute-Force Lockout"
        ) {
            VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                    label = { Text(if (state.isPinConfigured) "Enter 4-8 Digit Admin PIN" else "Set New 4-8 Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.pinError.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(state.pinError, color = c.danger, fontSize = 12.sp)
                }
                Spacer(Modifier.height(14.dp))
                VcGradientPillButton(
                    text = if (state.isPinConfigured) "Unlock Admin Vault" else "Save Security PIN",
                    iconRes = R.drawable.ic_vc_shield,
                    onClick = {
                        if (state.isPinConfigured) onSubmitPin(pinInput) else onSetupPin(pinInput)
                        pinInput = ""
                    }
                )
                if (state.isPinConfigured) {
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onBiometricClick,
                            shape = RoundedCornerShape(VenomAdminDimens.PillRadius),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Biometric", color = c.accent)
                        }
                        OutlinedButton(
                            onClick = onForgotPinClick,
                            shape = RoundedCornerShape(VenomAdminDimens.PillRadius),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Reset PIN", color = c.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
