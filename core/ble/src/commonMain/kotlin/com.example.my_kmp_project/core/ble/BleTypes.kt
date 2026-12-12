package com.example.my_kmp_project.core.ble

/**
 * BLE 领域类型：UUID 常量、扫描结果、连接状态、错误模型、GATT 配置。
 *
 * 这里刻意不引入平台类型（android.bluetooth.* / CoreBluetooth），
 * 平台差异只出现在 [BleTransport] 的 actual 实现里。
 */

object BleUuids {
    /** 标准 Client Characteristic Configuration Descriptor。 */
    const val Cccd: String = "00002902-0000-1000-8000-00805f9b34fb"

    /** 自研透传服务（Nordic UART 风格，固件侧可替换）。 */
    const val UartService: String = "6e400001-b5a3-f393-e0a9-e50e24dcca9e"

    /** 下行写特征（手机 → 设备）。 */
    const val UartWrite: String = "6e400002-b5a3-f393-e0a9-e50e24dcca9e"

    /** 上行通知特征（设备 → 手机）。 */
    const val UartNotify: String = "6e400003-b5a3-f393-e0a9-e50e24dcca9e"

    /** 统一成小写带连字符形式，避免平台间 UUID 字符串大小写差异导致匹配失败。 */
    fun normalize(raw: String): String = raw.trim().lowercase()
}

/** 扫描到的一台设备。iOS 没有 MAC，用 CBPeripheral.identifier 充当 address。 */
data class BleDeviceInfo(
    val address: String,
    val name: String?,
    val rssi: Int,
) {
    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: "未知设备"
}

/** 会话状态机：Idle → Scanning → Connecting → Discovering → Ready；失败进入 Backoff，预算耗尽 Failed。 */
enum class BleConnectionState {
    Idle,
    Scanning,
    Connecting,
    Discovering,
    Ready,
    Backoff,
    Failed,
}

data class BleSessionState(
    val state: BleConnectionState = BleConnectionState.Idle,
    val address: String? = null,
    val detail: String? = null,
    /** 当前处于第几次自动重连（成功连上后清零）。 */
    val reconnectAttempt: Int = 0,
    val mtu: Int = BleSessionConfig.DEFAULT_MTU,
)

enum class BleFailureCode {
    Unsupported,
    PermissionDenied,
    BluetoothOff,
    DeviceNotFound,
    ConnectFailed,
    ConnectTimeout,
    ServiceDiscoveryFailed,
    CharacteristicMissing,
    GattWriteFailed,
    GattReadFailed,
    GattNotReady,
    Disconnected,
    Timeout,
    QueueOverflow,
    Closed,
    Io,
}

data class BleFailure(
    val code: BleFailureCode,
    val message: String,
) {
    override fun toString(): String = "[$code] $message"
}

/** 轻量 Result：只在 common 层用，避免把 kotlin.Result 的异常语义带进调试页。 */
sealed class BleResult<out T> {
    data class Ok<out T>(val value: T) : BleResult<T>()
    data class Err(val failure: BleFailure) : BleResult<Nothing>()

    fun valueOrNull(): T? = (this as? Ok)?.value

    fun failureOrNull(): BleFailure? = (this as? Err)?.failure

    fun <R> map(transform: (T) -> R): BleResult<R> = when (this) {
        is Ok -> Ok(transform(value))
        is Err -> this
    }

    companion object {
        fun <T> success(value: T): BleResult<T> = Ok(value)

        fun <T> failure(code: BleFailureCode, message: String): BleResult<T> = Err(BleFailure(code, message))
    }
}

enum class BleLogLevel { Debug, Info, Warn, Error }

data class BleLogLine(
    val timestampMs: Long,
    val level: BleLogLevel,
    val message: String,
)

/** 设备侧 GATT 布局：改固件只需换这一份配置。 */
data class BleGattProfile(
    val serviceUuid: String = BleUuids.UartService,
    val writeCharacteristicUuid: String = BleUuids.UartWrite,
    val notifyCharacteristicUuid: String = BleUuids.UartNotify,
    val cccdUuid: String = BleUuids.Cccd,
    val preferredMtu: Int = 517,
)

data class BleServiceInfo(
    val uuid: String,
    val characteristics: List<String>,
)

/** 一条完整的消息（分片消息已由 [FragmentAssembler] 拼好）。 */
class BleMessage(
    val id: Int,
    val data: ByteArray,
) {
    val size: Int get() = data.size

    override fun toString(): String = "BleMessage(id=$id, size=$size, hex=${BleHex.encode(data).take(64)})"
}

data class BleSessionConfig(
    /** 前台心跳周期。 */
    val heartbeatIntervalMs: Long = 2_000,
    /** 后台心跳周期（放宽，避免无谓唤醒）。 */
    val backgroundHeartbeatIntervalMs: Long = 10_000,
    /** 连续丢多少个 PONG 判定掉线。 */
    val heartbeatMissThreshold: Int = 3,
    /** 退避基数：200ms → 400 → 800 → 1.6s → 3.2s → 6.4s → 8s（封顶）。 */
    val reconnectBaseDelayMs: Long = 200,
    val reconnectMaxDelayMs: Long = 8_000,
    /** 抖动比例 ±20%，避免多设备同时重连打爆网关。 */
    val reconnectJitterRatio: Double = 0.2,
    /** 重连预算窗口：10 分钟内最多 [maxReconnectAttempts] 次。 */
    val reconnectWindowMs: Long = 600_000,
    val maxReconnectAttempts: Int = 20,
    /** 半包（只收到一半帧）超时。 */
    val halfFrameTimeoutMs: Long = 500,
    /** 分片重组超时，超时丢弃该消息。 */
    val reassemblyTimeoutMs: Long = 2_000,
    /** 单条命令（GATT 读写）超时。 */
    val commandTimeoutMs: Long = 2_000,
    /** 定时器粒度：轮询半包 / 重组超时。 */
    val tickIntervalMs: Long = 100,
) {
    companion object {
        /** 未协商 MTU 时的协议默认值（ATT 最小值）。 */
        const val DEFAULT_MTU: Int = 23

        /** 单次 write 可用载荷 = MTU - 3（ATT 头）。 */
        const val ATT_HEADER_SIZE: Int = 3
    }
}

/** 纯函数式的退避计算，方便单测直接钉住数值。 */
object ReconnectPolicy {
    fun delayMs(
        attempt: Int,
        config: BleSessionConfig,
        random: kotlin.random.Random = kotlin.random.Random.Default,
    ): Long {
        val exponent = (attempt - 1).coerceIn(0, 16)
        val base = (config.reconnectBaseDelayMs shl exponent).coerceAtMost(config.reconnectMaxDelayMs)
        if (config.reconnectJitterRatio <= 0.0) return base
        val delta = base * config.reconnectJitterRatio
        val jittered = base + random.nextDouble(-delta, delta)
        return jittered.toLong().coerceIn(config.reconnectBaseDelayMs, config.reconnectMaxDelayMs)
    }
}
