package com.example.my_kmp_project.core.ble

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * OHOS 占位实现：能力缺口。
 *
 * @ohos.bluetooth.ble 需要走 cinterop/NAPI 才能从 Kotlin 调到，当前工程还没做这层桥接
 * （libkn_api.h 里没有蓝牙符号）。这里返回 Unavailable，调试页会明确显示「本平台未接入」，
 * 而不是伪装成可用再在运行期崩溃。补齐方式见 openspec 的平台能力缺口登记。
 */
internal class OhosBleTransport : BleTransport {
    override val platform: String = "HarmonyOS"

    override fun capability(): BleCapability = BleCapability(
        BleCapabilityState.Unavailable,
        platform,
        "OHOS 蓝牙桥接未接入（缺少 @ohos.bluetooth.ble 的 NAPI 导出）",
    )

    override val events: Flow<BleEvent> = emptyFlow()

    override suspend fun ensurePermissions(): BleResult<Unit> = unsupported()

    override suspend fun startScan(serviceUuids: Set<String>): BleResult<Unit> = unsupported()

    override suspend fun stopScan() = Unit

    override suspend fun connect(address: String): BleResult<Unit> = unsupported()

    override suspend fun disconnect() = Unit

    override suspend fun discoverServices(): BleResult<List<BleServiceInfo>> = unsupported()

    override suspend fun setNotification(characteristicUuid: String, enabled: Boolean): BleResult<Unit> =
        unsupported()

    override suspend fun write(
        characteristicUuid: String,
        data: ByteArray,
        withResponse: Boolean,
    ): BleResult<Unit> = unsupported()

    override suspend fun read(characteristicUuid: String): BleResult<ByteArray> = unsupported()

    override suspend fun requestMtu(preferred: Int): BleResult<Int> = unsupported()

    override fun close() = Unit

    private fun <T> unsupported(): BleResult<T> = BleResult.Err(
        BleFailure(BleFailureCode.Unsupported, "OHOS 蓝牙未接入"),
    )
}

actual fun createBleTransport(): BleTransport = OhosBleTransport()

actual fun currentBleCapability(): BleCapability = OhosBleTransport().capability()
