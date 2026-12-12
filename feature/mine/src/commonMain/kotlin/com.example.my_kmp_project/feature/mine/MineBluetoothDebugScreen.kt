package com.example.my_kmp_project.feature.mine

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.my_kmp_project.core.ble.BleCapability
import com.example.my_kmp_project.core.ble.BleCapabilityState
import com.example.my_kmp_project.core.ble.BleConnectionState
import com.example.my_kmp_project.core.ble.BleDeviceInfo
import com.example.my_kmp_project.core.ble.BleHex
import com.example.my_kmp_project.core.ble.BleLogLevel
import com.example.my_kmp_project.core.ble.BleLogLine
import com.example.my_kmp_project.core.ble.BleSession
import com.example.my_kmp_project.core.ble.BleSessionState
import com.example.my_kmp_project.core.design.MineTopBar
import kotlinx.coroutines.launch

/**
 * BLE 调试页（`/settings/bluetooth_demo`）。
 *
 * 覆盖联调全链路：权限 → 扫描 → 连接 → 服务发现/MTU/通知 → 收发 → 掉线重连。
 * 状态机与协议逻辑都在 `core:ble`（有单测），这里只做展示与手动触发，
 * 不写任何业务规则，避免调试页和真实业务实现漂移。
 */
@Composable
fun MineBluetoothDebugScreen(onBack: () -> Unit) {
    val session = remember { BleSession() }
    val scope = rememberCoroutineScope()
    val sessionState by session.state.collectAsState()
    val devices by session.devices.collectAsState()
    val logs by session.logs.collectAsState()

    var capability by remember { mutableStateOf(session.capability()) }
    var hexInput by remember { mutableStateOf("01 02 03 04") }
    var simulateBackground by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        session.refreshCapabilityLog()
        onDispose { session.close() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MineTheme.Background),
    ) {
        MineTopBar(title = "蓝牙调试", onBack = onBack, containerColor = MineTheme.Background)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { CapabilityCard(capability) { capability = session.capability() } }
            item {
                ActionCard(
                    capability = capability,
                    state = sessionState,
                    onRequestPermission = {
                        scope.launch {
                            session.ensurePermissions()
                            capability = session.capability()
                        }
                    },
                    onStartScan = {
                        session.startScan(setOf(BleGattServiceUuid))
                        capability = session.capability()
                    },
                    onStopScan = { session.stopScan() },
                    onDisconnect = { session.disconnect("调试页主动断开") },
                    onReconnect = {
                        sessionState.address?.let { session.connect(it) }
                    },
                    onPing = { scope.launch { session.sendPing() } },
                    onRead = { scope.launch { session.readCharacteristic() } },
                    simulateBackground = simulateBackground,
                    onToggleBackground = {
                        simulateBackground = it
                        session.setForeground(!it)
                    },
                )
            }
            item {
                SectionTitle("发现设备（${devices.size}）")
            }
            if (devices.isEmpty()) {
                item { Hint("点「开始扫描」，附近设备会出现在这里；点击设备行即连接。") }
            } else {
                items(devices, key = { it.address }) { device ->
                    DeviceRow(
                        device = device,
                        connected = sessionState.address == device.address &&
                            sessionState.state == BleConnectionState.Ready,
                        onClick = { session.connect(device.address) },
                    )
                }
            }
            item { SectionTitle("手动收发") }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(MineTheme.RadiusMd)).background(MineTheme.Surface)
                        .padding(12.dp),
                ) {
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { hexInput = it },
                        singleLine = true,
                        label = { Text("hex（空格/0x 均可）") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                val payload = BleHex.decodeOrNull(hexInput)
                                if (payload == null) {
                                    session.appendExternalLog("hex 非法，无法发送")
                                } else {
                                    scope.launch { session.send(command = 0x10, payload = payload) }
                                }
                            },
                        ) { Text("按命令发送") }
                        TextButton(
                            onClick = {
                                val payload = BleHex.decodeOrNull(hexInput)
                                if (payload == null) {
                                    session.appendExternalLog("hex 非法，无法写入")
                                } else {
                                    scope.launch { session.writeRaw(payload) }
                                }
                            },
                        ) { Text("裸写特征") }
                    }
                    Text(
                        text = "分片粒度 ${session.fragmentChunkSize()} B（MTU ${sessionState.mtu}）",
                        color = MineTheme.LabelTertiary,
                        fontSize = 12.sp,
                    )
                }
            }
            item { SectionTitle("日志（${logs.size}）") }
            items(logs.asReversed().take(60)) { line ->
                LogRow(line)
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

private const val BleGattServiceUuid = "6e400001-b5a3-f393-e0a9-e50e24dcca9e"

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = MineTheme.LabelSecondary,
        fontSize = 13.sp,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        color = MineTheme.LabelTertiary,
        fontSize = 13.sp,
    )
}

