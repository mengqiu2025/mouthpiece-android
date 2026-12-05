package com.mouthpiece.app.ui.components.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mouthpiece.app.ui.components.base.MpGroupCard
import com.mouthpiece.app.ui.components.base.MpGroupFooter
import com.mouthpiece.app.ui.components.base.MpSectionHeader
import com.mouthpiece.app.ui.theme.MpSpace

/**
 * 设置分组骨架（DESIGN.md v3 §6.5）：13sp 眉题 + 10dp 圆角白卡 + 可选 13sp footer。
 *
 * 卡片左右各留 16dp 页边距；眉题与 footer 由基础组件自己对齐到 16dp，
 * 所以外层不要再加水平 padding，否则会变成 32dp 缩进。
 */
@Composable
internal fun SettingsGroupCard(
    header: String,
    modifier: Modifier = Modifier,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        MpSectionHeader(text = header)
        MpGroupCard(
            modifier = Modifier.padding(horizontal = MpSpace.screenH),
            content = content,
        )
        if (footer != null) {
            MpGroupFooter(text = footer)
        }
    }
}
