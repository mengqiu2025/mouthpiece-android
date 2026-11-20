package com.mouthpiece.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.Persona
import com.mouthpiece.app.ui.components.AppHeader
import com.mouthpiece.app.ui.components.ConfirmDialog
import com.mouthpiece.app.ui.components.EmptyState
import com.mouthpiece.app.ui.components.SectionLabel
import java.util.UUID

/**
 * 「对象」页（说话对象档案）。
 *
 * 反编译产物里 `PersonaScreenKt.PersonaScreen(...)` 的方法体未能恢复（见 docs/07 §7.3），
 * 本实现按以下三份证据反推、字段与文案逐字对齐：
 * 1. `source/.../PersonaScreenKt.java` 里残留的 6 个状态与 `PersonaScreen$reset` / 保存 / 编辑 /
 *    删除确认等 lambda（`name.take(12)`、`relation.take(12)`、`tone.take(30)`、`taboo.take(30)`、
 *    保存时 `UUID.randomUUID()` 生成 id、保存成功与「取消」都 reset）；
 * 2. `ComposableSingletons$PersonaScreenKt.java` 的静态文案（四个输入框 label/placeholder、
 *    「取消」「编辑」「删除档案」）；
 * 3. 原 APK `classes8.dex` 的 `PersonaScreen` 方法字符串与调用序列（`添加档案`/`保存修改`、
 *    `已保存（N）`、空态两句、删除确认标题/正文/确认按钮）。
 *
 * 布局（与 source 调用顺序一致）：
 * AppHeader「说话对象 / 让 AI 记住该用什么语气」→ 可滚动表单（4 个 OutlinedTextField，每个后 10.dp 间距）
 * → 保存 + 取消按钮行 → `SectionLabel("已保存（N）")` → 空态或档案列表 → 删除二次确认 → 底部 32.dp 留白。
 */
@Composable
fun PersonaScreen(
    personas: List<Persona>,
    onSave: (Persona) -> Unit,
    onDelete: (String) -> Unit,
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf("") }
    var tone by remember { mutableStateOf("") }
    var taboo by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Persona?>(null) }

    fun reset() {
        editingId = null
        name = ""
        relation = ""
        tone = ""
        taboo = ""
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppHeader(
            title = "说话对象",
            subtitle = "让 AI 记住该用什么语气",
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(12) },
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
                label = { Text(text = "称呼") },
                placeholder = { Text(text = "例如：老板 / 对象 / 闺蜜") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = relation,
                onValueChange = { relation = it.take(12) },
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
                label = { Text(text = "关系") },
                placeholder = { Text(text = "例如：直属上级 / 恋人") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = tone,
                onValueChange = { tone = it.take(30) },
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
                label = { Text(text = "语气偏好") },
                placeholder = { Text(text = "例如：简洁、尊重、不要用感叹号") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = taboo,
                onValueChange = { taboo = it.take(30) },
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
                label = { Text(text = "禁忌词（可选）") },
                placeholder = { Text(text = "例如：不要说\"随便\"") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = {
                        // 原实现：名称为空直接忽略（不提示）；id 沿用编辑中的 id，否则新生成
                        if (name.isNotBlank()) {
                            val id = editingId ?: UUID.randomUUID().toString()
                            onSave(
                                Persona(
                                    id = id,
                                    name = name.trim(),
                                    relation = relation.trim(),
                                    tone = tone.trim(),
                                    taboo = taboo.trim(),
                                ),
                            )
                            reset()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(text = if (editingId == null) "添加档案" else "保存修改")
                }
                TextButton(onClick = { reset() }) {
                    Text(text = "取消")
                }
            }

            SectionLabel(
                text = "已保存（${personas.size}）",
                modifier = Modifier.padding(start = 20.dp),
            )

            if (personas.isEmpty()) {
                EmptyState(
                    title = "还没有档案",
                    subtitle = "加一个「老板」，AI 就会用对上级的语气回消息",
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    personas.forEach { persona ->
                        PersonaCard(
                            persona = persona,
                            onEdit = {
                                editingId = persona.id
                                name = persona.name
                                relation = persona.relation
                                tone = persona.tone
                                taboo = persona.taboo
                            },
                            onDelete = { pendingDelete = persona },
                        )
                    }
                }
            }

            val target = pendingDelete
            if (target != null) {
                ConfirmDialog(
                    title = "删除档案？",
                    message = "将删除「${target.displayName}」，且无法恢复。",
                    confirmText = "删除",
                    onConfirm = { onDelete(target.id) },
                    onDismiss = { pendingDelete = null },
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

/**
 * 说话对象档案卡。
 *
 * 结构照反编译的 `PersonaCard`：ElevatedCard(20.dp 圆角、surface 底色)，
 * 内边距 start=18 / top=12 / end=8 / bottom=12；左侧 Column(weight 1f) 显示
 * 「名字（关系）」（titleMedium）+ 非空的「语气：」「禁忌：」（labelSmall）；
 * 右侧「编辑」TextButton 与「删除档案」IconButton。
 */
@Composable
private fun PersonaCard(
    persona: Persona,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier.padding(
                start = 18.dp,
                top = 12.dp,
                end = 8.dp,
                bottom = 12.dp,
            ),
        ) {
            Row(
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = persona.displayName,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (persona.tone.isNotBlank()) {
                        Text(
                            text = "语气：${persona.tone}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    if (persona.taboo.isNotBlank()) {
                        Text(
                            text = "禁忌：${persona.taboo}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                TextButton(onClick = onEdit) {
                    Text(text = "编辑")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "删除档案",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
