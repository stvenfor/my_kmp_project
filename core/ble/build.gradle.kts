// core:ble —— BLE 传输/协议/会话层。
//
// 分工（跨平台保持一致）：
// - commonMain：帧编解码、CRC16、环形缓冲、分片重组、命令串行队列、重连状态机；
//   纯 Kotlin，可在 commonTest 里跑（半包/粘包/CRC 错/乱序/超时全覆盖）。
// - androidMain：BluetoothGatt 实现（扫描/连接/读写/CCCD/MTU），需要平台上下文。
// - iosMain：CoreBluetooth 实现。
// - ohosMain：能力缺口占位（@ohos.bluetooth.ble 尚未做 NAPI 导出），返回 Unavailable。
//
// target 集 / android 基础配置 / 公共依赖 / iosMain·ohosMain 层级见根 build.gradle.kts。
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
}

kotlin {
    sourceSets {
        getByName("commonMain").dependencies {
            // 队列/心跳/事件流都基于协程；根工程共享接线已给 coroutines-core，这里只补 flow 之外无需额外依赖。
        }
        getByName("androidMain").dependencies {
            // AndroidAppContext：全进程 application context 的唯一持有者（已在 MainActivity 安装）。
            implementation(projects.core.storage)
            // AndroidActivityContext：蓝牙运行时权限必须由前台 Activity 发起。
            implementation(projects.core.platform)
        }
    }
}

android {
    namespace = "com.example.my_kmp_project.core.ble"
}
