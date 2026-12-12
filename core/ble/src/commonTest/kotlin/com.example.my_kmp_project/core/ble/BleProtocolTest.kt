package com.example.my_kmp_project.core.ble

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BleBytesTest {
    @Test
    fun crc16ModbusMatchesReferenceVector() {
        // CRC-16/MODBUS 标准向量："123456789" → 0x4B37
        assertEquals(0x4B37, Crc16.modbus("123456789".encodeToByteArray()))
    }

    @Test
    fun crc16RespectsRange() {
        val bytes = byteArrayOf(0x01, 0x02, 0x03, 0x04)
        assertEquals(Crc16.modbus(byteArrayOf(0x02, 0x03)), Crc16.modbus(bytes, offset = 1, length = 2))
    }

    @Test
    fun hexRoundTripAndTolerance() {
        val data = byteArrayOf(0xAA.toByte(), 0x55, 0x00, 0x7F, 0xFF.toByte())
        assertEquals("aa55007fff", BleHex.encode(data))
        assertContentEquals(data, BleHex.decodeOrNull("aa 55 00 7f ff"))
        assertContentEquals(data, BleHex.decodeOrNull("0xAA,0x55,0x00,0x7F,0xFF"))
        assertContentEquals(data, BleHex.decodeOrNull("AA:55:00:7F:FF"))
    }

    @Test
    fun hexDecodeRejectsOddOrIllegalInput() {
        assertNull(BleHex.decodeOrNull("abc"))
        assertNull(BleHex.decodeOrNull("zz"))
    }
}

class ByteRingBufferTest {
    @Test
    fun peekDoesNotConsume() {
        val buffer = ByteRingBuffer(8)
        buffer.write(byteArrayOf(1, 2, 3))
        val out = ByteArray(2)
        assertEquals(2, buffer.peek(out))
        assertContentEquals(byteArrayOf(1, 2), out)
        assertEquals(3, buffer.size)
    }

    @Test
    fun wrapsAroundWithoutLosingOrder() {
        val buffer = ByteRingBuffer(4)
        buffer.write(byteArrayOf(1, 2, 3))
        buffer.discard(2)
        buffer.write(byteArrayOf(4, 5, 6))
        assertContentEquals(byteArrayOf(3, 4, 5, 6), buffer.toByteArray())
    }

    @Test
    fun overflowDropsOldestBytes() {
        val buffer = ByteRingBuffer(4)
        buffer.write(byteArrayOf(1, 2, 3, 4))
        buffer.write(byteArrayOf(5, 6))
        assertContentEquals(byteArrayOf(3, 4, 5, 6), buffer.toByteArray())
        assertEquals(2L, buffer.droppedBytes)
    }

    @Test
    fun writeLongerThanCapacityKeepsTail() {
        val buffer = ByteRingBuffer(3)
        buffer.write(byteArrayOf(1, 2, 3, 4, 5))
        assertContentEquals(byteArrayOf(3, 4, 5), buffer.toByteArray())
        assertEquals(2L, buffer.droppedBytes)
    }
}

class FrameCodecTest {
    @Test
    fun encodeThenDecodeSingleFrame() {
        val payload = byteArrayOf(0x10, 0x20, 0x30)
        val raw = FrameCodec.encode(command = 0x10, sequence = 7, payload = payload)
        assertEquals(BleFrameSpec.HEADER_SIZE + payload.size + BleFrameSpec.CRC_SIZE, raw.size)
        val decoder = FrameDecoder()
        val frames = decoder.feed(raw, nowMs = 0)
        assertEquals(1, frames.size)
        assertEquals(0x10, frames[0].command)
        assertEquals(7, frames[0].sequence)
        assertContentEquals(payload, frames[0].payload)
    }

    @Test
    fun byteByByteFeedReassemblesHalfFrame() {
        val raw = FrameCodec.encode(command = 0x20, sequence = 1, payload = ByteArray(32) { it.toByte() })
        val decoder = FrameDecoder()
        var frames = emptyList<BleFrame>()
        for (byte in raw) {
            frames = frames + decoder.feed(byteArrayOf(byte), nowMs = 0)
        }
        assertEquals(1, frames.size)
        assertContentEquals(ByteArray(32) { it.toByte() }, frames[0].payload)
    }

    @Test
    fun stickyFramesAreSplitApart() {
        val first = FrameCodec.encode(command = 0x01, sequence = 1, payload = byteArrayOf(1))
        val second = FrameCodec.encode(command = 0x02, sequence = 2, payload = byteArrayOf(2, 3))
        val merged = first + second
        val frames = FrameDecoder().feed(merged, nowMs = 0)
        assertEquals(2, frames.size)
        assertEquals(0x01, frames[0].command)
        assertEquals(0x02, frames[1].command)
    }

