package com.example.my_kmp_project.nativeshell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.my_kmp_project.component.chat.ChatDetailDeepLinkArgs
import com.example.my_kmp_project.component.chat.ImConversation
import com.example.my_kmp_project.component.chat.ImEngine
import com.example.my_kmp_project.component.chat.ImMessage
import com.example.my_kmp_project.component.chat.ImSendStatus
import com.example.my_kmp_project.component.chat.createImEngine
import com.example.my_kmp_project.core.design.DemoColors

/**
 * Android 原生 Jetpack Chat Tab：会话列表 + 会话详情（融云 IMLib）。
 *
 * 数据来自 [ImEngine]（component/androidMain 的 `RongCloudImEngine`）：
 * - 进入 Tab 触发一次 [ImEngine.refresh]，消息/会话回调经 `observe` 回灌 Compose state；
 * - 没接 SDK 的平台（iOS/OHOS）`createImEngine()` 返回 null → 如实显示「需融云 SDK」；
 * - SDK 有实现但未连接（AppKey 未注入 / 未登录）→ 显示「IM 未连接」，不伪造会话。
 *
 * deeplink 参数（pendingDetail）只决定「进来直接打开哪个会话」，不构造假消息。
 */
@Composable
internal fun JetpackChatRoot(
    onOpenContacts: () -> Unit = {},
    pendingDetail: ChatDetailDeepLinkArgs? = null,
    showMissingDetailParams: Boolean = false,
    onPendingDetailConsumed: () -> Unit = {},
    onMissingDetailConsumed: () -> Unit = {},
    onDetailVisibilityChanged: (Boolean) -> Unit = {},
) {
    val engine = remember { createImEngine() }
    // 连接状态会晚于首帧：由 ImEngine 的连接状态回调经 observe 回灌，不能只在 remember 里取一次。
    var connected by remember(engine) { mutableStateOf(engine?.isConnected() == true) }
    var conversations by remember { mutableStateOf(engine?.conversations().orEmpty()) }
    var opened by remember { mutableStateOf<ImConversation?>(null) }

    // deeplink 消费：有参数就直接打开对应会话（不塞假数据）。
    LaunchedEffect(pendingDetail, showMissingDetailParams) {
        if (pendingDetail != null) {
            opened = pendingDetail.toConversation()
            onPendingDetailConsumed()
        }
        if (showMissingDetailParams) onMissingDetailConsumed()
    }

    DisposableEffect(engine) {
        if (engine == null) {
            onDetailVisibilityChanged(false)
            return@DisposableEffect onDispose {}
        }
        val unregister = engine.observe {
            conversations = engine.conversations()
            connected = engine.isConnected()
        }
        engine.refresh()
        onDispose {
            unregister()
            onDetailVisibilityChanged(false)
        }
    }

    LaunchedEffect(opened) { onDetailVisibilityChanged(opened != null) }

    val current = opened
    if (current != null && engine != null) {
        BackHandler { opened = null }
        ChatThreadScreen(
            engine = engine,
            conversation = current,
            onBack = { opened = null },
        )
        return
    }

    ConversationListScreen(
        engine = engine,
        chatReady = connected,
        conversations = conversations,
        onOpenContacts = onOpenContacts,
        onOpenConversation = { opened = it },
        onRetry = { engine?.refresh() },
    )
}

