package com.example.my_kmp_project.core.ble

/**
 * 帧格式（与固件约定，全部小端）：
 *
 * ```
 * SOF(0xAA 0x55) | VER(1) | CMD(1) | SEQ(1) | LEN(2) | PAYLOAD(LEN) | CRC16/MODBUS(2)
 * ```
 *
 * CRC 覆盖 `VER..PAYLOAD`（不含 SOF，不含 CRC 自身）。
 * [BleFrameSpec.CMD_FRAGMENT] 帧的 payload 是分片头 + 数据块，见 [FragmentCodec]。
 */
object BleFrameSpec {
    const val SOF0: Int = 0xAA
    const val SOF1: Int = 0x55
    const val HEADER_SIZE: Int = 7
    const val CRC_SIZE: Int = 2
    const val VERSION: Int = 1

    /** 分片承载帧。 */
    const val CMD_FRAGMENT: Int = 0x01
    const val CMD_PING: Int = 0x02
    const val CMD_PONG: Int = 0x82

    /** 单帧 payload 上限，超出视为脏数据（防止 LEN 字段被噪声打乱后吃掉整条链路）。 */
    const val MAX_PAYLOAD: Int = 4096

    /** 不含 SOF 的固定开销：VER/CMD/SEQ/LEN + CRC。 */
    const val OVERHEAD: Int = HEADER_SIZE - 2 + CRC_SIZE
}

data class BleFrame(
    val version: Int,
    val command: Int,
    val sequence: Int,
    val payload: ByteArray,
) {
    override fun toString(): String =
        "BleFrame(v=$version, cmd=0x${BleHex.encode(byteArrayOf(command.toByte()))}, seq=$sequence, len=${payload.size})"
}

object FrameCodec {
    fun encode(
        command: Int,
        sequence: Int,
        payload: ByteArray,
        version: Int = BleFrameSpec.VERSION,
    ): ByteArray {
        require(payload.size <= BleFrameSpec.MAX_PAYLOAD) { "payload 超长：${payload.size}" }
        val total = BleFrameSpec.HEADER_SIZE + payload.size + BleFrameSpec.CRC_SIZE
        val out = ByteArray(total)
        out[0] = BleFrameSpec.SOF0.toByte()
        out[1] = BleFrameSpec.SOF1.toByte()
        out[2] = version.toByte()
        out[3] = command.toByte()
        out[4] = sequence.toByte()
        out.writeUInt16Le(payload.size, 5)
        payload.copyInto(out, BleFrameSpec.HEADER_SIZE)
        val crc = Crc16.modbus(out, 2, BleFrameSpec.HEADER_SIZE - 2 + payload.size)
        out.writeUInt16Le(crc, BleFrameSpec.HEADER_SIZE + payload.size)
        return out
    }
}

/**
 * 有状态帧解码器：吃任意粒度的字节流，吐出完整帧。
 *
 * 处理四类脏数据：
 * 1. 半包 —— 数据不够一帧时留在环形缓冲里，等下一包；超时（默认 500ms）整段丢弃并重同步。
 * 2. 粘包 —— 一次喂进来的字节里可能有多帧，循环解析直到凑不满。
 * 3. CRC 错 —— 记一次 [crcErrors]，丢 1 字节重新找 SOF（不整段清空，避免连带丢掉后续好帧）。
 * 4. 超长 LEN —— 视为脏数据，同样丢 1 字节重同步。
 */
class FrameDecoder(
    private val maxPayload: Int = BleFrameSpec.MAX_PAYLOAD,
    private val halfFrameTimeoutMs: Long = 500,
    capacity: Int = maxPayload + BleFrameSpec.HEADER_SIZE + BleFrameSpec.CRC_SIZE + 16,
) {
    private val buffer = ByteRingBuffer(capacity)
    private val header = ByteArray(BleFrameSpec.HEADER_SIZE)
    private var pendingSinceMs = 0L

    var crcErrors: Int = 0
        private set

    /** 因找不到 SOF 或 CRC 错被跳过的字节数。 */
    var skippedBytes: Long = 0L
        private set

    var halfFrameTimeouts: Int = 0
        private set

    fun feed(bytes: ByteArray, nowMs: Long): List<BleFrame> {
        if (bytes.isEmpty()) return emptyList()
        buffer.write(bytes)
        val frames = ArrayList<BleFrame>(2)
        while (true) {
            val sof = indexOfSof()
            if (sof < 0) {
                // 没有完整 SOF：末尾若是 SOF0 就先留着，可能是被切断的帧头。
                val keep = if (buffer.size > 0 && buffer.byteAt(buffer.size - 1) == BleFrameSpec.SOF0) 1 else 0
                val drop = buffer.size - keep
                if (drop > 0) {
                    buffer.discard(drop)
                    skippedBytes += drop.toLong()
                }
                pendingSinceMs = 0L
                break
            }
            if (sof > 0) {
                buffer.discard(sof)
                skippedBytes += sof.toLong()
            }
            if (buffer.size < BleFrameSpec.HEADER_SIZE) {
                markPending(nowMs)
                break
            }
            buffer.peek(header, 0, BleFrameSpec.HEADER_SIZE)
            val payloadLength = header.readUInt16Le(5)
            if (payloadLength > maxPayload) {
                // 长度不可信：丢掉这个 SOF，继续往后找。
                buffer.discard(1)
                skippedBytes += 1
                continue
            }
            val total = BleFrameSpec.HEADER_SIZE + payloadLength + BleFrameSpec.CRC_SIZE
            if (buffer.size < total) {
                markPending(nowMs)
                break
            }
            val raw = ByteArray(total)
            buffer.peek(raw, 0, total)
            val expectedCrc = raw.readUInt16Le(total - BleFrameSpec.CRC_SIZE)
            val actualCrc = Crc16.modbus(raw, 2, BleFrameSpec.HEADER_SIZE - 2 + payloadLength)
            if (expectedCrc != actualCrc) {
                crcErrors++
                buffer.discard(1)
                skippedBytes += 1
                continue
            }
            frames += BleFrame(
                version = raw[2].toInt() and 0xFF,
                command = raw[3].toInt() and 0xFF,
                sequence = raw[4].toInt() and 0xFF,
                payload = raw.copyOfRange(BleFrameSpec.HEADER_SIZE, BleFrameSpec.HEADER_SIZE + payloadLength),
            )
            buffer.discard(total)
            pendingSinceMs = 0L
        }
        return frames
    }

    /** 半包超时轮询：超时清空缓冲并返回 true（调用方负责记日志/埋点）。 */
    fun pollHalfFrameTimeout(nowMs: Long): Boolean {
        if (pendingSinceMs == 0L) return false
        if (nowMs - pendingSinceMs < halfFrameTimeoutMs) return false
        halfFrameTimeouts++
        skippedBytes += buffer.size.toLong()
        buffer.clear()
        pendingSinceMs = 0L
        return true
    }

    /** 重连后必须清空：旧连接残留的半帧会污染新连接的字节流。 */
    fun reset() {
        buffer.clear()
        pendingSinceMs = 0L
    }

    private fun markPending(nowMs: Long) {
        if (buffer.size > 0 && pendingSinceMs == 0L) pendingSinceMs = nowMs
    }

    private fun indexOfSof(): Int {
        var i = 0
        while (i + 1 < buffer.size) {
            if (buffer.byteAt(i) == BleFrameSpec.SOF0 && buffer.byteAt(i + 1) == BleFrameSpec.SOF1) return i
            i++
        }
        return -1
    }
}
