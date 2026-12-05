package com.mouthpiece.app.ui.components.persona

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.Persona
import com.mouthpiece.app.ui.components.base.MpBottomSheet
import com.mouthpiece.app.ui.components.base.MpDialog
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpTextButton
import com.mouthpiece.app.ui.components.base.MpTextField
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import java.util.UUID

/** 沿用旧实现的字段截断上限（称呼 / 关系 12 字，语气偏好 / 禁忌词 30 字）。 */
private const val NAME_MAX_LENGTH = 12
private const val RELATION_MAX_LENGTH = 12
private const val TONE_MAX_LENGTH = 30
private const val TABOO_MAX_LENGTH = 30

/**
 * 说话对象的新建 / 编辑 Sheet（DESIGN.md v3 §6.4）。
 *
 * 一个 `MpBottomSheet` 承载两种模式：
 * - [initial] 为 `null` → 新建：标题「新建档案」，右上「保存」；
 * - [initial] 非空 → 编辑：字段回填，标题「编辑档案」，内容底部多一个
 *   危险色「删除档案」按钮（`MpDialog` 二次确认后才真正删除）。
 *
 * 保存规则与旧实现逐条一致：
 * - 称呼为空 → 「保存」禁用（并且 `save()` 里再防御一次，直接忽略）；
 * - 称呼 / 关系截断到 12 字，语气偏好 / 禁忌词截断到 30 字；
 * - 新建时用 `UUID.randomUUID()` 生成 id，编辑时沿用原 id；
 * - 保存或取消后清空表单（Sheet 被下滑关闭时也会 reset）。
 */
@Composable
fun PersonaSheet(
    initial: Persona?,
    onDismiss: () -> Unit,
    onSave: (Persona) -> Unit,
    onDelete: (Persona) -> Unit,
) {
    val colors = MpTheme.colors
    val editing = initial != null

    // 以档案 id 为 key：切换编辑对象时重置表单（编辑回填 / 新建清空）
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var relation by remember(initial?.id) { mutableStateOf(initial?.relation.orEmpty()) }
    var tone by remember(initial?.id) { mutableStateOf(initial?.tone.orEmpty()) }
    var taboo by remember(initial?.id) { mutableStateOf(initial?.taboo.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun reset() {
        name = ""
        relation = ""
        tone = ""
        taboo = ""
    }

    fun save() {
        // 与旧实现一致：名称为空直接忽略（不提示、不关闭 Sheet）
        if (name.isBlank()) return
        onSave(
            Persona(
                id = initial?.id ?: UUID.randomUUID().toString(),
                name = name.trim(),
                relation = relation.trim(),
                tone = tone.trim(),
                taboo = taboo.trim(),
            ),
        )
        reset()
    }

    MpBottomSheet(
        onDismissRequest = {
            reset()
            onDismiss()
        },
        title = if (editing) "编辑档案" else "新建档案",
        cancelText = "取消",
        onCancel = {
            reset()
            onDismiss()
        },
        doneText = "保存",
        onDone = { save() },
        doneEnabled = name.isNotBlank(),
    ) {
        Spacer(modifier = Modifier.height(MpSpace.xs))
        MpTextField(
            value = name,
            onValueChange = { name = it.take(NAME_MAX_LENGTH) },
            label = "称呼",
            singleLine = true,
        )
        Spacer(modifier = Modifier.height(10.dp))
        MpTextField(
            value = relation,
            onValueChange = { relation = it.take(RELATION_MAX_LENGTH) },
            label = "关系",
            singleLine = true,
        )
        Spacer(modifier = Modifier.height(10.dp))
        MpTextField(
            value = tone,
            onValueChange = { tone = it.take(TONE_MAX_LENGTH) },
            label = "语气偏好",
            singleLine = false,
            minLines = 3,
            maxLines = 5,
        )
        Spacer(modifier = Modifier.height(10.dp))
        MpTextField(
            value = taboo,
            onValueChange = { taboo = it.take(TABOO_MAX_LENGTH) },
            label = "禁忌词（可选）",
            singleLine = true,
        )
        if (editing) {
            Spacer(modifier = Modifier.height(MpSpace.xl))
            MpHairline()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = MpSpace.xs),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MpTextButton(
                    text = "删除档案",
                    icon = Icons.Outlined.DeleteOutline,
                    tint = colors.danger,
                    onClick = { confirmDelete = true },
                )
            }
        }
        Spacer(modifier = Modifier.height(MpSpace.lg))
    }

    val deleteTarget = initial
    if (confirmDelete && deleteTarget != null) {
        MpDialog(
            title = "删除档案？",
            confirmText = "删除",
            destructive = true,
            onConfirm = {
                confirmDelete = false
                onDelete(deleteTarget)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
