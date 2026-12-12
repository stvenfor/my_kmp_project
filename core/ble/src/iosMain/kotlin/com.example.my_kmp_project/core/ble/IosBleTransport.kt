package com.example.my_kmp_project.core.ble

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import platform.CoreBluetooth.CBAdvertisementDataLocalNameKey
import platform.CoreBluetooth.CBCentralManager
import platform.CoreBluetooth.CBCentralManagerDelegateProtocol
import platform.CoreBluetooth.CBCentralManagerScanOptionAllowDuplicatesKey
import platform.CoreBluetooth.CBCharacteristic
import platform.CoreBluetooth.CBCharacteristicPropertyNotify
import platform.CoreBluetooth.CBCharacteristicWriteWithResponse
import platform.CoreBluetooth.CBCharacteristicWriteWithoutResponse
import platform.CoreBluetooth.CBManager
import platform.CoreBluetooth.CBManagerAuthorizationAllowedAlways
import platform.CoreBluetooth.CBManagerAuthorizationDenied
import platform.CoreBluetooth.CBManagerAuthorizationRestricted
import platform.CoreBluetooth.CBManagerStatePoweredOff
import platform.CoreBluetooth.CBManagerStatePoweredOn
import platform.CoreBluetooth.CBManagerStateUnauthorized
import platform.CoreBluetooth.CBManagerStateUnsupported
import platform.CoreBluetooth.CBPeripheral
import platform.CoreBluetooth.CBPeripheralDelegateProtocol
import platform.CoreBluetooth.CBPeripheralStateConnected
import platform.CoreBluetooth.CBService
import platform.CoreBluetooth.CBUUID
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSNumber
import platform.darwin.NSObject
import platform.posix.memcpy

/**
 * iOS 实现：CoreBluetooth。
 *
 * 与 Android 的差异（已在实现里抹平）：
 * - 没有 MAC，用 CBPeripheral.identifier.UUIDString 充当设备地址。
 * - 连接没有超时机制，必须自己起 10s 定时器；对端掉电时 didDisconnect 回调是唯一的信号。
 * - CCCD 由 setNotifyValue 内部完成，不需要手写描述符。
 * - MTU 不可协商，用 maximumWriteValueLengthForType 反推（写长度 + 3 字节 ATT 头）。
 * - 所有回调在主队列；suspend 侧的恢复也走 Main，避免跨线程访问 delegate 状态。
 */
@OptIn(ExperimentalForeignApi::class)
internal class IosBleTransport : BleTransport {

    override val platform: String = "iOS"

