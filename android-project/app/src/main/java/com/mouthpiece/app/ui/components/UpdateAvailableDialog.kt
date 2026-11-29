package com.mouthpiece.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 「发现新版本」提示弹窗（2026-11-29 新增）。
 *
 * 交互按产品要求：
 * - 确认按钮「立即更新」→ 打开浏览器下载安装包；
 * - 取消按钮「以后再说」→ 本次不更新，只跳过当前版本；下个版本发布时会再次提示。
 *
 * 视觉对齐现有 [ConfirmDialog]（AlertDialog + TextButton），不引入新组件库。
 */
@Composable
fun UpdateAvailableDialog(
    versionName: String,
    currentVersion: String,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "发现新版本 v$versionName") },
        text = {
            Column {
                Text(text = "当前版本 v$currentVersion，新版本已经可以安装。")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "点「立即更新」会在浏览器打开安装包下载页；点「以后再说」则本次不再提醒，" +
                        "下个版本发布时会再次提示。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onUpdate) {
                Text(text = "立即更新")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "以后再说")
            }
        },
    )
}
