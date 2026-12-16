package com.venomai.admin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venomai.admin.R
import com.venomai.admin.data.BlueprintCatalog
import com.venomai.admin.data.BottomNavTab
import com.venomai.admin.ui.components.VcConfirmGuardDialog
import com.venomai.admin.ui.components.VcIcon
import com.venomai.admin.ui.components.VcMiniCard
import com.venomai.admin.ui.components.VcStatusPill
import com.venomai.admin.ui.screens.AdminGoogleSignInScreen
import com.venomai.admin.ui.screens.AdminPinLockScreen
import com.venomai.admin.ui.screens.DashboardScreen
import com.venomai.admin.ui.screens.ScheduledPhaseModulesScreen
import com.venomai.admin.ui.screens.SystemSecurityScreen
import com.venomai.admin.ui.screens.UsersAndKeysHubScreen
import com.venomai.admin.ui.theme.LocalVcColors
import com.venomai.admin.ui.theme.VenomCommandTheme
import com.venomai.admin.viewmodel.AdminViewModel
import kotlinx.coroutines.launch

@Composable
fun VenomCommandRoot(
    vm: AdminViewModel,
    onGoogleSignIn: () -> Unit,
    onBiometricPrompt: () -> Unit
) {
    val state by vm.state.collectAsState()
    var allowOfflineShellPreview by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage.isNotBlank()) {
            snackbarHostState.showSnackbar(state.toastMessage)
            vm.clearToast()
        }
    }

    VenomCommandTheme(accentTheme = state.accentTheme) {
        val c = LocalVcColors.current

        state.confirmDialog?.let { req ->
            VcConfirmGuardDialog(request = req, onDismiss = { vm.dismissConfirm() })
        }

        val signedInAndAllowed = state.isAllowlistVerified || (!state.firebaseConfigured && allowOfflineShellPreview)
        if (!signedInAndAllowed) {
            AdminGoogleSignInScreen(
                state = state,
                onGoogleSignIn = onGoogleSignIn,
                onContinueOfflinePreview = { allowOfflineShellPreview = true }
            )
            return@VenomCommandTheme
        }

        if (state.isAppLocked) {
            AdminPinLockScreen(
                state = state,
                onSetupPin = { vm.setupPin(it) },
                onSubmitPin = { vm.submitPin(it) },
                onBiometricClick = onBiometricPrompt,
                onForgotPinClick = {
                    vm.resetPinAfterGoogleReauth()
                }
            )
            return@VenomCommandTheme
        }

        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = c.bgObsidian,
                    modifier = Modifier.width(310.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VcMiniCard(modifier = Modifier.fillMaxWidth(), highlightBorder = true) {
                            Text("Venom Command", color = c.accent, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(
                                state.authUser?.email?.ifBlank { "Firebase Pending Mode" } ?: "Firebase Pending Mode",
                                color = c.textSecondary,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            VcStatusPill(state.connectionState, state.latencyMs)
                        }

                        Text("All 20 Command Modules", color = c.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                        BlueprintCatalog.all20Screens.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (item.liveInCurrentPhase) c.miniCardSurface else c.cardSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        vm.selectTab(item.tab)
                                        scope.launch { drawerState.close() }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${item.number}. ${item.title}",
                                        color = if (item.liveInCurrentPhase) c.textPrimary else c.textSecondary,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        if (item.liveInCurrentPhase) "LIVE" else "P${item.phase}",
                                        color = if (item.liveInCurrentPhase) c.success else c.textSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.danger.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { drawerState.close() }
                                    allowOfflineShellPreview = false
                                    vm.signOut()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VcIcon(R.drawable.ic_vc_logout, "Sign Out", tint = c.danger, size = 18.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Sign Out", color = c.danger, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        ) {
            Scaffold(
                containerColor = c.bgObsidian,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.cardSurface)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    VcIcon(R.drawable.ic_vc_menu, "Menu", tint = c.accent, size = 22.dp)
                                }
                                Text("Venom Command", color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            VcStatusPill(state.connectionState, state.latencyMs)
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = state.omniSearchQuery,
                            onValueChange = { vm.updateOmniSearch(it) },
                            placeholder = { Text("Omni-Search users, UID, device, license key...", fontSize = 12.sp) },
                            leadingIcon = { VcIcon(R.drawable.ic_vc_search, "Search", tint = c.accent, size = 18.dp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                bottomBar = {
                    NavigationBar(containerColor = c.cardSurface) {
                        val tabs = listOf(
                            BottomNavTab.DASHBOARD to R.drawable.ic_vc_dashboard,
                            BottomNavTab.USERS_KEYS to R.drawable.ic_vc_users,
                            BottomNavTab.CONTROLS to R.drawable.ic_vc_controls,
                            BottomNavTab.SALES_BOT to R.drawable.ic_vc_sales,
                            BottomNavTab.SYSTEM to R.drawable.ic_vc_system
                        )
                        tabs.forEach { (tab, iconRes) ->
                            val selected = state.selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    VcIcon(
                                        resId = iconRes,
                                        contentDescription = tab.label,
                                        tint = if (selected) c.accent else c.textSecondary,
                                        size = 20.dp
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontSize = 10.sp,
                                        color = if (selected) c.accent else c.textSecondary
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = c.accentSoft,
                                    selectedIconColor = c.accent,
                                    unselectedIconColor = c.textSecondary
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().background(c.bgGradient).padding(innerPadding)) {
                    when (state.selectedTab) {
                        BottomNavTab.DASHBOARD -> DashboardScreen(state = state, onNavigateTab = { vm.selectTab(it) })
                        BottomNavTab.USERS_KEYS -> UsersAndKeysHubScreen(state = state, vm = vm)
                        BottomNavTab.CONTROLS -> ScheduledPhaseModulesScreen(tab = BottomNavTab.CONTROLS)
                        BottomNavTab.SALES_BOT -> ScheduledPhaseModulesScreen(tab = BottomNavTab.SALES_BOT)
                        BottomNavTab.SYSTEM -> SystemSecurityScreen(state = state, vm = vm)
                    }
                }
            }
        }
    }
}
