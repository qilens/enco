package com.encox3.manager.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.encox3.manager.ui.model.SoundPreset
import com.encox3.manager.ui.theme.LocalAppPalette

enum class AppTab(val label: String, val icon: ImageVector) {
    LIVE("LIVE", Icons.Outlined.Headphones),
    STATS("STATS", Icons.AutoMirrored.Outlined.ShowChart),
    SOUND("STYLE", Icons.Outlined.Equalizer)
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalAppPalette.current.ink
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .size(40.dp)
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f)
            )
            .clip(CircleShape)
            .background(palette.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * Custom "My Devices" circular button matching the exact 3-line + earbud silhouette icon.
 */
@Composable
fun MyDevicesCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .size(40.dp)
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f)
            )
            .clip(CircleShape)
            .background(palette.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(19.dp)
                .drawWithCache {
                    val sx = size.width / 24f
                    val sy = size.height / 24f
                    val stroke = Stroke(width = 2f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val color = palette.ink
                    val bud = Path().apply {
                        moveTo(19.8f * sx, 20.5f * sy)
                        lineTo(17.4f * sx, 20.5f * sy)
                        quadraticTo(16f * sx, 20.5f * sy, 16f * sx, 19.1f * sy)
                        lineTo(16f * sx, 14.1f * sy)
                        cubicTo(12.7f * sx, 13.9f * sy, 10.3f * sx, 11.9f * sy, 10.3f * sx, 9.1f * sy)
                        cubicTo(10.3f * sx, 5.9f * sy, 13.0f * sx, 3.5f * sy, 16.4f * sx, 3.5f * sy)
                        cubicTo(19.5f * sx, 3.5f * sy, 21.2f * sx, 5.7f * sy, 21.2f * sx, 8.9f * sy)
                        lineTo(21.2f * sx, 19.1f * sy)
                        quadraticTo(21.2f * sx, 20.5f * sy, 19.8f * sx, 20.5f * sy)
                        close()
                    }
                    onDrawBehind {
                        drawLine(color, Offset(2.8f * sx, 5.5f * sy), Offset(8.2f * sx, 5.5f * sy), strokeWidth = 2f * sx, cap = StrokeCap.Round)
                        drawLine(color, Offset(2.8f * sx, 12f * sy), Offset(6.8f * sx, 12f * sy), strokeWidth = 2f * sx, cap = StrokeCap.Round)
                        drawLine(color, Offset(2.8f * sx, 18.5f * sy), Offset(11.2f * sx, 18.5f * sy), strokeWidth = 2f * sx, cap = StrokeCap.Round)
                        drawPath(bud, color = color, style = stroke)
                        drawCircle(color = color, radius = 1.2f * sx, center = Offset(14.4f * sx, 9.1f * sy))
                    }
                }
        )
    }
}

@Composable
fun SegmentedPill(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    if (options.isEmpty()) return
    val clampedIdx = selectedIndex.coerceIn(0, options.lastIndex)

    BoxWithConstraints(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(palette.surfaceSoft)
            .border(1.dp, palette.border, RoundedCornerShape(50))
            .padding(3.dp)
    ) {
        val segWidth = maxWidth / options.size
        val indicatorIndex = animateFloatAsState(
            targetValue = clampedIdx.toFloat(),
            animationSpec = spring(
                dampingRatio = 0.84f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "segIndicator"
        )

        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = size.width * indicatorIndex.value
                }
                .width(segWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = 2.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = Color.Black.copy(alpha = 0.08f)
                )
                .clip(RoundedCornerShape(50))
                .background(palette.surface)
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, label ->
                val active = idx == clampedIdx
                val ink by animateColorAsState(
                    targetValue = if (active) palette.ink else palette.inkMuted,
                    label = "segInk"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = ink,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        letterSpacing = 0.4.sp
                    )
                }
            }
        }
    }
}

