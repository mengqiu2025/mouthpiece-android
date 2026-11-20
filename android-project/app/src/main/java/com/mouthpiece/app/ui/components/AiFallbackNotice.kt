package com.mouthpiece.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/**
 * AI 失败回退提示条：AI 调用失败、本次使用离线模板时展示。
 *
 * 对应 source：`source/com/mouthpiece/app/ui/components/ComponentsKt.java` 的 `AiFallbackNotice`
 * （原始 Kotlin 位于 `Components.kt:402`）。布局照反编译结果还原：
 * - `Column(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
 *   .background(errorContainer).padding(horizontal = 14.dp, vertical = 10.dp))`；
 * - 第一行固定文案「AI 调用失败，这次用的是离线模板」（labelLarge / onErrorContainer）；
 * - 若传入 reason：空 3.dp 后显示 reason（labelSmall / onErrorContainer）；
 * - 空 5.dp 后固定自查文案「自查「设置 → AI 服务」：接口地址填到 /v1 为止，不要带
 *   /chat/completions；模型名要与服务商提供的列表一致。」（labelSmall / onErrorContainer）。
 *
 * 说明：原实现 `reason: String` 为必填；这里按组件契约改为可空默认参数，
 * 传非空时渲染结果与原版一致（screens 的调用点都在 `aiError != null` 分支内）。
 * `modifier` 放在第一个可选参数位，遵循 Compose lint 的 ModifierParameter 约定。
 */
@Composable
fun AiFallbackNotice(modifier: Modifier = Modifier, reason: String? = null) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(scheme.errorContainer)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text = "AI 调用失败，这次用的是离线模板",
            color = scheme.onErrorContainer,
            style = MaterialTheme.typography.labelLarge,
        )
        if (reason != null) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = reason,
                color = scheme.onErrorContainer,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = "自查「设置 → AI 服务」：接口地址填到 /v1 为止，不要带 /chat/completions；模型名要与服务商提供的列表一致。",
            color = scheme.onErrorContainer,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
