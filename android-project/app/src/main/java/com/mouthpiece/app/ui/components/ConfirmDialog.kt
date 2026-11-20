package com.mouthpiece.app.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/**
 * 二次确认弹窗（清空历史 / 清空全部数据等）。
 *
 * 对应 source：`source/com/mouthpiece/app/ui/components/ComponentsKt.java` 的 `ConfirmDialog`
 * （原始 Kotlin 位于 `Components.kt:373`）。结构照反编译结果还原：
 * - `AlertDialog`：`title = Text(title)`、`text = Text(message)`；
 * - 确认按钮 = `TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirmText,
 *   color = error) }`；
 * - 取消按钮 = `TextButton(onClick = onDismiss) { Text("取消") }`；
 * - `confirmText` 默认值照 source 为「确认清除」（不是「确定」）。
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "确认清除",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
            ) {
                Text(
                    text = confirmText,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "取消")
            }
        },
        title = { Text(text = title) },
        text = { Text(text = message) },
    )
}