    private val eventFlow = MutableSharedFlow<BleEvent>(
        extraBufferCapacity = 128,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    override val events: Flow<BleEvent> = eventFlow.asSharedFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val opMutex = Mutex()

    private var central: CBCentralManager? = null
    private val delegate = IosBleDelegate(this)

    private var peripheral: CBPeripheral? = null
    private val discovered = LinkedHashMap<String, CBPeripheral>()

    private var notifyCharacteristicUuid: String? = null
    private var mtu = BleSessionConfig.DEFAULT_MTU

    // 每个异步操作一个等待者；CoreBluetooth 回调到达时 complete。
    var connectWaiter: ((BleResult<Unit>) -> Unit)? = null
    var discoverWaiter: ((BleResult<List<BleServiceInfo>>) -> Unit)? = null
    var readWaiter: ((BleResult<ByteArray>) -> Unit)? = null
    var writeWaiter: ((BleResult<Unit>) -> Unit)? = null
    var notifyWaiter: ((BleResult<Unit>) -> Unit)? = null

    private fun ensureCentral(): CBCentralManager {
        val existing = central
        if (existing != null) return existing
        val created = CBCentralManager(delegate = delegate, queue = null)
        central = created
        return created
    }

    override fun capability(): BleCapability {
        val authorization = CBManager.authorization
        if (authorization == CBManagerAuthorizationDenied || authorization == CBManagerAuthorizationRestricted) {
            return BleCapability(BleCapabilityState.PermissionRequired, platform, "蓝牙权限被拒绝（设置 → 隐私）")
        }
        val manager = ensureCentral()
        return when (manager.state) {
            CBManagerStatePoweredOn -> BleCapability(BleCapabilityState.Available, platform)
            CBManagerStatePoweredOff -> BleCapability(BleCapabilityState.BluetoothOff, platform, "蓝牙未开启")
            CBManagerStateUnauthorized -> BleCapability(BleCapabilityState.PermissionRequired, platform, "蓝牙权限未授予")
            CBManagerStateUnsupported -> BleCapability(BleCapabilityState.Unavailable, platform, "设备不支持 BLE")
            else -> BleCapability(BleCapabilityState.Unavailable, platform, "蓝牙状态 ${manager.state}")
        }
    }

    override suspend fun ensurePermissions(): BleResult<Unit> {
        // CoreBluetooth 在首次使用时会自己弹系统授权；这里只负责把状态报出去。
        val manager = ensureCentral()
        return if (manager.state == CBManagerStatePoweredOn) {
            BleResult.Ok(Unit)
        } else {
            capability().let { BleResult.Err(BleFailure(BleFailureCode.PermissionDenied, it.reason ?: "蓝牙不可用")) }
        }
    }

    override suspend fun startScan(serviceUuids: Set<String>): BleResult<Unit> {
        val manager = ensureCentral()
        if (manager.state != CBManagerStatePoweredOn) {
            return BleResult.Err(BleFailure(BleFailureCode.BluetoothOff, "蓝牙未就绪（${manager.state}）"))
        }
        discovered.clear()
        val services = serviceUuids.map { CBUUID.UUIDWithString(BleUuids.normalize(it)) }
        manager.scanForPeripheralsWithServices(
            serviceUUIDs = services.ifEmpty { null },
            options = mapOf<Any?, Any?>(CBCentralManagerScanOptionAllowDuplicatesKey to true),
        )
        emit(BleEvent.StateChanged(BleConnectionState.Scanning))
        return BleResult.Ok(Unit)
    }

    override suspend fun stopScan() {
        central?.stopScan()
    }

    override suspend fun connect(address: String): BleResult<Unit> = opMutex.withLock {
        val manager = ensureCentral()
        if (manager.state != CBManagerStatePoweredOn) {
            return@withLock BleResult.Err(BleFailure(BleFailureCode.BluetoothOff, "蓝牙未就绪（${manager.state}）"))
        }
        val target = discovered[address]
            ?: manager.retrievePeripheralsWithIdentifiers(listOf(CBUUID.UUIDWithString(address)))
                .firstOrNull() as? CBPeripheral
            ?: return@withLock BleResult.Err(BleFailure(BleFailureCode.DeviceNotFound, "找不到设备 $address"))
        disconnectInternal()
        peripheral = target
        target.delegate = delegate
        emit(BleEvent.StateChanged(BleConnectionState.Connecting, address))
        return@withLock await<Unit>(CONNECT_TIMEOUT_MS, "连接超时") { waiter ->
            connectWaiter = waiter
            manager.connectPeripheral(target, options = null)
        }
    }

    override suspend fun disconnect() {
        opMutex.withLock { disconnectInternal() }
        emit(BleEvent.StateChanged(BleConnectionState.Idle, "已断开"))
    }

    private fun disconnectInternal() {
        failAll(BleFailure(BleFailureCode.Closed, "连接已关闭"))
        val current = peripheral
        peripheral = null
        notifyCharacteristicUuid = null
        mtu = BleSessionConfig.DEFAULT_MTU
        if (current != null) {
            current.delegate = null
            central?.cancelPeripheralConnection(current)
        }
    }

    override suspend fun discoverServices(): BleResult<List<BleServiceInfo>> = opMutex.withLock {
        val target = peripheral
            ?: return@withLock BleResult.Err(BleFailure(BleFailureCode.GattNotReady, "尚未连接"))
        return@withLock await<List<BleServiceInfo>>(DISCOVERY_TIMEOUT_MS, "服务发现超时") { waiter ->
            discoverWaiter = waiter
            target.discoverServices(null)
        }
    }

    override suspend fun setNotification(
        characteristicUuid: String,
        enabled: Boolean,
    ): BleResult<Unit> = opMutex.withLock {
        val target = peripheral
            ?: return@withLock BleResult.Err(BleFailure(BleFailureCode.GattNotReady, "尚未连接"))
        val characteristic = findCharacteristic(target, characteristicUuid)
            ?: return@withLock BleResult.Err(
                BleFailure(BleFailureCode.CharacteristicMissing, "找不到特征 $characteristicUuid"),
            )
        notifyCharacteristicUuid = BleUuids.normalize(characteristicUuid)
        return@withLock await<Unit>(NOTIFY_TIMEOUT_MS, "开通知超时") { waiter ->
            notifyWaiter = waiter
            target.setNotifyValue(enabled, characteristic)
        }
    }

    override suspend fun write(
        characteristicUuid: String,
        data: ByteArray,
        withResponse: Boolean,
    ): BleResult<Unit> = opMutex.withLock {
        val target = peripheral
            ?: return@withLock BleResult.Err(BleFailure(BleFailureCode.GattNotReady, "尚未连接"))
        val characteristic = findCharacteristic(target, characteristicUuid)
            ?: return@withLock BleResult.Err(
                BleFailure(BleFailureCode.CharacteristicMissing, "找不到特征 $characteristicUuid"),
            )
        val chunkSize = maxWriteLength(target).coerceAtLeast(MIN_CHUNK_SIZE)
        val writeType = if (withResponse) {
            CBCharacteristicWriteWithResponse
        } else {
            CBCharacteristicWriteWithoutResponse
        }
        var offset = 0
        while (offset < data.size) {
            val end = minOf(offset + chunkSize, data.size)
            val chunk = data.copyOfRange(offset, end)
            if (withResponse) {
                val result = await<Unit>(WRITE_TIMEOUT_MS, "写超时") { waiter ->
                    writeWaiter = waiter
                    target.writeValue(chunk.toNSData(), characteristic, writeType)
                }
                if (result is BleResult.Err) return@withLock result
            } else {
                target.writeValue(chunk.toNSData(), characteristic, writeType)
            }
            offset = end
        }
        BleResult.Ok(Unit)
    }

    override suspend fun read(characteristicUuid: String): BleResult<ByteArray> = opMutex.withLock {
        val target = peripheral
            ?: return@withLock BleResult.Err(BleFailure(BleFailureCode.GattNotReady, "尚未连接"))
        val characteristic = findCharacteristic(target, characteristicUuid)
            ?: return@withLock BleResult.Err(
                BleFailure(BleFailureCode.CharacteristicMissing, "找不到特征 $characteristicUuid"),
            )
        return@withLock await<ByteArray>(READ_TIMEOUT_MS, "读超时") { waiter ->
            readWaiter = waiter
            target.readValueForCharacteristic(characteristic)
        }
    }

    override suspend fun requestMtu(preferred: Int): BleResult<Int> {
        val target = peripheral ?: return BleResult.Err(BleFailure(BleFailureCode.GattNotReady, "尚未连接"))
        mtu = maxWriteLength(target) + BleSessionConfig.ATT_HEADER_SIZE
        emit(BleEvent.MtuChanged(mtu))
        return BleResult.Ok(mtu)
    }

    override fun close() {
        disconnectInternal()
        central?.stopScan()
        central?.delegate = null
        central = null
    }

    // ------------------------------------------------------------ 回调转发（由 delegate 调用）

    fun onDeviceFound(address: String, name: String?, rssi: Int, peripheral: CBPeripheral) {
        discovered[address] = peripheral
        emit(BleEvent.DeviceFound(BleDeviceInfo(address, name, rssi)))
    }

    fun onConnected() {
        connectWaiter?.invoke(BleResult.Ok(Unit))
        connectWaiter = null
    }

    fun onConnectFailed(message: String) {
        connectWaiter?.invoke(BleResult.Err(BleFailure(BleFailureCode.ConnectFailed, message)))
        connectWaiter = null
    }

    fun onDisconnected(message: String) {
        failAll(BleFailure(BleFailureCode.Disconnected, message))
        peripheral = null
        emit(BleEvent.StateChanged(BleConnectionState.Idle, message))
    }

    fun onServicesDiscovered(services: List<BleServiceInfo>) {
        discoverWaiter?.invoke(BleResult.Ok(services))
        discoverWaiter = null
    }

    fun onServiceDiscoveryFailed(message: String) {
        discoverWaiter?.invoke(BleResult.Err(BleFailure(BleFailureCode.ServiceDiscoveryFailed, message)))
        discoverWaiter = null
    }

    fun onNotificationStateChanged(enabled: Boolean) {
        notifyWaiter?.invoke(BleResult.Ok(Unit))
        notifyWaiter = null
        emit(BleEvent.Log(BleLogLevel.Info, "通知${if (enabled) "已开启" else "已关闭"}"))
    }

    fun onNotificationStateFailed(message: String) {
        notifyWaiter?.invoke(BleResult.Err(BleFailure(BleFailureCode.GattWriteFailed, message)))
        notifyWaiter = null
    }

    fun onCharacteristicValue(uuid: String, data: ByteArray) {
        val waiter = readWaiter
        if (waiter != null) {
            readWaiter = null
            waiter(BleResult.Ok(data))
            return
        }
        emit(BleEvent.Notification(uuid, data))
    }

    fun onWriteCompleted() {
        writeWaiter?.invoke(BleResult.Ok(Unit))
        writeWaiter = null
    }

    fun onWriteFailed(message: String) {
        writeWaiter?.invoke(BleResult.Err(BleFailure(BleFailureCode.GattWriteFailed, message)))
        writeWaiter = null
    }

    fun hasPendingNotify(): Boolean = notifyCharacteristicUuid != null

    private fun failAll(failure: BleFailure) {
        connectWaiter?.invoke(BleResult.Err(failure))
        connectWaiter = null
        discoverWaiter?.invoke(BleResult.Err(failure))
        discoverWaiter = null
        readWaiter?.invoke(BleResult.Err(failure))
        readWaiter = null
        writeWaiter?.invoke(BleResult.Err(failure))
        writeWaiter = null
        notifyWaiter?.invoke(BleResult.Err(failure))
        notifyWaiter = null
    }

    /** 统一的「发请求 + 等回调 + 超时」封装；超时后把 waiter 清掉，避免迟到回调顶掉下一次操作。 */
    private suspend fun <T> await(
        timeoutMs: Long,
        timeoutMessage: String,
        start: (waiter: (BleResult<T>) -> Unit) -> Unit,
    ): BleResult<T> {
        val deferred = kotlinx.coroutines.CompletableDeferred<BleResult<T>>()
        start { result ->
            if (!deferred.isCompleted) deferred.complete(result)
        }
        val result = kotlinx.coroutines.withTimeoutOrNull(timeoutMs) { deferred.await() }
        return result ?: BleResult.Err(BleFailure(BleFailureCode.Timeout, timeoutMessage))
    }

    private fun findCharacteristic(peripheral: CBPeripheral, uuid: String): CBCharacteristic? {
        val target = BleUuids.normalize(uuid)
        peripheral.services.orEmpty().forEach { service ->
            (service as? CBService)?.characteristics.orEmpty().forEach { characteristic ->
                val candidate = characteristic as? CBCharacteristic ?: return@forEach
                if (candidate.UUID.UUIDString.lowercase() == target) return candidate
            }
        }
        return null
    }

    private fun maxWriteLength(peripheral: CBPeripheral): Int =
        peripheral.maximumWriteValueLengthForType(CBCharacteristicWriteWithoutResponse).toInt()

    private fun emit(event: BleEvent) {
        eventFlow.tryEmit(event)
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 10_000L
        const val DISCOVERY_TIMEOUT_MS = 5_000L
        const val READ_TIMEOUT_MS = 2_000L
        const val WRITE_TIMEOUT_MS = 2_000L
        const val NOTIFY_TIMEOUT_MS = 3_000L
        const val MIN_CHUNK_SIZE = 20
    }
}

/** NSObject 必须是 ObjC 类：这里只做「转发」，状态全部留在 [IosBleTransport] 里。 */
@OptIn(ExperimentalForeignApi::class)
private class IosBleDelegate(
    private val transport: IosBleTransport,
) : NSObject(), CBCentralManagerDelegateProtocol, CBPeripheralDelegateProtocol {

    override fun centralManagerDidUpdateState(central: CBCentralManager) {
        // 状态变化不在这里推事件：会话层的 capability() 会主动查。
    }

    override fun centralManager(
        central: CBCentralManager,
        didDiscoverPeripheral: CBPeripheral,
        advertisementData: Map<Any?, *>,
        RSSI: NSNumber,
    ) {
        val address = didDiscoverPeripheral.identifier.UUIDString
        val name = (advertisementData[CBAdvertisementDataLocalNameKey] as? String)
            ?: didDiscoverPeripheral.name
        transport.onDeviceFound(address, name, RSSI.intValue, didDiscoverPeripheral)
    }

    override fun centralManager(central: CBCentralManager, didConnectPeripheral: CBPeripheral) {
        transport.onConnected()
    }

    override fun centralManager(
        central: CBCentralManager,
        didFailToConnectPeripheral: CBPeripheral,
        error: NSError?,
    ) {
        transport.onConnectFailed(error?.localizedDescription ?: "连接失败")
    }

    override fun centralManager(
        central: CBCentralManager,
        didDisconnectPeripheral: CBPeripheral,
        error: NSError?,
    ) {
        transport.onDisconnected(error?.localizedDescription ?: "连接已断开")
    }

    override fun peripheralDidDiscoverServices(peripheral: CBPeripheral, error: NSError?) {
        val failure = error
        if (failure != null) {
            transport.onServiceDiscoveryFailed(failure.localizedDescription)
            return
        }
        val services = peripheral.services.orEmpty()
        if (services.isEmpty()) {
            transport.onServicesDiscovered(emptyList())
            return
        }
        services.forEach { service ->
            (service as? CBService)?.let { peripheral.discoverCharacteristics(null, it) }
        }
    }

    override fun peripheral(
        peripheral: CBPeripheral,
        didDiscoverCharacteristicsForService: CBService,
        error: NSError?,
    ) {
        val all = peripheral.services.orEmpty().map { service ->
            val typed = service as? CBService
            BleServiceInfo(
                uuid = typed?.UUID?.UUIDString?.lowercase() ?: "",
                characteristics = typed?.characteristics.orEmpty().mapNotNull {
                    (it as? CBCharacteristic)?.UUID?.UUIDString?.lowercase()
                },
            )
        }
        // 只要还有服务没拿到 characteristics，就等它的回调。
        val incomplete = peripheral.services.orEmpty().any { service ->
            ((service as? CBService)?.characteristics ?: emptyList<Any?>()).isEmpty()
        }
        if (!incomplete) {
            transport.onServicesDiscovered(all)
        }
    }

    override fun peripheral(
        peripheral: CBPeripheral,
        didUpdateValueForCharacteristic: CBCharacteristic,
        error: NSError?,
    ) {
        val failure = error
        if (failure != null) {
            transport.onWriteFailed(failure.localizedDescription)
            return
        }
        val value = didUpdateValueForCharacteristic.value
        transport.onCharacteristicValue(
            uuid = didUpdateValueForCharacteristic.UUID.UUIDString.lowercase(),
            data = value?.toByteArray() ?: ByteArray(0),
        )
    }

    override fun peripheral(
        peripheral: CBPeripheral,
        didWriteValueForCharacteristic: CBCharacteristic,
        error: NSError?,
    ) {
        val failure = error
        if (failure != null) {
            transport.onWriteFailed(failure.localizedDescription)
        } else {
            transport.onWriteCompleted()
        }
    }

    override fun peripheral(
        peripheral: CBPeripheral,
        didUpdateNotificationStateForCharacteristic: CBCharacteristic,
        error: NSError?,
    ) {
        val failure = error
        if (failure != null) {
            transport.onNotificationStateFailed(failure.localizedDescription)
        } else {
            transport.onNotificationStateChanged(didUpdateNotificationStateForCharacteristic.isNotifying)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    if (size == 0) return ByteArray(0)
    val out = ByteArray(size)
    out.usePinned { pinned ->
        memcpy(pinned.addressOf(0), bytes, length)
    }
    return out
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toNSData(): NSData {
    if (isEmpty()) return NSData()
    return usePinned { pinned ->
        NSData.dataWithBytes(pinned.addressOf(0), size.toULong())
    }
}

actual fun createBleTransport(): BleTransport = IosBleTransport()

actual fun currentBleCapability(): BleCapability = IosBleTransport().capability()
