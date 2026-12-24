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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import com.encox3.manager.ui.components.AcousticCurveTile
import com.encox3.manager.ui.components.CircleIconButton
import com.encox3.manager.ui.components.FilterChipRow
import com.encox3.manager.ui.model.SoundPreset
import com.encox3.manager.ui.theme.LocalAppPalette
import kotlin.math.roundToInt

@Composable
fun SoundScreen(
    presets: List<SoundPreset>,
    selectedPresetId: String,
    favorites: Set<String>,
    onSelectPreset: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddCustomPreset: () -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onUpdateEqBand: (String, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val filters = listOf("All", "Dynaudio", "Custom")
    var selectedFilter by remember { mutableStateOf("All") }

    val visiblePresets = remember(presets, selectedFilter, favorites) {
        when (selectedFilter) {
            "All" -> presets
            "★" -> presets.filter { favorites.contains(it.id) }
            else -> presets.filter { it.category == selectedFilter }
        }
    }

    val activeCustom = presets.firstOrNull { it.id == selectedPresetId && it.isCustom }
    val eqLabels = listOf("60", "250", "1k", "4k", "8k", "16k")

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "Presets",
                    color = palette.ink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${visiblePresets.size}",
                    color = palette.inkMuted,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            CircleIconButton(
                icon = Icons.Rounded.Add,
                onClick = onAddCustomPreset
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        FilterChipRow(
            items = filters,
            selected = selectedFilter,
            onSelect = { selectedFilter = it }
        )

        Spacer(modifier = Modifier.height(18.dp))

        visiblePresets.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { preset ->
                    AcousticCurveTile(
                        preset = preset,
                        selected = preset.id == selectedPresetId,
                        favorite = favorites.contains(preset.id),
                        onClick = { onSelectPreset(preset.id) },
                        onToggleFavorite = { onToggleFavorite(preset.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Only custom presets are editable (official Dynaudio presets are read-only)
        if (activeCustom != null) {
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
                        text = activeCustom.name,
                        color = palette.ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "±6 dB",
                            color = palette.inkMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceSoft)
                                .border(1.dp, palette.border, CircleShape)
                                .clickable { onDeleteCustomPreset(activeCustom.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = palette.red,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                eqLabels.forEachIndexed { idx, freq ->
                    val value = activeCustom.bands.getOrElse(idx) { 0 }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = freq,
                            color = palette.inkMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(34.dp)
                        )
                        Slider(
                            value = value.toFloat(),
                            onValueChange = { onUpdateEqBand(activeCustom.id, idx, it.roundToInt()) },
                            valueRange = -6f..6f,
                            steps = 0,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.ink,
                                activeTrackColor = palette.ink,
                                inactiveTrackColor = palette.surfaceSoft
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (value > 0) "+$value" else "$value",
                            color = palette.ink,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(26.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(110.dp))
    }
}
