package com.example.my_kmp_project.core.ble

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * BLE 命令串行队列。
 *
 * Android 的 GATT 栈是「一次只能有一个未完成操作」的模型：并发 read/write 会静默丢操作，
 * 表现为偶发超时甚至写坏特征值。所有读写都过这里，保证串行 + 单条超时 + 统一失败语义。
 */
class CommandQueue(
    private val defaultTimeoutMs: Long = 2_000,
) {
    private val mutex = Mutex()
    private val _pending = MutableStateFlow(0)

    /** 排队中（含正在执行）的命令数，调试页直接展示。 */
    val pending: StateFlow<Int> = _pending.asStateFlow()

    var executedCount: Long = 0
        private set

    var timeoutCount: Long = 0
        private set

    /** 最近一次失败原因，调试页展示用。 */
    var lastFailure: BleFailure? = null
        private set

    suspend fun <T : Any> run(
        label: String,
        timeoutMs: Long = defaultTimeoutMs,
        block: suspend () -> BleResult<T>,
    ): BleResult<T> {
        _pending.update { it + 1 }
        try {
            return mutex.withLock {
                val outcome = withTimeoutOrNull(timeoutMs) { block() }
                if (outcome == null) {
                    timeoutCount++
                    val failure = BleFailure(BleFailureCode.Timeout, "命令超时：$label（${timeoutMs}ms）")
                    lastFailure = failure
                    BleResult.Err(failure)
                } else {
                    if (outcome is BleResult.Err) lastFailure = outcome.failure
                    outcome
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            val failure = BleFailure(BleFailureCode.Io, "$label 异常：${t.message}")
            lastFailure = failure
            return BleResult.Err(failure)
        } finally {
            _pending.update { it - 1 }
            executedCount++
        }
    }

    /** 重连后重置统计（队列本身没有积压任务，Mutex 自然释放）。 */
    fun resetStats() {
        executedCount = 0
        timeoutCount = 0
        lastFailure = null
    }
}
