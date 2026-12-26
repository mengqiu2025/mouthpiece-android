package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.components.base.MpBottomSheet
import com.mouthpiece.app.ui.components.base.MpGroupCard
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpListValueRow
import com.mouthpiece.app.ui.theme.MpSpace

/**
 * 首页「更多」设置 Sheet（v8，B1）。
 *
 * 只放从主设置条收进来的三项：强度、联系人、补充要求。
 * 点击后由调用方关闭本 Sheet 并打开对应的既有 Sheet，避免嵌套 ModalBottomSheet。
 */
@Composable
fun HomeMoreSheet(
    strength: Int,
    personaName: String,
    extraHintFilled: Boolean,
    onOpenStrength: () -> Unit,
    onOpenPersona: () -> Unit,
    onOpenExtraHint: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MpBottomSheet(
        onDismissRequest = onDismissRequest,
        title = "更多设置",
        modifier = modifier,
        cancelText = "关闭",
        onCancel = onDismissRequest,
    ) {
        MpGroupCard {
            MpListValueRow(
                title = "强度",
                value = StrengthLabels[strength.coerceIn(1, 5) - 1],
                onClick = onOpenStrength,
            )
            MpHairline(startPadding = 16.dp)
            MpListValueRow(
                title = "联系人",
                value = personaName,
                onClick = onOpenPersona,
            )
            MpHairline(startPadding = 16.dp)
            MpListValueRow(
                title = "补充要求",
                value = if (extraHintFilled) "已填" else "未填",
                onClick = onOpenExtraHint,
            )
        }
        Spacer(modifier = Modifier.height(MpSpace.lg))
    }
}