    @Test
    fun corruptedCrcIsCountedAndSkipped() {
        val raw = FrameCodec.encode(command = 0x30, sequence = 3, payload = byteArrayOf(9, 9))
        raw[raw.size - 1] = (raw[raw.size - 1].toInt() xor 0xFF).toByte()
        val decoder = FrameDecoder()
        val frames = decoder.feed(raw, nowMs = 0)
        assertTrue(frames.isEmpty())
        assertTrue(decoder.crcErrors >= 1)
    }

    @Test
    fun noisyPrefixIsResynchronised() {
        val noisy = byteArrayOf(0x00, 0x11, 0x22)
        val raw = FrameCodec.encode(command = 0x44, sequence = 4, payload = byteArrayOf(7))
        val frames = FrameDecoder().feed(noisy + raw, nowMs = 0)
        assertEquals(1, frames.size)
        assertEquals(0x44, frames[0].command)
    }

    @Test
    fun halfFrameTimesOut() {
        val raw = FrameCodec.encode(command = 0x55, sequence = 5, payload = ByteArray(16))
        val decoder = FrameDecoder(halfFrameTimeoutMs = 500)
        decoder.feed(raw.copyOfRange(0, 8), nowMs = 1_000)
        assertTrue(!decoder.pollHalfFrameTimeout(1_400))
        assertTrue(decoder.pollHalfFrameTimeout(1_600))
        assertEquals(1, decoder.halfFrameTimeouts)
    }

    @Test
    fun resetDropsResidualBytes() {
        val decoder = FrameDecoder()
        decoder.feed(byteArrayOf(0xAA.toByte(), 0x55, 0x01), nowMs = 0)
        decoder.reset()
        val frames = decoder.feed(FrameCodec.encode(0x60, 6, byteArrayOf(1)), nowMs = 0)
        assertEquals(1, frames.size)
    }
}

class FragmentCodecTest {
    @Test
    fun splitProducesExpectedChunkCount() {
        val payload = ByteArray(10) { it.toByte() }
        val fragments = FragmentCodec.split(messageId = 0x1234, payload = payload, chunkSize = 4)
        assertEquals(3, fragments.size)
        assertEquals(4, FragmentCodec.parse(fragments[0])!!.chunk.size)
        assertEquals(2, FragmentCodec.parse(fragments[2])!!.chunk.size)
    }

    @Test
    fun outOfOrderFragmentsAreReassembled() {
        val payload = ByteArray(9) { (it + 1).toByte() }
        val fragments = FragmentCodec.split(42, payload, 3).map { FragmentCodec.parse(it)!! }
        val assembler = FragmentAssembler()
        assertNull(assembler.accept(fragments[2], nowMs = 0))
        assertNull(assembler.accept(fragments[0], nowMs = 10))
        val complete = assembler.accept(fragments[1], nowMs = 20)
        assertContentEquals(payload, complete)
        assertEquals(1, assembler.completedCount)
    }

    @Test
    fun duplicateFragmentIsIgnored() {
        val payload = ByteArray(6) { it.toByte() }
        val fragments = FragmentCodec.split(7, payload, 3).map { FragmentCodec.parse(it)!! }
        val assembler = FragmentAssembler()
        assembler.accept(fragments[0], nowMs = 0)
        assertNull(assembler.accept(fragments[0], nowMs = 1))
        val assembled = assembler.accept(fragments[1], nowMs = 2)
        assertContentEquals(payload, assembled)
        assertEquals(0, assembler.pendingCount)
        assertEquals(1, assembler.completedCount)
    }

    @Test
    fun missingFragmentTimesOutAndIsDropped() {
        val fragments = FragmentCodec.split(9, ByteArray(9), 3).map { FragmentCodec.parse(it)!! }
        val assembler = FragmentAssembler(timeoutMs = 2_000)
        assembler.accept(fragments[0], nowMs = 0)
        assertEquals(0, assembler.pollTimeouts(1_000))
        assertEquals(1, assembler.pollTimeouts(2_000))
        assertEquals(1, assembler.droppedCount)
    }

    @Test
    fun emptyPayloadBecomesSingleFragment() {
        val fragments = FragmentCodec.split(1, ByteArray(0), 20)
        assertEquals(1, fragments.size)
        val slice = FragmentCodec.parse(fragments[0])!!
        assertEquals(1, slice.total)
        assertEquals(0, slice.chunk.size)
        assertContentEquals(ByteArray(0), FragmentAssembler().accept(slice, nowMs = 0))
    }
}
