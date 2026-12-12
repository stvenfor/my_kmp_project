package com.example.my_kmp_project.core.ble

/**
 * 分片协议（承载在 [BleFrameSpec.CMD_FRAGMENT] 帧里）。
 *
 * 分片 payload = `msgId(2,LE) | index(1) | total(1) | chunk(n)`。
 *
 * - 设备上行：长报文按 MTU 切片，序号连续但可能乱序到达（不同 notify 回调批次），
 *   重组器按 index 落位、重复包丢弃、超时丢弃整条消息。
 * - 手机下行：见 [FragmentCodec.split]。
 */
data class FragmentSlice(
    val messageId: Int,
    val index: Int,
    val total: Int,
    val chunk: ByteArray,
)

object FragmentCodec {
    const val HEADER_SIZE: Int = 4

    const val MAX_CHUNKS: Int = 255

    /** 切成可直接塞进 CMD_FRAGMENT 帧 payload 的分片（已带 4 字节分片头）。 */
    fun split(messageId: Int, payload: ByteArray, chunkSize: Int): List<ByteArray> {
        require(chunkSize > 0) { "chunkSize 必须为正数" }
        val chunks = if (payload.isEmpty()) {
            1
        } else {
            (payload.size + chunkSize - 1) / chunkSize
        }
        require(chunks <= MAX_CHUNKS) { "分片数超过 $MAX_CHUNKS：需要 $chunks 片" }
        return (0 until chunks).map { index ->
            val from = index * chunkSize
            val to = minOf(payload.size, from + chunkSize)
            val chunk = if (from < to) payload.copyOfRange(from, to) else ByteArray(0)
            pack(messageId, index, chunks, chunk)
        }
    }

    fun pack(messageId: Int, index: Int, total: Int, chunk: ByteArray): ByteArray {
        val out = ByteArray(HEADER_SIZE + chunk.size)
        out.writeUInt16Le(messageId and 0xFFFF, 0)
        out[2] = index.toByte()
        out[3] = total.toByte()
        chunk.copyInto(out, HEADER_SIZE)
        return out
    }

    fun parse(payload: ByteArray): FragmentSlice? {
        if (payload.size < HEADER_SIZE) return null
        val total = payload[3].toInt() and 0xFF
        val index = payload[2].toInt() and 0xFF
        if (total == 0 || index >= total) return null
        return FragmentSlice(
            messageId = payload.readUInt16Le(0),
            index = index,
            total = total,
            chunk = payload.copyOfRange(HEADER_SIZE, payload.size),
        )
    }
}

/**
 * 乱序 / 重复 / 半途丢包都能收敛的重组器。
 *
 * 完成条件：某条消息的全部 index 到齐。任何一片超时未到齐 → 整条丢弃并计数，
 * 让上层按「消息级」重试，而不是让残缺数据流进业务解析。
 */
class FragmentAssembler(
    private val timeoutMs: Long = 2_000,
    private val maxMessageSize: Int = 64 * 1024,
    private val maxPendingMessages: Int = 4,
) {
    private class Pending(
        val total: Int,
        val startedAtMs: Long,
        val chunks: Array<ByteArray?>,
        var receivedCount: Int,
        var receivedBytes: Int,
    )

    private val pending = HashMap<Int, Pending>()

    var completedCount: Int = 0
        private set

    var droppedCount: Int = 0
        private set

    fun accept(slice: FragmentSlice, nowMs: Long): ByteArray? {
        if (slice.total > FragmentCodec.MAX_CHUNKS) {
            droppedCount++
            return null
        }
        var entry = pending[slice.messageId]
        if (entry != null && entry.total != slice.total) {
            // 同一 msgId 换了分片总数：旧的一定残缺，直接重建。
            pending.remove(slice.messageId)
            droppedCount++
            entry = null
        }
        if (entry == null) {
            if (pending.size >= maxPendingMessages) {
                dropOldest()
            }
            entry = Pending(slice.total, nowMs, arrayOfNulls(slice.total), 0, 0)
            pending[slice.messageId] = entry
        }
        if (entry.chunks[slice.index] != null) {
            // 重复分片：丢弃，避免把 receivedBytes 算重。
            return null
        }
        if (entry.receivedBytes + slice.chunk.size > maxMessageSize) {
            pending.remove(slice.messageId)
            droppedCount++
            return null
        }
        entry.chunks[slice.index] = slice.chunk
        entry.receivedCount++
        entry.receivedBytes += slice.chunk.size
        if (entry.receivedCount < entry.total) return null

        pending.remove(slice.messageId)
        val assembled = ByteArray(entry.receivedBytes)
        var offset = 0
        for (chunk in entry.chunks) {
            val part = chunk ?: continue
            part.copyInto(assembled, offset)
            offset += part.size
        }
        completedCount++
        return assembled
    }

    /** 超时清理，返回被丢弃的消息条数。 */
    fun pollTimeouts(nowMs: Long): Int {
        if (pending.isEmpty()) return 0
        val expired = pending.filterValues { nowMs - it.startedAtMs >= timeoutMs }.keys
        if (expired.isEmpty()) return 0
        expired.forEach { pending.remove(it) }
        droppedCount += expired.size
        return expired.size
    }

    fun reset() {
        pending.clear()
    }

    val pendingCount: Int get() = pending.size

    private fun dropOldest() {
        val oldest = pending.minByOrNull { it.value.startedAtMs } ?: return
        pending.remove(oldest.key)
        droppedCount++
    }
}
