package com.encox3.manager.data.local

import android.content.Context
import android.content.SharedPreferences

data class CustomEqSlot(
    val id: String,
    val code: String,
    val name: String,
    val bands: List<Int>
)

class PreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("encox3_prefs", Context.MODE_PRIVATE)

    var themeKey: String
        get() = prefs.getString(KEY_THEME, "ivory") ?: "ivory"
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    var autoTracking: Boolean
        get() = prefs.getBoolean(KEY_AUTO_TRACK, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_TRACK, value).apply()

    var trackOnConnectOnly: Boolean
        get() = prefs.getBoolean(KEY_TRACK_ON_CONNECT, false)
        set(value) = prefs.edit().putBoolean(KEY_TRACK_ON_CONNECT, value).apply()

    var lastSessionHeartbeatMs: Long
        get() = prefs.getLong(KEY_LAST_HEARTBEAT, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_HEARTBEAT, value).apply()

    var demoSeeded: Boolean
        get() = prefs.getBoolean(KEY_DEMO_SEEDED, false)
        set(value) = prefs.edit().putBoolean(KEY_DEMO_SEEDED, value).apply()

    var preferredDeviceAddress: String?
        get() = prefs.getString(KEY_DEVICE_ADDR, null)
        set(value) = prefs.edit().putString(KEY_DEVICE_ADDR, value).apply()

    var selectedPresetId: String
        get() = prefs.getString(KEY_PRESET_ID, "dynaudio_special") ?: "dynaudio_special"
        set(value) = prefs.edit().putString(KEY_PRESET_ID, value).apply()

    var favoritePresets: Set<String>
        get() = prefs.getStringSet(KEY_FAVORITES, emptySet())
            ?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_FAVORITES, value).apply()

    var spatialEnabled: Boolean
        get() = prefs.getBoolean(KEY_SPATIAL, true)
        set(value) = prefs.edit().putBoolean(KEY_SPATIAL, value).apply()

    var dualConnectEnabled: Boolean
        get() = prefs.getBoolean(KEY_DUAL_CONNECT, true)
        set(value) = prefs.edit().putBoolean(KEY_DUAL_CONNECT, value).apply()

    var lhdcEnabled: Boolean
        get() = prefs.getBoolean(KEY_LHDC, true)
        set(value) = prefs.edit().putBoolean(KEY_LHDC, value).apply()

    var lowLatencyEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOW_LATENCY, true)
        set(value) = prefs.edit().putBoolean(KEY_LOW_LATENCY, value).apply()

    var gameModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_GAME_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_GAME_MODE, value).apply()

    var gameShooterSound: Boolean
        get() = prefs.getBoolean(KEY_GAME_SHOOTER_SOUND, false)
        set(value) = prefs.edit().putBoolean(KEY_GAME_SHOOTER_SOUND, value).apply()

    var wearDetection: Boolean
        get() = prefs.getBoolean(KEY_WEAR_DETECTION, true)
        set(value) = prefs.edit().putBoolean(KEY_WEAR_DETECTION, value).apply()

    var windNoise: Boolean
        get() = prefs.getBoolean(KEY_WIND_NOISE, false)
        set(value) = prefs.edit().putBoolean(KEY_WIND_NOISE, value).apply()

    var adaptiveVolume: Boolean
        get() = prefs.getBoolean(KEY_ADAPTIVE_VOLUME, false)
        set(value) = prefs.edit().putBoolean(KEY_ADAPTIVE_VOLUME, value).apply()

    var customSlots: List<CustomEqSlot>
        get() {
            val raw = prefs.getString(KEY_CUSTOM_SLOTS, null)
            if (raw.isNullOrBlank()) {
                return listOf(CustomEqSlot("custom_1", "E1", "自定义1", listOf(0, 1, 2, 1, 2, 1)))
            }
            return raw.split(";").mapNotNull { entry ->
                val parts = entry.split("|")
                if (parts.size != 4) return@mapNotNull null
                val bands = parts[3].split(",").mapNotNull { it.toIntOrNull() }
                if (bands.size != 6) return@mapNotNull null
                CustomEqSlot(parts[0], parts[1], parts[2], bands)
            }
        }
        set(value) {
            val encoded = value.joinToString(";") {
                "${it.id}|${it.code}|${it.name}|${it.bands.joinToString(",")}"
            }
            prefs.edit().putString(KEY_CUSTOM_SLOTS, encoded).apply()
        }

    companion object {
        private const val KEY_THEME = "theme_key"
        private const val KEY_AUTO_TRACK = "auto_tracking"
        private const val KEY_TRACK_ON_CONNECT = "track_on_connect"
        private const val KEY_LAST_HEARTBEAT = "last_session_heartbeat_ms"
        private const val KEY_DEMO_SEEDED = "demo_seeded"
        private const val KEY_DEVICE_ADDR = "preferred_device_address"
        private const val KEY_PRESET_ID = "selected_preset_id"
        private const val KEY_FAVORITES = "favorite_presets"
        private const val KEY_SPATIAL = "spatial_enabled"
        private const val KEY_DUAL_CONNECT = "dual_connect"
        private const val KEY_LHDC = "lhdc_enabled"
        private const val KEY_LOW_LATENCY = "low_latency"
        private const val KEY_GAME_MODE = "game_mode_main"
        private const val KEY_GAME_SHOOTER_SOUND = "game_shooter_sound"
        private const val KEY_WEAR_DETECTION = "wear_detection"
        private const val KEY_WIND_NOISE = "wind_noise"
        private const val KEY_ADAPTIVE_VOLUME = "adaptive_volume"
        private const val KEY_CUSTOM_SLOTS = "custom_eq_slots"
    }
}
