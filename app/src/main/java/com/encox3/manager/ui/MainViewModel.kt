package com.encox3.manager.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.encox3.manager.data.bluetooth.DeviceSnapshot
import com.encox3.manager.data.bluetooth.EncoX3Client
import com.encox3.manager.data.local.AppDatabase
import com.encox3.manager.data.local.CustomEqSlot
import com.encox3.manager.data.local.ListeningSession
import com.encox3.manager.data.local.PreferencesStore
import com.encox3.manager.data.protocol.AncLevel
import com.encox3.manager.data.protocol.AncMode
import com.encox3.manager.data.protocol.SpatialMode
import com.encox3.manager.ui.model.OfficialPresets
import com.encox3.manager.ui.model.SoundPreset
import com.encox3.manager.ui.theme.AppPalette
import com.encox3.manager.ui.theme.AppThemes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

enum class StatsRange(val label: String, val days: Int?) {
    TODAY("Today", 0),
    D7("7D", 7),
    D30("30D", 30),
    YEAR("1Y", 365),
    ALL("All", null)
}

@Immutable
data class VolumeBucket(
    val label: String,
    val sharePercent: Int,
    val minutes: Long,
    val isHigh: Boolean = false
)

@Immutable
data class MergedSession(
    val deviceName: String,
    val startTime: Long,
    val endTime: Long?,
    val durationMinutes: Long
)

