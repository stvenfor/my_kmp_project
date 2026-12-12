package com.example.my_kmp_project.component.chat

import com.example.my_kmp_project.core.log.AppLog
import io.rong.imlib.IRongCallback
import io.rong.imlib.IRongCoreListener
import io.rong.imlib.RongIMClient
import io.rong.imlib.model.Conversation
import io.rong.imlib.model.Message
import io.rong.message.TextMessage
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 融云 IMLib 的 [ImEngine]（Android）。
 *
 * 设计要点：
 * 1. [ImEngine] 是同步签名，SDK 全是异步回调 → 这里维护「本地缓存 + 监听器」，
 *    回调回来写缓存并通知 UI 重读，UI 侧不用感知回调。
 * 2. 会话 id 统一用 `private_<targetId>`，与 `/chat/detail` deeplink 的约定一致。
 * 3. 收到的消息直接进对应会话的消息缓存，再刷新会话列表（预览/时间/未读）。
 * 4. 只做单聊（PRIVATE）：群聊/客服等留给后续，避免这里长出未验证的语义。
 */
internal class RongCloudImEngine : ImEngine {

    private companion object {
        const val TAG = "RongIM"
        const val PAGE_SIZE = 30
        const val PREVIEW_LIMIT = 30
        const val CONVERSATION_PREFIX = "private_"
    }

    private val listeners = CopyOnWriteArraySet<() -> Unit>()
    private val receiveHooked = AtomicBoolean(false)
    private val statusHooked = AtomicBoolean(false)
    private val messagesCache = ConcurrentHashMap<String, List<ImMessage>>()

    @Volatile
    private var conversationsCache: List<ImConversation> = emptyList()

    private fun client(): RongIMClient? = runCatching { RongIMClient.getInstance() }.getOrNull()

    override fun conversations(): List<ImConversation> = conversationsCache

    override fun isConnected(): Boolean = runCatching {
        RongIMClient.getInstance().currentConnectionStatus ==
            RongIMClient.ConnectionStatusListener.ConnectionStatus.CONNECTED
    }.getOrDefault(false)

    override fun messages(conversationId: String): List<ImMessage> =
        messagesCache[conversationId].orEmpty()

    override fun refresh() {
        val client = client() ?: return
        hookReceive()
        hookConnectionStatus()
        client.getConversationList(
            object : RongIMClient.ResultCallback<List<Conversation>>() {
                override fun onSuccess(result: List<Conversation>?) {
                    val mapped = result.orEmpty()
                        .map { it.toModel() }
                        .sortedByDescending { it.lastMessageAtMs }
                    conversationsCache = mapped
                    notifyListeners()
                    // 会话列表本身不带消息体，摘要要逐条取最新一条（本地库，开销可控）。
                    mapped.take(PREVIEW_LIMIT).forEach { loadPreview(it) }
                }

                override fun onError(error: RongIMClient.ErrorCode?) {
                    AppLog.w(TAG, "拉会话列表失败：${error?.message}")
                }
            },
            Conversation.ConversationType.PRIVATE,
        )
    }

    override fun loadMessages(conversationId: String) {
        val client = client() ?: return
        hookReceive()
        val targetId = conversationId.removePrefix(CONVERSATION_PREFIX)
        if (targetId.isBlank()) return
        client.getLatestMessages(
            Conversation.ConversationType.PRIVATE,
            targetId,
            PAGE_SIZE,
            object : RongIMClient.ResultCallback<List<Message>>() {
                override fun onSuccess(result: List<Message>?) {
                    messagesCache[conversationId] = result.orEmpty()
                        .map { it.toModel(conversationId) }
                        .sortedBy { it.createdAtMs }
                    notifyListeners()
                }

                override fun onError(error: RongIMClient.ErrorCode?) {
                    AppLog.w(TAG, "拉历史消息失败：${error?.message}")
                }
            },
        )
    }

    override fun sendText(conversationId: String, body: String): ImMessage? {
        val client = client() ?: return null
        val text = body.trim()
        if (text.isEmpty()) return null
        hookReceive()
        val targetId = conversationId.removePrefix(CONVERSATION_PREFIX)
        if (targetId.isBlank()) return null

        val localId = "local_${System.currentTimeMillis()}"
        val optimistic = ImMessage(
            id = localId,
            conversationId = conversationId,
            senderName = "我",
            body = text,
            isSelf = true,
            createdAtMs = System.currentTimeMillis(),
            sendStatus = ImSendStatus.Sending,
        )
        messagesCache[conversationId] = messagesCache[conversationId].orEmpty() + optimistic
        notifyListeners()

        val message = Message.obtain(targetId, Conversation.ConversationType.PRIVATE, TextMessage.obtain(text))
        client.sendMessage(
            message,
            null,
            null,
            object : IRongCallback.ISendMessageCallback {
                override fun onAttached(message: Message?) = Unit

                override fun onSuccess(message: Message?) {
                    updateSendStatus(conversationId, localId, ImSendStatus.Success)
                    refresh()
                }

                override fun onError(message: Message?, errorCode: RongIMClient.ErrorCode?) {
                    AppLog.w(TAG, "发送失败：${errorCode?.message}")
                    updateSendStatus(conversationId, localId, ImSendStatus.Failed)
                }
            },
        )
        return optimistic
    }

