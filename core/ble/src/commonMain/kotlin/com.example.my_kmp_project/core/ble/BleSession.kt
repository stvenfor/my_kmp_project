package com.example.my_kmp_project.core.ble

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.TimeSource

/**
 * 会话层：把「传输层能力」编排成可靠的业务通道。
 *
 * 负责四件事：
 * 1. 连接状态机 —— Idle/Scanning → Connecting → Discovering → Ready；失败进 Backoff（指数退避 + 抖动）。
 * 2. 掉线自愈 —— 心跳 3 次无 PONG 判掉线，重连后**重新** discoverServices / 重开 notify / 恢复队列 / 清空解码器。
 * 3. 收发管道 —— 下行分片 + 串行队列；上行粘包/半包解帧 + 分片乱序重组。
 * 4. 前后台 —— 后台把心跳周期放宽到 10s，回前台立即补一次 PING。
 *
 * 所有时序常量在 [BleSessionConfig]，调试页可以现改；纯逻辑部分（退避、分片、解帧）都有单测。
 */
class BleSession(
    private val transport: BleTransport = createBleTransport(),
    private val profile: BleGattProfile = BleGattProfile(),
    private val config: BleSessionConfig = BleSessionConfig(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val startedAt = TimeSource.Monotonic.markNow()
    private val queue = CommandQueue(config.commandTimeoutMs)
    private val decoder = FrameDecoder(halfFrameTimeoutMs = config.halfFrameTimeoutMs)
    private val assembler = FragmentAssembler(timeoutMs = config.reassemblyTimeoutMs)
    private val sequenceCounter = atomic(0)
    private val messageIdCounter = atomic(0)

    private var mtu = BleSessionConfig.DEFAULT_MTU
    private var connectionJob: Job? = null
    private var heartbeatJob: Job? = null
    private var tickerJob: Job? = null
    private var targetAddress: String? = null
    private var reconnectAttempt = 0
    private var pongReceived = false
    private var foreground = true
    private var closed = false

    private val _state = MutableStateFlow(BleSessionState())
    val state: StateFlow<BleSessionState> = _state.asStateFlow()

    private val _devices = MutableStateFlow<List<BleDeviceInfo>>(emptyList())
    val devices: StateFlow<List<BleDeviceInfo>> = _devices.asStateFlow()

    private val _logs = MutableStateFlow<List<BleLogLine>>(emptyList())
    val logs: StateFlow<List<BleLogLine>> = _logs.asStateFlow()

    private val _messages = MutableSharedFlow<BleMessage>(extraBufferCapacity = 64)
    val messages: SharedFlow<BleMessage> = _messages.asSharedFlow()

    /** 排队中的 GATT 命令数（调试页展示）。 */
    val pendingCommands: StateFlow<Int> = queue.pending

    val decoderCrcErrors: Int get() = decoder.crcErrors
    val halfFrameTimeouts: Int get() = decoder.halfFrameTimeouts
    val droppedFragments: Int get() = assembler.droppedCount

    private val eventJob: Job = scope.launch {
        transport.events.collect { event -> onTransportEvent(event) }
    }

    // ---------------------------------------------------------------- 对外操作

    fun capability(): BleCapability = transport.capability()

    fun startScan(serviceUuids: Set<String> = emptySet()) {
        if (closed) return
        scope.launch {
            _devices.value = emptyList()
            updateState(BleConnectionState.Scanning, address = null, detail = "正在扫描…")
            when (val result = transport.startScan(serviceUuids)) {
                is BleResult.Ok -> log(BleLogLevel.Info, "开始扫描")
                is BleResult.Err -> {
                    log(BleLogLevel.Error, "扫描失败：${result.failure.message}")
                    updateState(BleConnectionState.Failed, detail = result.failure.message)
                }
            }
        }
    }

    fun stopScan() {
        scope.launch {
            transport.stopScan()
            if (_state.value.state == BleConnectionState.Scanning) {
                updateState(BleConnectionState.Idle, address = null, detail = "扫描已停止")
            }
        }
    }

    /** 连接（自动重连由内部状态机接管；成功后进入 Ready）。 */
    fun connect(address: String) {
        if (closed) return
        targetAddress = address
        reconnectAttempt = 0
        // 连接期间继续扫描会白白占射频，先停掉。
        scope.launch { runCatching { transport.stopScan() } }
        launchConnectionLoop()
    }

    /** 用户主动断开：不触发自动重连。 */
    fun disconnect(reason: String? = null) {
        targetAddress = null
        connectionJob?.cancel()
        connectionJob = null
        stopHeartbeat()
        stopTicker()
        scope.launch {
            transport.stopScan()
            transport.disconnect()
            updateState(BleConnectionState.Idle, address = null, detail = reason ?: "已主动断开")
            log(BleLogLevel.Info, "主动断开连接${reason?.let { "：$it" } ?: ""}")
        }
    }

    suspend fun ensurePermissions(): BleResult<Unit> {
        val result = transport.ensurePermissions()
        if (result is BleResult.Err) log(BleLogLevel.Warn, "权限申请失败：${result.failure.message}")
        return result
    }

    /**
     * 发送一条业务命令。payload 超过当前 MTU 可承载的长度时自动分片。
     * 心跳 / PONG 由会话内部处理，业务侧不用关心。
     */
    suspend fun send(command: Int, payload: ByteArray = ByteArray(0), fragmented: Boolean = true): BleResult<Unit> {
        if (_state.value.state != BleConnectionState.Ready) {
            return BleResult.failure(
                BleFailureCode.GattNotReady,
                "当前状态 ${_state.value.state}，不能发送",
            )
        }
        val frames = buildFrames(command, payload, fragmented)
        val result = queue.run("send-0x${command.toString(16)}") {
            var failure: BleFailure? = null
            for (frame in frames) {
                when (val written = transport.write(profile.writeCharacteristicUuid, frame, withResponse = false)) {
                    is BleResult.Ok -> Unit
                    is BleResult.Err -> {
                        failure = written.failure
                        break
                    }
                }
            }
            if (failure == null) BleResult.Ok(Unit) else BleResult.Err(failure)
        }
        if (result is BleResult.Err) log(BleLogLevel.Warn, "发送失败：${result.failure.message}")
        return result
    }

    /** 发 PING（调试页按钮也用它验证链路）。 */
    suspend fun sendPing(): BleResult<Unit> = send(BleFrameSpec.CMD_PING, ByteArray(0), fragmented = false)

    /** 直接读一次特征值（默认读 notify 特征，部分固件也支持读）。 */
    suspend fun readCharacteristic(uuid: String = profile.notifyCharacteristicUuid): BleResult<ByteArray> {
        val result = queue.run("read") { transport.read(uuid) }
        when (result) {
            is BleResult.Ok -> log(BleLogLevel.Info, "读取 ${BleHex.encode(result.value)}")
            is BleResult.Err -> log(BleLogLevel.Warn, "读取失败：${result.failure.message}")
        }
        return result
    }

    /** 写一段裸字节（调试页手填 hex 用），超过 MTU 自动按 GATT 分片由传输层处理。 */
    suspend fun writeRaw(data: ByteArray, withResponse: Boolean = false): BleResult<Unit> =
        queue.run("write-raw") { transport.write(profile.writeCharacteristicUuid, data, withResponse) }

    /** 前后台切换：后台放宽心跳，回前台立即补一次 PING。 */
    fun setForeground(value: Boolean) {
        if (foreground == value) return
        foreground = value
        if (value) {
            log(BleLogLevel.Info, "回到前台：立即补发心跳")
            if (_state.value.state == BleConnectionState.Ready) {
                scope.launch { sendPing() }
            }
        } else {
            log(BleLogLevel.Info, "切到后台：心跳周期放宽至 ${config.backgroundHeartbeatIntervalMs}ms")
        }
    }

    fun refreshCapabilityLog() {
        val capability = transport.capability()
        log(
            BleLogLevel.Info,
            "平台 ${capability.platform}：${capability.state}${capability.reason?.let { "（$it）" } ?: ""}",
        )
    }

    fun close() {
        closed = true
        targetAddress = null
        stopHeartbeat()
        stopTicker()
        connectionJob?.cancel()
        connectionJob = null
        eventJob.cancel()
        transport.close()
        scope.cancel()
    }

    // ---------------------------------------------------------------- 连接状态机

    private fun launchConnectionLoop() {
        connectionJob?.cancel()
        connectionJob = scope.launch {
            var windowStartMs = nowMs()
            while (!closed) {
                val address = targetAddress ?: return@launch
                val attempt = attemptConnection(address)
                if (attempt is BleResult.Ok) {
                    reconnectAttempt = 0
                    return@launch
                }
                val failure = (attempt as BleResult.Err).failure
                log(BleLogLevel.Warn, "连接失败：${failure.message}")
                runCatching { transport.disconnect() }
                stopHeartbeat()
                stopTicker()
                reconnectAttempt++
                if (reconnectAttempt > config.maxReconnectAttempts ||
                    nowMs() - windowStartMs > config.reconnectWindowMs
                ) {
                    updateState(
                        BleConnectionState.Failed,
                        address = address,
                        detail = "重连预算耗尽（${config.maxReconnectAttempts} 次 / ${config.reconnectWindowMs / 1000}s）：${failure.message}",
                    )
                    log(BleLogLevel.Error, "重连预算耗尽，停止重试")
                    targetAddress = null
                    return@launch
                }
                val delayMs = ReconnectPolicy.delayMs(reconnectAttempt, config)
                updateState(
                    BleConnectionState.Backoff,
                    address = address,
                    detail = "${failure.message}；第 $reconnectAttempt 次重连将在 ${delayMs}ms 后开始",
                )
                log(BleLogLevel.Info, "退避 ${delayMs}ms 后第 $reconnectAttempt 次重连")
                delay(delayMs)
            }
        }
    }

    private suspend fun attemptConnection(address: String): BleResult<Unit> {
        updateState(
            BleConnectionState.Connecting,
            address = address,
            detail = if (reconnectAttempt > 0) "第 $reconnectAttempt 次重连" else null,
        )
        // 重连必须清空旧连接的残留：半帧、未完成的分片、过期的 MTU。
        decoder.reset()
        assembler.reset()
        mtu = BleSessionConfig.DEFAULT_MTU

        when (val connected = transport.connect(address)) {
            is BleResult.Err -> return connected
            is BleResult.Ok -> Unit
        }
        updateState(BleConnectionState.Discovering, address = address, detail = "服务发现中…")
        when (val discovered = transport.discoverServices()) {
            is BleResult.Err -> return discovered
            is BleResult.Ok -> {
                val services = discovered.value.size
                log(BleLogLevel.Info, "服务发现完成：$services 个 service")
            }
        }
        mtu = transport.requestMtu(profile.preferredMtu).valueOrNull() ?: BleSessionConfig.DEFAULT_MTU
        when (val notify = transport.setNotification(profile.notifyCharacteristicUuid, true)) {
            is BleResult.Err -> return notify
            is BleResult.Ok -> log(BleLogLevel.Info, "已开启通知：${profile.notifyCharacteristicUuid}")
        }
        updateState(BleConnectionState.Ready, address = address, detail = "MTU=$mtu")
        log(BleLogLevel.Info, "连接就绪：$address（MTU $mtu）")
        pongReceived = true
        startHeartbeat()
        startTicker()
        return BleResult.Ok(Unit)
    }

    private fun handleConnectionLost(reason: String) {
        if (closed) return
        stopHeartbeat()
        stopTicker()
        log(BleLogLevel.Warn, "连接丢失：$reason")
        scope.launch { runCatching { transport.disconnect() } }
        val address = targetAddress
        if (address == null) {
            updateState(BleConnectionState.Idle, address = null, detail = reason)
            return
        }
        updateState(BleConnectionState.Backoff, address = address, detail = reason)
        launchConnectionLoop()
    }

    // ---------------------------------------------------------------- 心跳 / 定时器

    private fun startHeartbeat() {
        stopHeartbeat()
        pongReceived = true
        heartbeatJob = scope.launch {
            var misses = 0
            while (isActive) {
                val interval = if (foreground) {
                    config.heartbeatIntervalMs
                } else {
                    config.backgroundHeartbeatIntervalMs
                }
                delay(interval)
                if (!foreground) continue
                if (pongReceived) {
                    misses = 0
                } else {
                    misses++
                }
                if (misses >= config.heartbeatMissThreshold) {
                    handleConnectionLost("心跳连续 ${misses} 次无响应")
                    return@launch
                }
                pongReceived = false
                send(BleFrameSpec.CMD_PING, ByteArray(0), fragmented = false)
            }
        }
    }

    private fun stopHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    private fun startTicker() {
        stopTicker()
        tickerJob = scope.launch {
            while (isActive) {
                delay(config.tickIntervalMs)
                if (decoder.pollHalfFrameTimeout(nowMs())) {
                    log(BleLogLevel.Warn, "半包超时（${config.halfFrameTimeoutMs}ms），已丢弃残帧")
                }
                val dropped = assembler.pollTimeouts(nowMs())
                if (dropped > 0) {
                    log(BleLogLevel.Warn, "分片重组超时，丢弃 $dropped 条消息")
                }
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    // ---------------------------------------------------------------- 上行解析

    private fun onTransportEvent(event: BleEvent) {
        when (event) {
            is BleEvent.DeviceFound -> {
                _devices.update { current ->
                    val others = current.filterNot { it.address == event.device.address }
                    (others + event.device).sortedByDescending { it.rssi }
                }
                // 迟到的扫描结果不能把已进入连接流程的状态翻回 Scanning。
                if (_state.value.state == BleConnectionState.Scanning) {
                    updateState(BleConnectionState.Scanning, address = null, detail = "发现 ${_devices.value.size} 台设备")
                }
            }

            is BleEvent.Notification -> handleNotification(event.data)

            is BleEvent.MtuChanged -> {
                mtu = event.mtu
                _state.update { it.copy(mtu = event.mtu) }
                log(BleLogLevel.Info, "MTU 协商结果：${event.mtu}")
            }

            is BleEvent.StateChanged -> {
                log(BleLogLevel.Debug, "传输层状态：${event.state}${event.detail?.let { "（$it）" } ?: ""}")
                if (event.state == BleConnectionState.Idle && _state.value.state == BleConnectionState.Ready) {
                    // 非主动断开（对端掉电 / 走出范围）：走自动重连。
                    handleConnectionLost(event.detail ?: "GATT 断开")
                }
            }

            is BleEvent.Log -> log(event.level, event.message)
        }
    }

    private fun handleNotification(bytes: ByteArray) {
        val frames = decoder.feed(bytes, nowMs())
        if (frames.isEmpty()) return
        for (frame in frames) {
            when (frame.command) {
                BleFrameSpec.CMD_PONG -> {
                    pongReceived = true
                    log(BleLogLevel.Debug, "收到 PONG")
                }

                BleFrameSpec.CMD_FRAGMENT -> {
                    val slice = FragmentCodec.parse(frame.payload)
                    if (slice == null) {
                        log(BleLogLevel.Warn, "分片头非法，丢弃（len=${frame.payload.size}）")
                        continue
                    }
                    val complete = assembler.accept(slice, nowMs())
                    if (complete != null) {
                        emitMessage(BleMessage(slice.messageId, complete))
                    }
                }

                else -> emitMessage(BleMessage(frame.sequence, frame.payload))
            }
        }
    }

    private fun emitMessage(message: BleMessage) {
        log(BleLogLevel.Info, "收到消息 id=${message.id} len=${message.size}：${BleHex.encode(message.data).take(64)}")
        _messages.tryEmit(message)
    }

    // ---------------------------------------------------------------- 工具

    private fun buildFrames(command: Int, payload: ByteArray, fragmented: Boolean): List<ByteArray> {
        val chunkSize = fragmentChunkSize()
        return if (fragmented && payload.size > chunkSize) {
            val messageId = nextMessageId()
            FragmentCodec.split(messageId, payload, chunkSize).map { fragment ->
                FrameCodec.encode(BleFrameSpec.CMD_FRAGMENT, nextSequence(), fragment)
            }
        } else {
            listOf(FrameCodec.encode(command, nextSequence(), payload))
        }
    }

    /** 一个帧能塞进多少业务字节：MTU-3（ATT 头）- 帧开销 - 分片头。 */
    fun fragmentChunkSize(): Int =
        (mtu - BleSessionConfig.ATT_HEADER_SIZE - BleFrameSpec.OVERHEAD - FragmentCodec.HEADER_SIZE)
            .coerceAtLeast(1)

    private fun nextSequence(): Int = sequenceCounter.incrementAndGet() and 0xFF

    private fun nextMessageId(): Int = messageIdCounter.incrementAndGet() and 0xFFFF

    private fun nowMs(): Long = startedAt.elapsedNow().inWholeMilliseconds

    private fun updateState(
        state: BleConnectionState,
        address: String? = _state.value.address,
        detail: String? = null,
    ) {
        _state.update {
            it.copy(
                state = state,
                address = address,
                detail = detail,
                reconnectAttempt = reconnectAttempt,
                mtu = mtu,
            )
        }
    }

    private fun log(level: BleLogLevel, message: String) {
        val line = BleLogLine(timestampMs = nowMs(), level = level, message = message)
        _logs.update { current ->
            val next = current + line
            if (next.size > MAX_LOG_LINES) next.takeLast(MAX_LOG_LINES) else next
        }
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    /** 调试页的输入校验等外部日志，统一进同一个日志流。 */
    fun appendExternalLog(message: String, level: BleLogLevel = BleLogLevel.Warn) {
        log(level, message)
    }

    private companion object {
        const val MAX_LOG_LINES = 200
    }
}
