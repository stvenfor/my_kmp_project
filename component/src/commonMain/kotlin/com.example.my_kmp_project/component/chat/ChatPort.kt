package com.example.my_kmp_project.component.chat

/**
 * IM / chat SDK port (tpj-flt `tf_chat` analogue). Reserved in Spike I.
 * Features must depend on this port, not vendor TIM/JMessage APIs directly.
 */
public interface ChatPort {
    val isReady: Boolean
    suspend fun ensureLoggedIn(userId: String, userSig: String): Result<Unit>

    /** 退出登录 / 切账号时断开 IM，避免上一条连接继续收消息。 */
    fun logout()
}

public object StubChatPort : ChatPort {
    override val isReady: Boolean = false
    override suspend fun ensureLoggedIn(userId: String, userSig: String): Result<Unit> =
        Result.failure(IllegalStateException("Chat SDK not wired"))

    override fun logout() = Unit
}

/**
 * 平台聊天端口工厂（M11）。
 *
 * - Android：返回 [RongCloudChatPort]，真实接入融云 IMLib；构建期没注入 AppKey 时回落
 *   [StubChatPort]，聊天界面继续显示「未接入」，绝不伪装 ready。
 * - iOS / OHOS：无同坐标 SDK 产物，直接 [StubChatPort]。
 *
 * 调用方只需要「拿到 token 后调 [ChatPort.ensureLoggedIn]」，不关心底层是哪个 SDK。
 */
public expect fun createChatPort(): ChatPort

/**
 * 构建期注入的融云 AppKey（Android 取 BuildConfig；iOS/OHOS 恒为空串）。
 *
 * 启动侧用它同步 `RongImConfig.rongAppKey`，让 `ImSessionApi` 的 mock/真实分支与
 * [createChatPort] 的选择保持同一个真相源 —— 否则会出现「端口是真的、token 是 mock」的错配。
 */
public expect fun buildTimeRongAppKey(): String
