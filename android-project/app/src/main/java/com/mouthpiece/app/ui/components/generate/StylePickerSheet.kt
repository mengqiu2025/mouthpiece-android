package com.mouthpiece.app.ui.components.generate

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mouthpiece.app.domain.style.StyleCatalog
import com.mouthpiece.app.model.Scene
import com.mouthpiece.app.ui.components.base.MpBottomSheet
import com.mouthpiece.app.ui.components.base.mpPressable
import com.mouthpiece.app.ui.theme.MpMotion
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 风格选择的分组（v8，C1）：先选四大沟通场景，再看该组里的 3 个风格。
 *
 * 与旧版的区别：不再把 12 个风格一次摊开，也不再把"场景"做成首页的第五个参数。
 * 分组显示名采用 ChatGPT 建议的四个沟通领域；持久化的 Scene 值不变，避免迁移数据。
 */
private val styleCategories: List<Pair<Scene, String>> = listOf(
    Scene.WORKPLACE to "职场沟通",
    Scene.LOVE to "亲密关系",
    Scene.SOCIAL to "日常社交",
    Scene.GENERAL to "个性表达",
)

/**
 * 「回复风格」多选 Sheet（v8）：四大类标签 + 3 列网格。
 *
 * - 头部：取消 / 回复风格 / 完成；副标题「已选 n/5 · 将生成 n 条」把计数和生成条数说清；
 * - 每个已选风格有浅橙底 + 橙色边框 + 加粗 + 右上角 ✓（不只靠颜色）；
 * - 上限 5 个；当前类已满时，同类的未选项置灰不可点；
 * - 四类之间可自由切换，草稿共用一个已选集合，完成才提交、取消丢弃。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StylePickerSheet(
    selectedStyleIds: List<String>,
    onToggleStyle: (String) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    var draft by remember { mutableStateOf(selectedStyleIds.toSet()) }
    var category by remember {
        mutableStateOf(
            styleCategories.firstOrNull { (scene, _) ->
                selectedStyleIds.any { id -> StyleCatalog.byId(id)?.scene == scene }
            }?.first ?: Scene.WORKPLACE,
        )
    }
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
        subtitle = "已选 ${draft.size}/5 · 将生成 ${draft.size} 条",
        modifier = modifier,
        cancelText = "取消",
        onCancel = onDismissRequest,
        doneText = "完成",
        onDone = { commit() },
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MpSpace.sm),
            verticalArrangement = Arrangement.spacedBy(MpSpace.sm),
        ) {
            styleCategories.forEach { (scene, label) ->
                CategoryChip(
                    label = label,
                    selected = category == scene,
                    onClick = { category = scene },
                )
            }
        }
        Spacer(modifier = Modifier.height(MpSpace.md))
        val styles = StyleCatalog.ofScene(category)
        // v8：200% 字体下三列会把四字风格名截成「职场…」；大字号退成两列，保留完整名称。
        val columns = if (LocalDensity.current.fontScale > 1.4f) 2 else 3
        styles.chunked(columns).forEachIndexed { rowIndex, rowStyles ->
            if (rowIndex > 0) {
                Spacer(modifier = Modifier.height(MpSpace.sm))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MpSpace.sm),
            ) {
                rowStyles.forEach { style ->
                    val isSelected = style.id in draft
                    StyleGridCell(
                        name = style.name,
                        selected = isSelected,
                        enabled = isSelected || draft.size < 5,
                        onClick = {
                            draft = if (isSelected) {
                                draft - style.id
                            } else if (draft.size < 5) {
                                draft + style.id
                            } else {
                                draft
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - rowStyles.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(modifier = Modifier.height(MpSpace.lg))
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MpTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val background by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else colors.surface2,
        animationSpec = tween(durationMillis = MpMotion.FAST, easing = MpMotion.Standard),
        label = "styleCategoryBackground",
    )
    Box(
        modifier = Modifier
            .heightIn(min = MpSize.touch)
            .clip(shape)
            .background(background, shape)
            .then(if (selected) Modifier.border(1.dp, colors.accentBorder, shape) else Modifier)
            .mpPressable(
                role = Role.RadioButton,
                onClickLabel = label,
                onClick = onClick,
            )
            .semantics { stateDescription = if (selected) "已选" else "未选" }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) colors.accentInk else colors.ink,
            style = MpType.lead.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StyleGridCell(
    name: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val background = when {
        selected -> colors.accentSoft
        enabled -> colors.surface2
        else -> colors.surface2.copy(alpha = 0.5f)
    }
    val contentColor = when {
        selected -> colors.accentInk
        enabled -> colors.ink
        else -> colors.ink3
    }
    Box(
        modifier = modifier
            .heightIn(min = MpSize.touch)
            .clip(shape)
            .background(background, shape)
            .then(
                if (selected) {
                    Modifier.border(1.dp, colors.accentBorder, shape)
                } else {
                    Modifier
                },
            )
            .mpPressable(
                enabled = enabled,
                role = Role.Checkbox,
                onClickLabel = name,
                onClick = onClick,
            )
            .semantics {
                stateDescription = if (selected) "已选" else "未选"
            }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name,
            color = contentColor,
            style = MpType.caption.copy(
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = colors.accentInk,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 4.dp)
                    .size(16.dp),
            )
        }
    }
}
