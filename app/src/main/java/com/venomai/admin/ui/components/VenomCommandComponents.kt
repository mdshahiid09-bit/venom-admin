package com.venomai.admin.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venomai.admin.R
import com.venomai.admin.data.RtdbConnectionState
import com.venomai.admin.ui.theme.LocalVcColors
import com.venomai.admin.viewmodel.ConfirmGuardRequest

@Composable
fun VcIcon(
    @DrawableRes resId: Int,
    contentDescription: String?,
    tint: Color = LocalVcColors.current.accent,
    size: Dp = 20.dp
) {
    Icon(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(size)
    )
}

@Composable
fun VcSectionCard(
    title: String,
    @DrawableRes iconRes: Int,
    subtitle: String = "",
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalVcColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = c.cardSurface,
        border = BorderStroke(1.dp, c.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    VcIcon(iconRes, title, tint = c.accent, size = 18.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = c.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            color = c.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun VcMiniCard(
    modifier: Modifier = Modifier,
    highlightBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalVcColors.current
    val baseMod = if (onClick != null) modifier.clickable { onClick() } else modifier
    Surface(
        modifier = baseMod,
        shape = RoundedCornerShape(14.dp),
        color = c.miniCardSurface,
        border = BorderStroke(1.dp, if (highlightBorder) c.accent else c.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(12.dp), content = content)
    }
}

@Composable
fun VcStatusPill(
    connectionState: RtdbConnectionState,
    latencyMs: Long
) {
    val c = LocalVcColors.current
    val (label, dotColor) = when (connectionState) {
        RtdbConnectionState.LIVE -> "RTDB LIVE (${latencyMs}ms)" to c.success
        RtdbConnectionState.CONNECTING -> "SYNCING" to c.warning
        RtdbConnectionState.NOT_CONFIGURED -> "FIREBASE PENDING" to c.warning
        RtdbConnectionState.ACCESS_DENIED -> "ACCESS DENIED" to c.danger
        RtdbConnectionState.OFFLINE -> "OFFLINE" to c.danger
        RtdbConnectionState.ERROR -> "RTDB ERROR" to c.danger
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = c.miniCardSurface,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = c.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun VcMaskedRow(
    label: String,
    rawValue: String,
    maskedValue: String,
    isMasked: Boolean,
    onRevealClick: () -> Unit
) {
    val c = LocalVcColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, color = c.textSecondary, fontSize = 11.sp)
            Text(
                text = if (isMasked) maskedValue else rawValue.ifBlank { "N/A" },
                color = c.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
        if (isMasked && rawValue.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = c.accentSoft,
                modifier = Modifier.clickable { onRevealClick() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VcIcon(R.drawable.ic_vc_eye, "Reveal", tint = c.accent, size = 14.dp)
                    Spacer(Modifier.width(4.dp))
                    Text("10s", color = c.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun VcConfirmGuardDialog(
    request: ConfirmGuardRequest,
    onDismiss: () -> Unit
) {
    val c = LocalVcColors.current
    var typed by remember(request) { mutableStateOf("") }
    val canConfirm = !request.requireTypedDelete || typed.trim() == "DELETE"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.cardSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VcIcon(R.drawable.ic_vc_warning, "Confirm", tint = c.warning, size = 20.dp)
                Spacer(Modifier.width(8.dp))
                Text(request.title, color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column {
                Text(request.message, color = c.textSecondary, fontSize = 13.sp)
                if (request.requireTypedDelete) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        label = { Text("Type DELETE to confirm") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    request.onConfirm()
                    onDismiss()
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = c.danger)
            ) {
                Text(request.confirmLabel, color = Color.White)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel", color = c.textPrimary)
            }
        }
    )
}
