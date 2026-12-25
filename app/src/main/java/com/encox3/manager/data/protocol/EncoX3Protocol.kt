package com.encox3.manager.data.protocol

import androidx.compose.runtime.Immutable
import java.util.UUID

enum class AncMode(val bitmask: Int, val label: String, val badge: String) {
    ANC(0x0010, "降噪", "50dB"),
    OFF(0x0008, "关闭", "0dB"),
    PASS(0x0100, "通透", "PASS")
}

enum class AncLevel(val label: String, val bitmask: Int) {
    DEEP("深度", 0x0010),
    MODERATE("中度", 0x0020),
    MILD("轻度", 0x0040),
    SMART("智能", 0x0080)
}

data class AncState(
    val mode: AncMode,
    val level: AncLevel? = null,
    val vocalEnhance: Boolean? = null
) {
    companion object {
        /**
         * Exact 16-bit LE bitmask verified against real Enco X3 & QuickBuds/HeyMelody:
         *   0x0008 -> OFF (关闭)
         *   0x0010 -> ANC DEEP (深度)
         *   0x0020 -> ANC MODERATE (中度)
         *   0x0040 -> ANC MILD (轻度)
         *   0x0080 -> ANC SMART (智能)
         *   0x0100 -> PASS (通透)
         *   0x0200 -> PASS + VOCAL (通透强化人声)
         */
        fun fromBitmask(lo: Int, hi: Int): AncState? {
            val mask = (lo and 0xFF) or ((hi and 0xFF) shl 8)
            return when {
                (mask and 0x0200) != 0 -> AncState(AncMode.PASS, vocalEnhance = true)
                (mask and 0x0100) != 0 -> AncState(AncMode.PASS, vocalEnhance = false)
                (mask and 0x0080) != 0 -> AncState(AncMode.ANC, level = AncLevel.SMART)
                (mask and 0x0040) != 0 -> AncState(AncMode.ANC, level = AncLevel.MILD)
                (mask and 0x0020) != 0 -> AncState(AncMode.ANC, level = AncLevel.MODERATE)
                (mask and 0x0010) != 0 -> AncState(AncMode.ANC, level = AncLevel.DEEP)
                (mask and 0x0008) != 0 -> AncState(AncMode.OFF)
                else -> null
            }
        }
    }
}

enum class EarbudColor {
    BLACK,
    WHITE
}

enum class SpatialMode(val label: String, val wireValue: Byte) {
    OFF("关闭", 0x00),
    FIXED("固定", 0x01),
    HEAD_TRACKING("头部跟踪", 0x02)
}

@Immutable
data class BatteryState(
    val left: Int? = null,
    val right: Int? = null,
    val caseLevel: Int? = null,
    val leftCharging: Boolean = false,
    val rightCharging: Boolean = false,
    val caseCharging: Boolean = false
)

@Immutable
data class ConnectedHostDevice(
    val mac: String,
    val name: String,
    val connected: Boolean,
    val isCurrent: Boolean
)

@Immutable
data class KeyFunctionItem(
    val deviceType: Int, // 1 = Left, 2 = Right
    val button: Int,     // 1 = Stem touch/pinch
    val buttonAction: Int, // 1 = 单击, 2 = 双击, 3 = 三击, 4 = 长按, 6 = 滑动
    val function: Int    // 0=无, 1=语音助手, 2=播放/暂停, 4=上一首, 5=下一首, 7=音量调节, 8=降噪切换, 17=游戏模式
)

sealed class ParsedPacket {
    data class AuthChallenge(val seq: Byte) : ParsedPacket()
    data class Battery(val state: BatteryState) : ParsedPacket()
    data class Anc(val state: AncState) : ParsedPacket()
    data class EqMode(val modeType: Int) : ParsedPacket()
    data class ColorId(val colorId: Int) : ParsedPacket()
    data class CodecType(val codecType: Int) : ParsedPacket()
    data class KeyFunctions(val items: List<KeyFunctionItem>) : ParsedPacket()
    data class MultiConnect(val devices: List<ConnectedHostDevice>) : ParsedPacket()
    data class Unknown(val command: Int, val seq: Byte, val payload: ByteArray) : ParsedPacket()
}

/**
 * Verified OPPO Enco X3 / HeyMelody v17.8.1 OPOv1 RFCOMM wire format (9-byte header, little-endian):
 *   AA | Len (1B = 7 + PayloadLen) | 00 00 | CmdLo CmdHi (uint16 LE) | Seq (1B) | PayloadLen (2B LE) | Payload
 *
 * Response bit is bit15 (0x8000) -> high byte |= 0x80 on wire (byte 5).
 */
