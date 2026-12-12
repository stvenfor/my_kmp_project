package com.example.my_kmp_project.core.ble

import kotlinx.coroutines.flow.Flow

/** 平台能力状态。 */
enum class BleCapabilityState {
    /** 可用（含权限已授予）。 */
    Available,

    /** 硬件可用但运行时权限没给（Android 12+ 常见）。 */
    PermissionRequired,

    /** 蓝牙关闭。 */
    BluetoothOff,

    /** 该平台本次构建没有实现（OHOS 目前是这种）。 */
    Unavailable,
}

data class BleCapability(
    val state: BleCapabilityState,
    val platform: String,
    val reason: String? = null,
) {
    val canStart: Boolean
        get() = state == BleCapabilityState.Available || state == BleCapabilityState.PermissionRequired
}

/** 传输层事件。会话层订阅它驱动状态机；调试页也直接订阅做日志。 */
sealed interface BleEvent {
    data class DeviceFound(val device: BleDeviceInfo) : BleEvent

    data class StateChanged(val state: BleConnectionState, val detail: String? = null) : BleEvent

    class Notification(val characteristicUuid: String, val data: ByteArray) : BleEvent

    data class MtuChanged(val mtu: Int) : BleEvent

    data class Log(val level: BleLogLevel, val message: String) : BleEvent
}

/**
 * BLE 传输层契约（平台差异只在这里）。
 *
 * 约定：
 * - 所有 suspend 方法失败必须返回 [BleResult.Err]，不要抛异常（权限被撤销时 Android 会抛
 *   SecurityException，实现里要转成 [BleFailureCode.PermissionDenied]）。
 * - 平台保证同一时刻只有一个操作在飞（Android 由 GATT 栈决定，iOS CoreBluetooth 排队），
 *   上层仍然串行调用（[CommandQueue]），不要依赖平台兜底。
 * - [close] 之后不得再使用该实例。
 */
interface BleTransport {
    val platform: String

    fun capability(): BleCapability

    val events: Flow<BleEvent>

    /** 申请运行时权限。Android 是异步弹窗，返回 Ok 只代表「已发起」。 */
    suspend fun ensurePermissions(): BleResult<Unit>

    suspend fun startScan(serviceUuids: Set<String> = emptySet()): BleResult<Unit>

    suspend fun stopScan()

    suspend fun connect(address: String): BleResult<Unit>

    suspend fun disconnect()

    suspend fun discoverServices(): BleResult<List<BleServiceInfo>>

    suspend fun setNotification(characteristicUuid: String, enabled: Boolean): BleResult<Unit>

    suspend fun write(
        characteristicUuid: String,
        data: ByteArray,
        withResponse: Boolean = false,
    ): BleResult<Unit>

    suspend fun read(characteristicUuid: String): BleResult<ByteArray>

    suspend fun requestMtu(preferred: Int): BleResult<Int>

    fun close()
}

/** 各平台 actual：Android = BluetoothGatt，iOS = CoreBluetooth，OHOS = 能力缺口占位。 */
expect fun createBleTransport(): BleTransport

/** 轻量能力查询（不建传输实例），用于调试页首屏展示。 */
expect fun currentBleCapability(): BleCapability