@Composable
fun FilterChipRow(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    showStarChip: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, item ->
            if (showStarChip && idx == 1) {
                val starSelected = selected == "★"
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (starSelected) palette.ink else palette.surface)
                        .border(
                            width = 1.dp,
                            color = if (starSelected) palette.ink else palette.border,
                            shape = CircleShape
                        )
                        .clickable { onSelect("★") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (starSelected) palette.onInk else palette.inkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            val active = selected == item
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (active) palette.ink else palette.surface)
                    .border(
                        width = 1.dp,
                        color = if (active) palette.ink else palette.border,
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onSelect(item) }
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item,
                    color = if (active) palette.onInk else palette.inkMuted,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun FloatingBottomBar(
    currentPageProvider: () -> Int,
    pagePositionProvider: () -> Float,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val tabs = AppTab.entries
    val currentTab by remember(currentPageProvider) {
        derivedStateOf { tabs[currentPageProvider().coerceIn(0, tabs.lastIndex)] }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.12f)
                )
                .clip(RoundedCornerShape(50))
                .background(palette.surface.copy(alpha = 0.96f))
                .border(0.75.dp, palette.border, RoundedCornerShape(50))
                .padding(5.dp)
        ) {
            val tabWidth = maxWidth / tabs.size

            // GPU-only graphicsLayer translation: ZERO recompositions & ZERO re-layouts during 120Hz pager swipe
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val pos = pagePositionProvider().coerceIn(0f, (tabs.size - 1).toFloat())
                        translationX = size.width * pos
                    }
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(palette.amberTint)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val active = tab == currentTab
                    val tint by animateColorAsState(
                        targetValue = if (active) palette.amberInk else palette.inkMuted,
                        label = "tabTint"
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(tab) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            color = tint,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Acoustic frequency-response plate card for Dynaudio & Custom EQ presets.
 */
@Composable
fun AcousticCurveTile(
    preset: SoundPreset,
    selected: Boolean,
    favorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val curveColor = if (selected) preset.accentColor else palette.ink

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.94f)
                .shadow(
                    elevation = if (selected) 8.dp else 0.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = Color.Black.copy(alpha = 0.10f)
                )
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surface)
                .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) palette.ink else palette.border,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 9.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: anodized color bar + code + star
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(preset.accentColor)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = preset.code,
                        color = palette.inkMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Icon(
                    imageVector = if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = null,
                    tint = if (favorite) palette.starGold else palette.inkSubtle,
                    modifier = Modifier
                        .size(14.dp)
                        .clickable(onClick = onToggleFavorite)
                )
            }

            // Centerpiece: 60Hz-16kHz smooth frequency response curve
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                val values = preset.curve
                if (values.size < 2) return@Canvas
                val padY = 4.dp.toPx()
                val usableH = (size.height - padY * 2).coerceAtLeast(1f)
                val stepX = size.width / (values.size - 1)
                val midY = size.height / 2f

                // Dashed 0dB reference hairline
                drawLine(
                    color = palette.border,
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )

                val coords = values.mapIndexed { idx, v ->
                    Offset(
                        x = idx * stepX,
                        y = padY + usableH * (1f - v.coerceIn(0.05f, 0.95f))
                    )
                }

                val strokePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.size - 1) {
                        val p1 = coords[i]
                        val p2 = coords[i + 1]
                        val cx = (p1.x + p2.x) / 2f
                        cubicTo(cx, p1.y, cx, p2.y, p2.x, p2.y)
                    }
                }
                val fillPath = Path().apply {
                    moveTo(coords.first().x, size.height)
                    lineTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.size - 1) {
                        val p1 = coords[i]
                        val p2 = coords[i + 1]
                        val cx = (p1.x + p2.x) / 2f
                        cubicTo(cx, p1.y, cx, p2.y, p2.x, p2.y)
                    }
                    lineTo(coords.last().x, size.height)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(curveColor.copy(alpha = 0.22f), Color.Transparent)
                    )
                )
                drawPath(
                    path = strokePath,
                    color = curveColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Bottom micro frequency scale
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("60", color = if (selected) palette.inkMuted else palette.inkSubtle, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Text(preset.badge, color = if (selected) palette.inkMuted else palette.inkSubtle, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Text("16K", color = if (selected) palette.inkMuted else palette.inkSubtle, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            }
        }

        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = preset.name,
            color = palette.ink,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = preset.category,
            color = palette.inkMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}

@Composable
fun MinimalAreaChart(
    values: List<Float>,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(0.1f)
        val padTop = 10.dp.toPx()
        val padBottom = 6.dp.toPx()
        val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
        val stepX = size.width / (values.size - 1)

        val coords = values.mapIndexed { idx, v ->
            Offset(
                x = idx * stepX,
                y = padTop + usableH * (1f - (v / maxVal).coerceIn(0f, 1f))
            )
        }

        val strokePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.size - 1) {
                val p1 = coords[i]
                val p2 = coords[i + 1]
                val cx = (p1.x + p2.x) / 2f
                cubicTo(cx, p1.y, cx, p2.y, p2.x, p2.y)
            }
        }

        val fillPath = Path().apply {
            moveTo(coords.first().x, size.height)
            lineTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.size - 1) {
                val p1 = coords[i]
                val p2 = coords[i + 1]
                val cx = (p1.x + p2.x) / 2f
                cubicTo(cx, p1.y, cx, p2.y, p2.x, p2.y)
            }
            lineTo(coords.last().x, size.height)
            close()
        }

        drawLine(
            color = palette.border,
            start = Offset(0f, size.height - 1f),
            end = Offset(size.width, size.height - 1f),
            strokeWidth = 1.dp.toPx()
        )

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(palette.ink.copy(alpha = 0.14f), Color.Transparent)
            )
        )

        drawPath(
            path = strokePath,
            color = palette.ink,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )

        val peakIdx = values.indices.maxByOrNull { values[it] } ?: return@Canvas
        val peak = coords[peakIdx]
        drawCircle(color = palette.surface, radius = 5.dp.toPx(), center = peak)
        drawCircle(color = palette.amberInk, radius = 3.dp.toPx(), center = peak)
    }
}
