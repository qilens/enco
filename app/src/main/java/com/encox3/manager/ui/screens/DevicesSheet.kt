package com.encox3.manager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.encox3.manager.data.bluetooth.DeviceSnapshot
import com.encox3.manager.ui.theme.LocalAppPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesSheet(
    snapshot: DeviceSnapshot,
    deviceScopeIndex: Int,
    onSelectDevice: (String) -> Unit,
    onSelectAllScope: () -> Unit,
    onSelectEncoScope: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "DEVICES",
                color = palette.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.4.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Enco X3 card
            DeviceRowItem(
                name = snapshot.deviceName,
                status = snapshot.connectionState.name,
                statusColor = palette.green,
                selected = deviceScopeIndex == 0,
                onClick = {
                    onSelectEncoScope()
                    onDismiss()
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // All Devices scope for Stats
            DeviceRowItem(
                name = "ALL DEVICES",
                status = "STATS",
                statusColor = palette.inkMuted,
                selected = deviceScopeIndex == 1,
                onClick = {
                    onSelectAllScope()
                    onDismiss()
                }
            )

            if (snapshot.pairedDevices.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "PAIRED",
                    color = palette.inkMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                snapshot.pairedDevices.take(5).forEach { dev ->
                    DeviceRowItem(
                        name = dev.name,
                        status = dev.address.takeLast(5),
                        statusColor = palette.inkMuted,
                        selected = dev.address == snapshot.deviceAddress && deviceScopeIndex == 0,
                        onClick = {
                            onSelectDevice(dev.address)
                            onDismiss()
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun DeviceRowItem(
    name: String,
    status: String,
    statusColor: androidx.compose.ui.graphics.Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.ink else palette.border,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            color = palette.ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = status,
            color = statusColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
        )
    }
}
