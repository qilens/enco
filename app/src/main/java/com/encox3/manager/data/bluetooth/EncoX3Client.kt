package com.encox3.manager.data.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import com.encox3.manager.data.protocol.AncLevel
import com.encox3.manager.data.protocol.AncMode
import com.encox3.manager.data.protocol.BatteryState
import com.encox3.manager.data.protocol.ConnectedHostDevice
import com.encox3.manager.data.protocol.EarbudColor
import com.encox3.manager.data.protocol.EncoX3Protocol
import com.encox3.manager.data.protocol.KeyFunctionItem
import com.encox3.manager.data.protocol.ParsedPacket
import com.encox3.manager.data.protocol.SpatialMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class PairedHeadphone(
    val name: String,
    val address: String
)

enum class ConnectionState {
    DEMO,
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

@Immutable
data class PacketLogEntry(
    val time: String,
    val dir: String, // "TX", "RX", "SYS"
    val data: String
)

@Immutable
data class DeviceSnapshot(
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val deviceName: String = "OPPO Enco X3",
    val deviceAddress: String = "",
    val battery: BatteryState = BatteryState(),
    val ancMode: AncMode = AncMode.ANC,
    val ancLevel: AncLevel = AncLevel.DEEP,
    val smartSubLevel: AncLevel? = null,
    val vocalEnhance: Boolean = false,
    val spatialMode: SpatialMode = SpatialMode.OFF,
    val activeEqModeType: Int? = null,
    val colorId: Int? = null,
    val earbudColor: EarbudColor = EarbudColor.BLACK,
    val findRinging: Boolean = false,
    val keyFunctions: List<KeyFunctionItem> = emptyList(),
    val multiConnectDevices: List<ConnectedHostDevice> = emptyList(),
    val codecLabel: String = "LHDC 5.0",
    val firmware: String = "v1.2.4",
    val pairedDevices: List<PairedHeadphone> = emptyList()
)

class EncoX3Client(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _snapshot = MutableStateFlow(DeviceSnapshot())
    val snapshot: StateFlow<DeviceSnapshot> = _snapshot.asStateFlow()

    private var socket: BluetoothSocket? = null
    private var readerJob: Job? = null
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices(): List<PairedHeadphone> {
        if (!hasBluetoothPermission()) return emptyList()
        val bt = adapter ?: return emptyList()
        val excludedKeywords = listOf("watch", "band", "手表", "手环", "car", "mouse", "keyboard", "tv")
        val list = runCatching {
            bt.bondedDevices.orEmpty()
                .filter { device ->
                    val name = device.name.orEmpty()
                    val lower = name.lowercase()
                    if (excludedKeywords.any { lower.contains(it) }) return@filter false
                    val major = device.bluetoothClass?.majorDeviceClass
                    if (major == BluetoothClass.Device.Major.WEARABLE) return@filter false
                    major == BluetoothClass.Device.Major.AUDIO_VIDEO ||
                        lower.contains("enco") ||
                        lower.contains("oppo") ||
                        lower.contains("buds") ||
                        lower.contains("pods") ||
                        lower.contains("headphone") ||
                        lower.contains("earphone")
                }
                .map { PairedHeadphone(it.name ?: "Audio Device", it.address) }
                .sortedByDescending {
                    it.name.contains("Enco", ignoreCase = true) ||
                        it.name.contains("OPPO", ignoreCase = true)
                }
        }.getOrDefault(emptyList())

        _snapshot.update { it.copy(pairedDevices = list) }
        return list
    }

    @SuppressLint("MissingPermission")
    fun connectPreferredOrAuto(preferredAddress: String? = null) {
        scope.launch {
            if (!hasBluetoothPermission()) {
                appendLog("SYS", "NO BT_CONNECT PERMISSION")
                return@launch
            }
            val bt = adapter
            if (bt == null || !bt.isEnabled) {
                appendLog("SYS", "BLUETOOTH OFF")
                return@launch
            }
            val devices = refreshPairedDevices()
            val target = devices.firstOrNull { it.address == preferredAddress }
                ?: devices.firstOrNull { it.name.contains("Enco X3", ignoreCase = true) }
                ?: devices.firstOrNull { it.name.contains("Enco", ignoreCase = true) }
                ?: devices.firstOrNull { it.name.contains("OPPO", ignoreCase = true) }

            if (target == null) {
                _snapshot.update { it.copy(connectionState = ConnectionState.DISCONNECTED, battery = BatteryState()) }
                appendLog("SYS", "NO PAIRED ENCO DEVICE")
                return@launch
            }

            val btDevice: BluetoothDevice = runCatching { bt.getRemoteDevice(target.address) }.getOrNull() ?: return@launch
            connect(btDevice, target.name)
        }
    }

    @SuppressLint("MissingPermission")
    private fun connect(device: BluetoothDevice, displayName: String) {
        disconnect(quiet = true)
        _snapshot.update {
            it.copy(
                connectionState = ConnectionState.CONNECTING,
                deviceName = displayName,
                deviceAddress = device.address
            )
        }
        appendLog("SYS", "CONNECTING $displayName (${device.address})")

        scope.launch {
            val activeSocket = tryOpenSocket(device)
            if (activeSocket == null) {
                _snapshot.update { it.copy(connectionState = ConnectionState.DISCONNECTED, battery = BatteryState()) }
                appendLog("SYS", "RFCOMM UNAVAILABLE")
                return@launch
            }
            socket = activeSocket
            _snapshot.update { it.copy(connectionState = ConnectionState.CONNECTED) }
            appendLog("SYS", "RFCOMM CONNECTED")
            startReader(activeSocket)
            // Send OPOv1 HELLO; earbuds will challenge with 00 05 <seq>, to which we echo 00 85 <seq>
            sendRaw(EncoX3Protocol.HANDSHAKE_HELLO)
        }
    }

    @SuppressLint("MissingPermission")
    private fun tryOpenSocket(device: BluetoothDevice): BluetoothSocket? {
        val advertised = runCatching { device.uuids?.map { it.uuid }.orEmpty() }.getOrDefault(emptyList())
        appendLog("SYS", "UUIDS(${advertised.size}): ${advertised.joinToString(",")}")

        val knownUuids = listOf(
            EncoX3Protocol.OPPO_RFCOMM_UUID,
            EncoX3Protocol.HEYMELODY_UUID,
            EncoX3Protocol.SPP_FALLBACK_UUID
        )
        // Prioritize known OPPO UUIDs, then any non-standard vendor UUIDs advertised by the earbuds
        val vendorAdvertised = advertised.filter { u ->
            val s = u.toString().lowercase()
            !s.endsWith("-0000-1000-8000-00805f9b34fb") && u !in knownUuids
        }
        val candidates = (knownUuids + vendorAdvertised).distinct()

        for (uuid in candidates) {
            for (insecure in listOf(false, true)) {
                try {
                    val s = if (insecure) {
                        device.createInsecureRfcommSocketToServiceRecord(uuid)
                    } else {
                        device.createRfcommSocketToServiceRecord(uuid)
                    }
                    s.connect()
                    appendLog("SYS", "OK $uuid insecure=$insecure")
                    return s
                } catch (e: Exception) {
                    appendLog("SYS", "FAIL $uuid insecure=$insecure (${e.message ?: e.javaClass.simpleName})")
                }
            }
        }
        return null
    }

    private fun startReader(activeSocket: BluetoothSocket) {
        readerJob?.cancel()
        readerJob = scope.launch {
            val buf = ByteArray(1024)
            val streamBuf = ArrayList<Byte>(256)
            val input = activeSocket.inputStream
            while (isActive) {
                try {
                    val count = input.read(buf)
                    if (count <= 0) break
                    val chunk = buf.copyOf(count)
                    appendLog("RAW", EncoX3Protocol.toHex(chunk))
                    for (i in 0 until count) streamBuf.add(buf[i])
                    extractFrames(streamBuf)
                } catch (_: IOException) {
                    break
                }
            }
            _snapshot.update { it.copy(connectionState = ConnectionState.DISCONNECTED, battery = BatteryState()) }
            appendLog("SYS", "DISCONNECTED")
        }
    }

    private fun extractFrames(streamBuf: ArrayList<Byte>) {
        while (streamBuf.size >= EncoX3Protocol.HEADER_SIZE) {
            val magicIdx = streamBuf.indexOfFirst { it == EncoX3Protocol.MAGIC }
            if (magicIdx < 0) {
                streamBuf.clear()
                return
            }
            if (magicIdx > 0) {
                streamBuf.subList(0, magicIdx).clear()
            }
            if (streamBuf.size < EncoX3Protocol.HEADER_SIZE) return

            val totalLen = streamBuf[1].toInt() and 0xFF
            val frameLen = 2 + totalLen // AA (1) + Len (1) + body (totalLen)
            if (frameLen < EncoX3Protocol.HEADER_SIZE || frameLen > 512) {
                streamBuf.removeAt(0)
                continue
            }
            if (streamBuf.size < frameLen) return

            val packet = ByteArray(frameLen) { streamBuf[it] }
            streamBuf.subList(0, frameLen).clear()
            appendLog("RX", EncoX3Protocol.toHex(packet))
            handlePacket(packet)
        }
    }

    private fun handlePacket(packet: ByteArray) {
        when (val parsed = EncoX3Protocol.parseFrame(packet)) {
            is ParsedPacket.AuthChallenge -> {
                scope.launch {
                    sendRaw(EncoX3Protocol.buildRegisterResponse(parsed.seq))
                    delay(60)
                    sendRaw(EncoX3Protocol.queryBattery())
                    delay(40)
                    sendRaw(EncoX3Protocol.queryColorId())
                    delay(40)
                    sendRaw(EncoX3Protocol.queryAnc())
                    delay(40)
                    sendRaw(EncoX3Protocol.queryEq())
                    delay(40)
                    sendRaw(EncoX3Protocol.queryMultiConnect())
                    delay(40)
                    sendRaw(EncoX3Protocol.queryCodecType())
                    delay(40)
                    sendRaw(EncoX3Protocol.queryKeyFunctions())
                }
            }
            is ParsedPacket.Battery -> _snapshot.update { it.copy(battery = parsed.state) }
            is ParsedPacket.ColorId -> {
                val color = mapEncoX3Color(parsed.colorId)
                appendLog("SYS", "COLOR_ID=${parsed.colorId} -> $color")
                _snapshot.update { it.copy(colorId = parsed.colorId, earbudColor = color) }
            }
            is ParsedPacket.EqMode -> _snapshot.update { it.copy(activeEqModeType = parsed.modeType) }
            is ParsedPacket.Anc -> _snapshot.update { cur ->
                val incomingLevel = parsed.state.level
                val keepSmart = cur.ancLevel == AncLevel.SMART &&
                    parsed.state.mode == AncMode.ANC &&
                    incomingLevel != null &&
                    incomingLevel != AncLevel.SMART
                cur.copy(
                    ancMode = parsed.state.mode,
                    ancLevel = when {
                        keepSmart -> AncLevel.SMART
                        incomingLevel != null -> incomingLevel
                        else -> cur.ancLevel
                    },
                    smartSubLevel = when {
                        keepSmart -> incomingLevel
                        incomingLevel == AncLevel.SMART -> cur.smartSubLevel
                        incomingLevel != null -> null
                        else -> cur.smartSubLevel
                    },
                    vocalEnhance = parsed.state.vocalEnhance ?: cur.vocalEnhance
                )
            }
            is ParsedPacket.MultiConnect -> _snapshot.update { it.copy(multiConnectDevices = parsed.devices) }
            is ParsedPacket.CodecType -> {
                val isLhdc = parsed.codecType == 3 || parsed.codecType == 8
                val label = if (isLhdc) "LHDC 5.0" else "AAC"
                appendLog("SYS", "CODEC=${parsed.codecType} ($label)")
                _snapshot.update { it.copy(codecLabel = label) }
            }
            is ParsedPacket.KeyFunctions -> {
                val summary = parsed.items.joinToString { "(d=${it.deviceType},b=${it.button},a=${it.buttonAction},f=${it.function})" }
                appendLog("SYS", "KEY_FUNCS: $summary")
                _snapshot.update { it.copy(keyFunctions = parsed.items) }
            }
            else -> Unit
        }
    }

    fun sendAnc(mode: AncMode) {
        _snapshot.update { it.copy(ancMode = mode) }
        when (mode) {
            AncMode.ANC -> sendRaw(EncoX3Protocol.setAncLevel(_snapshot.value.ancLevel))
            AncMode.PASS -> sendRaw(EncoX3Protocol.setVocalEnhance(_snapshot.value.vocalEnhance))
            AncMode.OFF -> sendRaw(EncoX3Protocol.setAnc(AncMode.OFF))
        }
    }

    fun sendAncLevel(level: AncLevel) {
        _snapshot.update { cur ->
            val nextSmartSub = when {
                level != AncLevel.SMART -> null
                cur.smartSubLevel != null -> cur.smartSubLevel
                cur.ancLevel != AncLevel.SMART -> cur.ancLevel
                else -> AncLevel.DEEP
            }
            cur.copy(
                ancMode = AncMode.ANC,
                ancLevel = level,
                smartSubLevel = nextSmartSub
            )
        }
        sendRaw(EncoX3Protocol.setAncLevel(level))
    }

    fun sendVocalEnhance(enabled: Boolean) {
        _snapshot.update { it.copy(ancMode = AncMode.PASS, vocalEnhance = enabled) }
        sendRaw(EncoX3Protocol.setVocalEnhance(enabled))
    }

    fun sendEqPreset(index: Int) {
        _snapshot.update { it.copy(activeEqModeType = index) }
        sendRaw(EncoX3Protocol.setEqPreset(index))
    }

    fun sendCustomEq(eqId: Int, name: String, bands: List<Int>, action: Int = 1) {
        _snapshot.update { it.copy(activeEqModeType = null) }
        sendRaw(EncoX3Protocol.setCustomEq(eqId, name, bands, action))
    }

    fun sendSpatialMode(mode: SpatialMode) {
        _snapshot.update { it.copy(spatialMode = mode) }
        sendRaw(EncoX3Protocol.setSpatialMode(mode))
    }

    fun sendDualConnect(enabled: Boolean) {
        sendRaw(EncoX3Protocol.setFeatureSwitch(21, enabled))
    }

    fun sendLhdc(enabled: Boolean) {
        // Official HeyMelody HeadsetCoreService.W0 (cmd 0x041A / 1050): {8, 1, 0} for LHDC 5.0, {0, 0, 0} for AAC
        _snapshot.update { it.copy(codecLabel = if (enabled) "LHDC 5.0" else "AAC") }
        scope.launch {
            sendRaw(EncoX3Protocol.setLhdc(enabled))
            delay(1500)
            if (isSocketConnected()) {
                sendRaw(EncoX3Protocol.queryCodecType())
            }
        }
    }

    fun sendGameModeMain(enabled: Boolean) {
        // Official HeyMelody GameSetFragment setGameModeMainEnable: cmd 0x0403 featureId = 40
        sendRaw(EncoX3Protocol.setFeatureSwitch(40, enabled))
    }

    fun sendGameLowLatency(enabled: Boolean) {
        // Official HeyMelody GameSetFragment setGameModeStatus: cmd 0x0403 featureId = 6
        sendRaw(EncoX3Protocol.setFeatureSwitch(6, enabled))
    }

    fun sendGameSound(shooterEnabled: Boolean) {
        // Official HeyMelody GameSetFragment: featureId 39 + cmd 0x0423 (1059) {1=射击音效 / 0=关闭, 1}
        scope.launch {
            sendRaw(EncoX3Protocol.setFeatureSwitch(39, shooterEnabled))
            delay(40)
            sendRaw(EncoX3Protocol.setGameSound(shooterEnabled))
        }
    }

    fun sendFindEarbuds(ringing: Boolean) {
        // Official HeyMelody HeadsetCoreService.P0 (cmd 0x0400 / 1024): {1=响铃, 0=停止}
        _snapshot.update { it.copy(findRinging = ringing) }
        sendRaw(EncoX3Protocol.setFindEarbuds(ringing))
    }

    fun sendKeyFunction(deviceType: Int, buttonAction: Int, function: Int) {
        // Reuse the exact button ID reported by the earbuds in 0x8108 if present (e.g. slide may use button != 1)
        val existing = _snapshot.value.keyFunctions.firstOrNull {
            it.deviceType == deviceType && it.buttonAction == buttonAction
        }
        val wireButton = existing?.button ?: 1
        val updatedItem = KeyFunctionItem(
            deviceType = deviceType,
            button = wireButton,
            buttonAction = buttonAction,
            function = function
        )
        _snapshot.update { cur ->
            val filtered = cur.keyFunctions.filterNot {
                it.deviceType == deviceType && it.buttonAction == buttonAction
            }
            cur.copy(keyFunctions = filtered + updatedItem)
        }
        scope.launch {
            sendRaw(EncoX3Protocol.setKeyFunction(updatedItem))
            delay(180)
            if (isSocketConnected()) {
                sendRaw(EncoX3Protocol.queryKeyFunctions())
            }
        }
    }

    fun sendWearDetection(enabled: Boolean) {
        // Official HeyMelody SmartPlayItem: cmd 0x0403 featureId = 4
        sendRaw(EncoX3Protocol.setFeatureSwitch(4, enabled))
    }

    fun sendWindNoise(enabled: Boolean) {
        // Official HeyMelody WindNoiseOptimizationItem: cmd 0x0403 featureId = 62
        sendRaw(EncoX3Protocol.setFeatureSwitch(62, enabled))
    }

    fun sendAdaptiveVolume(enabled: Boolean) {
        // Official HeyMelody AdaptiveVolumeItem: cmd 0x0403 featureId = 48
        sendRaw(EncoX3Protocol.setFeatureSwitch(48, enabled))
    }

    fun requestRefresh() {
        if (_snapshot.value.connectionState == ConnectionState.CONNECTED) {
            sendRaw(EncoX3Protocol.queryBattery())
            sendRaw(EncoX3Protocol.queryAnc())
            sendRaw(EncoX3Protocol.queryKeyFunctions())
        } else {
            connectPreferredOrAuto(_snapshot.value.deviceAddress.ifBlank { null })
        }
    }

    private fun sendRaw(bytes: ByteArray) {
        appendLog("TX", EncoX3Protocol.toHex(bytes))
        val activeSocket = socket ?: return
        scope.launch {
            try {
                activeSocket.outputStream.write(bytes)
                activeSocket.outputStream.flush()
            } catch (e: IOException) {
                appendLog("SYS", "TX ERR ${e.message ?: "IO"}")
            }
        }
    }

    fun isSocketConnected(): Boolean = socket?.isConnected == true

    fun disconnect(quiet: Boolean = false) {
        readerJob?.cancel()
        readerJob = null
        runCatching { socket?.close() }
        socket = null
        if (!quiet) {
            _snapshot.update { it.copy(connectionState = ConnectionState.DISCONNECTED, battery = BatteryState()) }
            appendLog("SYS", "CLOSED")
        }
    }

    fun clearLogs() = Unit

    private fun appendLog(dir: String, data: String) {
        if (!isDebuggable) return
        scope.launch {
            val line = "${timeFmt.format(Date())} $dir $data"
            Log.e("EncoX3Proto", line)
            runCatching {
                val logFile = File(context.filesDir, "proto.log")
                if (logFile.exists() && logFile.length() >= MAX_PROTO_LOG_BYTES) {
                    val backup = File(context.filesDir, "proto.log.1")
                    if (backup.exists()) backup.delete()
                    logFile.renameTo(backup)
                }
                logFile.appendText("$line\n")
            }
        }
    }

    companion object {
        private const val MAX_PROTO_LOG_BYTES = 128L * 1024L // 128 KB per file, 1 rotated backup (<= 256 KB total)

        /**
         * Maps OPPO Enco X3 0x010B getEarBudsColorID byte to colorway:
         * OPPO Enco X3 ships in 雅黑 (Black) and 米白 (Cream White).
         * Standard OPPO colorId: 1 = White/Cream, 2 = Black (verified against real hardware).
         */
        fun mapEncoX3Color(colorId: Int): EarbudColor = when (colorId) {
            1 -> EarbudColor.WHITE
            else -> EarbudColor.BLACK
        }
    }
}
