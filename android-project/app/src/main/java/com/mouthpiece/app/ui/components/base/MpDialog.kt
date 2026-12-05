package com.mouthpiece.app.ui.components.base

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * iOS Alert（DESIGN.md v3）：270dp 宽、14dp 圆角、标题 17sp SemiBold 居中、
 * 说明 13sp 居中、按钮 44dp 高并以 1px 分隔线切分；取消在左并加粗，破坏性动作用红色。
 *
 * 不用 Material AlertDialog，避免 Material 的 24dp 圆角与按钮排布。
 */
@Composable
fun MpDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    message: String? = null,
    dismissText: String = "取消",
    destructive: Boolean = false,
    extra: (@Composable () -> Unit)? = null,
) {
    val colors = MpTheme.colors
    val confirmColor = if (destructive) colors.danger else colors.accentInk
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .width(280.dp)
                .shadow(24.dp, RoundedCornerShape(20.dp), clip = false)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.glassBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 19.dp, bottom = 15.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    color = colors.ink,
                    style = MpType.headline,
                    textAlign = TextAlign.Center,
                )
                if (message != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = message,
                        color = colors.ink2,
                        style = MpType.caption,
                        textAlign = TextAlign.Center,
                    )
                }
                if (extra != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    extra()
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            Row(modifier = Modifier.fillMaxWidth()) {
                AlertButton(
                    text = dismissText,
                    color = colors.accentInk,
                    bold = true,
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss,
                )
                Box(modifier = Modifier.width(1.dp).height(44.dp).background(colors.border))
                AlertButton(
                    text = confirmText,
                    color = confirmColor,
                    bold = false,
                    modifier = Modifier.weight(1f),
                    onClick = onConfirm,
                )
            }
        }
    }
}

@Composable
private fun AlertButton(
    text: String,
    color: Color,
    bold: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .mpPressable(onClickLabel = text, onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = color,
            style = MpType.body.copy(
                fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            ),
        )
    }
}