object EncoX3Protocol {
    val OPPO_RFCOMM_UUID: UUID = UUID.fromString("0000079a-d102-11e1-9b23-00025b00a5a5")
    val HEYMELODY_UUID: UUID = UUID.fromString("00001107-d102-11e1-9b23-00025b00a5a5")
    val SPP_FALLBACK_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")

    const val MAGIC: Byte = 0xAA.toByte()
    const val HEADER_SIZE = 9

    // Official HeyMelody command IDs (encoded as uint16 LE on wire):
    const val CMD_AUTH_REQ = 0x0500           // wire: 00 05 -> resp 00 85
    const val CMD_BATTERY_QUERY = 0x0106      // wire: 06 01 -> resp 06 81 (0x8106)
    const val CMD_BATTERY_RESP = 0x8106
    const val CMD_KEY_FUNC_QUERY = 0x0108     // wire: 08 01 (264) -> resp 08 81 (0x8108)
    const val CMD_KEY_FUNC_RESP = 0x8108
    const val CMD_COLOR_QUERY = 0x010B        // wire: 0B 01 (267) -> resp 0B 81 (0x810B) getEarBudsColorID
    const val CMD_COLOR_RESP = 0x810B
    const val CMD_ANC_QUERY = 0x010C          // wire: 0C 01 -> resp 0C 81 (0x810C)
    const val CMD_ANC_RESP = 0x810C
    const val CMD_EQ_QUERY = 0x010F           // wire: 0F 01 (271) -> resp 0F 81 (0x810F)
    const val CMD_EQ_RESP = 0x810F
    const val CMD_MULTI_CONNECT_QUERY = 0x0112 // wire: 12 01 (274) -> resp 12 81 (0x8112)
    const val CMD_MULTI_CONNECT_RESP = 0x8112
    const val CMD_CODEC_QUERY = 0x0114        // wire: 14 01 (276) -> resp 14 81 (0x8114) getCurrentCodecType
    const val CMD_CODEC_RESP = 0x8114
    const val CMD_PUSH_EVENT = 0x0204         // wire: 04 02 (Battery / ANC / Dual-device push)

    const val CMD_FIND_EARBUDS = 0x0400       // wire: 00 04 (1024) -> HeadsetCoreService.P0 {0/1}
    const val CMD_KEY_FUNC_SET = 0x0401       // wire: 01 04 (1025) -> HeadsetCoreService.Y0 {count, (dev,btn,act,fn)*n}
    const val CMD_FEATURE_SWITCH = 0x0403     // wire: 03 04 (1027) -> featureId: 4=佩戴检测, 6=低延迟, 21=双连, 39=游戏音效, 40=游戏模式, 48=自适应音量, 62=抗风噪
    const val CMD_ANC_SET = 0x0404            // wire: 04 04 (1028) -> resp 04 84
    const val CMD_EQ_SET = 0x0406             // wire: 06 04 (1030) -> resp 06 84
    const val CMD_CUSTOM_EQ_SET = 0x0418      // wire: 18 04 (1048) -> resp 18 84 (HeadsetCoreService.N0)
    const val CMD_HIGH_AUDIO_CODEC_SET = 0x041A // wire: 1A 04 (1050) -> HeadsetCoreService.W0 {codecType, hiResOpened, 0}
    const val CMD_SPATIAL_V2_SET = 0x0422     // wire: 22 04 (1058) -> resp 22 84
    const val CMD_GAME_SOUND_SET = 0x0423     // wire: 23 04 (1059) -> HeadsetCoreService.R0 {type(0=关闭,1=射击), enabled}

    @Volatile
    private var seqCounter = 0x42

    private fun nextSeq(): Byte {
        val v = seqCounter and 0xFF
        seqCounter = (seqCounter + 1) and 0xFF
        return v.toByte()
    }

    val HANDSHAKE_HELLO: ByteArray = byteArrayOf(
        0xAA.toByte(), 0x07, 0x00, 0x00, 0x00, 0x01, 0x23, 0x00, 0x00, 0x12
    )

    fun buildRegisterResponse(seq: Byte): ByteArray = byteArrayOf(
        0xAA.toByte(), 0x0C, 0x00, 0x00, 0x00, 0x85.toByte(), seq, 0x05, 0x00, 0x00,
        0xB5.toByte(), 0x50, 0xA0.toByte(), 0x69
    )