@Immutable
data class ComputedStats(
    val totalMinutes: Long = 0,
    val avgDailyMinutes: Long = 0,
    val peakDayMinutes: Long = 0,
    val vsYesterdayText: String = "--",
    val avgVolumePercent: Int = 0,
    val highVolumePercent: Int = 0,
    val dailySeries: List<Float> = emptyList(),
    val rangeStart: String = "",
    val rangeEnd: String = "",
    val sinceDate: String = "",
    val lastUsedDate: String = "",
    val sessionCount: Int = 0,
    val recentSessions: List<MergedSession> = emptyList(),
    val topSessions: List<MergedSession> = emptyList(),
    val volumeBuckets: List<VolumeBucket> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getInstance(application).sessionDao()
    private val prefs = PreferencesStore(application)
    val client = EncoX3Client(application)

    val deviceSnapshot: StateFlow<DeviceSnapshot> = client.snapshot

    private val _theme = MutableStateFlow(AppThemes.byKey(prefs.themeKey))
    val theme: StateFlow<AppPalette> = _theme.asStateFlow()

    private val _selectedRange = MutableStateFlow(StatsRange.TODAY)
    val selectedRange: StateFlow<StatsRange> = _selectedRange.asStateFlow()

    private val _deviceScopeIndex = MutableStateFlow(0) // 0 = Enco X3, 1 = ALL
    val deviceScopeIndex: StateFlow<Int> = _deviceScopeIndex.asStateFlow()

    private val _selectedPresetId = MutableStateFlow(prefs.selectedPresetId)
    val selectedPresetId: StateFlow<String> = _selectedPresetId.asStateFlow()

    private val _favorites = MutableStateFlow(prefs.favoritePresets)
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _customSlots = MutableStateFlow(prefs.customSlots)
    val allPresets: StateFlow<List<SoundPreset>> = _customSlots.map { slots ->
        OfficialPresets + slots.mapIndexed { idx, slot ->
            SoundPreset(
                id = slot.id,
                code = slot.code,
                name = slot.name,
                category = "Custom",
                wireIndex = 5 + idx,
                accentColor = Color(0xFFB07D42),
                badge = "6-B",
                curve = slot.bands.map { ((it + 6) / 12f).coerceIn(0.05f, 0.95f) },
                isCustom = true,
                bands = slot.bands
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OfficialPresets)

    private val _spatialEnabled = MutableStateFlow(prefs.spatialEnabled)
    val spatialEnabled: StateFlow<Boolean> = _spatialEnabled.asStateFlow()

    private val _dualConnect = MutableStateFlow(prefs.dualConnectEnabled)
    val dualConnect: StateFlow<Boolean> = _dualConnect.asStateFlow()

    private val _lhdcEnabled = MutableStateFlow(prefs.lhdcEnabled)
    val lhdcEnabled: StateFlow<Boolean> = _lhdcEnabled.asStateFlow()

    private val _lowLatency = MutableStateFlow(prefs.lowLatencyEnabled)
    val lowLatency: StateFlow<Boolean> = _lowLatency.asStateFlow()

    private val _gameMode = MutableStateFlow(prefs.gameModeEnabled)
    val gameMode: StateFlow<Boolean> = _gameMode.asStateFlow()

    private val _gameShooterSound = MutableStateFlow(prefs.gameShooterSound)
    val gameShooterSound: StateFlow<Boolean> = _gameShooterSound.asStateFlow()

    private val _wearDetection = MutableStateFlow(prefs.wearDetection)
    val wearDetection: StateFlow<Boolean> = _wearDetection.asStateFlow()

    private val _windNoise = MutableStateFlow(prefs.windNoise)
    val windNoise: StateFlow<Boolean> = _windNoise.asStateFlow()

    private val _adaptiveVolume = MutableStateFlow(prefs.adaptiveVolume)
    val adaptiveVolume: StateFlow<Boolean> = _adaptiveVolume.asStateFlow()

    private val _autoTracking = MutableStateFlow(prefs.autoTracking)
    val autoTracking: StateFlow<Boolean> = _autoTracking.asStateFlow()

    private val _trackOnConnect = MutableStateFlow(prefs.trackOnConnectOnly)
    val trackOnConnect: StateFlow<Boolean> = _trackOnConnect.asStateFlow()

    private val allSessions = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Auto-refresh ticker (every 15s while UI is subscribed; stops automatically in background)
    private val clockTicker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(15_000L)
        }
    }

    val stats: StateFlow<ComputedStats> = combine(
        allSessions,
        _selectedRange,
        _deviceScopeIndex,
        clockTicker
    ) { sessions, range, scopeIdx, now ->
        computeStats(sessions, range, scopeIdx == 0, now)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ComputedStats())

    private val dateFmt = SimpleDateFormat("yyyy.MM.dd", Locale.getDefault())
    private var permissionsGranted = false
    private var bgDisconnectJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            // Remove any previously auto-seeded demo rows so STATS shows 100% real listening data
            dao.clearDemoSeeded()
        }
        // Sync active EQ preset reported by the earbuds ONLY when activeEqModeType actually changes
        viewModelScope.launch {
            client.snapshot
                .mapNotNull { it.activeEqModeType }
                .distinctUntilChanged()
                .collect { modeType ->
                    val matched = OfficialPresets.firstOrNull { it.wireIndex == modeType }
                    if (matched != null && _selectedPresetId.value != matched.id) {
                        _selectedPresetId.value = matched.id
                        prefs.selectedPresetId = matched.id
                    }
                }
        }
        // Keep LHDC toggle state in sync with real codec reported by 0x0114 (LHDC 5.0 vs AAC)
        viewModelScope.launch {
            client.snapshot
                .map { it.codecLabel }
                .distinctUntilChanged()
                .collect { label ->
                    val isLhdc = label.contains("LHDC", ignoreCase = true)
                    if (_lhdcEnabled.value != isLhdc) {
                        _lhdcEnabled.value = isLhdc
                        prefs.lhdcEnabled = isLhdc
                    }
                }
        }
    }

    fun onPermissionsReady() {
        permissionsGranted = true
        bgDisconnectJob?.cancel()
        bgDisconnectJob = null
        client.refreshPairedDevices()
        client.connectPreferredOrAuto(prefs.preferredDeviceAddress)
    }

    fun onAppBackground() {
        bgDisconnectJob?.cancel()
        bgDisconnectJob = viewModelScope.launch {
            delay(30_000L)
            if (client.isSocketConnected()) {
                client.disconnect(quiet = true)
            }
        }
    }

    fun onAppForeground() {
        bgDisconnectJob?.cancel()
        bgDisconnectJob = null
        if (!permissionsGranted) return
        if (!client.isSocketConnected()) {
            client.refreshPairedDevices()
            client.connectPreferredOrAuto(prefs.preferredDeviceAddress)
        } else {
            client.requestRefresh()
        }
    }

    fun refreshDevice() {
        client.requestRefresh()
    }

    fun selectTheme(key: String) {
        val next = AppThemes.byKey(key)
        _theme.value = next
        prefs.themeKey = next.key
    }

    fun selectDevice(address: String) {
        _deviceScopeIndex.value = 0
        prefs.preferredDeviceAddress = address
        client.connectPreferredOrAuto(address)
    }

    fun setDeviceScope(index: Int) {
        _deviceScopeIndex.value = index
    }

    fun setAncMode(mode: AncMode) {
        client.sendAnc(mode)
    }

    fun setAncLevel(level: AncLevel) {
        client.sendAncLevel(level)
    }

    fun toggleVocalEnhance() {
        val next = !deviceSnapshot.value.vocalEnhance
        client.sendVocalEnhance(next)
    }

    fun setRange(range: StatsRange) {
        _selectedRange.value = range
    }

    fun selectPreset(id: String) {
        _selectedPresetId.value = id
        prefs.selectedPresetId = id
        val preset = allPresets.value.firstOrNull { it.id == id } ?: return
        if (preset.isCustom) {
            val eqId = preset.id.removePrefix("custom_").toIntOrNull() ?: 1
            client.sendCustomEq(eqId = eqId, name = preset.name, bands = preset.bands, action = 1)
        } else {
            client.sendEqPreset(preset.wireIndex)
        }
    }

    fun addCustomPreset() {
        val current = _customSlots.value
        val nextNum = (current.mapNotNull { it.id.removePrefix("custom_").toIntOrNull() }.maxOrNull() ?: 0) + 1
        val slot = CustomEqSlot(
            id = "custom_$nextNum",
            code = "E$nextNum",
            name = "自定义$nextNum",
            bands = listOf(0, 0, 0, 0, 0, 0)
        )
        val updated = current + slot
        _customSlots.value = updated
        prefs.customSlots = updated
        _selectedPresetId.value = slot.id
        prefs.selectedPresetId = slot.id
    }

    fun deleteCustomPreset(id: String) {
        val removed = _customSlots.value.firstOrNull { it.id == id }
        val updated = _customSlots.value.filterNot { it.id == id }
        _customSlots.value = updated
        prefs.customSlots = updated
        if (removed != null) {
            val eqId = removed.id.removePrefix("custom_").toIntOrNull() ?: 1
            client.sendCustomEq(eqId = eqId, name = removed.name, bands = removed.bands, action = 2)
        }
        if (_selectedPresetId.value == id) {
            _selectedPresetId.value = "dynaudio_special"
            prefs.selectedPresetId = "dynaudio_special"
            client.sendEqPreset(4)
        }
        val favs = _favorites.value - id
        _favorites.value = favs
        prefs.favoritePresets = favs
    }

    fun updateCustomEqBand(presetId: String, bandIndex: Int, value: Int) {
        var targetSlot: CustomEqSlot? = null
        val updated = _customSlots.value.map { slot ->
            if (slot.id != presetId) slot
            else {
                val nextBands = slot.bands.toMutableList()
                if (bandIndex in nextBands.indices) {
                    nextBands[bandIndex] = value.coerceIn(-6, 6)
                }
                slot.copy(bands = nextBands).also { targetSlot = it }
            }
        }
        _customSlots.value = updated
        prefs.customSlots = updated
        targetSlot?.let { slot ->
            val eqId = slot.id.removePrefix("custom_").toIntOrNull() ?: 1
            client.sendCustomEq(eqId = eqId, name = slot.name, bands = slot.bands, action = 1)
        }
    }

    fun toggleFavorite(id: String) {
        val current = _favorites.value.toMutableSet()
        if (current.contains(id)) current.remove(id) else current.add(id)
        _favorites.value = current
        prefs.favoritePresets = current
    }

    fun setSpatialMode(mode: SpatialMode) {
        client.sendSpatialMode(mode)
        _spatialEnabled.value = mode != SpatialMode.OFF
        prefs.spatialEnabled = mode != SpatialMode.OFF
    }

    fun toggleDualConnect() {
        val next = !_dualConnect.value
        _dualConnect.value = next
        prefs.dualConnectEnabled = next
        client.sendDualConnect(next)
    }

    fun toggleLhdc() {
        val next = !_lhdcEnabled.value
        _lhdcEnabled.value = next
        prefs.lhdcEnabled = next
        client.sendLhdc(next)
    }

    fun toggleGameMode() {
        val next = !_gameMode.value
        _gameMode.value = next
        prefs.gameModeEnabled = next
        client.sendGameModeMain(next)
    }

    fun toggleLowLatency() {
        val next = !_lowLatency.value
        _lowLatency.value = next
        prefs.lowLatencyEnabled = next
        client.sendGameLowLatency(next)
    }

    fun setGameShooterSound(enabled: Boolean) {
        if (_gameShooterSound.value == enabled) return
        _gameShooterSound.value = enabled
        prefs.gameShooterSound = enabled
        client.sendGameSound(enabled)
    }

    fun setFindEarbuds(ringing: Boolean) {
        client.sendFindEarbuds(ringing)
    }

    fun setGestureFunction(deviceType: Int, buttonAction: Int, function: Int) {
        client.sendKeyFunction(deviceType, buttonAction, function)
    }

    fun toggleWearDetection() {
        val next = !_wearDetection.value
        _wearDetection.value = next
        prefs.wearDetection = next
        client.sendWearDetection(next)
    }

    fun toggleWindNoise() {
        val next = !_windNoise.value
        _windNoise.value = next
        prefs.windNoise = next
        client.sendWindNoise(next)
    }

    fun toggleAdaptiveVolume() {
        val next = !_adaptiveVolume.value
        _adaptiveVolume.value = next
        prefs.adaptiveVolume = next
        client.sendAdaptiveVolume(next)
    }

    fun toggleAutoTracking() {
        val next = !_autoTracking.value
        _autoTracking.value = next
        prefs.autoTracking = next
        com.encox3.manager.service.HeadphoneMonitorService.syncPrefs(getApplication())
    }

    fun setTrackOnConnect(enabled: Boolean) {
        if (_trackOnConnect.value == enabled) return
        _trackOnConnect.value = enabled
        prefs.trackOnConnectOnly = enabled
        com.encox3.manager.service.HeadphoneMonitorService.syncPrefs(getApplication())
    }

    private fun seedDemoHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val rnd = Random(2026)
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L
            val generated = mutableListOf<ListeningSession>()

            for (dayOffset in 90 downTo 0) {
                val baseDay = now - dayOffset * dayMs
                val sessionsToday = rnd.nextInt(1, 4)
                for (s in 0 until sessionsToday) {
                    val startOffset = rnd.nextLong(8 * 3_600_000L, 21 * 3_600_000L)
                    val durMin = rnd.nextLong(22, 130)
                    val start = baseDay - startOffset
                    val vol = rnd.nextInt(38, 78)
                    generated.add(
                        ListeningSession(
                            deviceName = if (s == 0 || rnd.nextFloat() > 0.14f) "OPPO Enco X3" else "MacBook Air",
                            deviceAddress = if (s == 0 || rnd.nextFloat() > 0.14f) "AA:BB:CC:11:22:33" else "DD:EE:FF:44:55:66",
                            startTime = start,
                            endTime = start + durMin * 60_000L,
                            avgVolumePercent = vol
                        )
                    )
                }
            }
            dao.insertAll(generated)
        }
    }

    private fun computeStats(
        sessions: List<ListeningSession>,
        range: StatsRange,
        onlyEncoX3: Boolean,
        now: Long
    ): ComputedStats {
        val scoped = if (onlyEncoX3) {
            sessions.filter { it.deviceName.contains("Enco", ignoreCase = true) }
        } else {
            sessions
        }
        if (scoped.isEmpty()) {
            val today = dateFmt.format(Date(now))
            return ComputedStats(rangeStart = today, rangeEnd = today, sinceDate = today, lastUsedDate = today)
        }

        val earliestAll = scoped.minOf { it.startTime }
        val latestAll = scoped.maxOf { it.endTime ?: now }
        val cutoff = when (range) {
            StatsRange.TODAY -> {
                Calendar.getInstance().apply {
                    timeInMillis = now
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
            else -> range.days?.let { now - it * 86_400_000L } ?: earliestAll
        }

        val filtered = scoped.filter { (it.endTime ?: now) >= cutoff }
        if (filtered.isEmpty()) {
            return ComputedStats(
                rangeStart = dateFmt.format(Date(cutoff)),
                rangeEnd = dateFmt.format(Date(now)),
                sinceDate = dateFmt.format(Date(earliestAll)),
                lastUsedDate = dateFmt.format(Date(latestAll))
            )
        }

        val cal = Calendar.getInstance()
        val buckets = linkedMapOf<String, Long>()
        val bucketCount = when (range) {
            StatsRange.TODAY -> 24
            else -> {
                val daysCount = (range.days ?: (((now - earliestAll) / 86_400_000L).toInt().coerceIn(7, 180)))
                daysCount.coerceIn(7, 30)
            }
        }
        val spanMs = if (range == StatsRange.TODAY) 86_400_000L else (now - cutoff).coerceAtLeast(86_400_000L)
        val bucketMs = spanMs / bucketCount

        for (i in 0 until bucketCount) {
            buckets[i.toString()] = 0L
        }

        var totalMs = 0L
        var weightedVol = 0L
        var highVolMs = 0L
        val byDayKey = mutableMapOf<Int, Long>()
        // 5 volume bands: 0-20, 21-40, 41-60, 61-80, 81-100
        val volBandMs = LongArray(5)

        // Deduplicate / union overlapping intervals before summing so concurrent rows never double-count
        val sortedAsc = filtered.sortedBy { it.startTime }
        var highWaterEnd = cutoff
        sortedAsc.forEach { s ->
            val rawStart = s.startTime.coerceAtLeast(cutoff)
            val end = (s.endTime ?: now).coerceAtLeast(rawStart)
            val effectiveStart = rawStart.coerceAtLeast(highWaterEnd)
            val dur = (end - effectiveStart).coerceAtLeast(0L)
            if (end > highWaterEnd) highWaterEnd = end
            if (dur <= 0L) return@forEach

            totalMs += dur
            weightedVol += dur * s.avgVolumePercent
            if (s.avgVolumePercent >= 70) highVolMs += dur

            val vBand = when {
                s.avgVolumePercent <= 20 -> 0
                s.avgVolumePercent <= 40 -> 1
                s.avgVolumePercent <= 60 -> 2
                s.avgVolumePercent <= 80 -> 3
                else -> 4
            }
            volBandMs[vBand] += dur

            cal.timeInMillis = effectiveStart
            val dayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
            byDayKey[dayKey] = (byDayKey[dayKey] ?: 0L) + dur

            val bIdx = (((effectiveStart - cutoff) / bucketMs).toInt()).coerceIn(0, bucketCount - 1)
            buckets[bIdx.toString()] = (buckets[bIdx.toString()] ?: 0L) + dur
        }

        // Merge only brief gaps (<= 1 min) and accumulate actual active ms so SESSIONS matches real total time
        val mergeGapMs = 60_000L
        data class MergedAcc(
            val deviceName: String,
            val startTime: Long,
            val endTime: Long?,
            val activeMs: Long
        )
        val mergedAcc = mutableListOf<MergedAcc>()
        for (s in sortedAsc) {
            val sStart = s.startTime.coerceAtLeast(cutoff)
            val sEnd = s.endTime
            val effectiveEnd = (sEnd ?: now).coerceAtLeast(sStart)
            if (sEnd != null && effectiveEnd - sStart < 15_000L) continue
            val last = mergedAcc.lastOrNull()
            val lastEffectiveEnd = last?.endTime ?: now
            if (last != null &&
                last.deviceName == s.deviceName &&
                sStart - lastEffectiveEnd <= mergeGapMs
            ) {
                val combinedEnd: Long? = when {
                    last.endTime == null || sEnd == null -> null
                    else -> maxOf(last.endTime, sEnd)
                }
                val addedMs = (effectiveEnd - sStart.coerceAtLeast(lastEffectiveEnd)).coerceAtLeast(0L)
                mergedAcc[mergedAcc.lastIndex] = last.copy(
                    endTime = combinedEnd,
                    activeMs = last.activeMs + addedMs
                )
            } else {
                val durMs = (effectiveEnd - sStart).coerceAtLeast(0L)
                mergedAcc.add(
                    MergedAcc(
                        deviceName = s.deviceName,
                        startTime = sStart,
                        endTime = sEnd,
                        activeMs = durMs
                    )
                )
            }
        }
        val merged = mergedAcc.map { acc ->
            val durMin = if (acc.activeMs >= 15_000L) ((acc.activeMs + 30_000L) / 60_000L).coerceAtLeast(1L) else 1L
            MergedSession(
                deviceName = acc.deviceName,
                startTime = acc.startTime,
                endTime = acc.endTime,
                durationMinutes = durMin
            )
        }
        val mergedDesc = merged.reversed()

        val volLabels = listOf("0–20%", "21–40%", "41–60%", "61–80%", "81–100%")
        val volumeBuckets = volLabels.mapIndexed { idx, label ->
            val ms = volBandMs[idx]
            val pct = if (totalMs > 0) ((ms * 100f) / totalMs).roundToInt() else 0
            VolumeBucket(
                label = label,
                sharePercent = pct,
                minutes = ms / 60_000L,
                isHigh = idx >= 4
            )
        }

        val totalMin = merged.sumOf { it.durationMinutes }
        val activeDays = byDayKey.size.coerceAtLeast(1)
        val peakMin = if (range == StatsRange.TODAY) {
            merged.maxOfOrNull { it.durationMinutes } ?: 0L
        } else {
            val peakRaw = byDayKey.values.maxOrNull() ?: 0L
            if (peakRaw >= 15_000L) ((peakRaw + 30_000L) / 60_000L).coerceAtLeast(1L) else 0L
        }
        val topSessions = merged
            .sortedWith(compareByDescending<MergedSession> { it.durationMinutes }.thenByDescending { it.startTime })
            .take(3)

        val vsYesterdayText = if (range == StatsRange.TODAY) {
            val yStart = cutoff - 86_400_000L
            val yEnd = cutoff
            val ySessions = scoped.filter { s ->
                val sEnd = s.endTime ?: now
                sEnd > yStart && s.startTime < yEnd
            }.sortedBy { it.startTime }
            var yHighWater = yStart
            var yMs = 0L
            ySessions.forEach { s ->
                val rawStart = s.startTime.coerceAtLeast(yStart)
                val end = (s.endTime ?: now).coerceAtMost(yEnd).coerceAtLeast(rawStart)
                val effStart = rawStart.coerceAtLeast(yHighWater)
                val dur = (end - effStart).coerceAtLeast(0L)
                if (end > yHighWater) yHighWater = end
                yMs += dur
            }
            val yMin = if (yMs >= 15_000L) ((yMs + 30_000L) / 60_000L).coerceAtLeast(1L) else 0L
            when {
                yMin > 0L -> {
                    val pct = (((totalMin - yMin) * 100f) / yMin).roundToInt()
                    if (pct >= 0) "+${pct}%" else "${pct}%"
                }
                totalMin > 0L -> if (totalMin >= 60L) "+${totalMin / 60}h${totalMin % 60}m" else "+${totalMin}m"
                else -> "0%"
            }
        } else {
            "--"
        }

        val avgVol = if (totalMs > 0) (weightedVol.toFloat() / totalMs).roundToInt() else 0
        val highVolPct = if (totalMs > 0) ((highVolMs * 100f) / totalMs).roundToInt() else 0

        return ComputedStats(
            totalMinutes = totalMin,
            avgDailyMinutes = totalMin / activeDays,
            peakDayMinutes = peakMin,
            vsYesterdayText = vsYesterdayText,
            avgVolumePercent = avgVol,
            highVolumePercent = highVolPct,
            dailySeries = buckets.values.map { (it / 60_000f) },
            rangeStart = dateFmt.format(Date(cutoff)),
            rangeEnd = dateFmt.format(Date(now)),
            sinceDate = dateFmt.format(Date(earliestAll)),
            lastUsedDate = dateFmt.format(Date(latestAll)),
            sessionCount = mergedDesc.size,
            recentSessions = if (range == StatsRange.TODAY) mergedDesc else mergedDesc.take(30),
            topSessions = topSessions,
            volumeBuckets = volumeBuckets
        )
    }
}
