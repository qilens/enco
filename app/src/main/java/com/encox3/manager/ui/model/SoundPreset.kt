package com.encox3.manager.ui.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class SoundPreset(
    val id: String,
    val code: String,
    val name: String,
    val category: String, // "Dynaudio" or "Custom"
    val wireIndex: Int,
    val accentColor: Color,
    val badge: String,
    val curve: List<Float>, // 6 points in 0f..1f
    val isCustom: Boolean = false,
    val bands: List<Int> = emptyList() // -6..6 for custom slots
)

val OfficialPresets: List<SoundPreset> = listOf(
    SoundPreset(
        id = "true_original",
        code = "01",
        name = "至臻原音",
        category = "Dynaudio",
        wireIndex = 0,
        accentColor = Color(0xFF3E5A6C),
        badge = "DYNA",
        curve = listOf(0.54f, 0.56f, 0.54f, 0.56f, 0.58f, 0.54f)
    ),
    SoundPreset(
        id = "hires_detail",
        code = "02",
        name = "高清解析",
        category = "Dynaudio",
        wireIndex = 1,
        accentColor = Color(0xFF5A748E),
        badge = "HI-RES",
        curve = listOf(0.44f, 0.50f, 0.58f, 0.72f, 0.84f, 0.80f)
    ),
    SoundPreset(
        id = "pure_vocal",
        code = "03",
        name = "纯享人声",
        category = "Dynaudio",
        wireIndex = 2,
        accentColor = Color(0xFF2D6A4F),
        badge = "VOCAL",
        curve = listOf(0.36f, 0.48f, 0.84f, 0.78f, 0.54f, 0.44f)
    ),
    SoundPreset(
        id = "deep_bass",
        code = "04",
        name = "澎湃低音",
        category = "Dynaudio",
        wireIndex = 3,
        accentColor = Color(0xFF52565E),
        badge = "BASS",
        curve = listOf(0.90f, 0.84f, 0.50f, 0.46f, 0.52f, 0.48f)
    ),
    SoundPreset(
        id = "dynaudio_special",
        code = "05",
        name = "丹拿特调",
        category = "Dynaudio",
        wireIndex = 4,
        accentColor = Color(0xFFC99344),
        badge = "DYNA",
        curve = listOf(0.64f, 0.68f, 0.60f, 0.56f, 0.62f, 0.56f)
    )
)
