package com.example.my_kmp_project.component.chat

import com.example.my_kmp_project.component.BuildConfig
import com.example.my_kmp_project.core.storage.AndroidAppContext
import io.rong.imlib.RongIMClient
import kotlin.concurrent.Volatile
import kotlin.coroutines.resume
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * 融云 IMLib 的真实 [ChatPort]（Android）。
 *
 * 只做「建连」这一层，不做消息收发——消息模型（[ImEngine]）需要等 UI lane 一起改，
 * 避免这里先长出一套和 Flutter 不一致的会话语义。
 *
 * 三个必须守住的点：
 * 1. `RongIMClient.init` 一个进程只能成功一次，重复 init 会抛异常 → [initialized] 兜住。
 * 2. `connect` 是异步回调，且同一时刻只能有一个在飞 → [connectMutex] 串行，重复调用复用已有连接。
 * 3. token 由后端 `/api/v1/im/session` 签发（AppSecret 只在服务端），所以这里只接收 token，
 *    绝不在客户端拼签名。
 */
internal class RongCloudChatPort(private val appKey: String) : ChatPort {

    private val connectMutex = Mutex()

    @Volatile
    private var initialized = false

    override val isReady: Boolean
        get() = initialized && runCatching {
            RongIMClient.getInstance().currentConnectionStatus ==
                RongIMClient.ConnectionStatusListener.ConnectionStatus.CONNECTED
        }.getOrDefault(false)

    @Suppress("UNUSED_PARAMETER")
    override suspend fun ensureLoggedIn(userId: String, userSig: String): Result<Unit> {
        if (appKey.isBlank()) {
            return Result.failure(IllegalStateException("未注入 RONG_APP_KEY（构建加 -ProngAppKey=...）"))
        }
        if (userSig.isBlank()) {
            return Result.failure(IllegalArgumentException("IM token 为空，检查 /api/v1/im/session"))
        }
        return connectMutex.withLock {
            if (isReady) return@withLock Result.success(Unit)
            initIfNeeded()
            connect(userSig)
        }
    }

    private fun initIfNeeded() {
        if (initialized) return
        val context = AndroidAppContext.applicationContext
            ?: error("AndroidAppContext 未初始化，无法 init RongIMClient")
        RongIMClient.init(context, appKey)
        initialized = true
    }

    override fun logout() {
        if (!initialized) return
        runCatching { RongIMClient.getInstance().logout() }
    }

    private suspend fun connect(token: String): Result<Unit> = suspendCancellableCoroutine { continuation ->
        RongIMClient.connect(
            token,
            object : RongIMClient.ConnectCallback() {
                override fun onSuccess(userId: String) {
                    if (continuation.isActive) continuation.resume(Result.success(Unit))
                }

                override fun onError(errorCode: RongIMClient.ConnectionErrorCode) {
                    if (!continuation.isActive) return
                    val hint = if (errorCode.name.contains("TOKEN")) {
                        "token 无效或已过期，需重新调用 /api/v1/im/session 签发"
                    } else {
                        "检查 AppKey、网络与融云控制台配置"
                    }
                    continuation.resume(
                        Result.failure(
                            IllegalStateException("融云连接失败：${errorCode.name}(${errorCode.value})，$hint"),
                        ),
                    )
                }

                /** 本地消息库打开结果；连接结果仍以 onSuccess / onError 为准。 */
                override fun onDatabaseOpened(status: RongIMClient.DatabaseOpenStatus) = Unit
            },
        )
    }
}

public actual fun createChatPort(): ChatPort {
    val appKey = BuildConfig.RONG_APP_KEY
    return if (appKey.isBlank()) StubChatPort else RongCloudChatPort(appKey)
}

public actual fun buildTimeRongAppKey(): String = BuildConfig.RONG_APP_KEY