    fun buildFrame(command: Int, payload: ByteArray = byteArrayOf(), seq: Byte = nextSeq()): ByteArray {
        val totalLen = 7 + payload.size
        val frame = ByteArray(HEADER_SIZE + payload.size)
        frame[0] = MAGIC
        frame[1] = (totalLen and 0xFF).toByte()
        frame[2] = 0x00
        frame[3] = 0x00
        // Little-endian uint16 command ID
        frame[4] = (command and 0xFF).toByte()
        frame[5] = ((command shr 8) and 0xFF).toByte()
        frame[6] = seq
        frame[7] = (payload.size and 0xFF).toByte()
        frame[8] = ((payload.size shr 8) and 0xFF).toByte()
        if (payload.isNotEmpty()) {
            System.arraycopy(payload, 0, frame, HEADER_SIZE, payload.size)
        }
        return frame
    }

    fun queryBattery(): ByteArray = buildFrame(CMD_BATTERY_QUERY)

    fun queryColorId(): ByteArray = buildFrame(CMD_COLOR_QUERY)

    fun queryAnc(): ByteArray = buildFrame(CMD_ANC_QUERY, byteArrayOf(0x01, 0x01))

    fun queryEq(): ByteArray = buildFrame(CMD_EQ_QUERY)

    fun queryMultiConnect(): ByteArray = buildFrame(CMD_MULTI_CONNECT_QUERY)

    fun queryCodecType(): ByteArray = buildFrame(CMD_CODEC_QUERY)

    fun queryKeyFunctions(): ByteArray = buildFrame(CMD_KEY_FUNC_QUERY)

    fun setFindEarbuds(ringing: Boolean): ByteArray =
        buildFrame(CMD_FIND_EARBUDS, byteArrayOf(if (ringing) 0x01 else 0x00))

    fun setKeyFunction(item: KeyFunctionItem): ByteArray = buildFrame(
        CMD_KEY_FUNC_SET,
        byteArrayOf(
            0x01,
            item.deviceType.toByte(),
            item.button.toByte(),
            item.buttonAction.toByte(),
            item.function.toByte()
        )
    )

    fun setFeatureSwitch(featureId: Int, enabled: Boolean): ByteArray =
        buildFrame(CMD_FEATURE_SWITCH, byteArrayOf(featureId.toByte(), if (enabled) 0x01 else 0x00))

    fun setLhdc(enabled: Boolean): ByteArray = buildFrame(
        CMD_HIGH_AUDIO_CODEC_SET,
        byteArrayOf(if (enabled) 0x08 else 0x00, if (enabled) 0x01 else 0x00, 0x00)
    )

    fun setGameSound(shooterEnabled: Boolean): ByteArray = buildFrame(
        CMD_GAME_SOUND_SET,
        byteArrayOf(if (shooterEnabled) 0x01 else 0x00, 0x01)
    )

    fun setAncBitmask(mask: Int): ByteArray = buildFrame(
        CMD_ANC_SET,
        byteArrayOf(0x01, 0x01, (mask and 0xFF).toByte(), ((mask shr 8) and 0xFF).toByte())
    )

    fun setAnc(mode: AncMode): ByteArray = setAncBitmask(mode.bitmask)

    fun setAncLevel(level: AncLevel): ByteArray = setAncBitmask(level.bitmask)

    fun setVocalEnhance(enabled: Boolean): ByteArray =
        setAncBitmask(if (enabled) 0x0200 else 0x0100)

    fun setEqPreset(presetIndex: Int): ByteArray =
        buildFrame(CMD_EQ_SET, byteArrayOf(presetIndex.toByte()))

    /**
     * Official HeyMelody HeadsetCoreService.N0 (cmd 1048 / 0x0418) custom 6-band EQ frame:
     *   [action, min(-6), max(+6), eqId, nameLen, nameUtf8..., bandCount(6), (freqLE(2B), db(1B)) * 6]
     */
    fun setCustomEq(
        eqId: Int,
        name: String,
        bands: List<Int>,
        action: Int = 1
    ): ByteArray {
        val freqs = intArrayOf(60, 250, 1000, 4000, 8000, 16000)
        val nameBytes = name.toByteArray(Charsets.UTF_8)
        val payload = ByteArray(5 + nameBytes.size + 1 + freqs.size * 3)
        payload[0] = action.toByte()
        payload[1] = (-6).toByte()
        payload[2] = 6.toByte()
        payload[3] = eqId.toByte()
        payload[4] = nameBytes.size.toByte()
        if (nameBytes.isNotEmpty()) {
            System.arraycopy(nameBytes, 0, payload, 5, nameBytes.size)
        }
        var offset = 5 + nameBytes.size
        payload[offset] = freqs.size.toByte()
        for (i in freqs.indices) {
            val f = freqs[i]
            payload[offset + 1] = (f and 0xFF).toByte()
            payload[offset + 2] = ((f shr 8) and 0xFF).toByte()
            offset += 3
            payload[offset] = bands.getOrElse(i) { 0 }.coerceIn(-6, 6).toByte()
        }
        return buildFrame(CMD_CUSTOM_EQ_SET, payload)
    }

