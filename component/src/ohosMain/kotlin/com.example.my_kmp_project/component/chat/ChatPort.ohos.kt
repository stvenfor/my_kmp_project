package com.example.my_kmp_project.component.chat

/**
 * OHOS：融云没有 @ohos 侧 SDK 产物，走 Stub（与 core:ble 的 OHOS 能力缺口登记一致）。
 */
public actual fun createChatPort(): ChatPort = StubChatPort

public actual fun buildTimeRongAppKey(): String = ""
