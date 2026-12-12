package com.example.my_kmp_project.core.ble

/** hex / 小端整数读写：调试页、单测、帧编解码共用。 */

object BleHex {
    private const val DIGITS = "0123456789abcdef"

    fun encode(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val out = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            out.append(DIGITS[v ushr 4]).append(DIGITS[v and 0x0F])
        }
        return out.toString()
    }

    /** 每字节之间加空格，便于人眼核对帧结构。 */
    fun encodeSpaced(bytes: ByteArray): String = bytes.joinToString(" ") { b ->
        val v = b.toInt() and 0xFF
        "" + DIGITS[v ushr 4] + DIGITS[v and 0x0F]
    }

    /** 允许空格 / 换行 / `0x` 前缀 / 逗号；非法字符返回 null。 */
    fun decodeOrNull(text: String): ByteArray? {
        val cleaned = StringBuilder()
        var i = 0
        val raw = text.trim()
        while (i < raw.length) {
            val c = raw[i]
            when {
                c.isWhitespace() || c == ',' || c == '-' || c == ':' -> i++
                c == '0' && i + 1 < raw.length && (raw[i + 1] == 'x' || raw[i + 1] == 'X') -> i += 2
                else -> {
                    cleaned.append(c)
                    i++
                }
            }
        }
        if (cleaned.length % 2 != 0) return null
        val out = ByteArray(cleaned.length / 2)
        for (idx in out.indices) {
            val high = digitOrNull(cleaned[idx * 2]) ?: return null
            val low = digitOrNull(cleaned[idx * 2 + 1]) ?: return null
            out[idx] = ((high shl 4) or low).toByte()
        }
        return out
    }

    private fun digitOrNull(c: Char): Int? = when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> c - 'a' + 10
        in 'A'..'F' -> c - 'A' + 10
        else -> null
    }
}

/** CRC16/MODBUS：多项式 0xA001（反射），初值 0xFFFF。设备固件同款。 */
object Crc16 {
    fun modbus(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size - offset): Int {
        require(offset >= 0 && length >= 0 && offset + length <= bytes.size) {
            "CRC 区间越界：offset=$offset length=$length size=${bytes.size}"
        }
        var crc = 0xFFFF
        for (i in offset until offset + length) {
            crc = crc xor (bytes[i].toInt() and 0xFF)
            repeat(8) {
                crc = if ((crc and 0x0001) != 0) {
                    (crc ushr 1) xor 0xA001
                } else {
                    crc ushr 1
                }
            }
        }
        return crc and 0xFFFF
    }
}

fun ByteArray.readUInt16Le(offset: Int): Int =
    (this[offset].toInt() and 0xFF) or ((this[offset + 1].toInt() and 0xFF) shl 8)

fun ByteArray.writeUInt16Le(value: Int, offset: Int) {
    this[offset] = (value and 0xFF).toByte()
    this[offset + 1] = ((value ushr 8) and 0xFF).toByte()
}