    override fun sendImage(conversationId: String, urlOrPath: String): ImMessage? = null

    override fun sendVoice(conversationId: String, label: String): ImMessage? = null

    override fun sendCustom(conversationId: String, title: String): ImMessage? = null

    override fun markConversationRead(conversationId: String) {
        val client = client() ?: return
        val targetId = conversationId.removePrefix(CONVERSATION_PREFIX)
        if (targetId.isBlank()) return
        client.clearMessagesUnreadStatus(
            Conversation.ConversationType.PRIVATE,
            targetId,
            object : RongIMClient.ResultCallback<Boolean>() {
                override fun onSuccess(result: Boolean?) {
                    conversationsCache = conversationsCache.map {
                        if (it.id == conversationId) it.copy(unreadCount = 0) else it
                    }
                    notifyListeners()
                }

                override fun onError(error: RongIMClient.ErrorCode?) = Unit
            },
        )
    }

    /** 真实 IM 里会话由消息产生，不能凭空创建，这里只回显 id。 */
    override fun ensureConversation(
        id: String,
        title: String,
        lastMessage: String,
        unreadCount: Int,
    ): String = id

    /** 撤回需要持有原始 Message 对象，本轮先不做（UI 也不暴露入口）。 */
    override fun recallMessage(conversationId: String, messageId: String): Boolean = false

    override fun observe(listener: () -> Unit): () -> Unit {
        listeners.add(listener)
        return { listeners.remove(listener) }
    }

    override fun filterConversations(query: String): List<ImConversation> {
        val q = query.trim()
        if (q.isEmpty()) return conversationsCache
        return conversationsCache.filter {
            it.title.contains(q, ignoreCase = true) || it.lastMessage.contains(q, ignoreCase = true)
        }
    }

    private fun hookReceive() {
        if (!receiveHooked.compareAndSet(false, true)) return
        RongIMClient.setOnReceiveMessageListener(
            object : IRongCoreListener.OnReceiveMessageListener {
                override fun onReceived(message: Message?, left: Int): Boolean {
                    val incoming = message ?: return false
                    val conversationId = "$CONVERSATION_PREFIX${incoming.targetId}"
                    messagesCache[conversationId] =
                        (messagesCache[conversationId].orEmpty() + incoming.toModel(conversationId))
                            .distinctBy { it.id }
                    notifyListeners()
                    refresh()
                    return false
                }
            },
        )
    }

    /**
     * 连接状态回调 → 通知 UI 重算「已连接/未连接」，并在（重）连成功后补拉一次会话，
     * 保证离线期间收到的消息能立刻出现在列表里。
     */
    private fun hookConnectionStatus() {
        if (!statusHooked.compareAndSet(false, true)) return
        runCatching {
            RongIMClient.setConnectionStatusListener(
                object : RongIMClient.ConnectionStatusListener {
                    override fun onChanged(
                        status: RongIMClient.ConnectionStatusListener.ConnectionStatus?,
                    ) {
                        if (status == RongIMClient.ConnectionStatusListener.ConnectionStatus.CONNECTED) {
                            refresh()
                        }
                        notifyListeners()
                    }
                },
            )
        }.onFailure { AppLog.w(TAG, "注册连接状态监听失败：${it.message}") }
    }

    private fun loadPreview(conversation: ImConversation) {
        val client = client() ?: return
        if (conversation.peerId.isBlank()) return
        client.getLatestMessages(
            Conversation.ConversationType.PRIVATE,
            conversation.peerId,
            1,
            object : RongIMClient.ResultCallback<List<Message>>() {
                override fun onSuccess(result: List<Message>?) {
                    val last = result?.firstOrNull() ?: return
                    conversationsCache = conversationsCache.map {
                        if (it.id == conversation.id) {
                            it.copy(lastMessage = last.previewText(), lastMessageAtMs = last.sentTime)
                        } else {
                            it
                        }
                    }
                    notifyListeners()
                }

                override fun onError(error: RongIMClient.ErrorCode?) = Unit
            },
        )
    }

    private fun updateSendStatus(conversationId: String, localId: String, status: ImSendStatus) {
        messagesCache[conversationId] = messagesCache[conversationId].orEmpty().map {
            if (it.id == localId) it.copy(sendStatus = status) else it
        }
        notifyListeners()
    }

    private fun notifyListeners() {
        listeners.forEach { runCatching(it) }
    }

    private fun Conversation.toModel(): ImConversation = ImConversation(
        id = "$CONVERSATION_PREFIX${targetId.orEmpty()}",
        peerId = targetId.orEmpty(),
        title = conversationTitle?.takeIf { it.isNotBlank() } ?: targetId.orEmpty(),
        lastMessage = "",
        lastMessageAtMs = sentTime,
        unreadCount = unreadMessageCount,
        portraitUrl = portraitUrl.orEmpty(),
    )

    private fun Message.toModel(conversationId: String): ImMessage = ImMessage(
        id = messageId.toString(),
        conversationId = conversationId,
        senderName = senderUserId.orEmpty(),
        body = previewText(),
        isSelf = messageDirection == Message.MessageDirection.SEND,
        createdAtMs = sentTime,
        sendStatus = ImSendStatus.Success,
    )

    private fun Message.previewText(): String =
        (content as? TextMessage)?.content?.takeIf { it.isNotBlank() } ?: "[非文本消息]"
}