@Composable
private fun ConversationListScreen(
    engine: ImEngine?,
    chatReady: Boolean,
    conversations: List<ImConversation>,
    onOpenContacts: () -> Unit,
    onOpenConversation: (ImConversation) -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(DemoColors.PageBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "消息",
                fontSize = 32.sp,
                fontWeight = FontWeight.SemiBold,
                color = DemoColors.TextPrimary,
                letterSpacing = (-1.6).sp,
                lineHeight = 36.sp,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .clickable(onClick = onOpenContacts)
                    .padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("✎", color = DemoColors.Accent, fontSize = 20.sp)
            }
        }

        when {
            engine == null -> CenteredHint(
                title = "IM 消息未接入（需融云 SDK）",
                subtitle = "iOS / OHOS 暂无融云 SDK 产物，接入后才能收发会话与消息",
            )

            !chatReady -> CenteredHint(
                title = "IM 未连接",
                subtitle = "请确认构建时注入 -ProngAppKey，且已登录（连接失败详情见 adb logcat -s RongIM）",
            )

            conversations.isEmpty() -> CenteredHint(
                title = "暂无会话",
                subtitle = "对方给你发消息后，会话会出现在这里",
                actionLabel = "刷新",
                onAction = onRetry,
            )

            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(conversations, key = { it.id }) { conversation ->
                    ConversationRow(conversation) { onOpenConversation(conversation) }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(conversation: ImConversation, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(conversation.title, size = 44)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                conversation.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = DemoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                conversation.lastMessage.ifBlank { "暂无消息" },
                fontSize = 13.sp,
                color = DemoColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                conversation.updatedAtLabel,
                fontSize = 12.sp,
                color = DemoColors.Muted,
            )
            Spacer(Modifier.height(6.dp))
            if (conversation.unreadCount > 0) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(DemoColors.Danger)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                        fontSize = 11.sp,
                        color = DemoColors.OnPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatThreadScreen(
    engine: ImEngine,
    conversation: ImConversation,
    onBack: () -> Unit,
) {
    var messages by remember(conversation.id) { mutableStateOf(engine.messages(conversation.id)) }
    var input by remember(conversation.id) { mutableStateOf("") }
    val listState = rememberLazyListState()

    DisposableEffect(conversation.id) {
        val unregister = engine.observe { messages = engine.messages(conversation.id) }
        engine.loadMessages(conversation.id)
        engine.markConversationRead(conversation.id)
        onDispose { unregister() }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(DemoColors.PageBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .clickable(onClick = onBack)
                    .padding(8.dp),
            ) {
                Text("‹", fontSize = 26.sp, color = DemoColors.TextPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Text(
                conversation.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = DemoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("还没有消息，发一条试试", color = DemoColors.TextSecondary, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(messages, key = { it.id }) { message -> MessageBubble(message) }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("发消息…", fontSize = 14.sp) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            )
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = {
                    val text = input
                    input = ""
                    engine.sendText(conversation.id, text)
                },
                enabled = input.isNotBlank(),
            ) {
                Text("发送")
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ImMessage) {
    val isSelf = message.isSelf
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start,
    ) {
        Column(horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelf) DemoColors.Primary else DemoColors.SurfaceRaised)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    message.body,
                    fontSize = 15.sp,
                    color = if (isSelf) DemoColors.OnPrimary else DemoColors.TextPrimary,
                )
            }
            val status = message.statusLabel()
            if (status.isNotEmpty()) {
                Text(
                    if (message.sendStatus == ImSendStatus.Failed) "发送失败" else "$status · ${message.timeLabel}",
                    fontSize = 11.sp,
                    color = if (message.sendStatus == ImSendStatus.Failed) DemoColors.Danger else DemoColors.Muted,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun CenteredHint(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Box(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = DemoColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                subtitle,
                fontSize = 14.sp,
                color = DemoColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}

@Composable
private fun Avatar(name: String, size: Int) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(DemoColors.PrimarySoft),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name.take(1).ifBlank { "?" },
            fontSize = (size / 2.4f).sp,
            fontWeight = FontWeight.SemiBold,
            color = DemoColors.Accent,
        )
    }
}

/** deeplink → 会话模型：peerId 取 id 去掉 `private_` 前缀，标题取参数里的 peerName。 */
private fun ChatDetailDeepLinkArgs.toConversation(): ImConversation {
    val peer = id.removePrefix("private_")
    return ImConversation(
        id = if (id.startsWith("private_")) id else "private_$peer",
        peerId = peer,
        title = peerName.ifBlank { peer },
        lastMessage = lastMessage,
        lastMessageAtMs = 0L,
        unreadCount = unreadCount,
    )
}
