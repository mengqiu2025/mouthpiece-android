package com.mouthpiece.app.ui.components.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.AppSettings
import com.mouthpiece.app.ui.components.base.MpBottomSheet
import com.mouthpiece.app.ui.components.base.MpTextField
import com.mouthpiece.app.ui.theme.MpSpace

/**
 * AI 服务配置 Sheet：只保留三个字段与 Cancel/Done，不含任何说明性小字。
 *
 * - 打开时从 [AppSettings] 拷贝本地草稿；Done 一次性提交改动，Cancel/下滑丢弃；
 * - 接口地址/模型允许为空（离线模板模式），Done 始终可用。
 */
@Composable
fun SettingsAiServiceSheet(
    settings: AppSettings,
    onBaseUrlChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var baseUrl by rememberSaveable { mutableStateOf(settings.baseUrl) }
    var apiKey by rememberSaveable { mutableStateOf(settings.apiKey) }
    var model by rememberSaveable { mutableStateOf(settings.model) }

    MpBottomSheet(
        onDismissRequest = onDismiss,
        title = "AI 服务",
        onCancel = onDismiss,
        onDone = {
            if (baseUrl != settings.baseUrl) onBaseUrlChange(baseUrl)
            if (apiKey != settings.apiKey) onApiKeyChange(apiKey)
            if (model != settings.model) onModelChange(model)
            onDismiss()
        },
        doneEnabled = true,
    ) {
        Spacer(modifier = Modifier.height(MpSpace.xs))
        MpTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = "接口地址（OpenAI 兼容）",
            singleLine = true,
        )
        Spacer(modifier = Modifier.height(10.dp))
        MpTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = "API Key",
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        MpTextField(
            value = model,
            onValueChange = { model = it },
            label = "模型名",
            singleLine = true,
        )
        Spacer(modifier = Modifier.height(MpSpace.xxl))
    }
}
