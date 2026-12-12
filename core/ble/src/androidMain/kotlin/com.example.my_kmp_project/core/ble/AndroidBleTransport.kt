package com.example.my_kmp_project.core.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import com.example.my_kmp_project.core.platform.AndroidActivityContext
import com.example.my_kmp_project.core.storage.AndroidAppContext
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Android 实现：BluetoothGatt + BluetoothLeScanner。
 *
 * 几个必须踩对的坑（都已在代码里处理）：
 * - 12+ 需要 BLUETOOTH_SCAN（neverForLocation，不申请定位）/ BLUETOOTH_CONNECT；
 *   ≤11 用 ACCESS_FINE_LOCATION。缺权限时系统抛 SecurityException，这里统一转成 PermissionDenied。
 * - connectGatt(autoConnect = false) 直连，失败后退回 autoConnect = true（对端刚上电时更稳）。
 * - GATT 一次性只能有一个未完成操作 → 全部操作经 [opMutex] 串行，回调只负责 complete deferred。
 * - disconnect / 销毁必须 gatt.close()，否则 32 个 client 名额用完就再也连不上任何设备。
 * - NO_RESPONSE 写没有回调，必须自带限流（20ms），否则会把链路打崩。
 */
@SuppressLint("MissingPermission")
internal class AndroidBleTransport : BleTransport {

    override val platform: String = "Android ${Build.VERSION.SDK_INT}"

    private val eventFlow = MutableSharedFlow<BleEvent>(
        extraBufferCapacity = 128,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    override val events: Flow<BleEvent> = eventFlow.asSharedFlow()

    private val opMutex = Mutex()

    @Volatile
    private var gatt: BluetoothGatt? = null

    private var scanner: BluetoothLeScanner? = null
    private var scanCallback: ScanCallback? = null

    @Volatile
    private var mtu: Int = BleSessionConfig.DEFAULT_MTU

    @Volatile
    private var connectDeferred: CompletableDeferred<BleResult<Unit>>? = null

    @Volatile
    private var discoverDeferred: CompletableDeferred<BleResult<List<BleServiceInfo>>>? = null

    @Volatile
    private var readDeferred: CompletableDeferred<BleResult<ByteArray>>? = null

    @Volatile
    private var writeDeferred: CompletableDeferred<BleResult<Unit>>? = null

    @Volatile
    private var descriptorDeferred: CompletableDeferred<BleResult<Unit>>? = null

    @Volatile
    private var mtuDeferred: CompletableDeferred<BleResult<Int>>? = null

    // ------------------------------------------------------------ 能力 / 权限

    override fun capability(): BleCapability {
        val context = appContext() ?: return BleCapability(
            BleCapabilityState.Unavailable,
            platform,
            "Context 未初始化（AndroidAppContext）",
        )
        val adapter = adapter(context) ?: return BleCapability(
            BleCapabilityState.Unavailable,
            platform,
            "设备无蓝牙适配器",
        )
        if (!hasPermissions(context)) {
            return BleCapability(BleCapabilityState.PermissionRequired, platform, "缺少蓝牙运行时权限")
        }
        val enabled = runCatching { adapter.isEnabled }.getOrDefault(false)
        return if (enabled) {
            BleCapability(BleCapabilityState.Available, platform)
        } else {
            BleCapability(BleCapabilityState.BluetoothOff, platform, "蓝牙未开启")
        }
    }

    override suspend fun ensurePermissions(): BleResult<Unit> {
        val context = appContext()
            ?: return failure(BleFailureCode.Unsupported, "Context 未初始化")
        if (hasPermissions(context)) return BleResult.Ok(Unit)
        val activity = AndroidActivityContext.currentActivity
            ?: return failure(BleFailureCode.PermissionDenied, "需要在前台页面申请蓝牙权限")
        val missing = requiredPermissions().filter {
            context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        return try {
            activity.requestPermissions(missing.toTypedArray(), REQUEST_CODE_PERMISSIONS)
            BleResult.Ok(Unit)
        } catch (security: SecurityException) {
            failure(BleFailureCode.PermissionDenied, security.message ?: "权限申请被拒绝")
        }
    }

    // ------------------------------------------------------------ 扫描

    override suspend fun startScan(serviceUuids: Set<String>): BleResult<Unit> {
        val context = appContext() ?: return failure(BleFailureCode.Unsupported, "Context 未初始化")
        if (!hasPermissions(context)) return failure(BleFailureCode.PermissionDenied, "缺少蓝牙扫描权限")
        val adapter = adapter(context) ?: return failure(BleFailureCode.Unsupported, "设备无蓝牙适配器")
        if (!runCatching { adapter.isEnabled }.getOrDefault(false)) {
            return failure(BleFailureCode.BluetoothOff, "蓝牙未开启")
        }
        val bleScanner = runCatching { adapter.bluetoothLeScanner }.getOrNull()
            ?: return failure(BleFailureCode.Unsupported, "BLE 扫描不可用")

        stopScanInternal()

        val filters = serviceUuids.mapNotNull { raw ->
            runCatching {
                ScanFilter.Builder()
                    .setServiceUuid(ParcelUuid(UUID.fromString(BleUuids.normalize(raw))))
                    .build()
            }.getOrNull()
        }
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                emit(
                    BleEvent.DeviceFound(
                        BleDeviceInfo(
                            address = result.device.address,
                            name = result.scanRecord?.deviceName,
                            rssi = result.rssi,
                        ),
                    ),
                )
            }

            override fun onScanFailed(errorCode: Int) {
                emit(BleEvent.Log(BleLogLevel.Warn, "扫描失败：errorCode=$errorCode"))
            }
        }
        scanner = bleScanner
        scanCallback = callback
        return try {
            bleScanner.startScan(filters, settings, callback)
            emit(BleEvent.StateChanged(BleConnectionState.Scanning))
            BleResult.Ok(Unit)
        } catch (security: SecurityException) {
            failure(BleFailureCode.PermissionDenied, security.message ?: "扫描被拒绝")
        }
    }

