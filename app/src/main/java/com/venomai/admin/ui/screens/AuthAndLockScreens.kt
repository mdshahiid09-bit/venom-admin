package com.venomai.admin.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venomai.admin.R
import com.venomai.admin.ui.components.VcIcon
import com.venomai.admin.ui.components.VcMiniCard
import com.venomai.admin.ui.components.VcSectionCard
import com.venomai.admin.ui.theme.LocalVcColors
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
            .background(c.bgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.Center
    ) {
        VcSectionCard(
            title = "Venom Command • Admin Gate",
            iconRes = R.drawable.ic_vc_shield,
            subtitle = "Strict 1 Device • 1 Admin Account Exclusive Authentication"
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VcMiniCard(modifier = Modifier.weight(1f), highlightBorder = true) {
                    VcIcon(R.drawable.ic_vc_lock, "1 Device", tint = c.accent, size = 16.dp)
                    Spacer(Modifier.height(4.dp))
                    Text("1 Device Only", color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("Hardware ID locked", color = c.textSecondary, fontSize = 11.sp)
                }
                VcMiniCard(modifier = Modifier.weight(1f), highlightBorder = true) {
                    VcIcon(R.drawable.ic_vc_users, "1 Admin", tint = c.accent, size = 16.dp)
                    Spacer(Modifier.height(4.dp))
                    Text("1 Admin Account", color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("Owner Google UID", color = c.textSecondary, fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(10.dp))
            VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (state.firebaseConfigured) "Firebase RTDB Ready (venom-ai-pro)" else "Firebase google-services.json Not Found",
                    color = if (state.firebaseConfigured) c.success else c.warning,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Device: ${report?.deviceModel ?: "Unknown"}\nHardware ID: ${report?.deviceId ?: "Unknown"}",
                    color = c.textSecondary,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Admin Hardware ID", report?.deviceId.orEmpty()))
                }) {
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

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onGoogleSignIn,
                enabled = state.firebaseConfigured,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent)
            ) {
                VcIcon(R.drawable.ic_vc_shield, "Sign In", tint = Color(0xFF04101B), size = 18.dp)
                Spacer(Modifier.width(8.dp))
                Text("Authenticate Owner Google Account", color = Color(0xFF04101B), fontWeight = FontWeight.Bold)
            }

            if (!state.firebaseConfigured) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onContinueOfflinePreview,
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
            .background(c.bgObsidian)
            .padding(18.dp),
        verticalArrangement = Arrangement.Center
    ) {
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
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.pinError.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(state.pinError, color = c.danger, fontSize = 12.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (state.isPinConfigured) onSubmitPin(pinInput) else onSetupPin(pinInput)
                            pinInput = ""
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent)
                    ) {
                        Text(
                            text = if (state.isPinConfigured) "Unlock" else "Save PIN",
                            color = Color(0xFF04101B),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (state.isPinConfigured) {
                        OutlinedButton(onClick = onBiometricClick) {
                            Text("Biometric", color = c.accent)
                        }
                    }
                }
                if (state.isPinConfigured) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onForgotPinClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Forgot PIN (Reset via Owner Google Re-Auth)", color = c.textSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
