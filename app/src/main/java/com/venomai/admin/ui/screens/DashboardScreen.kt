package com.venomai.admin.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venomai.admin.R
import com.venomai.admin.data.BottomNavTab
import com.venomai.admin.ui.components.VcIcon
import com.venomai.admin.ui.components.VcMiniCard
import com.venomai.admin.ui.components.VcSectionCard
import com.venomai.admin.ui.theme.LocalVcColors
import com.venomai.admin.viewmodel.AdminUiState

@Composable
fun DashboardScreen(
    state: AdminUiState,
    onNavigateTab: (BottomNavTab) -> Unit
) {
    val c = LocalVcColors.current
    val totalUsers = state.users.size
    val bannedUsers = state.users.count { it.banned }
    val activeLicenses = state.licenses.count { it.status.equals("ACTIVE", ignoreCase = true) }
    val boundDevices = state.licenses.count { it.boundDeviceId.isNotBlank() }

    val q = state.omniSearchQuery.trim()
    val matchedUsers = if (q.isBlank()) emptyList() else state.users.filter {
        it.uid.contains(q, true) || it.email.contains(q, true) || it.boundDeviceId.contains(q, true) || it.licenseKeyId.contains(q, true)
    }
    val matchedKeys = if (q.isBlank()) emptyList() else state.licenses.filter {
        it.keyId.contains(q, true) || it.boundEmail.contains(q, true) || it.boundDeviceId.contains(q, true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (q.isNotBlank()) {
            VcSectionCard(
                title = "Omni-Search Results",
                iconRes = R.drawable.ic_vc_search,
                subtitle = "${matchedUsers.size} users • ${matchedKeys.size} license keys matched"
            ) {
                if (matchedUsers.isEmpty() && matchedKeys.isEmpty()) {
                    VcMiniCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No live RTDB records matched "$q".", color = c.textSecondary, fontSize = 12.sp)
                    }
                } else {
                    matchedUsers.take(5).forEach { u ->
                        VcMiniCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onNavigateTab(BottomNavTab.USERS_KEYS) }
                        ) {
                            Text("User: ${u.displayName.ifBlank { u.uid }} (${u.planTier})", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("UID: ${u.uid}", color = c.textSecondary, fontSize = 11.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    matchedKeys.take(5).forEach { k ->
                        VcMiniCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onNavigateTab(BottomNavTab.USERS_KEYS) }
                        ) {
                            Text("Key: ${k.keyId} (${k.plan} • ${k.status})", color = c.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }

        // Parent Card 1: Real-Time KPI Nested Mini-Cards
        VcSectionCard(
            title = "Live Firebase RTDB Telemetry",
            iconRes = R.drawable.ic_vc_dashboard,
            subtitle = "100% real-time counts from venom-ai-pro (zero dummy numbers)"
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMiniCard(Modifier.weight(1f), "Total Users", totalUsers.toString(), R.drawable.ic_vc_users)
                KpiMiniCard(Modifier.weight(1f), "Active Keys", activeLicenses.toString(), R.drawable.ic_vc_key)
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMiniCard(Modifier.weight(1f), "Bound Devices", boundDevices.toString(), R.drawable.ic_vc_shield)
                KpiMiniCard(Modifier.weight(1f), "Banned Users", bannedUsers.toString(), R.drawable.ic_vc_ban)
            }
        }

        // Parent Card 2: Pinned Quick-Actions Dock (Nested Mini-Cards)
        VcSectionCard(
            title = "Pinned Quick-Actions Dock",
            iconRes = R.drawable.ic_vc_controls,
            subtitle = "1-tap jump to active Phase 1 command modules"
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VcMiniCard(
                    modifier = Modifier.weight(1f),
                    highlightBorder = true,
                    onClick = { onNavigateTab(BottomNavTab.USERS_KEYS) }
                ) {
                    VcIcon(R.drawable.ic_vc_key, "Generate Keys", tint = c.accent, size = 18.dp)
                    Spacer(Modifier.height(6.dp))
                    Text("Generate Keys", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Single or Bulk 1-50", color = c.textSecondary, fontSize = 11.sp)
                }
                VcMiniCard(
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(BottomNavTab.SYSTEM) }
                ) {
                    VcIcon(R.drawable.ic_vc_shield, "Security", tint = c.accent, size = 18.dp)
                    Spacer(Modifier.height(6.dp))
                    Text("Security Vault", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        if (state.emergencyLockdownEnabled) "LOCKDOWN ACTIVE" else "All Guards Armed",
                        color = if (state.emergencyLockdownEnabled) c.danger else c.success,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Parent Card 3: Device & Security Posture
        VcSectionCard(
            title = "Admin Security Posture",
            iconRes = R.drawable.ic_vc_lock,
            subtitle = "Live hardware & session protection status"
        ) {
            val report = state.integrityReport
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VcMiniCard(modifier = Modifier.weight(1f)) {
                    Text("FLAG_SECURE", color = c.textSecondary, fontSize = 11.sp)
                    Text(
                        if (state.flagSecureEnabled) "ACTIVE" else "OFF",
                        color = if (state.flagSecureEnabled) c.success else c.warning,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                VcMiniCard(modifier = Modifier.weight(1f)) {
                    Text("Device Integrity", color = c.textSecondary, fontSize = 11.sp)
                    Text(
                        if (report?.isClean == true) "CLEAN" else "CHECK DEVICE",
                        color = if (report?.isClean == true) c.success else c.warning,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiMiniCard(
    modifier: Modifier,
    label: String,
    value: String,
    iconRes: Int
) {
    val c = LocalVcColors.current
    VcMiniCard(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, color = c.textSecondary, fontSize = 12.sp)
            VcIcon(iconRes, label, tint = c.accent, size = 16.dp)
        }
        Spacer(Modifier.height(6.dp))
        Text(value, color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