    fun setSpatialMode(mode: SpatialMode): ByteArray =
        buildFrame(CMD_SPATIAL_V2_SET, byteArrayOf(mode.wireValue))

    fun parseFrame(raw: ByteArray): ParsedPacket? {
        if (raw.size < HEADER_SIZE || raw[0] != MAGIC) return null
        // Little-endian uint16 command ID
        val cmd = (raw[4].toInt() and 0xFF) or ((raw[5].toInt() and 0xFF) shl 8)
        val seq = raw[6]
        val payloadLen = (raw[7].toInt() and 0xFF) or ((raw[8].toInt() and 0xFF) shl 8)
        if (HEADER_SIZE + payloadLen > raw.size) return null
        val payload = raw.copyOfRange(HEADER_SIZE, HEADER_SIZE + payloadLen)

        return when (cmd) {
            CMD_AUTH_REQ -> ParsedPacket.AuthChallenge(seq)
            CMD_BATTERY_RESP -> parseBatteryPayload(payload)
            CMD_KEY_FUNC_RESP -> parseKeyFunctionsResp(payload)
            CMD_COLOR_RESP -> parseColorIdResp(payload)
            CMD_ANC_RESP -> parseAncQueryResp(payload)
            CMD_EQ_RESP -> parseEqQueryResp(payload)
            CMD_MULTI_CONNECT_RESP -> parseMultiConnectPayload(payload, skipStatus = true)
            CMD_CODEC_RESP -> parseCodecResp(payload)
            CMD_PUSH_EVENT -> parsePushEvent(payload)
            else -> ParsedPacket.Unknown(cmd, seq, payload)
        }
    }

    private fun parseKeyFunctionsResp(payload: ByteArray): ParsedPacket.KeyFunctions? {
        // 0x8108 response: [status=00, count, (deviceType, button, buttonAction, function) * count]
        if (payload.size < 2 || payload[0].toInt() != 0) return null
        val count = payload[1].toInt() and 0xFF
        val items = mutableListOf<KeyFunctionItem>()
        var idx = 2
        for (i in 0 until count) {
            if (idx + 4 > payload.size) break
            items.add(
                KeyFunctionItem(
                    deviceType = payload[idx].toInt() and 0xFF,
                    button = payload[idx + 1].toInt() and 0xFF,
                    buttonAction = payload[idx + 2].toInt() and 0xFF,
                    function = payload[idx + 3].toInt() and 0xFF
                )
            )
            idx += 4
        }
        return ParsedPacket.KeyFunctions(items)
    }

    private fun parseColorIdResp(payload: ByteArray): ParsedPacket.ColorId? {
        // HeyMelody PollCommandManager handleRecvEarBudsColorID (0x810B):
        //   payload[0] = status (0x00 = OK), payload[1] = 1-byte unsigned colorId
        if (payload.size >= 2 && payload[0].toInt() == 0) {
            return ParsedPacket.ColorId(payload[1].toInt() and 0xFF)
        }
        return null
    }

    private fun parseCodecResp(payload: ByteArray): ParsedPacket.CodecType? {
        // 0x8114 response: [status=00, codecType] (3 or 8 = LHDC, 0/1/2 = SBC/AAC)
        if (payload.size >= 2 && payload[0].toInt() == 0) {
            return ParsedPacket.CodecType(payload[1].toInt() and 0xFF)
        }
        return null
    }

    private fun parseEqQueryResp(payload: ByteArray): ParsedPacket.EqMode? {
        // 0x810F response: [status=00, eqModeType]
        if (payload.size >= 2 && payload[0].toInt() == 0) {
            return ParsedPacket.EqMode(payload[1].toInt() and 0xFF)
        }
        return null
    }

