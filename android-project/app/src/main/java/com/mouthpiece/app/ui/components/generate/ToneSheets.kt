package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mouthpiece.app.ui.components.base.MpBottomSheet
import com.mouthpiece.app.ui.components.base.MpGroupCard
import com.mouthpiece.app.ui.components.base.MpTextField
import com.mouthpiece.app.ui.theme.MpSpace

/** 强度 Sheet（v8「更多」里的强度入口）：沿用 v6 的玻璃滑杆，草稿提交。 */
@Composable
fun StrengthPickerSheet(
    strength: Int,
    onConfirm: (Int) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember(strength) { mutableStateOf(strength.coerceIn(1, 5)) }
    MpBottomSheet(
        onDismissRequest = onDismissRequest,
        title = "强度",
        modifier = modifier,
        cancelText = "取消",
        onCancel = onDismissRequest,
        doneText = "完成",
        onDone = {
            onConfirm(draft)
            onDismissRequest()
        },
    ) {
        MpGroupCard {
            StrengthRow(
                strength = draft,
                onStrengthChange = { draft = it },
                modifier = Modifier.padding(vertical = MpSpace.sm),
            )
        }
        Spacer(modifier = Modifier.height(MpSpace.lg))
    }
}

/** 补充要求 Sheet（v8「更多」里的补充入口）；本地草稿，完成时提交。 */
@Composable
fun ExtraHintSheet(
    value: String,
    onConfirm: (String) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember(value) { mutableStateOf(value) }
    MpBottomSheet(
        onDismissRequest = onDismissRequest,
        title = "补充要求",
        modifier = modifier,
        cancelText = "取消",
        onCancel = onDismissRequest,
        doneText = "完成",
        onDone = {
            onConfirm(draft)
            onDismissRequest()
        },
    ) {
        MpTextField(
            value = draft,
            onValueChange = { draft = it.take(60) },
            label = "补充要求",
            singleLine = false,
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.padding(top = MpSpace.sm),
        )
        Spacer(modifier = Modifier.height(MpSpace.lg))
    }
}
