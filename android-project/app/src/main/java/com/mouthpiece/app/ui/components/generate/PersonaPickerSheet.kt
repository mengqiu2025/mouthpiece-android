package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.Persona
import com.mouthpiece.app.ui.components.base.MpBottomSheet
import com.mouthpiece.app.ui.components.base.MpCheckmark
import com.mouthpiece.app.ui.components.base.MpGroupCard
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpListRow
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 「说话对象」单选 Sheet（DESIGN.md v3 §6.1）。
 *
 * - iOS Sheet 头部：取消 / 标题 / 完成；
 * - 分组列表首项固定「不指定」（回调 `null`），其余按 `Persona.displayName` 展示，
 *   tone 作为 13sp 说明；右侧 22dp 勾选；
 * - 选择先记在本地草稿里，点「完成」才回传 `onPersonaChange`；「取消」/ 下滑关闭丢弃草稿，
 *   这样 Sheet 的 Cancel 才有实际语义；
 * - 选中的对象在页面行上显示为「说话对象 = 名字」。
 */
@Composable
fun PersonaPickerSheet(
    personas: List<Persona>,
    selectedPersonaId: String?,
    onPersonaChange: (String?) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    // 父状态变化时重置草稿（提交后 Sheet 会关闭，不会在打开期间被外部改写）
    var draft by remember(selectedPersonaId) { mutableStateOf(selectedPersonaId) }

    MpBottomSheet(
        onDismissRequest = onDismissRequest,
        title = "说话对象",
        modifier = modifier,
        cancelText = "取消",
        onCancel = onDismissRequest,
        doneText = "完成",
        onDone = {
            if (draft != selectedPersonaId) onPersonaChange(draft)
            onDismissRequest()
        },
    ) {
        MpGroupCard {
            val noneSelected = draft == null
            MpListRow(
                title = "不指定",
                modifier = Modifier.semantics {
                    stateDescription = if (noneSelected) "已选" else "未选"
                },
                trailing = { MpCheckmark(checked = noneSelected) },
                onClick = { draft = null },
            )
            if (personas.isNotEmpty()) {
                MpHairline(startPadding = 16.dp)
                personas.forEachIndexed { index, persona ->
                    val isSelected = persona.id == draft
                    MpListRow(
                        title = persona.displayName,
                        subtitle = persona.tone.ifBlank { null },
                        modifier = Modifier.semantics {
                            stateDescription = if (isSelected) "已选" else "未选"
                        },
                        trailing = { MpCheckmark(checked = isSelected) },
                        onClick = { draft = persona.id },
                    )
                    if (index < personas.lastIndex) {
                        MpHairline(startPadding = 16.dp)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(MpSpace.lg))
    }
}
