package com.encox3.manager.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.encox3.manager.ui.ComputedStats
import com.encox3.manager.ui.MergedSession
import com.encox3.manager.ui.StatsRange
import com.encox3.manager.ui.VolumeBucket
import com.encox3.manager.ui.components.MinimalAreaChart
import com.encox3.manager.ui.components.SegmentedPill
import com.encox3.manager.ui.theme.LocalAppPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatsScreen(
    stats: ComputedStats,
    selectedRange: StatsRange,
    onSelectRange: (StatsRange) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val totalH = stats.totalMinutes / 60L
    val totalM = stats.totalMinutes % 60L
    val avgH = stats.avgDailyMinutes / 60L
    val avgM = stats.avgDailyMinutes % 60L
    val peakH = stats.peakDayMinutes / 60L
    val peakM = stats.peakDayMinutes % 60L
    val rangeList = StatsRange.entries
    val dateFmt = remember { SimpleDateFormat("MM.dd", Locale.getDefault()) }
    val hmFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    var showVolumeSheet by remember { mutableStateOf(false) }
    var showPeakSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        SegmentedPill(
            options = rangeList.map { it.label },
            selectedIndex = rangeList.indexOf(selectedRange),
            onSelect = { onSelectRange(rangeList[it]) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stats.rangeStart,
                color = palette.inkMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = stats.rangeEnd,
                color = palette.inkMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "$totalH",
                color = palette.ink,
                fontSize = 52.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = (-2).sp
            )
            Text(
                text = "h",
                color = palette.inkMuted,
                fontSize = 20.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 10.dp, start = 2.dp, end = 12.dp)
            )
            Text(
                text = "%02d".format(totalM),
                color = palette.ink,
                fontSize = 52.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = (-2).sp
            )
            Text(
                text = "m",
                color = palette.inkMuted,
                fontSize = 20.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 10.dp, start = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedRange == StatsRange.TODAY) {
                MetricMiniCard("VS YDAY", stats.vsYesterdayText, Modifier.weight(1f))
                MetricMiniCard(
                    label = "PEAK",
                    value = "${peakH}h ${peakM}m",
                    modifier = Modifier.weight(1f),
                    onClick = { showPeakSheet = true }
                )
            } else {
                MetricMiniCard("AVG/D", "${avgH}h ${avgM}m", Modifier.weight(1f))
                MetricMiniCard("PEAK", "${peakH}h ${peakM}m", Modifier.weight(1f))
            }
            MetricMiniCard(
                label = "VOL",
                value = "${stats.avgVolumePercent}%",
                modifier = Modifier.weight(1f),
                onClick = { showVolumeSheet = true }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CURVE",
                    color = palette.inkMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = ">70%  ${stats.highVolumePercent}%",
                    color = if (stats.highVolumePercent > 40) palette.red else palette.inkMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            MinimalAreaChart(
                values = if (stats.dailySeries.size >= 2) stats.dailySeries else listOf(0f, 0f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SESSIONS",
                color = palette.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.8.sp
            )
            Text(
                text = "${stats.sessionCount}",
                color = palette.inkMuted,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        stats.recentSessions.forEach { session ->
            val dayStr = dateFmt.format(Date(session.startTime))
            val startStr = hmFmt.format(Date(session.startTime))
            val endStr = session.endTime?.let { hmFmt.format(Date(it)) } ?: "NOW"
            val durMin = session.durationMinutes

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "$dayStr  $startStr–$endStr",
                        color = palette.ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = session.deviceName,
                        color = palette.inkMuted,
                        fontSize = 11.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.surfaceSoft)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (durMin >= 60) "${durMin / 60}h ${durMin % 60}m" else "${durMin}m",
                        color = palette.ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(110.dp))
    }

    if (showVolumeSheet) {
        VolumeDistributionSheet(
            avgVolume = stats.avgVolumePercent,
            buckets = stats.volumeBuckets,
            onDismiss = { showVolumeSheet = false }
        )
    }

    if (showPeakSheet) {
        PeakSessionsSheet(
            topSessions = stats.topSessions,
            hmFmt = hmFmt,
            onDismiss = { showPeakSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeakSessionsSheet(
    topSessions: List<MergedSession>,
    hmFmt: SimpleDateFormat,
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
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PEAK",
                    color = palette.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = "TOP 3",
                    color = palette.inkMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (topSessions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                        .padding(vertical = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "--",
                        color = palette.inkSubtle,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    topSessions.forEachIndexed { idx, session ->
                        val startStr = hmFmt.format(Date(session.startTime))
                        val endStr = session.endTime?.let { hmFmt.format(Date(it)) } ?: "NOW"
                        val durMin = session.durationMinutes
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    color = if (idx == 0) palette.amberInk else palette.inkMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Column {
                                    Text(
                                        text = "$startStr–$endStr",
                                        color = palette.ink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = session.deviceName,
                                        color = palette.inkMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.surfaceSoft)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (durMin >= 60) "${durMin / 60}h ${durMin % 60}m" else "${durMin}m",
                                    color = palette.ink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VolumeDistributionSheet(
    avgVolume: Int,
    buckets: List<VolumeBucket>,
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
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "VOLUME",
                    color = palette.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = "AVG $avgVolume%",
                    color = palette.inkMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            val displayBuckets = if (buckets.isNotEmpty()) buckets else listOf(
                VolumeBucket("0–20%", 0, 0),
                VolumeBucket("21–40%", 0, 0),
                VolumeBucket("41–60%", 0, 0),
                VolumeBucket("61–80%", 0, 0),
                VolumeBucket("81–100%", 0, 0, isHigh = true)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                displayBuckets.forEach { bucket ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bucket.label,
                            color = if (bucket.isHigh) palette.red else palette.inkMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(56.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.surfaceSoft)
                        ) {
                            if (bucket.sharePercent > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((bucket.sharePercent / 100f).coerceIn(0.03f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (bucket.isHigh) palette.red else palette.ink)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${bucket.sharePercent}%",
                            color = palette.ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(34.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = palette.inkMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = palette.ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
        )
    }
}
