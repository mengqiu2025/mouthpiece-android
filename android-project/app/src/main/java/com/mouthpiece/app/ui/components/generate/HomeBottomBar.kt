package com.mouthpiece.app.ui.components.generate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mouthpiece.app.ui.components.base.MpButtonPrimary
import com.mouthpiece.app.ui.components.base.MpGlassPanel
import com.mouthpiece.app.ui.theme.MpRadius
import com.mouthpiece.app.ui.theme.MpSpace

/**
 * 首页底部操作条（v4）：悬浮液态玻璃胶囊，内部是唯一主按钮；
 * 不再用整宽不透明底栏，内容从玻璃下方透出。键盘弹出时随 `imePadding()` 上移。
 */
@Composable
fun HomeBottomBar(
    canGenerate: Boolean,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MpSpace.screenH, vertical = 10.dp),
    ) {
        MpGlassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            shape = MpRadius.floating,
            elevated = true,
        ) {
            MpButtonPrimary(
                text = "生成回复",
                onClick = onGenerate,
                enabled = canGenerate,
            )
        }
    }
}
