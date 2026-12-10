package com.example.my_kmp_project.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.my_kmp_project.core.design.MineTopBar
import kotlinx.coroutines.launch

/**
 * 找回密码（P1 对齐 Go `/user/password/forgot`）。
 *
 * 服务端防枚举：无论邮箱是否存在都返回成功，因此这里只提示「如账号存在，重置邮件已发送」。
 * 重置链接由邮件里的 Web 页消费 token 完成（Go `LogEmailSender` 的 `/reset-password?token=`），
 * App 内无需输入 token。
 */
@Composable
public fun ForgotPasswordScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var email by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var sent by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val canSubmit = AuthValidators.isValidEmail(email) && !loading

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AuthUiTokens.Background),
    ) {
        MineTopBar(
            title = "找回密码",
            onBack = onBack,
            containerColor = AuthUiTokens.Surface,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Text(
                text = "重置密码",
                color = AuthUiTokens.LabelPrimary,
                fontSize = AuthUiTokens.TitleSize,
                fontWeight = AuthUiTokens.TitleWeight,
                lineHeight = AuthUiTokens.TitleLineHeight,
                letterSpacing = AuthUiTokens.TitleLetterSpacing,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "输入注册邮箱，我们会发送重置链接",
                color = AuthUiTokens.LabelSecondary,
                fontSize = AuthUiTokens.SubtitleSize,
            )
            Spacer(modifier = Modifier.height(32.dp))
            AuthFilledField(
                value = email,
                onValueChange = {
                    email = it
                    error = null
                    sent = false
                },
                hint = "邮箱",
                keyboardType = KeyboardType.Email,
            )
            if (!error.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                AuthErrorText(error)
            }
            if (sent) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "如账号存在，重置邮件已发送，请查收邮箱",
                    color = AuthUiTokens.LabelSecondary,
                    fontSize = 13.sp,
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
            AuthPrimaryButton(
                label = "发送重置邮件",
                enabled = canSubmit,
                loading = loading,
                onClick = {
                    scope.launch {
                        loading = true
                        error = null
                        AuthRepository.forgotPassword(email).fold(
                            onSuccess = { sent = true },
                            onFailure = { error = it.message ?: "发送失败，请稍后重试" },
                        )
                        loading = false
                    }
                },
            )
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = "返回登录",
                    color = AuthUiTokens.Accent,
                    fontSize = 13.sp,
                )
            }
        }
    }
}
