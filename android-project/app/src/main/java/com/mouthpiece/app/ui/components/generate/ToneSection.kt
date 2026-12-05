package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.components.base.MpGroupCard
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpListValueRow
import com.mouthpiece.app.ui.components.base.MpSectionHeader
import com.mouthpiece.app.ui.theme.MpSpace

/**
 * 「语气」分组（DESIGN.md v3 §6.1）：一张白色分组卡片内的四行设置。
 *
 * 行序：回复风格（打开多选 Sheet）→ 表达强度（5 档滑杆）→ 说话对象（打开单选 Sheet）
 * → 补充要求（disclosure，展开为单行输入）。行间 1px 分隔线、左侧缩进 16dp。
 *
 * 组件只接收状态与回调；风格多选上限、对象持久化都在 ViewModel。
 */
@Composable
fun ToneSection(
    selectedStyleNames: List<String>,
    selectedStyleCount: Int,
    strength: Int,
    onStrengthChange: (Int) -> Unit,
    personaName: String,
    onOpenStylePicker: () -> Unit,
    onOpenPersonaPicker: () -> Unit,
    extraHint: String,
    extraHintExpanded: Boolean,
    onExtraHintExpand: () -> Unit,
    onExtraHintChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        MpSectionHeader(text = "语气")
        MpGroupCard(modifier = Modifier.padding(horizontal = MpSpace.screenH)) {
            StyleValueRow(
                selectedNames = selectedStyleNames,
                selectedCount = selectedStyleCount,
                onClick = onOpenStylePicker,
            )
            MpHairline(startPadding = 16.dp)
            StrengthRow(
                strength = strength,
                onStrengthChange = onStrengthChange,
            )
            MpHairline(startPadding = 16.dp)
            MpListValueRow(
                title = "说话对象",
                value = personaName,
                onClick = onOpenPersonaPicker,
            )
            MpHairline(startPadding = 16.dp)
            ExtraHintRow(
                value = extraHint,
                expanded = extraHintExpanded,
                onExpand = onExtraHintExpand,
                onValueChange = onExtraHintChange,
            )
        }
    }
}