@Composable
private fun CapabilityCard(capability: BleCapability, onRefresh: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MineTheme.RadiusMd)).background(MineTheme.Surface)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "本机能力：${capabilityLabel(capability.state)}",
                color = if (capability.state == BleCapabilityState.Available) {
                    MineTheme.LabelPrimary
                } else {
                    MineTheme.Danger
                },
                fontSize = MineTheme.BodySize,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRefresh) { Text("刷新") }
        }
        Text(text = "平台：${capability.platform}", color = MineTheme.LabelSecondary, fontSize = 13.sp)
        capability.reason?.let {
            Text(text = it, color = MineTheme.LabelTertiary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ActionCard(
    capability: BleCapability,
    state: BleSessionState,
    onRequestPermission: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onDisconnect: () -> Unit,
    onReconnect: () -> Unit,
    onPing: () -> Unit,
    onRead: () -> Unit,
    simulateBackground: Boolean,
    onToggleBackground: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MineTheme.RadiusMd)).background(MineTheme.Surface)
            .padding(12.dp),
    ) {
        Text(
            text = "状态：${stateLabel(state)}",
            color = MineTheme.LabelPrimary,
            fontSize = MineTheme.BodySize,
        )
        state.detail?.let {
            Text(text = it, color = MineTheme.LabelSecondary, fontSize = 13.sp)
        }
        if (state.reconnectAttempt > 0) {
            Text(text = "重连次数：${state.reconnectAttempt}", color = MineTheme.LabelTertiary, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (capability.state == BleCapabilityState.PermissionRequired) {
                TextButton(onClick = onRequestPermission) { Text("申请权限") }
            }
            TextButton(onClick = onStartScan) { Text("开始扫描") }
            TextButton(onClick = onStopScan) { Text("停止") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            TextButton(onClick = onPing) { Text("PING") }
            TextButton(onClick = onRead) { Text("读一次") }
            TextButton(onClick = onReconnect) { Text("重连") }
            TextButton(onClick = onDisconnect) { Text("断开") }
        }
        MineSwitchRow(
            title = "模拟后台",
            subtitle = "后台心跳放宽到 10s，回前台立即补一次 PING",
            checked = simulateBackground,
            onCheckedChange = onToggleBackground,
        )
    }
}

@Composable
private fun DeviceRow(device: BleDeviceInfo, connected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MineTheme.RadiusMd)).background(MineTheme.Surface)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = device.displayName + if (connected) "（已连接）" else "",
                color = MineTheme.LabelPrimary,
                fontSize = MineTheme.BodySize,
            )
            Text(
                text = device.address,
                color = MineTheme.LabelTertiary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
        Text(text = "${device.rssi} dBm", color = MineTheme.LabelSecondary, fontSize = 13.sp)
    }
}

@Composable
private fun LogRow(line: BleLogLine) {
    Text(
        text = "${line.timestampMs.toString().padStart(6, '0')} ${line.message}",
        color = when (line.level) {
            BleLogLevel.Error -> MineTheme.Danger
            BleLogLevel.Warn -> MineTheme.Accent
            else -> MineTheme.LabelSecondary
        },
        fontSize = 12.sp,
        fontFamily = FontFamily.Monospace,
    )
}

private fun capabilityLabel(state: BleCapabilityState): String = when (state) {
    BleCapabilityState.Available -> "可用"
    BleCapabilityState.PermissionRequired -> "待授权"
    BleCapabilityState.BluetoothOff -> "蓝牙未开启"
    BleCapabilityState.Unavailable -> "未接入"
}

private fun stateLabel(state: BleSessionState): String = when (state.state) {
    BleConnectionState.Idle -> "空闲"
    BleConnectionState.Scanning -> "扫描中"
    BleConnectionState.Connecting -> "连接中"
    BleConnectionState.Discovering -> "服务发现中"
    BleConnectionState.Ready -> "就绪"
    BleConnectionState.Backoff -> "等待重连"
    BleConnectionState.Failed -> "失败"
}
