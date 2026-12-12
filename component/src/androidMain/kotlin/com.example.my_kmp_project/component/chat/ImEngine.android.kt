package com.example.my_kmp_project.component.chat

/** Android：进程内单例，底层是融云 IMLib（需 [ChatPort] 已 init/connect）。 */
private val rongImEngine: ImEngine by lazy { RongCloudImEngine() }

public actual fun createImEngine(): ImEngine? = rongImEngine
