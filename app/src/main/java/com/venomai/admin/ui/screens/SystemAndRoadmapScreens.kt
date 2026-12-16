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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venomai.admin.R
import com.venomai.admin.data.AdminAccentTheme
import com.venomai.admin.data.BlueprintCatalog
import com.venomai.admin.data.BottomNavTab
import com.venomai.admin.ui.components.VcMiniCard
import com.venomai.admin.ui.components.VcSectionCard
import com.venomai.admin.ui.theme.LocalVcColors
import com.venomai.admin.viewmodel.AdminUiState
import com.venomai.admin.viewmodel.AdminViewModel
import com.venomai.admin.viewmodel.ConfirmGuardRequest

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemSecurityScreen(
    state: AdminUiState,
    vm: AdminViewModel
) {
    val c = LocalVcColors.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        VcSectionCard(
            title = "Enterprise Security & Privacy Guards",
            iconRes = R.drawable.ic_vc_shield,
            subtitle = "Real-time hardware, Keystore AES-256 & RTDB rules enforcement"
        ) {
            VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("FLAG_SECURE Screenshot Block", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Blocks screenshots & screen recording on Admin screens", color = c.textSecondary, fontSize = 11.sp)
                    }
                    Switch(checked = state.flagSecureEnabled, onCheckedChange = { vm.toggleFlagSecure(it) })
                }
            }
            Spacer(Modifier.height(8.dp))
            VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sensitive Data Masking (10s Reveal)", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Masks emails, API keys & UTRs by default", color = c.textSecondary, fontSize = 11.sp)
                    }
                    Switch(checked = state.maskSensitiveByDefault, onCheckedChange = { vm.toggleMaskSensitive(it) })
                }
            }
            Spacer(Modifier.height(8.dp))
            VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                Text("Auto-Lock Timer on Background", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Instant", 120 to "2 Min", 300 to "5 Min").forEach { (sec, label) ->
                        FilterChip(
                            selected = state.autoLockTimeoutSeconds == sec,
                            onClick = { vm.setAutoLockTimeout(sec) },
                            label = { Text(label) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            VcMiniCard(modifier = Modifier.fillMaxWidth(), highlightBorder = state.emergencyLockdownEnabled) {
                Text("1-Tap Emergency Lockdown Mode", color = c.danger, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Immediately freezes all Sub-Admin RTDB writes (Owner-only active).", color = c.textSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val next = !state.emergencyLockdownEnabled
                        vm.requestConfirm(
                            ConfirmGuardRequest(
                                title = if (next) "Activate Emergency Lockdown?" else "Lift Emergency Lockdown?",
                                message = "Writes admin_allowlist/lockdown_mode = $next in Firebase RTDB.",
                                confirmLabel = if (next) "Lockdown Now" else "Lift Lockdown",
                                onConfirm = { vm.setEmergencyLockdown(next) }
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (state.emergencyLockdownEnabled) c.success else c.danger)
                ) {
                    Text(
                        if (state.emergencyLockdownEnabled) "Lift Lockdown Mode" else "Activate Lockdown Mode",
                        color = Color.White
                    )
                }
            }
        }

        VcSectionCard(
            title = "Device Identity & Active Admin Sessions",
            iconRes = R.drawable.ic_vc_lock,
            subtitle = "Use Device ID for admin_allowlist/approved_devices"
        ) {
            val report = state.integrityReport
            VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                Text("Device: ${report?.deviceModel ?: "Unknown"}", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("Android ID: ${report?.deviceId ?: "Unknown"}", color = c.textSecondary, fontSize = 11.sp)
                Text(
                    "Integrity: " + if (report?.isClean == true) "Clean (No root/test-keys detected)" else "Warning: Root or test-keys indicator detected",
                    color = if (report?.isClean == true) c.success else c.warning,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Admin Device ID", report?.deviceId.orEmpty()))
                }) {
                    Text("Copy Device ID", color = c.accent)
                }
            }
            Spacer(Modifier.height(8.dp))
            VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                Text("Active Admin Sessions (${state.sessions.size})", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                state.sessions.forEach { s ->
                    Text("• ${s.deviceModel} (${s.deviceId.take(8)})", color = c.textSecondary, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    vm.requestConfirm(
                        ConfirmGuardRequest(
                            title = "Force Logout All Devices?",
                            message = "Clears admin_sessions in RTDB for all logged-in Admin devices.",
                            confirmLabel = "Logout All",
                            onConfirm = { vm.forceLogoutAllDevices() }
                        )
                    )
                }) {
                    Text("1-Tap Force Logout All Devices", color = c.danger)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    vm.requestConfirm(
                        ConfirmGuardRequest(
                            title = "Unbind Exclusive Admin Device?",
                            message = "Releases 1-Device 1-Admin lock so you can bind Venom Command on a new phone. Signs you out immediately.",
                            confirmLabel = "Unbind & Sign Out",
                            requireTypedDelete = true,
                            onConfirm = { vm.unbindExclusiveDeviceAndSignOut() }
                        )
                    )
                }) {
                    Text("Unbind This Exclusive Admin Device (Transfer Phone)", color = c.warning)
                }
            }
        }

        VcSectionCard(
            title = "Obsidian-Neon Accent Theme",
            iconRes = R.drawable.ic_vc_theme,
            subtitle = "4 live themes saved in Android Keystore vault"
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AdminAccentTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = state.accentTheme == theme,
                        onClick = { vm.setAccentTheme(theme) },
                        label = { Text(theme.label) }
                    )
                }
            }
        }
    }
}

@Composable
fun ScheduledPhaseModulesScreen(tab: BottomNavTab) {
    val c = LocalVcColors.current
    val items = BlueprintCatalog.all20Screens.filter { it.tab == tab }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        VcSectionCard(
            title = "${tab.label} — Phase 2 to Phase 6 Modules",
            iconRes = if (tab == BottomNavTab.CONTROLS) R.drawable.ic_vc_controls else R.drawable.ic_vc_sales,
            subtitle = "Zero fake toggles — each module activates in its dedicated phase"
        ) {
            items.forEach { item ->
                VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                    Text("#${item.number} • ${item.title}", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Scheduled for Phase ${item.phase} (Real-time RTDB wiring)", color = c.textSecondary, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
