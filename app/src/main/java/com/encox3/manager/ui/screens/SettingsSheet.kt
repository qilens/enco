package com.encox3.manager.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.encox3.manager.data.bluetooth.ConnectionState
import com.encox3.manager.data.bluetooth.DeviceSnapshot
import com.encox3.manager.ui.theme.AppPalette
import com.encox3.manager.ui.theme.AppThemes
import com.encox3.manager.ui.theme.LocalAppPalette

private data class GestureActionSpec(
    val actionCode: Int,
    val label: String,
    val options: List<Pair<Int, String>>,
    val defaultFn: Int
)

private val GESTURE_SPECS = listOf(
    GestureActionSpec(
        actionCode = 1,
        label = "单击",
        options = listOf(1 to "播放 / 暂停", 0 to "无"),
        defaultFn = 1
    ),
    GestureActionSpec(
        actionCode = 2,
        label = "双击",
        options = listOf(6 to "下一首", 5 to "上一首", 1 to "播放 / 暂停", 17 to "游戏模式", 0 to "无"),
        defaultFn = 5
    ),
    GestureActionSpec(
        actionCode = 3,
        label = "三击",
        options = listOf(5 to "上一首", 6 to "下一首", 17 to "游戏模式", 0 to "无"),
        defaultFn = 5
    ),
    GestureActionSpec(
        actionCode = 5,
        label = "滑动",
        options = listOf(7 to "音量调节", 10 to "切换歌曲", 0 to "无"),
        defaultFn = 7
    ),
    GestureActionSpec(
        actionCode = 4,
        label = "长按",
        options = listOf(8 to "降噪 / 通透", 17 to "游戏模式", 0 to "无"),
        defaultFn = 8
    )
)

@Composable
fun SettingsDrawer(
    visible: Boolean,
    snapshot: DeviceSnapshot,
    currentTheme: AppPalette,
    autoTracking: Boolean,
    trackOnConnect: Boolean,
    onToggleAutoTracking: () -> Unit,
    onSelectTrackOnConnect: (Boolean) -> Unit,
    onSetGestureFunction: (deviceType: Int, buttonAction: Int, function: Int) -> Unit,
    onSelectTheme: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val isConnected = snapshot.connectionState == ConnectionState.CONNECTED
    var selectedEar by remember { mutableIntStateOf(1) } // 1 = L, 2 = R
    var expandedAction by remember { mutableStateOf<Int?>(null) }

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

    BackHandler(enabled = visible) {
        onDismiss()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Scrim overlay
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        // Right-side 80% drawer
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(260, easing = FastOutSlowInEasing)
            ),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = tween(210, easing = FastOutSlowInEasing)
            ),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            val drawerShape = RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp)
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.80f)
                    .shadow(20.dp, drawerShape, clip = false)
                    .clip(drawerShape)
                    .background(palette.canvas)
                    .border(1.dp, palette.border, drawerShape)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SETTINGS",
                        color = palette.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.4.sp
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.surface)
                            .border(1.dp, palette.border, CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = palette.ink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Tracking section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AUTO TRACK",
                            color = palette.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.Monospace
                        )
                        Switch(
                            checked = autoTracking,
                            onCheckedChange = { onToggleAutoTracking() },
                            colors = switchColors
                        )
                    }

                    AnimatedVisibility(visible = autoTracking) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceSoft)
                                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(false to "播放计时", true to "连接计时").forEach { (isConnectMode, label) ->
                                val active = trackOnConnect == isConnectMode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (active) palette.surface else Color.Transparent)
                                        .border(
                                            width = if (active) 1.dp else 0.dp,
                                            color = if (active) palette.border else Color.Transparent,
                                            shape = RoundedCornerShape(9.dp)
                                        )
                                        .clickable { onSelectTrackOnConnect(isConnectMode) }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (active) palette.ink else palette.inkMuted,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Gesture Controls section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GESTURES",
                        color = palette.inkMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.2.sp
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surfaceSoft)
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf(1 to "左耳", 2 to "右耳").forEach { (earCode, earLabel) ->
                            val active = selectedEar == earCode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) palette.surface else Color.Transparent)
                                    .clickable {
                                        selectedEar = earCode
                                        expandedAction = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = earLabel,
                                    color = if (active) palette.ink else palette.inkMuted,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isConnected) 1f else 0.45f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    GESTURE_SPECS.forEachIndexed { idx, spec ->
                        val rawFn = snapshot.keyFunctions.firstOrNull {
                            it.deviceType == selectedEar && it.buttonAction == spec.actionCode
                        }?.function
                        val normalizedFn = when (rawFn) {
                            4 -> 5 // Legacy last-song code -> 5
                            null -> spec.defaultFn
                            else -> rawFn
                        }
                        val currentLabel = spec.options.firstOrNull { it.first == normalizedFn }?.second ?: "无"
                        val isExpanded = expandedAction == spec.actionCode

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        enabled = isConnected,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        expandedAction = if (isExpanded) null else spec.actionCode
                                    }
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = spec.label,
                                    color = palette.ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = currentLabel,
                                        color = if (isExpanded) palette.ink else palette.inkMuted,
                                        fontSize = 11.sp,
                                        fontWeight = if (isExpanded) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = if (isExpanded) palette.ink else palette.inkSubtle,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = isExpanded && isConnected,
                                enter = expandVertically(
                                    animationSpec = tween(360, easing = FastOutSlowInEasing)
                                ) + fadeIn(tween(300)),
                                exit = shrinkVertically(
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                ) + fadeOut(tween(220))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.surfaceSoft)
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    spec.options.chunked(2).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowItems.forEach { (fnCode, fnLabel) ->
                                                val selected = normalizedFn == fnCode
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(CircleShape)
                                                        .background(if (selected) palette.ink else palette.surface)
                                                        .border(
                                                            width = if (selected) 0.dp else 1.dp,
                                                            color = if (selected) Color.Transparent else palette.border,
                                                            shape = CircleShape
                                                        )
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null
                                                        ) {
                                                            onSetGestureFunction(selectedEar, spec.actionCode, fnCode)
                                                            expandedAction = null
                                                        }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = fnLabel,
                                                        color = if (selected) palette.onInk else palette.inkMuted,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                            if (rowItems.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (idx < GESTURE_SPECS.lastIndex) {
                            HorizontalDivider(color = palette.border)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Theme section
                Text(
                    text = "THEME",
                    color = palette.inkMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.2.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                AppThemes.All.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { themeOption ->
                            val active = themeOption.key == currentTheme.key
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.surface)
                                    .border(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) palette.ink else palette.border,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectTheme(themeOption.key) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = themeOption.label,
                                    color = palette.ink,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(themeOption.canvas)
                                            .border(1.dp, palette.border, CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .offset(x = (-3).dp)
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(themeOption.ink)
                                            .border(1.dp, palette.surface, CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .offset(x = (-6).dp)
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(themeOption.amberInk)
                                            .border(1.dp, palette.surface, CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