    override suspend fun stopScan() {
        stopScanInternal()
    }

    private fun stopScanInternal() {
        val current = scanner
        val callback = scanCallback
        scanner = null
        scanCallback = null
        if (current != null && callback != null) {
            runCatching { current.stopScan(callback) }
        }
    }

    // ------------------------------------------------------------ 连接

    override suspend fun connect(address: String): BleResult<Unit> = opMutex.withLock {
        val context = appContext() ?: return@withLock failure(BleFailureCode.Unsupported, "Context 未初始化")
        if (!hasPermissions(context)) {
            return@withLock failure(BleFailureCode.PermissionDenied, "缺少蓝牙连接权限")
        }
        val adapter = adapter(context) ?: return@withLock failure(BleFailureCode.Unsupported, "设备无蓝牙适配器")
        if (!runCatching { adapter.isEnabled }.getOrDefault(false)) {
            return@withLock failure(BleFailureCode.BluetoothOff, "蓝牙未开启")
        }
        closeGattLocked()
        val device = try {
            adapter.getRemoteDevice(address)
        } catch (t: Throwable) {
            return@withLock failure(BleFailureCode.DeviceNotFound, "非法地址：$address")
        }
        emit(BleEvent.StateChanged(BleConnectionState.Connecting, address))

        val direct = connectGattCompat(context, device, autoConnect = false, timeoutMs = CONNECT_TIMEOUT_MS)
        if (direct is BleResult.Ok) return@withLock direct

        emit(
            BleEvent.Log(
                BleLogLevel.Warn,
                "直连失败（${direct.failureOrNull()?.message}），改用 autoConnect 再试一次",
            ),
        )
        closeGattLocked()
        val auto = connectGattCompat(context, device, autoConnect = true, timeoutMs = AUTO_CONNECT_TIMEOUT_MS)
        if (auto is BleResult.Err) closeGattLocked()
        auto
    }

