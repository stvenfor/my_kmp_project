package com.example.my_kmp_project.app.di

import com.example.my_kmp_project.component.chat.buildTimeRongAppKey
import com.example.my_kmp_project.component.di.AppGraph
import com.example.my_kmp_project.core.account.AccountFacade
import com.example.my_kmp_project.core.log.AppLog
import com.example.my_kmp_project.feature.chat.ImSessionApi
import com.example.my_kmp_project.feature.chat.RongImConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * IM 登录接线（M11）：登录成功后「取 token → connect 融云」。
 *
 * 为什么不放在 feature 里：token 来自 `/api/v1/im/session`（走 [AppGraph] 的网络出口），
 * 而连接对象是平台端口 [AppGraph.chat]；只有装配层能同时看到两者，
 * 也避免 feature 直接依赖 SDK。
 *
 * 行为约束：
 * - 构建期没注入 AppKey（[buildTimeRongAppKey] 为空）→ 直接跳过，聊天页仍显示「未接入」；
 * - 任何失败只记 [AppLog]，绝不阻塞启动、不弹窗（IM 不是首屏关键路径）；
 * - 同一登录期只连一次（[inFlight] + [AppGraph.chat].isReady 双重去重）。
 */
internal object ImAutoLogin {

    private const val TAG = "RongIM"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @kotlin.concurrent.Volatile
    private var inFlight: Boolean = false

    fun install(graph: AppGraph) {
        val appKey = buildTimeRongAppKey()
        if (appKey.isBlank()) return
        // 让 ImSessionApi 的 mock/真实分支与端口选择共用同一个真相源。
        RongImConfig.rongAppKey = appKey
        if (graph.chat.isReady || inFlight) return
        inFlight = true
        scope.launch {
            try {
                val userId = AccountFacade.current().userId
                if (userId.isNullOrBlank()) {
                    AppLog.w(TAG, "已登录但取不到业务 userId，跳过 IM 连接")
                    return@launch
                }
                val session = ImSessionApi(graph.network.api()).createSession(userId)
                graph.chat.ensureLoggedIn(session.imUserId, session.token)
                    .onSuccess { AppLog.i(TAG, "IM 已连接：${session.imUserId}") }
                    .onFailure { AppLog.w(TAG, "IM 连接失败：${it.message}") }
            } catch (t: Throwable) {
                AppLog.w(TAG, "IM 会话签发失败：${t.message}", t)
            } finally {
                inFlight = false
            }
        }
    }

    fun logout(graph: AppGraph?) {
        graph?.chat?.logout()
    }
}
