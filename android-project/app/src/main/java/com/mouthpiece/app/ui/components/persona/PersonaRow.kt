package com.mouthpiece.app.ui.components.persona

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.model.Persona
import com.mouthpiece.app.ui.components.base.MpInitialAvatar
import com.mouthpiece.app.ui.components.base.mpPressable
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 说话对象列表的一行（DESIGN.md v3 §6.4）。
 *
 * 结构：40dp 圆形首字头像 + 姓名（17sp `ink`）+ 关系（13sp `ink2`，同一行）
 * + 语气偏好（13sp `ink2`，最多 1 行）+ 右侧 chevron。
 *
 * 整行 44dp 最小高度、可点，点击打开编辑 Sheet；头像与文字都由档案数据派生，
 * 不持有任何状态。
 */
@Composable
fun PersonaRow(
    persona: Persona,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MpSize.row)
            .mpPressable(onClickLabel = "编辑档案", onClick = onClick)
            .padding(horizontal = MpSpace.lg, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MpInitialAvatar(initial = persona.name.take(1))
        Spacer(modifier = Modifier.width(MpSpace.md))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = persona.name,
                    color = colors.ink,
                    style = MpType.body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (persona.relation.isNotBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = persona.relation,
                        color = colors.ink2,
                        style = MpType.caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (persona.tone.isNotBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = persona.tone,
                    color = colors.ink2,
                    style = MpType.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(MpSpace.xs))
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.ink3,
            modifier = Modifier.size(20.dp),
        )
    }
}