    private suspend fun connectGattCompat(
        context: Context,
        device: BluetoothDevice,
        autoConnect: Boolean,
        timeoutMs: Long,
    ): BleResult<Unit> {
        val deferred = CompletableDeferred<BleResult<Unit>>()
        connectDeferred = deferred
        val created = try {
            device.connectGatt(context, autoConnect, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (t: Throwable) {
            null
        }
        if (created == null) {
            connectDeferred = null
            return failure(BleFailureCode.ConnectFailed, "connectGatt 返回 null")
        }
        gatt = created
        val result = withTimeoutOrNull(timeoutMs) { deferred.await() }
        return result ?: BleResult.Err(BleFailure(BleFailureCode.ConnectTimeout, "${timeoutMs}ms 内未建立连接"))
    }

    override suspend fun disconnect() {
        opMutex.withLock {
            stopScanInternal()
            closeGattLocked()
            emit(BleEvent.StateChanged(BleConnectionState.Idle, "已断开"))
        }
    }

    override suspend fun discoverServices(): BleResult<List<BleServiceInfo>> = opMutex.withLock {
        val current = gatt ?: return@withLock failure(BleFailureCode.GattNotReady, "尚未连接")
        // 部分机型缓存旧的服务表，重连后不刷新会拿到错误特征；反射 refresh() 是业界通行做法。
        refreshGattCache(current)
        val deferred = CompletableDeferred<BleResult<List<BleServiceInfo>>>()
        discoverDeferred = deferred
        val started = runCatching { current.discoverServices() }.getOrDefault(false)
        if (!started) {
            discoverDeferred = null
            return@withLock failure(BleFailureCode.ServiceDiscoveryFailed, "discoverServices 调用失败")
        }
        withTimeoutOrNull(DISCOVERY_TIMEOUT_MS) { deferred.await() }
            ?: BleResult.Err(BleFailure(BleFailureCode.Timeout, "服务发现超时"))
    }

    // ------------------------------------------------------------ 特征值

    override suspend fun setNotification(
        characteristicUuid: String,
        enabled: Boolean,
    ): BleResult<Unit> = opMutex.withLock {
        val current = gatt ?: return@withLock failure(BleFailureCode.GattNotReady, "尚未连接")
        val characteristic = findCharacteristic(current, characteristicUuid)
            ?: return@withLock failure(BleFailureCode.CharacteristicMissing, "找不到特征 $characteristicUuid")
        if (!current.setCharacteristicNotification(characteristic, enabled)) {
            return@withLock failure(BleFailureCode.GattWriteFailed, "setCharacteristicNotification 失败")
        }
        val cccd = characteristic.getDescriptor(UUID.fromString(BleUuids.Cccd))
            ?: return@withLock failure(BleFailureCode.CharacteristicMissing, "特征 $characteristicUuid 没有 CCCD")
        val deferred = CompletableDeferred<BleResult<Unit>>()
        descriptorDeferred = deferred
        val value = if (enabled) {
            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        } else {
            BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
        }
        val started = runCatching { writeDescriptorCompat(current, cccd, value) }.getOrDefault(false)
        if (!started) {
            descriptorDeferred = null
            return@withLock failure(BleFailureCode.GattWriteFailed, "写 CCCD 失败")
        }
        withTimeoutOrNull(DESCRIPTOR_TIMEOUT_MS) { deferred.await() }
            ?: BleResult.Err(BleFailure(BleFailureCode.Timeout, "CCCD 写入超时"))
    }

    override suspend fun write(
        characteristicUuid: String,
        data: ByteArray,
        withResponse: Boolean,
    ): BleResult<Unit> = opMutex.withLock {
        val current = gatt ?: return@withLock failure(BleFailureCode.GattNotReady, "尚未连接")
        val characteristic = findCharacteristic(current, characteristicUuid)
            ?: return@withLock failure(BleFailureCode.CharacteristicMissing, "找不到特征 $characteristicUuid")
        val chunkSize = (mtu - BleSessionConfig.ATT_HEADER_SIZE).coerceAtLeast(MIN_CHUNK_SIZE)
        val writeType = if (withResponse) {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        }
        var offset = 0
        while (offset < data.size) {
            val end = minOf(offset + chunkSize, data.size)
            val chunk = data.copyOfRange(offset, end)
            val started = runCatching {
                writeCharacteristicCompat(current, characteristic, chunk, writeType)
            }.getOrDefault(false)
            if (!started) {
                return@withLock failure(BleFailureCode.GattWriteFailed, "writeCharacteristic 返回失败（offset=$offset）")
            }
            if (withResponse) {
                val deferred = CompletableDeferred<BleResult<Unit>>()
                writeDeferred = deferred
                val result = withTimeoutOrNull(WRITE_TIMEOUT_MS) { deferred.await() }
                    ?: return@withLock failure(BleFailureCode.Timeout, "写特征值超时")
                if (result is BleResult.Err) return@withLock result
            } else {
                // NO_RESPONSE 没有回调，必须自己限流。
                delay(NO_RESPONSE_THROTTLE_MS)
            }
            offset = end
        }
        BleResult.Ok(Unit)
    }

    override suspend fun read(characteristicUuid: String): BleResult<ByteArray> = opMutex.withLock {
        val current = gatt ?: return@withLock failure(BleFailureCode.GattNotReady, "尚未连接")
        val characteristic = findCharacteristic(current, characteristicUuid)
            ?: return@withLock failure(BleFailureCode.CharacteristicMissing, "找不到特征 $characteristicUuid")
        val deferred = CompletableDeferred<BleResult<ByteArray>>()
        readDeferred = deferred
        val started = runCatching { current.readCharacteristic(characteristic) }.getOrDefault(false)
        if (!started) {
            readDeferred = null
            return@withLock failure(BleFailureCode.GattReadFailed, "readCharacteristic 调用失败")
        }
        withTimeoutOrNull(READ_TIMEOUT_MS) { deferred.await() }
            ?: BleResult.Err(BleFailure(BleFailureCode.Timeout, "读特征值超时"))
    }

    override suspend fun requestMtu(preferred: Int): BleResult<Int> = opMutex.withLock {
        val current = gatt ?: return@withLock failure(BleFailureCode.GattNotReady, "尚未连接")
        val deferred = CompletableDeferred<BleResult<Int>>()
        mtuDeferred = deferred
        val started = runCatching { current.requestMtu(preferred) }.getOrDefault(false)
        if (!started) {
            mtuDeferred = null
            // 协商失败不是致命错误：回落协议默认 23 继续用，业务层按 23 分片。
            mtu = BleSessionConfig.DEFAULT_MTU
            return@withLock BleResult.Ok(BleSessionConfig.DEFAULT_MTU)
        }
        val result = withTimeoutOrNull(MTU_TIMEOUT_MS) { deferred.await() }
            ?: BleResult.Ok(mtu.coerceAtLeast(BleSessionConfig.DEFAULT_MTU))
        result.valueOrNull()?.let { mtu = it }
        result
    }

    override fun close() {
        stopScanInternal()
        failPending(BleFailure(BleFailureCode.Closed, "传输层已关闭"))
        val current = gatt
        gatt = null
        if (current != null) {
            runCatching { current.disconnect() }
            runCatching { current.close() }
        }
    }

    // ------------------------------------------------------------ GATT 回调

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    if (status == BluetoothGatt.GATT_SUCCESS) {
                        emit(BleEvent.StateChanged(BleConnectionState.Connecting, "GATT 已连接"))
                        connectDeferred?.complete(BleResult.Ok(Unit))
                    } else {
                        connectDeferred?.complete(
                            BleResult.Err(BleFailure(BleFailureCode.ConnectFailed, "GATT status=$status")),
                        )
                    }
                    connectDeferred = null
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    val failure = BleFailure(BleFailureCode.Disconnected, "GATT 断开（status=$status）")
                    failPending(failure)
                    emit(BleEvent.StateChanged(BleConnectionState.Idle, failure.message))
                }

                else -> emit(BleEvent.Log(BleLogLevel.Debug, "连接状态：$newState（status=$status）"))
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            val deferred = discoverDeferred ?: return
            discoverDeferred = null
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val services = gatt.services.orEmpty().map { service ->
                    BleServiceInfo(
                        uuid = service.uuid.toString(),
                        characteristics = service.characteristics.orEmpty().map { it.uuid.toString() },
                    )
                }
                deferred.complete(BleResult.Ok(services))
            } else {
                deferred.complete(
                    BleResult.Err(BleFailure(BleFailureCode.ServiceDiscoveryFailed, "发现服务失败 status=$status")),
                )
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            emitNotification(characteristic.uuid.toString(), value)
        }

