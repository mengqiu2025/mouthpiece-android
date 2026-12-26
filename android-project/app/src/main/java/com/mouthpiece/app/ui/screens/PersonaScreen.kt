package com.mouthpiece.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mouthpiece.app.model.Persona
import com.mouthpiece.app.ui.components.base.MpButtonSecondary
import com.mouthpiece.app.ui.components.base.MpEmptyState
import com.mouthpiece.app.ui.components.base.MpGroupCard
import com.mouthpiece.app.ui.components.base.MpHairline
import com.mouthpiece.app.ui.components.base.MpIconButton
import com.mouthpiece.app.ui.components.base.MpLargeTitleHeader
import com.mouthpiece.app.ui.components.base.mpBottomScrollFade
import com.mouthpiece.app.ui.components.persona.PersonaRow
import com.mouthpiece.app.ui.components.persona.PersonaSheet
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme

/**
 * 「对象」页（说话对象档案，DESIGN.md v3 §6.4）。
 *
 * 版式：`MpLargeTitleHeader("说话对象", 右侧「+」)` →
 * 一个分组列表（`MpGroupCard` + `PersonaRow`）；
 * 空态使用 `MpEmptyState` + 「新建档案」次级按钮。
 *
 * 行为沿用旧实现：
 * - 右上「+」打开新建 Sheet；点行打开编辑 Sheet（字段回填）；
 * - 保存 / 删除都由 [PersonaSheet] 收集后回传 `onSave / onDelete`；
 * - 名称空忽略、字段截断、UUID、删除二次确认等规则见 [PersonaSheet]。
 */
@Composable
fun PersonaScreen(
    personas: List<Persona>,
    onSave: (Persona) -> Unit,
    onDelete: (String) -> Unit,
) {
    val colors = MpTheme.colors
    var sheetOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Persona?>(null) }

    fun openNew() {
        editing = null
        sheetOpen = true
    }

    Column(modifier = Modifier.fillMaxSize()) {
        MpLargeTitleHeader(
            title = "联系人",
            trailing = {
                MpIconButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = "新建档案",
                    tint = colors.accentInk,
                    onClick = { openNew() },
                )
            },
        )

        if (personas.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                MpEmptyState(
                    icon = Icons.Outlined.PersonOutline,
                    title = "还没有档案",
                    action = {
                        MpButtonSecondary(
                            text = "新建档案",
                            onClick = { openNew() },
                        )
                    },
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .mpBottomScrollFade(MpSize.listBottomFade),
                contentPadding = PaddingValues(bottom = MpSpace.xxl + MpSize.navBarReserved),
            ) {
                item(key = "persona-group") {
                    MpGroupCard(modifier = Modifier.padding(horizontal = MpSpace.screenH)) {
                        personas.forEachIndexed { index, persona ->
                            if (index > 0) {
                                MpHairline(startPadding = MpSpace.lg)
                            }
                            PersonaRow(
                                persona = persona,
                                onClick = {
                                    editing = persona
                                    sheetOpen = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (sheetOpen) {
        PersonaSheet(
            initial = editing,
            onDismiss = {
                sheetOpen = false
                editing = null
            },
            onSave = { persona ->
                onSave(persona)
                sheetOpen = false
                editing = null
            },
            onDelete = { persona ->
                onDelete(persona.id)
                sheetOpen = false
                editing = null
            },
        )
    }
}
