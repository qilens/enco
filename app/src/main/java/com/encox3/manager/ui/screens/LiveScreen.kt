package com.encox3.manager.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.SpatialAudioOff
import androidx.compose.material.icons.rounded.SpatialTracking
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.encox3.manager.R
import com.encox3.manager.data.bluetooth.ConnectionState
import com.encox3.manager.data.bluetooth.DeviceSnapshot
import com.encox3.manager.data.protocol.AncLevel
import com.encox3.manager.data.protocol.AncMode
import com.encox3.manager.data.protocol.EarbudColor
import com.encox3.manager.data.protocol.SpatialMode
import com.encox3.manager.ui.components.SegmentedPill
import com.encox3.manager.ui.theme.LocalAppPalette

@Composable
fun LiveScreen(
    snapshot: DeviceSnapshot,
    dualConnect: Boolean,
    gameMode: Boolean,
    lowLatency: Boolean,
    gameShooterSound: Boolean,
    onSelectAnc: (AncMode) -> Unit,
    onSelectAncLevel: (AncLevel) -> Unit,
    onToggleVocalEnhance: () -> Unit,
    onSelectSpatialMode: (SpatialMode) -> Unit,
    onToggleDualConnect: () -> Unit,
    onSetFindEarbuds: (Boolean) -> Unit,
    onToggleGameMode: () -> Unit,
    onToggleLowLatency: () -> Unit,
    onSelectGameShooterSound: (Boolean) -> Unit,
    onTapHero: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = palette.onInk,
        checkedTrackColor = palette.ink,
        checkedBorderColor = palette.ink,
        uncheckedThumbColor = palette.inkMuted,
        uncheckedTrackColor = palette.surfaceSoft,
        uncheckedBorderColor = palette.border,
        disabledCheckedThumbColor = palette.onInk,
        disabledCheckedTrackColor = palette.ink,
        disabledCheckedBorderColor = palette.ink,
        disabledUncheckedThumbColor = palette.inkSubtle,
        disabledUncheckedTrackColor = palette.surfaceSoft,
        disabledUncheckedBorderColor = palette.border
    )
    val isConnected = snapshot.connectionState == ConnectionState.CONNECTED
    var showSpatialPopover by remember { mutableStateOf(false) }
    var showDualPopover by remember { mutableStateOf(false) }
    var showFindPopover by remember { mutableStateOf(false) }
    var showGamePopover by remember { mutableStateOf(false) }
    val dotColor = when (snapshot.connectionState) {
        ConnectionState.CONNECTED -> palette.green
        ConnectionState.CONNECTING -> palette.starGold
        ConnectionState.DEMO -> palette.ink
        ConnectionState.DISCONNECTED -> palette.inkSubtle
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        // Seamless transparent PNG Enco X3 render with preserved original alpha contact shadow
        Box(
            modifier = Modifier
                .size(236.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTapHero
                ),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(
                targetState = snapshot.earbudColor,
                animationSpec = tween(260),
                label = "heroColor"
            ) { color ->
                val resId = if (color == EarbudColor.WHITE) {
                    R.drawable.oppo_enco_x3_white
                } else {
                    R.drawable.oppo_enco_x3
                }
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = "OPPO Enco X3",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "ENCO X3",
                color = palette.ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.6.sp
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "${snapshot.codecLabel} · BT 5.4 · ${snapshot.firmware}",
            color = palette.inkMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.4.sp
        )

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BatteryChip("L", if (isConnected) snapshot.battery.left else null, isConnected && snapshot.battery.leftCharging, Modifier.weight(1f))
            BatteryChip("R", if (isConnected) snapshot.battery.right else null, isConnected && snapshot.battery.rightCharging, Modifier.weight(1f))
            BatteryChip("C", if (isConnected) snapshot.battery.caseLevel else null, isConnected && snapshot.battery.caseCharging, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isConnected) 1f else 0.45f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ANC",
                color = palette.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.8.sp
            )
            val ancHeaderBadge = when {
                !isConnected -> "--"
                snapshot.ancMode == AncMode.ANC && snapshot.ancLevel == AncLevel.SMART ->
                    snapshot.smartSubLevel?.let { "智能 · ${it.label}" } ?: "智能"
                snapshot.ancMode == AncMode.ANC -> snapshot.ancLevel.label
                snapshot.ancMode == AncMode.PASS && snapshot.vocalEnhance -> "通透 · 人声"
                else -> snapshot.ancMode.label
            }
            AnimatedContent(
                targetState = ancHeaderBadge,
                contentAlignment = Alignment.CenterEnd,
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 3 }) togetherWith
                        (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 3 }) using
                        SizeTransform(clip = false)
                },
                label = "ancBadgeSmooth"
            ) { badgeText ->
                Text(
                    text = badgeText,
                    color = palette.inkMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AncModeTile(Icons.AutoMirrored.Rounded.VolumeOff, "降噪", isConnected && snapshot.ancMode == AncMode.ANC, isConnected, { onSelectAnc(AncMode.ANC) }, Modifier.weight(1f))
            AncModeTile(Icons.Rounded.NoiseControlOff, "关闭", isConnected && snapshot.ancMode == AncMode.OFF, isConnected, { onSelectAnc(AncMode.OFF) }, Modifier.weight(1f))
            AncModeTile(Icons.Rounded.Hearing, "通透", isConnected && snapshot.ancMode == AncMode.PASS, isConnected, { onSelectAnc(AncMode.PASS) }, Modifier.weight(1f))
        }

        // Contextual sub-bar: ANC depth levels when ANC is active
        AnimatedVisibility(
            visible = isConnected && snapshot.ancMode == AncMode.ANC,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val levels = AncLevel.entries
            val optionLabels = levels.map { lvl ->
                if (lvl == AncLevel.SMART && snapshot.ancLevel == AncLevel.SMART && snapshot.smartSubLevel != null) {
                    "智能:${snapshot.smartSubLevel.label.take(1)}"
                } else {
                    lvl.label
                }
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(10.dp))
                SegmentedPill(
                    options = optionLabels,
                    selectedIndex = levels.indexOf(snapshot.ancLevel).coerceAtLeast(0),
                    onSelect = { onSelectAncLevel(levels[it]) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Contextual sub-bar: Vocal enhancement toggle when PASS is active
        AnimatedVisibility(
            visible = isConnected && snapshot.ancMode == AncMode.PASS,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = if (snapshot.vocalEnhance) palette.amberInk else palette.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "强化人声",
                            color = palette.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Switch(
                        checked = snapshot.vocalEnhance,
                        onCheckedChange = { onToggleVocalEnhance() },
                        colors = switchColors
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 360° Spatial Audio with smooth spring Popover bubble card
            Box(modifier = Modifier.weight(1f)) {
                ToggleTile(
                    icon = Icons.Rounded.SpatialAudio,
                    label = if (snapshot.spatialMode == SpatialMode.OFF) "360°" else snapshot.spatialMode.label,
                    active = isConnected && snapshot.spatialMode != SpatialMode.OFF,
                    enabled = isConnected,
                    onClick = { showSpatialPopover = !showSpatialPopover },
                    modifier = Modifier.fillMaxWidth()
                )
                SmoothPopover(
                    expanded = showSpatialPopover,
                    onDismissRequest = { showSpatialPopover = false },
                    alignment = Alignment.BottomStart
                ) {
                    Row(
                        modifier = Modifier.width(232.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PopoverChip(
                            icon = Icons.Rounded.SpatialAudioOff,
                            label = SpatialMode.OFF.label,
                            selected = snapshot.spatialMode == SpatialMode.OFF,
                            onClick = {
                                onSelectSpatialMode(SpatialMode.OFF)
                                showSpatialPopover = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PopoverChip(
                            icon = Icons.Rounded.SpatialAudio,
                            label = SpatialMode.FIXED.label,
                            selected = snapshot.spatialMode == SpatialMode.FIXED,
                            onClick = {
                                onSelectSpatialMode(SpatialMode.FIXED)
                                showSpatialPopover = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PopoverChip(
                            icon = Icons.Rounded.SpatialTracking,
                            label = SpatialMode.HEAD_TRACKING.label,
                            selected = snapshot.spatialMode == SpatialMode.HEAD_TRACKING,
                            onClick = {
                                onSelectSpatialMode(SpatialMode.HEAD_TRACKING)
                                showSpatialPopover = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // DUAL Multi-Connect with smooth spring Popover bubble card showing connected devices
            Box(modifier = Modifier.weight(1f)) {
                val activeCount = snapshot.multiConnectDevices.count { it.connected }
                ToggleTile(
                    icon = Icons.Rounded.Devices,
                    label = if (isConnected && activeCount > 0) "双连 · $activeCount" else "双连",
                    active = isConnected && dualConnect,
                    enabled = isConnected,
                    onClick = { showDualPopover = !showDualPopover },
                    modifier = Modifier.fillMaxWidth()
                )
                SmoothPopover(
                    expanded = showDualPopover,
                    onDismissRequest = { showDualPopover = false },
                    alignment = Alignment.BottomEnd
                ) {
                    Column(
                        modifier = Modifier.width(220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "设备双连",
                                color = palette.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = dualConnect,
                                onCheckedChange = { onToggleDualConnect() },
                                colors = switchColors
                            )
                        }
                        snapshot.multiConnectDevices.forEach { host ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceSoft)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = host.name,
                                    color = palette.ink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (host.connected) palette.green else palette.inkSubtle)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                ToggleTile(
                    icon = Icons.Rounded.NotificationsActive,
                    label = if (isConnected && snapshot.findRinging) "响铃中" else "查找耳机",
                    active = isConnected && snapshot.findRinging,
                    enabled = isConnected,
                    onClick = { showFindPopover = !showFindPopover },
                    modifier = Modifier.fillMaxWidth()
                )
                SmoothPopover(
                    expanded = showFindPopover,
                    onDismissRequest = { showFindPopover = false },
                    alignment = Alignment.BottomStart
                ) {
                    Row(
                        modifier = Modifier.width(204.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "播放提示音",
                            color = palette.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = snapshot.findRinging,
                            onCheckedChange = { onSetFindEarbuds(it) },
                            colors = switchColors
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                ToggleTile(
                    icon = Icons.Rounded.Speed,
                    label = "游戏模式",
                    active = isConnected && gameMode,
                    enabled = isConnected,
                    onClick = { showGamePopover = !showGamePopover },
                    modifier = Modifier.fillMaxWidth()
                )
                SmoothPopover(
                    expanded = showGamePopover,
                    onDismissRequest = { showGamePopover = false },
                    alignment = Alignment.BottomEnd
                ) {
                    Column(
                        modifier = Modifier.width(228.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "游戏模式",
                                color = palette.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = gameMode,
                                onCheckedChange = { onToggleGameMode() },
                                colors = switchColors
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (gameMode) 1f else 0.42f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "游戏低延迟",
                                color = palette.ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = lowLatency,
                                enabled = gameMode,
                                onCheckedChange = { onToggleLowLatency() },
                                colors = switchColors
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (gameMode) 1f else 0.42f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "射击音效",
                                color = palette.ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = gameShooterSound,
                                enabled = gameMode,
                                onCheckedChange = { onSelectGameShooterSound(it) },
                                colors = switchColors
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(110.dp))
    }
}

@Composable
private fun BatteryChip(
    label: String,
    percent: Int?,
    charging: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = palette.onInk,
        checkedTrackColor = palette.ink,
        checkedBorderColor = palette.ink,
        uncheckedThumbColor = palette.inkMuted,
        uncheckedTrackColor = palette.surfaceSoft,
        uncheckedBorderColor = palette.border,
        disabledCheckedThumbColor = palette.onInk,
        disabledCheckedTrackColor = palette.ink,
        disabledCheckedBorderColor = palette.ink,
        disabledUncheckedThumbColor = palette.inkSubtle,
        disabledUncheckedTrackColor = palette.surfaceSoft,
        disabledUncheckedBorderColor = palette.border
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = palette.inkMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace
            )
            if (charging && percent != null) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = palette.green,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (percent != null) "$percent%" else "--",
            color = when {
                percent == null -> palette.inkSubtle
                percent <= 20 -> palette.red
                else -> palette.ink
            },
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.surfaceSoft)
        ) {
            if (percent != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((percent / 100f).coerceIn(0f, 1f))
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                charging -> palette.green
                                percent <= 20 -> palette.red
                                else -> palette.ink
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun AncModeTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = palette.onInk,
        checkedTrackColor = palette.ink,
        checkedBorderColor = palette.ink,
        uncheckedThumbColor = palette.inkMuted,
        uncheckedTrackColor = palette.surfaceSoft,
        uncheckedBorderColor = palette.border,
        disabledCheckedThumbColor = palette.onInk,
        disabledCheckedTrackColor = palette.ink,
        disabledCheckedBorderColor = palette.ink,
        disabledUncheckedThumbColor = palette.inkSubtle,
        disabledUncheckedTrackColor = palette.surfaceSoft,
        disabledUncheckedBorderColor = palette.border
    )
    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.42f)
            .clip(RoundedCornerShape(18.dp))
            .background(if (enabled && selected) palette.ink else palette.surfaceSoft)
            .border(
                width = 1.dp,
                color = if (enabled && selected) palette.ink else palette.border,
                shape = RoundedCornerShape(18.dp)
            )
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled && selected) palette.onInk else palette.inkMuted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = if (enabled && selected) palette.onInk else palette.inkMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
private fun SmoothPopover(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    alignment: Alignment = Alignment.BottomStart,
    content: @Composable () -> Unit
) {
    val palette = LocalAppPalette.current
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = palette.onInk,
        checkedTrackColor = palette.ink,
        checkedBorderColor = palette.ink,
        uncheckedThumbColor = palette.inkMuted,
        uncheckedTrackColor = palette.surfaceSoft,
        uncheckedBorderColor = palette.border,
        disabledCheckedThumbColor = palette.onInk,
        disabledCheckedTrackColor = palette.ink,
        disabledCheckedBorderColor = palette.ink,
        disabledUncheckedThumbColor = palette.inkSubtle,
        disabledUncheckedTrackColor = palette.surfaceSoft,
        disabledUncheckedBorderColor = palette.border
    )
    val visibleState = remember { MutableTransitionState(false) }
    LaunchedEffect(expanded) {
        visibleState.targetState = expanded
    }

    if (visibleState.currentState || visibleState.targetState) {
        val density = LocalDensity.current
        val yOffsetPx = with(density) { (-54).dp.roundToPx() }
        val pivotX = if (alignment == Alignment.BottomEnd) 0.85f else 0.15f

        Popup(
            alignment = alignment,
            offset = IntOffset(0, yOffsetPx),
            onDismissRequest = onDismissRequest,
            properties = PopupProperties(focusable = true)
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(160)) + scaleIn(
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(pivotX, 1f),
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 500f)
                ),
                exit = fadeOut(tween(150)) + scaleOut(
                    targetScale = 0.88f,
                    transformOrigin = TransformOrigin(pivotX, 1f),
                    animationSpec = tween(150)
                )
            ) {
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(18.dp),
                            ambientColor = Color.Black.copy(alpha = 0.14f),
                            spotColor = Color.Black.copy(alpha = 0.14f)
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                        .padding(10.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun PopoverChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = palette.onInk,
        checkedTrackColor = palette.ink,
        checkedBorderColor = palette.ink,
        uncheckedThumbColor = palette.inkMuted,
        uncheckedTrackColor = palette.surfaceSoft,
        uncheckedBorderColor = palette.border,
        disabledCheckedThumbColor = palette.onInk,
        disabledCheckedTrackColor = palette.ink,
        disabledCheckedBorderColor = palette.ink,
        disabledUncheckedThumbColor = palette.inkSubtle,
        disabledUncheckedTrackColor = palette.surfaceSoft,
        disabledUncheckedBorderColor = palette.border
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.ink else palette.surfaceSoft)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.onInk else palette.ink,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = if (selected) palette.onInk else palette.inkMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun ToggleTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = palette.onInk,
        checkedTrackColor = palette.ink,
        checkedBorderColor = palette.ink,
        uncheckedThumbColor = palette.inkMuted,
        uncheckedTrackColor = palette.surfaceSoft,
        uncheckedBorderColor = palette.border,
        disabledCheckedThumbColor = palette.onInk,
        disabledCheckedTrackColor = palette.ink,
        disabledCheckedBorderColor = palette.ink,
        disabledUncheckedThumbColor = palette.inkSubtle,
        disabledUncheckedTrackColor = palette.surfaceSoft,
        disabledUncheckedBorderColor = palette.border
    )
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.42f)
            .clip(RoundedCornerShape(18.dp))
            .background(
                when {
                    !enabled -> palette.surfaceSoft
                    active -> palette.amberTint
                    else -> palette.surface
                }
            )
            .border(
                width = 1.dp,
                color = if (enabled && active) palette.amberInk.copy(alpha = 0.35f) else palette.border,
                shape = RoundedCornerShape(18.dp)
            )
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled && active) palette.amberInk else palette.inkMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = if (enabled && active) palette.ink else palette.inkMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.8.sp
            )
        }
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (enabled && active) palette.amberInk else palette.border)
        )
    }
}