        @Deprecated("API < 33 使用 characteristic.value")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            emitNotification(characteristic.uuid.toString(), characteristic.value ?: ByteArray(0))
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int,
        ) {
            completeRead(status, value)
        }

        @Deprecated("API < 33 使用 characteristic.value")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            completeRead(status, characteristic.value ?: ByteArray(0))
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            val deferred = writeDeferred ?: return
            writeDeferred = null
            if (status == BluetoothGatt.GATT_SUCCESS) {
                deferred.complete(BleResult.Ok(Unit))
            } else {
                deferred.complete(BleResult.Err(BleFailure(BleFailureCode.GattWriteFailed, "写失败 status=$status")))
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
        ) {
            val deferred = descriptorDeferred ?: return
            descriptorDeferred = null
            if (status == BluetoothGatt.GATT_SUCCESS) {
                deferred.complete(BleResult.Ok(Unit))
            } else {
                deferred.complete(
                    BleResult.Err(BleFailure(BleFailureCode.GattWriteFailed, "CCCD 写失败 status=$status")),
                )
            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            val deferred = mtuDeferred ?: return
            mtuDeferred = null
            if (status == BluetoothGatt.GATT_SUCCESS) {
                this@AndroidBleTransport.mtu = mtu
                emit(BleEvent.MtuChanged(mtu))
                deferred.complete(BleResult.Ok(mtu))
            } else {
                deferred.complete(
                    BleResult.Err(BleFailure(BleFailureCode.GattWriteFailed, "MTU 协商失败 status=$status")),
                )
            }
        }
    }

    private fun completeRead(status: Int, value: ByteArray) {
        val deferred = readDeferred ?: return
        readDeferred = null
        if (status == BluetoothGatt.GATT_SUCCESS) {
            deferred.complete(BleResult.Ok(value))
        } else {
            deferred.complete(BleResult.Err(BleFailure(BleFailureCode.GattReadFailed, "读失败 status=$status")))
        }
    }

    private fun emitNotification(uuid: String, value: ByteArray) {
        emit(BleEvent.Notification(uuid, value))
    }

    private fun failPending(failure: BleFailure) {
        connectDeferred?.complete(BleResult.Err(failure))
        connectDeferred = null
        discoverDeferred?.complete(BleResult.Err(failure))
        discoverDeferred = null
        readDeferred?.complete(BleResult.Err(failure))
        readDeferred = null
        writeDeferred?.complete(BleResult.Err(failure))
        writeDeferred = null
        descriptorDeferred?.complete(BleResult.Err(failure))
        descriptorDeferred = null
        mtuDeferred?.complete(BleResult.Err(failure))
        mtuDeferred = null
    }

    private fun closeGattLocked() {
        failPending(BleFailure(BleFailureCode.Closed, "连接已关闭"))
        val current = gatt
        gatt = null
        mtu = BleSessionConfig.DEFAULT_MTU
        if (current != null) {
            runCatching { current.disconnect() }
            runCatching { current.close() }
        }
    }

    // ------------------------------------------------------------ 工具

    private fun emit(event: BleEvent) {
        eventFlow.tryEmit(event)
    }

    private fun <T> failure(code: BleFailureCode, message: String): BleResult<T> =
        BleResult.Err(BleFailure(code, message))

    private fun appContext(): Context? = AndroidAppContext.applicationContext

    private fun adapter(context: Context): android.bluetooth.BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private fun requiredPermissions(): List<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    private fun hasPermissions(context: Context): Boolean = requiredPermissions().all {
        context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
    }

    private fun findCharacteristic(
        gatt: BluetoothGatt,
        characteristicUuid: String,
    ): BluetoothGattCharacteristic? {
        val target = runCatching { UUID.fromString(BleUuids.normalize(characteristicUuid)) }.getOrNull() ?: return null
        gatt.services.orEmpty().forEach { service ->
            service.characteristics.orEmpty().firstOrNull { it.uuid == target }?.let { return it }
        }
        return null
    }

    /** 反射刷新 GATT 服务缓存；厂商实现不一定存在 refresh()，失败静默即可。 */
    private fun refreshGattCache(gatt: BluetoothGatt) {
        runCatching {
            val method = gatt.javaClass.getMethod("refresh")
            method.isAccessible = true
            method.invoke(gatt)
        }
    }

    @Suppress("DEPRECATION")
    private fun writeCharacteristicCompat(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray,
        writeType: Int,
    ): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, value, writeType) == BluetoothStatusCodes.SUCCESS
        } else {
            characteristic.writeType = writeType
            characteristic.value = value
            gatt.writeCharacteristic(characteristic)
        }

    @Suppress("DEPRECATION")
    private fun writeDescriptorCompat(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        value: ByteArray,
    ): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, value) == BluetoothStatusCodes.SUCCESS
        } else {
            descriptor.value = value
            gatt.writeDescriptor(descriptor)
        }

    private companion object {
        const val REQUEST_CODE_PERMISSIONS = 1101
        const val CONNECT_TIMEOUT_MS = 10_000L
        const val AUTO_CONNECT_TIMEOUT_MS = 20_000L
        const val DISCOVERY_TIMEOUT_MS = 5_000L
        const val READ_TIMEOUT_MS = 2_000L
        const val WRITE_TIMEOUT_MS = 2_000L
        const val DESCRIPTOR_TIMEOUT_MS = 2_000L
        const val MTU_TIMEOUT_MS = 2_000L
        const val NO_RESPONSE_THROTTLE_MS = 20L
        const val MIN_CHUNK_SIZE = 20
    }
}

actual fun createBleTransport(): BleTransport = AndroidBleTransport()

actual fun currentBleCapability(): BleCapability = AndroidBleTransport().capability()