    /**
     * Verified real-time 0x0204 (wire: 04 02) push events from OPPO Enco X3:
     *   - payload[0] == 0x01: Battery push [01, count, (id, val)...]
     *   - payload[0] == 0x03: ANC mode push [03, 01, 01, maskLo, maskHi]
     *   - payload[0] == 0x06: Multi-Connect host list [06, count, entries...]
     */
    private fun parsePushEvent(payload: ByteArray): ParsedPacket? {
        if (payload.isEmpty()) return null
        return when (payload[0].toInt() and 0xFF) {
            0x01 -> parseBatteryPayload(payload)
            0x03 -> {
                if (payload.size >= 5) {
                    AncState.fromBitmask(payload[3].toInt(), payload[4].toInt())
                        ?.let { ParsedPacket.Anc(it) }
                } else null
            }
            0x06 -> parseMultiConnectPayload(payload, skipStatus = true)
            else -> null
        }
    }

    /**
     * Parses verified Enco X3 multi-connect host records:
     *   [tag/status, count, (mac[6], entryLen[1], connState[1], isCurrent[1], nameLen[1], utf8Name[nameLen])...]
     */
    private fun parseMultiConnectPayload(payload: ByteArray, skipStatus: Boolean): ParsedPacket.MultiConnect? {
        var idx = if (skipStatus) 2 else 1
        if (payload.size <= idx) return null
        val result = mutableListOf<ConnectedHostDevice>()
        while (idx + 10 <= payload.size) {
            val macBytes = payload.copyOfRange(idx, idx + 6)
            val entryLen = payload[idx + 6].toInt() and 0xFF
            val connState = payload[idx + 7].toInt() and 0xFF
            val isCurrent = (payload[idx + 8].toInt() and 0xFF) == 1
            val nameLen = payload[idx + 9].toInt() and 0xFF
            val nextIdx = idx + 7 + entryLen
            if (nameLen > 0 && idx + 10 + nameLen <= payload.size) {
                val mac = macBytes.joinToString(":") { "%02X".format(it) }
                val name = runCatching {
                    String(payload, idx + 10, nameLen, Charsets.UTF_8).trim()
                }.getOrDefault("")
                if (name.isNotBlank()) {
                    result.add(
                        ConnectedHostDevice(
                            mac = mac,
                            name = name,
                            connected = connState == 2,
                            isCurrent = isCurrent
                        )
                    )
                }
            }
            if (nextIdx <= idx) break
            idx = nextIdx
        }
        return ParsedPacket.MultiConnect(result)
    }

    private fun parseAncQueryResp(payload: ByteArray): ParsedPacket.Anc? {
        // 0x810C response: [status=00, type=01, maskLo, maskHi]
        if (payload.size >= 4 && payload[0].toInt() == 0) {
            return AncState.fromBitmask(payload[2].toInt(), payload[3].toInt())
                ?.let { ParsedPacket.Anc(it) }
        }
        return null
    }

    private fun parseBatteryPayload(payload: ByteArray): ParsedPacket.Battery? {
        if (payload.size < 4) return null
        val first = payload[0].toInt() and 0xFF
        val startOffset = if ((first == 0x00 || first == 0x01) && payload.size >= 4) 2 else 0
        var left: Int? = null
        var right: Int? = null
        var caseLevel: Int? = null
        var leftCharging = false
        var rightCharging = false
        var caseCharging = false

        var i = startOffset
        while (i + 1 < payload.size) {
            val type = payload[i].toInt() and 0xFF
            val rawVal = payload[i + 1].toInt() and 0xFF
            val level = rawVal and 0x7F
            val charging = (rawVal and 0x80) != 0
            val validLevel = if (level in 0..100) level else null
            when (type) {
                1 -> {
                    left = validLevel
                    leftCharging = charging && validLevel != null
                }
                2 -> {
                    right = validLevel
                    rightCharging = charging && validLevel != null
                }
                3 -> {
                    caseLevel = validLevel
                    caseCharging = charging && validLevel != null
                }
            }
            i += 2
        }

        if (left == null && right == null && caseLevel == null) return null
        return ParsedPacket.Battery(
            BatteryState(
                left = left,
                right = right,
                caseLevel = caseLevel,
                leftCharging = leftCharging,
                rightCharging = rightCharging,
                caseCharging = caseCharging
            )
        )
    }

    fun toHex(bytes: ByteArray): String =
        bytes.joinToString(" ") { "%02X".format(it) }
}
