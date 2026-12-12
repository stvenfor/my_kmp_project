package com.example.my_kmp_project.core.ble

/**
 * 固定容量字节环形缓冲。
 *
 * 用途：BLE notify 回调会以任意粒度到达（一次 1 字节也可能是 244 字节，还可能粘包），
 * 帧解码器需要一个可以「先看后取」的连续窗口。溢出策略是丢最旧字节并计数 ——
 * 蓝牙链路抖动时宁可丢老数据，也不能阻塞回调线程（回调线程卡住会拖垮整个 GATT 栈）。
 */
class ByteRingBuffer(val capacity: Int) {
    init {
        require(capacity > 0) { "capacity 必须为正数" }
    }

    private val buffer = ByteArray(capacity)
    private var head = 0
    private var count = 0

    /** 累计因溢出被丢弃的字节数。 */
    var droppedBytes: Long = 0L
        private set

    val size: Int get() = count

    val available: Int get() = capacity - count

    fun clear() {
        head = 0
        count = 0
    }

    fun write(src: ByteArray, offset: Int = 0, length: Int = src.size) {
        require(offset >= 0 && length >= 0 && offset + length <= src.size) {
            "写入越界：offset=$offset length=$length size=${src.size}"
        }
        if (length == 0) return
        if (length > capacity) {
            // 比整个缓冲还长：只保留最后 capacity 字节。
            droppedBytes += (length - capacity).toLong()
            clear()
            val from = offset + length - capacity
            append(src, from, capacity)
            return
        }
        val overflow = count + length - capacity
        if (overflow > 0) {
            head = (head + overflow) % capacity
            count -= overflow
            droppedBytes += overflow.toLong()
        }
        append(src, offset, length)
    }

    private fun append(src: ByteArray, offset: Int, length: Int) {
        var writeIndex = (head + count) % capacity
        for (i in 0 until length) {
            buffer[writeIndex] = src[offset + i]
            writeIndex++
            if (writeIndex == capacity) writeIndex = 0
        }
        count += length
    }

    /** 只读不消费；返回实际拷贝的字节数。 */
    fun peek(out: ByteArray, offset: Int = 0, length: Int = count): Int {
        val n = minOf(length, count, out.size - offset)
        if (n <= 0) return 0
        for (i in 0 until n) {
            out[offset + i] = buffer[(head + i) % capacity]
        }
        return n
    }

    /** 消费前 [n] 字节。 */
    fun discard(n: Int) {
        val actual = minOf(n, count)
        if (actual <= 0) return
        head = (head + actual) % capacity
        count -= actual
    }

    fun read(out: ByteArray, offset: Int = 0, length: Int = count): Int {
        val n = peek(out, offset, length)
        discard(n)
        return n
    }

    /** 返回 0..255；越界返回 -1。 */
    fun byteAt(index: Int): Int {
        if (index < 0 || index >= count) return -1
        return buffer[(head + index) % capacity].toInt() and 0xFF
    }

    fun toByteArray(): ByteArray {
        val out = ByteArray(count)
        peek(out)
        return out
    }
}
