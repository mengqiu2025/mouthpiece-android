package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.theme.MpSize
import com.mouthpiece.app.ui.theme.MpSpace
import com.mouthpiece.app.ui.theme.MpTheme
import com.mouthpiece.app.ui.theme.MpType

/**
 * 「表达强度」行（DESIGN.md v3 §6.1）：左侧 17sp 标签 + 右侧当前档位文案，
 * 下方是全宽 5 档滑杆与「更含蓄 / 更直接」端点说明。
 *
 * 只负责排版，档位状态与回调由页面透传；滑杆本体见 [StrengthSlider]。
 */
@Composable
fun StrengthRow(
    strength: Int,
    onStrengthChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MpTheme.colors
    val safeStrength = strength.coerceIn(1, 5)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MpSize.row)
                .padding(start = MpSpace.lg, end = MpSpace.lg, top = 11.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "表达强度",
                color = colors.ink,
                style = MpType.body,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = StrengthLabels[safeStrength - 1],
                color = colors.ink2,
                style = MpType.body,
            )
        }
        StrengthSlider(
            strength = safeStrength,
            onStrengthChange = onStrengthChange,
            modifier = Modifier.padding(horizontal = MpSpace.lg),
        )
        Spacer(modifier = Modifier.height(MpSpace.md))
    }
}
