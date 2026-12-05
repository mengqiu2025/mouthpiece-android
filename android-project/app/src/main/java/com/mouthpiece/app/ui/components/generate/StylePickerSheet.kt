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
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.model.StylePreset
import com.mouthpiece.app.ui.components.base.MpBottomSheet
import com.mouthpiece.app.ui.components.base.MpCheckmark
import com.mouthpiece.app.ui.components.base.MpGroupCard
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpListRow
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/** Sheet 内风格分组顺序：职场 / 恋爱 / 社交 / 通用（`Scene.ALL` 不是真实分类）。 */
private val styleGroups: List<Pair<Scene, List<StylePreset>>> = listOf(
    Scene.WORKPLACE,
    Scene.LOVE,
    Scene.SOCIAL,
    Scene.GENERAL,
).map { scene -> scene to StyleCatalog.all.filter { it.scene == scene } }

/**
 * 「回复风格」多选 Sheet（DESIGN.md v3 §6.1）。
 *
 * - iOS Sheet 头部：左「取消」、中标题、右「完成」；副标题显示「已选 n/5」；
 * - 内容按场景分组，每行 = 风格名 17sp + tagline 13sp + 右侧 22dp 勾选；
 * - 整行可点，勾选立即回传 `onToggleStyle`；上限 5 由 ViewModel 兜底，
 *   这里在 5/5 时不再转发未选项，防止出现第 6 个；
 * - 不使用 chip、不在底部放大按钮。
 */
@Composable
fun StylePickerSheet(
    selectedStyleIds: List<String>,
    onToggleStyle: (String) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    // 草稿选择：点「完成」才把差异写回 ViewModel；「取消」/ 下滑直接丢弃（iOS Sheet 语义）。
    var draft by remember { mutableStateOf(selectedStyleIds.toSet()) }
    fun commit() {
        val initial = selectedStyleIds.toSet()
        // 先移除再新增，避免「5 个已选时先加后删」被 VM 上限挡掉。
        initial.filterNot { it in draft }.forEach(onToggleStyle)
        draft.filterNot { it in initial }.forEach(onToggleStyle)
        onDismissRequest()
    }
    MpBottomSheet(
        onDismissRequest = onDismissRequest,
        title = "回复风格",
        subtitle = "已选 ${draft.size}/5",
        modifier = modifier,
        cancelText = "取消",
        onCancel = onDismissRequest,
        doneText = "完成",
        onDone = { commit() },
    ) {
        styleGroups.forEachIndexed { groupIndex, (scene, styles) ->
            Text(
                text = scene.label,
                color = colors.ink2,
                style = MpType.caption,
                modifier = Modifier.padding(
                    top = if (groupIndex == 0) MpSpace.sm else MpSpace.xl,
                    bottom = MpSpace.sm,
                ),
            )
            MpGroupCard {
                styles.forEachIndexed { index, style ->
                    val isSelected = style.id in draft
                    MpListRow(
                        title = style.name,
                        modifier = Modifier.semantics {
                            stateDescription = if (isSelected) "已选" else "未选"
                        },
                        trailing = {
                            MpCheckmark(checked = isSelected)
                        },
                        onClick = {
                            draft = if (isSelected) {
                                draft - style.id
                            } else if (draft.size < 5) {
                                draft + style.id
                            } else {
                                draft
                            }
                        },
                    )
                    if (index < styles.lastIndex) {
                        MpHairline(startPadding = 16.dp)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(MpSpace.lg))
    }
}
