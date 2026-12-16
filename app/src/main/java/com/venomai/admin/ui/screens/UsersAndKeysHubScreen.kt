package com.venomai.admin.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venomai.admin.R
import com.venomai.admin.data.AdminLicenseRecord
import com.venomai.admin.data.AdminUserRecord
import com.venomai.admin.security.LicenseKeyGenerator
import com.venomai.admin.security.LicensePreset
import com.venomai.admin.security.SensitiveMasker
import com.venomai.admin.ui.components.VcIcon
import com.venomai.admin.ui.components.VcMaskedRow
import com.venomai.admin.ui.components.VcMiniCard
import com.venomai.admin.ui.components.VcSectionCard
import com.venomai.admin.ui.theme.LocalVcColors
import com.venomai.admin.viewmodel.AdminUiState
import com.venomai.admin.viewmodel.AdminViewModel
import com.venomai.admin.viewmodel.ConfirmGuardRequest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UsersAndKeysHubScreen(
    state: AdminUiState,
    vm: AdminViewModel
) {
    val c = LocalVcColors.current
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Users & Devices, 1 = License Key Vault
    var selectedPreset by remember { mutableStateOf(LicensePreset.PRO_30D) }
    var batchCountText by remember { mutableStateOf("1") }
    var userFilter by remember { mutableStateOf("ALL") }
    var banReasonDraft by remember { mutableStateOf("Policy violation") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = { Text("Users & Devices (${state.users.size})") }
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = { Text("License Vault (${state.licenses.size})") }
            )
        }

        if (subTab == 0) {
            VcSectionCard(
                title = "Users & Devices Manager",
                iconRes = R.drawable.ic_vc_users,
                subtitle = "Live Firebase users node • UID/Device Ban, Plan Override, Quota Reset"
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "FREE", "PRO", "MAX", "BANNED").forEach { f ->
                        FilterChip(
                            selected = userFilter == f,
                            onClick = { userFilter = f },
                            label = { Text(f) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = banReasonDraft,
                    onValueChange = { banReasonDraft = it },
                    label = { Text("Default Ban / Warning Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                val q = state.omniSearchQuery.trim()
                val filtered = state.users.filter { u ->
                    val matchesFilter = when (userFilter) {
                        "BANNED" -> u.banned
                        "FREE", "PRO", "MAX" -> u.planTier.equals(userFilter, true)
                        else -> true
                    }
                    val matchesQuery = q.isBlank() ||
                        u.uid.contains(q, true) ||
                        u.email.contains(q, true) ||
                        u.boundDeviceId.contains(q, true)
                    matchesFilter && matchesQuery
                }

                if (filtered.isEmpty()) {
                    VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No live user records found for this filter.", color = c.textSecondary, fontSize = 12.sp)
                    }
                } else {
                    filtered.forEach { user ->
                        UserMiniCard(
                            user = user,
                            state = state,
                            banReason = banReasonDraft,
                            vm = vm
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        } else {
            VcSectionCard(
                title = "Generate Collision-Free License Keys",
                iconRes = R.drawable.ic_vc_add,
                subtitle = "Writes live to licenses_public_status/{keyId}"
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LicensePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = preset },
                            label = { Text(preset.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = batchCountText,
                        onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) batchCountText = it },
                        label = { Text("Qty (1-50)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.4f)
                    )
                    Button(
                        onClick = {
                            val qty = (batchCountText.toIntOrNull() ?: 1).coerceIn(1, 50)
                            vm.generateLicenses(selectedPreset, qty)
                        },
                        modifier = Modifier.weight(0.6f).padding(top = 6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent)
                    ) {
                        VcIcon(R.drawable.ic_vc_key, "Generate", tint = Color(0xFF04101B), size = 16.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Generate Now", color = Color(0xFF04101B), fontWeight = FontWeight.Bold)
                    }
                }

                if (state.lastGeneratedKeys.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    VcMiniCard(modifier = Modifier.fillMaxWidth(), highlightBorder = true) {
                        Text("Recently Generated (${state.lastGeneratedKeys.size})", color = c.success, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(state.lastGeneratedKeys.joinToString("\n"), color = c.textPrimary, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            val first = state.lastGeneratedKeys.first()
                            val msg = if (state.lastGeneratedKeys.size == 1) {
                                LicenseKeyGenerator.buildCustomerDeliveryMessage(first, selectedPreset.planTier, selectedPreset.label)
                            } else {
                                state.lastGeneratedKeys.joinToString("\n")
                            }
                            copyText(context, "Venom License", msg)
                        }) {
                            VcIcon(R.drawable.ic_vc_copy, "Copy", tint = c.accent, size = 15.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Customer Message", color = c.accent)
                        }
                    }
                }
            }

            VcSectionCard(
                title = "Live License Key Vault",
                iconRes = R.drawable.ic_vc_key,
                subtitle = "1-tap Unbind, Extend, Pause/Freeze, or 2-step Revoke"
            ) {
                val q = state.omniSearchQuery.trim()
                val filteredKeys = state.licenses.filter { k ->
                    q.isBlank() || k.keyId.contains(q, true) || k.boundEmail.contains(q, true) || k.boundDeviceId.contains(q, true)
                }
                if (filteredKeys.isEmpty()) {
                    VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No license keys found in RTDB.", color = c.textSecondary, fontSize = 12.sp)
                    }
                } else {
                    filteredKeys.forEach { rec ->
                        LicenseMiniCard(rec = rec, state = state, vm = vm, context = context)
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserMiniCard(
    user: AdminUserRecord,
    state: AdminUiState,
    banReason: String,
    vm: AdminViewModel
) {
    val c = LocalVcColors.current
    val isRevealed = user.uid in state.revealedItemIds
    VcMiniCard(modifier = Modifier.fillMaxWidth(), highlightBorder = user.banned) {
        Text(
            text = "${user.displayName.ifBlank { user.uid }} • ${user.planTier}" + if (user.banned) " • BANNED" else "",
            color = if (user.banned) c.danger else c.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(4.dp))
        VcMaskedRow(
            label = "Email",
            rawValue = user.email,
            maskedValue = SensitiveMasker.maskEmail(user.email),
            isMasked = state.maskSensitiveByDefault && !isRevealed,
            onRevealClick = { vm.revealTemporarily(user.uid) }
        )
        Spacer(Modifier.height(4.dp))
        Text("UID: ${user.uid}", color = c.textSecondary, fontSize = 11.sp)
        Text("Device: ${user.boundDeviceId.ifBlank { "Unbound" }} • App: ${user.appVersion.ifBlank { "N/A" }}", color = c.textSecondary, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = {
                vm.requestConfirm(
                    ConfirmGuardRequest(
                        title = if (user.banned) "Unban User?" else "Ban User & Device?",
                        message = "Target UID: ${user.uid}\nReason: $banReason",
                        confirmLabel = if (user.banned) "Unban" else "Ban Now",
                        onConfirm = { vm.banOrUnbanUser(user, !user.banned, banReason) }
                    )
                )
            }) {
                Text(if (user.banned) "Unban" else "Ban", color = if (user.banned) c.success else c.danger, fontSize = 12.sp)
            }
            OutlinedButton(onClick = { vm.overrideUserPlan(user, "PRO") }) {
                Text("Set PRO", color = c.accent, fontSize = 12.sp)
            }
            OutlinedButton(onClick = { vm.overrideUserPlan(user, "MAX") }) {
                Text("Set MAX", color = c.accent, fontSize = 12.sp)
            }
            OutlinedButton(onClick = { vm.sendWarning(user, banReason) }) {
                Text("Warn", color = c.warning, fontSize = 12.sp)
            }
            OutlinedButton(onClick = { vm.resetQuota(user) }) {
                Text("Reset Quota", color = c.textPrimary, fontSize = 12.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LicenseMiniCard(
    rec: AdminLicenseRecord,
    state: AdminUiState,
    vm: AdminViewModel,
    context: Context
) {
    val c = LocalVcColors.current
    val fmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }
    val expiryText = if (rec.isLifetime()) "Lifetime" else fmt.format(Date(rec.expiresAtMs))
    val isRevealed = rec.keyId in state.revealedItemIds

    VcMiniCard(modifier = Modifier.fillMaxWidth()) {
        Text("${rec.keyId} • ${rec.plan} • ${rec.status}", color = c.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text("Expires: $expiryText • Device: ${rec.boundDeviceId.ifBlank { "Unbound" }}", color = c.textSecondary, fontSize = 11.sp)
        if (rec.boundEmail.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            VcMaskedRow(
                label = "Bound Email",
                rawValue = rec.boundEmail,
                maskedValue = SensitiveMasker.maskEmail(rec.boundEmail),
                isMasked = state.maskSensitiveByDefault && !isRevealed,
                onRevealClick = { vm.revealTemporarily(rec.keyId) }
            )
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = {
                val msg = LicenseKeyGenerator.buildCustomerDeliveryMessage(rec.keyId, rec.plan, expiryText)
                copyText(context, "Venom Key", msg)
            }) {
                Text("Copy", color = c.accent, fontSize = 12.sp)
            }
            OutlinedButton(onClick = { vm.unbindLicense(rec) }) {
                Text("Unbind", color = c.textPrimary, fontSize = 12.sp)
            }
            OutlinedButton(onClick = { vm.extendLicense(rec, 30) }) {
                Text("+30d", color = c.success, fontSize = 12.sp)
            }
            OutlinedButton(onClick = {
                val next = if (rec.status.equals("PAUSED", true)) "ACTIVE" else "PAUSED"
                vm.setLicenseStatus(rec, next)
            }) {
                Text(if (rec.status.equals("PAUSED", true)) "Resume" else "Pause", color = c.warning, fontSize = 12.sp)
            }
            OutlinedButton(onClick = {
                vm.requestConfirm(
                    ConfirmGuardRequest(
                        title = "Revoke License Key?",
                        message = "Key ${rec.keyId} will be immediately marked REVOKED in RTDB.",
                        confirmLabel = "Revoke Key",
                        onConfirm = { vm.setLicenseStatus(rec, "REVOKED") }
                    )
                )
            }) {
                Text("Revoke", color = c.danger, fontSize = 12.sp)
            }
        }
    }
}

private fun copyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
