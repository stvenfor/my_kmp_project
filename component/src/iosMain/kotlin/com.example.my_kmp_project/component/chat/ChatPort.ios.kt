package com.example.my_kmp_project.component.chat

/**
 * iOS：融云 IMLib 走 CocoaPods（`RongCloudIM`），本工程还没接 Pods，
 * 因此真实实现暂缺 → 保持 Stub，聊天界面显示「未接入」（M11 剩余部分）。
 */
public actual fun createChatPort(): ChatPort = StubChatPort

public actual fun buildTimeRongAppKey(): String = ""
