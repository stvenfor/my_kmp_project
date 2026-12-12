package com.example.my_kmp_project.core.ble

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

class ReconnectPolicyTest {
    private val config = BleSessionConfig()

    @Test
    fun backoffDoublesUntilCap() {
        val delays = (1..8).map { base(config, it) }
        assertEquals(listOf(200L, 400L, 800L, 1_600L, 3_200L, 6_400L, 8_000L, 8_000L), delays)
    }

    @Test
    fun jitterStaysWithinTwentyPercent() {
        for (attempt in 1..7) {
            val base = base(config, attempt)
            repeat(20) { seed ->
                val value = ReconnectPolicy.delayMs(attempt, config, Random(seed))
                val low = (base * 0.8).toLong()
                val high = (base * 1.2).toLong()
                assertTrue(value in low..high, "attempt=$attempt value=$value 不在 [$low,$high]")
            }
        }
    }

    @Test
    fun zeroJitterIsExact() {
        val deterministic = config.copy(reconnectJitterRatio = 0.0)
        assertEquals(1_600L, ReconnectPolicy.delayMs(4, deterministic))
    }

    private fun base(config: BleSessionConfig, attempt: Int): Long {
        val exponent = (attempt - 1).coerceIn(0, 16)
        return (config.reconnectBaseDelayMs shl exponent).coerceAtMost(config.reconnectMaxDelayMs)
    }
}

class CommandQueueTest {
    @Test
    fun commandsRunSerially() = runBlocking {
        val queue = CommandQueue()
        var inFlight = 0
        var maxInFlight = 0
        val results = (1..4).map { index ->
            async {
                queue.run("op-$index") {
                    inFlight++
                    maxInFlight = maxOf(maxInFlight, inFlight)
                    delay(10)
                    inFlight--
                    BleResult.Ok(index)
                }
            }
        }.awaitAll()

        assertEquals(1, maxInFlight, "并发进入临界区：$maxInFlight")
        assertEquals(listOf(1, 2, 3, 4), results.mapNotNull { it.valueOrNull() }.sorted())
        assertEquals(0, queue.pending.value)
        assertEquals(4L, queue.executedCount)
    }

    @Test
    fun timeoutIsReportedAsFailure() = runBlocking {
        val queue = CommandQueue(defaultTimeoutMs = 50)
        val result = queue.run("slow") {
            delay(200)
            BleResult.Ok(Unit)
        }
        assertEquals(BleFailureCode.Timeout, result.failureOrNull()?.code)
        assertEquals(1L, queue.timeoutCount)
    }

    @Test
    fun thrownExceptionBecomesIoFailure() = runBlocking {
        val queue = CommandQueue()
        val result = queue.run<Unit>("boom") {
            error("模拟 GATT 异常")
        }
        assertEquals(BleFailureCode.Io, result.failureOrNull()?.code)
    }
}
